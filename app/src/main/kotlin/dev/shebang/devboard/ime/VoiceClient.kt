package dev.shebang.devboard.ime

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.util.Log

/**
 * The keyboard's side of voice typing: the Shebang Voice add-on (a separate app holding the microphone
 * permission) listens and sends back what was said. Bound only while listening, with
 * BIND_INCLUDE_CAPABILITIES so the add-on shares the keyboard's foreground status and its microphone is not
 * silenced. The message values mirror the add-on's VoiceProtocol; change both together.
 */
class VoiceClient(private val context: Context, private val listener: Listener) {
    interface Listener {
        fun onVoiceState(state: Int, level: Int)
        fun onVoiceText(text: String)
        fun onVoiceError(code: Int)
    }

    private val intent = Intent(SERVICE_ACTION).setPackage(PACKAGE)
    private var service: Messenger? = null
    private var bound = false
    private var startWhenBound = false
    /** Listening (or waiting for the last words to be written). */
    var active = false
        private set

    /**
     * The listening session the add-on's replies may be for. Each start opens one with its own reply channel
     * ([replies]); once it is finished or cancelled its late replies are dropped: the last words of a dictation
     * stopped just before the user moved on went into whatever field was current, and its late idle unbound the
     * next session (B34).
     */
    private var session = 0
    private var replies: Messenger? = null

    private fun repliesFor(id: Int) = Messenger(object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            // Only for the session under way, and only from the add-on itself (B35).
            if (id != session || !fromAddOn(msg.sendingUid)) return
            when (msg.what) {
                STATE -> {
                    listener.onVoiceState(msg.arg1, msg.arg2)
                    if (msg.arg1 == STATE_IDLE) finish()
                }
                TEXT -> msg.data.getString(KEY_TEXT)?.let { listener.onVoiceText(it) }
                ERROR -> {
                    finish()
                    listener.onVoiceError(msg.arg1)
                }
            }
        }
    })

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = Messenger(binder)
            if (startWhenBound) {
                startWhenBound = false
                send(START)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            if (active) {
                finish()
                listener.onVoiceState(STATE_IDLE, 0)
            }
        }
    }

    /**
     * Whether the add-on is installed: an app that answers as Shebang Voice and is signed with this keyboard's
     * key. Any app may take the add-on's package name; one signed otherwise could type into every field (B35).
     */
    fun installed(): Boolean = context.packageManager.queryIntentServices(intent, 0).isNotEmpty() && signedAsKeyboard()

    private fun signedAsKeyboard(): Boolean =
        runCatching { context.packageManager.checkSignatures(context.packageName, PACKAGE) == PackageManager.SIGNATURE_MATCH }.getOrDefault(false)

    /** A reply from the add-on: this app, or one signed with its key (the add-on checks the keyboard the same way). */
    private fun fromAddOn(uid: Int): Boolean =
        uid == Process.myUid() || context.packageManager.checkSignatures(uid, Process.myUid()) == PackageManager.SIGNATURE_MATCH

    fun start() {
        if (active) return
        if (!signedAsKeyboard()) {
            listener.onVoiceError(ERROR_UNAVAILABLE)
            return
        }
        active = true
        replies = repliesFor(session)
        if (service != null) {
            send(START)
            return
        }
        startWhenBound = true
        bound = runCatching {
            // From Android 10, the add-on may use the microphone while the keyboard (on screen) is bound to it.
            val capabilities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Context.BIND_INCLUDE_CAPABILITIES else 0
            context.bindService(intent, connection, Context.BIND_AUTO_CREATE or capabilities)
        }.getOrDefault(false)
        if (!bound) {
            active = false
            startWhenBound = false
            listener.onVoiceError(ERROR_UNAVAILABLE)
        }
    }

    /** Stops listening; what was said so far is still written. */
    fun stop() {
        if (!active) return
        // Still connecting: nothing was heard yet, so stopping is cancelling. Otherwise the START queued for the
        // connection would still go out, and the mic would open after the user stopped it (B59).
        if (startWhenBound) {
            cancel()
            return
        }
        send(STOP)
    }

    /** Stops listening and drops what was not written yet. */
    fun cancel() {
        if (!active) return
        send(CANCEL)
        finish()
        listener.onVoiceState(STATE_IDLE, 0)
    }

    private fun send(what: Int) {
        val s = service ?: return
        runCatching { s.send(Message.obtain(null, what).also { it.replyTo = replies }) }.onFailure { Log.w(TAG, "add-on gone", it) }
    }

    private fun finish() {
        active = false
        startWhenBound = false
        // The session is over: what the add-on still sends for it is dropped.
        session++
        replies = null
        if (bound) {
            runCatching { context.unbindService(connection) }
            bound = false
        }
        service = null
    }

    /** Opens the add-on's request for the microphone (a keyboard cannot ask itself). */
    fun askForMicrophone() {
        val i = Intent().setClassName(PACKAGE, "$PACKAGE.MicPermissionActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // From Android 14 the add-on opens it only for the keyboard, which it knows by the identity shared here.
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            android.app.ActivityOptions.makeBasic().setShareIdentityEnabled(true).toBundle()
        } else null
        runCatching { context.startActivity(i, options) }.onFailure { Log.w(TAG, "could not ask for the microphone", it) }
    }

    companion object {
        private const val TAG = "DevBoard"
        const val PACKAGE = "dev.shebang.devboard.voice"
        /** Where the add-on is downloaded from. */
        const val RELEASES_URL = "https://github.com/aquilaelabs/Shebang-DevBoard/releases"
        private const val SERVICE_ACTION = "dev.shebang.devboard.voice.LISTEN"
        private const val START = 1
        private const val STOP = 2
        private const val CANCEL = 3
        private const val STATE = 10
        private const val TEXT = 11
        private const val ERROR = 12
        const val STATE_IDLE = 0
        const val STATE_LISTENING = 1
        const val STATE_HEARING = 2
        const val STATE_TRANSCRIBING = 3
        const val ERROR_NO_PERMISSION = 1
        const val ERROR_MODEL = 2
        const val ERROR_MIC = 3
        const val ERROR_NOT_ALLOWED = 4
        /** The keyboard could not reach the add-on. */
        const val ERROR_UNAVAILABLE = 100
        private const val KEY_TEXT = "text"
    }
}
