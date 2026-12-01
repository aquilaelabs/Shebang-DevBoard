// JNI bridge between Whisper.kt and whisper.cpp: load a model, transcribe 16 kHz mono samples, free it.
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <stdio.h>
#include <sys/types.h>
#include <android/log.h>
#include "whisper.h"
#include "ggml-backend.h"

#define TAG "ShebangVoice"

// whisper.cpp and ggml write their log to stderr, which Android drops: send warnings and errors to logcat.
static void log_to_logcat(enum ggml_log_level level, const char *text, void *user) {
    (void) user;
    if (level >= GGML_LOG_LEVEL_WARN) __android_log_print(level >= GGML_LOG_LEVEL_ERROR ? ANDROID_LOG_ERROR : ANDROID_LOG_WARN, TAG, "%s", text);
}

// The model as one stretch of a file: the whole of a model file, or the uncompressed asset inside the add-on's
// APK, read in place so the phone keeps no second copy of it (R44).
struct stretch {
    FILE *f;
    long long left;
};

static size_t stretch_read(void *ctx, void *output, size_t size) {
    struct stretch *s = ctx;
    if (s->left <= 0) return 0;
    if ((long long) size > s->left) size = (size_t) s->left;
    size_t n = fread(output, 1, size, s->f);
    s->left -= (long long) n;
    return n;
}

static bool stretch_eof(void *ctx) {
    struct stretch *s = ctx;
    return s->left <= 0 || feof(s->f);
}

static void stretch_close(void *ctx) {
    (void) ctx;
}

JNIEXPORT jlong JNICALL
Java_dev_shebang_devboard_voice_Whisper_nativeInit(JNIEnv *env, jclass cls, jstring path, jlong offset, jlong length, jstring libDir,
                                                   jboolean flashAttn) {
    whisper_log_set(log_to_logcat, NULL);
#ifdef VOICE_BACKEND_DL
    // Phones: load the best of ggml's CPU variants this CPU supports, from the app's native library folder.
    static int loaded = 0;
    if (!loaded) {
        const char *dir = (*env)->GetStringUTFChars(env, libDir, NULL);
        ggml_backend_load_all_from_path(dir);
        (*env)->ReleaseStringUTFChars(env, libDir, dir);
        loaded = 1;
        for (size_t i = 0; i < ggml_backend_reg_count(); i++) {
            __android_log_print(ANDROID_LOG_INFO, TAG, "backend: %s", ggml_backend_reg_name(ggml_backend_reg_get(i)));
        }
    }
#endif
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    struct whisper_context_params cp = whisper_context_default_params();
    cp.use_gpu = false;
    cp.flash_attn = flashAttn;
    struct whisper_context *ctx = NULL;
    FILE *f = fopen(p, "rb");
    (*env)->ReleaseStringUTFChars(env, path, p);
    if (f != NULL && fseeko(f, (off_t) offset, SEEK_SET) == 0) {
        struct stretch s = { f, length };
        if (length < 0) {
            // The rest of the file.
            fseeko(f, 0, SEEK_END);
            s.left = (long long) ftello(f) - offset;
            fseeko(f, (off_t) offset, SEEK_SET);
        }
        struct whisper_model_loader loader = { &s, stretch_read, stretch_eof, stretch_close };
        ctx = whisper_init_with_params(&loader, cp);
    }
    if (f != NULL) fclose(f);
    if (ctx == NULL) __android_log_print(ANDROID_LOG_ERROR, TAG, "could not load the model");
    return (jlong) (intptr_t) ctx;
}

JNIEXPORT void JNICALL
Java_dev_shebang_devboard_voice_Whisper_nativeFree(JNIEnv *env, jclass cls, jlong handle) {
    if (handle != 0) whisper_free((struct whisper_context *) (intptr_t) handle);
}

// English, greedy decoding, no timestamps; the text of every segment, joined.
JNIEXPORT jbyteArray JNICALL
Java_dev_shebang_devboard_voice_Whisper_nativeTranscribe(JNIEnv *env, jclass cls, jlong handle, jfloatArray samples, jint threads,
                                                         jint audioCtx, jboolean fallback) {
    struct whisper_context *ctx = (struct whisper_context *) (intptr_t) handle;
    if (ctx == NULL) return NULL;
    jsize n = (*env)->GetArrayLength(env, samples);
    jfloat *pcm = (*env)->GetFloatArrayElements(env, samples, NULL);

    struct whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads = threads;
    p.language = "en";
    p.translate = false;
    p.no_timestamps = true;
    p.print_progress = false;
    p.print_realtime = false;
    p.print_special = false;
    p.print_timestamps = false;
    p.suppress_blank = true;
    // Each piece of speech stands alone: no earlier text as a prompt.
    p.no_context = true;
    // The encoder's window: 0 is Whisper's full 30 s; less, for short speech, is much faster.
    p.audio_ctx = audioCtx;
    // Without fallback, an unsure piece is not decoded again at higher temperatures.
    if (!fallback) p.temperature_inc = 0.0f;

    int rc = whisper_full(ctx, p, pcm, n);
    (*env)->ReleaseFloatArrayElements(env, samples, pcm, JNI_ABORT);
    if (rc != 0) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "whisper_full failed: %d", rc);
        return NULL;
    }
    size_t cap = 256, len = 0;
    char *out = malloc(cap);
    if (out == NULL) return NULL;
    out[0] = 0;
    int segments = whisper_full_n_segments(ctx);
    for (int i = 0; i < segments; i++) {
        const char *t = whisper_full_get_segment_text(ctx, i);
        size_t tl = strlen(t);
        if (len + tl + 1 > cap) {
            while (len + tl + 1 > cap) cap *= 2;
            char *grown = realloc(out, cap);
            if (grown == NULL) { free(out); return NULL; }
            out = grown;
        }
        memcpy(out + len, t, tl + 1);
        len += tl;
    }
    // The text as bytes, decoded in Kotlin: whisper's byte-level tokens can leave a character cut in two, which
    // NewStringUTF would take as invalid modified UTF-8 (an abort under CheckJNI, B60).
    jbyteArray result = (*env)->NewByteArray(env, (jsize) len);
    if (result != NULL) (*env)->SetByteArrayRegion(env, result, 0, (jsize) len, (const jbyte *) out);
    free(out);
    return result;
}
