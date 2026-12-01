package dev.shebang.devboard.ime

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.util.Size
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.common.ImageViewStyle
import androidx.autofill.inline.common.TextViewStyle
import androidx.autofill.inline.common.ViewStyle
import androidx.autofill.inline.v1.InlineSuggestionUi
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dev.shebang.devboard.dict.Dictionary
import dev.shebang.devboard.dict.PersonalWords
import dev.shebang.devboard.glide.SpaceHabit
import dev.shebang.devboard.glide.GlideOutcomes
import dev.shebang.devboard.glide.GlideAdaptation
import dev.shebang.devboard.glide.TapModel
import dev.shebang.devboard.glide.PathMatch
import dev.shebang.devboard.glide.GlideLanguage
import dev.shebang.devboard.glide.GlideResult
import dev.shebang.devboard.glide.GlideSession
import dev.shebang.devboard.glide.KeyLayoutModel
import dev.shebang.devboard.input.CharDispatch
import dev.shebang.devboard.input.KeyEventMapper
import dev.shebang.devboard.input.KeyEventPlan
import dev.shebang.devboard.input.KeySender
import dev.shebang.devboard.input.Modifier
import dev.shebang.devboard.input.ModifierState
import dev.shebang.devboard.layout.BarConfig
import dev.shebang.devboard.layout.BarItem
import dev.shebang.devboard.layout.FieldVariant
import dev.shebang.devboard.layout.Key
import dev.shebang.devboard.layout.KeyAction
import dev.shebang.devboard.layout.KeyCodeNames
import dev.shebang.devboard.layout.KeyboardGeometry
import dev.shebang.devboard.layout.LayoutDef
import dev.shebang.devboard.settings.AppProfiles
import dev.shebang.devboard.settings.Settings
import dev.shebang.devboard.settings.SettingsRepository
import dev.shebang.devboard.view.MicButton
import dev.shebang.devboard.view.ImeRootView
import dev.shebang.devboard.view.KeyPopup
import dev.shebang.devboard.view.KeyboardTheme
import dev.shebang.devboard.view.KeyboardView
import dev.shebang.devboard.view.ShiftState
import dev.shebang.devboard.view.TerminalBarView
import dev.shebang.devboard.view.TopStripView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import dev.shebang.devboard.R

class DevBoardService : InputMethodService(), KeyboardView.Listener, TerminalBarView.Listener, TextInputController.Ui,
    GlideSession.Listener, TextInputController.Learner, dev.shebang.devboard.view.EmojiPanelView.Listener,
    dev.shebang.devboard.view.ClipboardPanelView.Listener, dev.shebang.devboard.view.OneHandedPanelView.Listener {

    private enum class Mode { TEXT, CODE }

    private lateinit var layouts: LayoutRepository
    private lateinit var languageLoader: LanguageLoader
    private lateinit var glideSession: GlideSession
    private lateinit var feedback: Feedback
    /** Whether letters turning into spaces helps this user, and a space made so whose fate the next key tells. */
    private lateinit var spaceHabit: SpaceHabit
    /** How recent glides ended up, for the diagnostics. */
    private lateinit var glideOutcomes: GlideOutcomes
    private var spaceCheckPending = false
    private lateinit var text: TextInputController
    private val main = Handler(Looper.getMainLooper())
    /** Reads repeated within one event come from here (B29). */
    private val reads = ReadCache { main.postAtFrontOfQueue(it) }
    private val background = Executors.newSingleThreadExecutor { r -> Thread(r, "devboard-bg").apply { isDaemon = true } }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsJob: Job? = null

    private var settings = Settings()
    private var theme: KeyboardTheme? = null
    /** Counts autofill responses, so chips still inflating for an older one are dropped. */
    private var autofillGeneration = 0
    private var barConfig: BarConfig? = null
    private lateinit var appProfiles: AppProfiles
    /** The app the current field belongs to (its package name), for its own mode and bar. */
    private var currentApp = ""
    private val modifiers = ModifierState()

    private var root: ImeRootView? = null
    private var strip: TopStripView? = null
    private var keyboard: KeyboardView? = null
    /** The keys and, in one-handed mode, the side panel beside them; hidden while a panel replaces the keys. */
    private var keysRow: LinearLayout? = null
    private var oneHandPanel: dev.shebang.devboard.view.OneHandedPanelView? = null
    private var popup: KeyPopup? = null
    /** The emoji panel, shown in place of the keys while open. */
    private var emojiPanel: dev.shebang.devboard.view.EmojiPanelView? = null
    private var emojiGroups: List<Pair<String, List<String>>>? = null
    /** The clipboard history panel, likewise. */
    private var clipPanel: dev.shebang.devboard.view.ClipboardPanelView? = null
    private lateinit var clipHistory: ClipboardHistory

    private var mode = Mode.TEXT
    private var field: FieldInfo = FieldInfo.from(null)
    private var geometry: KeyboardGeometry? = null
    private var geometryVersion = 0
    private var glideModel: KeyLayoutModel? = null
    private var glideLanguage: GlideLanguage? = null
    /** The words the keyboard knows right now; replaced when the learned vocabulary is rebuilt. */
    private var bundle: LanguageBundle? = null
    /** A rebuilt bundle waiting for a moment when no glide is in flight and nothing is staged. */
    private var pendingBundle: LanguageBundle? = null
    private lateinit var personal: PersonalWords
    private lateinit var adaptation: GlideAdaptation
    /** Where this user's taps land on each key, for weighing typing slips. */
    private lateinit var tapAdaptation: GlideAdaptation
    /** The glide in progress (its session id), or -1. */
    private var glideId = -1
    private var glideCapitalize = false
    private var glideTrailingSpace = false
    /** When the glide being decoded came down and lifted, for its duration in the diagnostics. */
    private var glideDownAt = 0L
    private var glideUpAt = 0L
    private var autoShifted = false

    /** Voice typing through the Shebang Voice add-on, when it is installed. */
    private lateinit var voice: VoiceClient

    /** What the clipboard chip offers, if anything. */
    private lateinit var clipChip: ClipboardChip
    private var clipOffer: ClipboardChip.Offer? = null

    override fun onCreate() {
        super.onCreate()
        running = this
        clipChip = ClipboardChip(this)
        clipHistory = ClipboardHistory(java.io.File(filesDir, ClipboardHistory.FILE))
        voice = VoiceClient(this, object : VoiceClient.Listener {
            override fun onVoiceState(state: Int, level: Int) = showVoiceState(state, level)
            override fun onVoiceText(text: String) {
                val t = this@DevBoardService.text
                if (settings.tidyDictation) {
                    val tidy = DictationCleanup.tidy(text)
                    if (tidy.dropPrevious) t.dropLastDictation()
                    t.insertDictation(tidy.text)
                } else {
                    t.insertDictation(text)
                }
                afterEdit()
            }
            override fun onVoiceError(code: Int) = voiceError(code)
        })
        clipChip.listen {
            // Every copy the keyboard sees goes in the history (never a sensitive one), unless the history is off
            // or the copy is likely from a private field.
            if (keepsClips()) {
                clipChip.textToKeep()?.let { t -> background.execute { clipHistory.add(t) } }
                clipChip.imageToKeep()?.let { (uri, mime) -> background.execute { keepImage(uri, mime) } }
            }
            if (isInputViewShown) updateClipChip()
            if (clipPanel?.visibility == View.VISIBLE) refreshClipPanel()
        }
        layouts = LayoutRepository(this)
        glideSession = GlideSession(this)
        personal = PersonalWords.get(filesDir)
        appProfiles = AppProfiles(this)
        adaptation = GlideAdaptation.get(filesDir)
        tapAdaptation = GlideAdaptation.getTaps(filesDir)
        background.execute { adaptation.load() }
        // Where this user's taps land, learned in earlier sessions: the tap model picks it up once read.
        background.execute {
            tapAdaptation.load()
            main.post { refreshTapModel() }
        }
        languageLoader = LanguageLoader(
            this,
            personal,
            onDictionary = { suggester -> main.post { if (bundle == null) text.suggester = suggester } },
            onLanguage = { b -> main.post { offerBundle(b) } },
        )
        feedback = Feedback(this)
        spaceHabit = SpaceHabit.get(filesDir)
        glideOutcomes = GlideOutcomes.get(filesDir)
        text = TextInputController({ reads.wrap(currentInputConnection) }, this, background, main, this)
        // Identifiers from the text are scored against a glide on the current key layout.
        text.identifierScorer = { stroke, letters -> geometry?.let { PathMatch.cost(glideModelFor(it), stroke, letters) } }
        // Names the user kept joined at a full stop ("n.m") stay joined.
        text.knowsPersonalWord = { personal.knows(it) }
        settingsJob = scope.launch {
            SettingsRepository.get(this@DevBoardService).settings.collectLatest { applySettings(it) }
        }
    }

    override fun onDestroy() {
        if (running === this) running = null
        settingsJob?.cancel()
        // A copy after this would still reach this service and hand the stopped thread its history (B22).
        clipChip.stop()
        // The system's own teardown finishes the input view, which saves what was learned on the background
        // thread: it goes first, and the thread is then let finish that save rather than stopped mid-way (the
        // other order threw RejectedExecutionException and lost the field's learning).
        super.onDestroy()
        scope.cancel()
        glideSession.release()
        background.shutdown()
    }

    // ---- Settings ------------------------------------------------------------------------------------

    /** The terminal bar for the current app: its own when it has one, else the bar for all apps. */
    private fun applyBar() {
        val json = settings.appBars[currentApp] ?: settings.barJson
        barConfig = json?.let { runCatching { BarConfig.parse(it) }.getOrNull() } ?: layouts.defaultBar
        strip?.bar?.setConfig(barConfig!!)
    }

    private fun applySettings(s: Settings) {
        val heightChanged = s.heightScale != settings.heightScale || s.numberRow != settings.numberRow
        val themeChanged = s.palette != settings.palette || theme == null
        val barChanged = s.barJson != settings.barJson || s.appBars != settings.appBars || barConfig == null
        val oneHandedChanged = s.oneHanded != settings.oneHanded || s.oneHandedLeft != settings.oneHandedLeft
        if (!s.clipboardHistory && ::clipHistory.isInitialized) background.execute { clipHistory.forget() }
        settings = s
        feedback.settings = s
        text.settings = s
        text.emails = if (s.rememberEmails) EmailMemory.get(filesDir) else null
        if (themeChanged) applyTheme()
        if (barChanged) applyBar()
        strip?.setMode(s.stripMode)
        keyboard?.keyPreviewEnabled = s.keyPreview
        keyboard?.holdDeletesWords = s.holdDeletesWords
        keyboard?.glideTrailEnabled = s.glideTrail
        keyboard?.phraseGlideEnabled = s.phraseGlide
        if (oneHandedChanged) applyOneHanded()
        if (heightChanged) rebuildGeometry()
        if (languageLoader.learnWords != s.learnWords) {
            languageLoader.learnWords = s.learnWords
            languageLoader.rebuild()
        }
    }

    // ---- Language and learning -----------------------------------------------------------------------

    /** A new bundle is ready: use it now if that is safe, otherwise as soon as it is. */
    private fun offerBundle(b: LanguageBundle) {
        if (glideId >= 0) pendingBundle = b else applyBundle(b)
    }

    private fun applyBundle(b: LanguageBundle) {
        val first = bundle == null
        pendingBundle = null
        bundle = b
        glideSession.language = b.glide
        glideLanguage = b.glide
        text.suggester = b.suggester
        text.predictionModel = b.dictionary to b.lm
        text.nextWordModel = b.glide.nextWord?.let { dev.shebang.devboard.dict.NextWordModel.copyOf(it) }
        // Dictionary positions changed: remembered glides and the targeted word go.
        if (!first) text.onLanguageChanged()
    }

    private fun applyPendingBundle() {
        val b = pendingBundle ?: return
        if (glideId < 0) applyBundle(b)
    }

    /** Saves what was learned and rebuilds the vocabulary if it changed. Runs when the keyboard hides. */
    private fun persistLearning() {
        background.execute {
            personal.save()
            adaptation.save()
            tapAdaptation.save()
            spaceHabit.save()
            glideOutcomes.save()
        }
        val b = bundle ?: return
        if (personal.vocabularyVersion != b.vocabularyVersion || personal.countsVersion - b.countsVersion >= REBUILD_AFTER_WORDS) {
            languageLoader.rebuild()
        }
    }

    override fun learnWord(word: String, previous: String?, sentenceStart: Boolean) {
        if (!settings.learnWords) return
        val dictionary = bundle?.dictionary ?: return
        // Two words run together and split by autocorrect or a strip pick ("a taco"): learned as the two words.
        val parts = word.split(' ').filter { it.isNotEmpty() }
        background.execute {
            var prev = previous
            var start = sentenceStart
            for (part in parts) {
                personal.learn(part, prev, start) { dictionary.indexOfLower(it) >= 0 }
                prev = part
                start = false
            }
        }
    }

    override fun keepJoined(word: String) {
        if (!settings.learnWords) return
        background.execute { personal.add(word) }
    }

    override fun learnTaps(observations: FloatArray) {
        if (!settings.adaptTaps) return
        background.execute { tapAdaptation.learn(observations) }
    }

    override fun glideOutcome(outcome: Int, letters: Int, reach: Float, durationMs: Long) {
        glideOutcomes.add(outcome, letters, reach, durationMs)
    }

    override fun glideReplaced(how: Int, letters: Int, rank: Int) {
        glideOutcomes.addReplacement(how, letters, rank)
    }

    override fun learnGlide(observations: FloatArray) {
        if (!settings.adaptGlide) return
        background.execute { adaptation.learn(observations) }
    }

    override fun correction(stroke: FloatArray?, word: Int, dictionary: Dictionary) {
        // Nothing from a field that asks for no personalised learning; the stroke is learned only where a kept
        // glide's would be (GlideLearning.retire), not in email or address fields either (B63).
        if (field.noPersonalizedLearning) return
        background.execute { adaptation.recordCorrection() }
        // A retyped word the dictionary lacks has no letters path to re-align the stroke to.
        if (!settings.adaptGlide || !field.allowsLearning || stroke == null || word < 0) return
        val lang = glideLanguage ?: return
        if (lang.dictionary !== dictionary) return
        val g = geometry ?: return
        // The original stroke, re-aligned to the word the user meant, teaches twice as much as a kept glide
        // (when it plausibly was that word).
        glideSession.observeCorrection(lang, glideModelFor(g), adaptation.offsets(), stroke, word) { obs ->
            if (obs != null) background.execute { adaptation.learnCorrection(obs) }
        }
    }

    private fun applyTheme() {
        val t = KeyboardTheme.build(this, settings)
        theme = t
        keyboard?.theme = t
        emojiPanel?.setTheme(t)
        clipPanel?.setTheme(t)
        oneHandPanel?.setTheme(t)
        popup?.setTheme(t)
        strip?.setTheme(t)
        root?.setBackgroundColor(t.background)
    }

    // ---- Views ---------------------------------------------------------------------------------------

    override fun onCreateInputView(): View {
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val s = TopStripView(this)
        val k = KeyboardView(this)
        val p = KeyPopup(this)
        k.popup = p
        k.listener = this
        s.bar.listener = this
        s.suggestions.onSuggestion = { word ->
            // Picking from the strip feels like a key press.
            feedback.keyPress()
            text.pickCandidate(word)
            afterEdit()
        }
        column.addView(s, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val side = dev.shebang.devboard.view.OneHandedPanelView(this)
        side.listener = this
        row.addView(k)
        row.addView(side)
        column.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        keysRow = row
        oneHandPanel = side
        val e = dev.shebang.devboard.view.EmojiPanelView(this)
        e.listener = this
        e.visibility = View.GONE
        column.addView(e, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0))
        emojiPanel = e
        // Read ahead, so the panel is full the first time it opens (B24).
        loadEmoji(e)
        val cp = dev.shebang.devboard.view.ClipboardPanelView(this)
        cp.listener = this
        cp.imageFile = { clipHistory.imageFile(it) }
        cp.visibility = View.GONE
        column.addView(cp, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0))
        clipPanel = cp
        // The history read ahead too, so the panel opens on the copies rather than on its empty message (B25).
        refreshClipPanel()
        // The popup overlay covers strip and keys so a top-row preview can draw above its key.
        val container = ImeRootView(this, column, p)
        // The IME window hosts the system's navigation bar (back and IME-switcher buttons) at its bottom on
        // recent Android; systemBars() reports that height, so pad the keys above it.
        ViewCompat.setOnApplyWindowInsetsListener(container) { v, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            if (v.paddingBottom != bottom) v.setPadding(0, 0, 0, bottom)
            insets
        }
        root = container
        strip = s
        keyboard = k
        k.enterKind = field.enterKind
        k.enterSpoken = field.enterSpoken
        popup = p
        applyTheme()
        barConfig?.let { s.bar.setConfig(it) }
        s.onChipsDismissed = { clipOffer?.let { clipChip.markHandled(it.stamp) }; clipOffer = null }
        s.onEmailsDismissed = { text.dismissEmails() }
        s.mic.setOnClickListener {
            feedback.keyPress()
            if (voice.active) voice.stop() else voice.start()
        }
        s.setMode(settings.stripMode)
        k.keyPreviewEnabled = settings.keyPreview
        k.holdDeletesWords = settings.holdDeletesWords
        k.glideTrailEnabled = settings.glideTrail
        k.phraseGlideEnabled = settings.phraseGlide
        applyOneHanded()
        rebuildGeometry()
        return container
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyTheme()
        rebuildGeometry()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        // Only the keyboard area takes touches; the rest of the screen stays with the app.
        root?.let {
            outInsets.contentTopInsets = it.top
            outInsets.visibleTopInsets = it.top
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
        }
    }

    private fun currentLayout(): LayoutDef = when {
        mode == Mode.CODE -> layouts.code
        field.isNumeric -> layouts.numeric
        else -> layouts.text
    }

    private fun rebuildGeometry() {
        text.codeMode = mode == Mode.CODE
        val k = keyboard ?: return
        val layout = currentLayout()
        val dm = resources.displayMetrics
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val baseRow = KeyboardSizing.rowHeightPx(resources, settings.heightScale)
        val numberRow = settings.numberRow && layout.mode == "text"
        // Every mode is as tall as text mode (with its number row when that is on): switching to code mode or
        // a number pad never moves the strip or the app above. Code mode's five rows share that height.
        val textLayout = layouts.text
        val rows = textLayout.rows.size + (if (settings.numberRow && textLayout.numberRow != null) 1 else 0)
        val maxHeight = dm.heightPixels * (if (landscape) 0.6f else 0.5f)
        val height = (rows * baseRow).coerceAtMost(maxHeight).toInt()
        // The IME window can be narrower than the display (landscape cutout insets), so follow the view.
        val width = if (k.width > 0) k.width else if (settings.oneHanded) (dm.widthPixels * ONE_HANDED_WIDTH).toInt() else dm.widthPixels
        val g = KeyboardGeometry(
            layout = layout,
            variant = field.variant,
            widthPx = width,
            heightPx = height,
            numberRow = numberRow,
            horizontalGapPx = KeyboardSizing.horizontalGapPx(resources),
            verticalGapPx = KeyboardSizing.verticalGapPx(resources),
            version = ++geometryVersion,
        )
        geometry = g
        glideModel = null
        k.setGeometry(g)
        k.requestLayout()
        refreshTapModel()
        root?.let { ViewCompat.requestApplyInsets(it) }
        strip?.setCodeMode(mode == Mode.CODE)
    }

    /** The tap model for the current keys and this user's learned tap offsets (read once per field). */
    private fun refreshTapModel() {
        val g = geometry ?: return
        val model = TapModel(glideModelFor(g), resources.displayMetrics.density, if (settings.adaptTaps) tapAdaptation.offsets() else null)
        text.tapModel = model
        keyboard?.tapModel = model
    }

    private fun glideModelFor(g: KeyboardGeometry): KeyLayoutModel {
        glideModel?.let { if (it.version == g.version) return it }
        val model = KeyLayoutModel.build(g.version, g.letterKeyWidth, g.rowHeightPx) { c -> g.letterKey(c)?.let { it.centerX to it.centerY } }
        glideModel = model
        return model
    }

    // ---- Input lifecycle -----------------------------------------------------------------------------

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        reads.forget()
        // Copies past their day go even when nothing is copied or the panel is not opened (B62).
        if (::clipHistory.isInitialized) background.execute { clipHistory.expire() }
        if (!restarting) closePanels()
        val wasTerminal = field.isTerminal
        field = FieldInfo.from(info)
        RecentFields.record(info, field)
        text.startInput(field)
        keyboard?.enterKind = field.enterKind
        panelsEnter()
        keyboard?.enterSpoken = field.enterSpoken
        val app = info?.packageName.orEmpty()
        if (app != currentApp) {
            // Another app: its own bar.
            currentApp = app
            if (app != packageName) appProfiles.noteApp(app)
            applyBar()
        }
        // Opening, the keyboard starts on letters (code mode left on after a sentence's last "?" is not wanted
        // next time); a terminal reopens in the mode last used in its app, where symbols are most of the typing.
        // A field restarted in place keeps its mode, unless it became another kind: a browser's page offers no
        // text field (TYPE_NULL, taken for a terminal) until it restarts as the form field tapped.
        if (!restarting || field.isTerminal != wasTerminal) {
            mode = if (field.isTerminal && appProfiles.modeFor(app) == AppProfiles.CODE) Mode.CODE else Mode.TEXT
        }
        // Words deleted in settings (same process) take effect the next time the keyboard opens; so do word packs
        // turned on or off, and word lists imported.
        bundle?.let {
            if (languageLoader.packsVersion != languageLoader.packs.version) languageLoader.reloadBase()
            else if (it.vocabularyVersion != personal.vocabularyVersion || it.removedVersion != languageLoader.removedWords.version) languageLoader.rebuild()
        }
        // A field restarted in place with the same keys (an app re-describing its box as the user types) keeps
        // caps lock, the sticky modifiers and a key or glide under way: resetting them turned caps-locked "NASA"
        // into "Nasa" and dropped a fast typist's next key, already down (B51). A new field, or one that now
        // needs other keys, starts afresh.
        val sameKeys = restarting && geometry?.let { it.layout === currentLayout() && it.variant == field.variant } == true
        if (!sameKeys) {
            modifiers.clearAll()
            strip?.bar?.updateModifiers(modifiers)
            keyboard?.setShift(ShiftState.OFF, notify = false)
            autoShifted = false
            rebuildGeometry()
        }
        if (field.allowsComposing) languageLoader.ensureLoading()
        applyPendingBundle()
        updateAutoCaps()
        text.refreshLetterPrior()
        text.refreshEmails(edited = false)
        updateClipChip()
        updateMic()
    }

    /** The mic shows where words are typed (text and code mode, not passwords or terminals) once the add-on is installed. */
    private fun updateMic() {
        strip?.setMicShown(field.allowsComposing && voice.installed())
    }

    /** The mic and the strip follow the add-on: listening (with the voice level), writing, or idle. */
    private fun showVoiceState(state: Int, level: Int) {
        val s = strip ?: return
        s.mic.state = when (state) {
            VoiceClient.STATE_LISTENING, VoiceClient.STATE_HEARING -> MicButton.State.LISTENING
            VoiceClient.STATE_TRANSCRIBING -> MicButton.State.WRITING
            else -> MicButton.State.IDLE
        }
        s.mic.level = if (state == VoiceClient.STATE_HEARING) level else 0
        if (state == VoiceClient.STATE_IDLE) {
            s.setVoice(false)
            s.suggestions.clear()
            s.setComposing(text.isComposing)
            return
        }
        s.setComposing(true)
        s.setVoice(true)
        s.suggestions.showPreview(
            when (state) {
                VoiceClient.STATE_TRANSCRIBING -> "Writing\u2026"
                else -> "Listening \u2014 tap the mic to stop"
            }
        )
    }

    private fun voiceError(code: Int) {
        showVoiceState(VoiceClient.STATE_IDLE, 0)
        when (code) {
            VoiceClient.ERROR_NO_PERMISSION -> voice.askForMicrophone()
            else -> android.widget.Toast.makeText(
                this,
                when (code) {
                    VoiceClient.ERROR_MIC -> R.string.voice_error_mic
                    VoiceClient.ERROR_MODEL -> R.string.voice_error_model
                    VoiceClient.ERROR_NOT_ALLOWED -> R.string.voice_error_not_allowed
                    else -> R.string.voice_error_unavailable
                },
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    /**
     * Offers a chip for pasting text copied in the last few minutes (not in terminals); [inPair] when a bracket
     * or quote pair was just put down, which offers a clip that typing set aside again.
     */
    private fun updateClipChip(inPair: Boolean = false) {
        val s = strip ?: return
        val offer = if (field.isTerminal) null else clipChip.offer(masked = field.isPassword, inPair = inPair)
        clipOffer = offer
        if (offer == null) {
            s.setClip(null)
            return
        }
        val t = theme ?: return
        val height = s.rowHeight - (8 * resources.displayMetrics.density).toInt()
        s.setClip(clipChip.chipView(offer, t, height) {
            feedback.keyPress()
            text.finishComposing()
            text.insert(offer.text)
            clipChip.markHandled(offer.stamp)
            clipOffer = null
            s.setClip(null)
            afterEdit()
        })
    }

    override fun onFinishInput() {
        // Leaving a field: an email field's addresses are remembered.
        text.rememberEmails()
        super.onFinishInput()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        closePanels()
        // The chips were for that field; the next one gets its own response.
        autofillGeneration++
        strip?.resetAutofill()
        strip?.setClip(null)
        if (::voice.isInitialized) voice.cancel()
        clipOffer = null
        text.finishComposing()
        persistLearning()
        keyboard?.cancelAllTouches()
        modifiers.clearAll()
        strip?.bar?.updateModifiers(modifiers)
        super.onFinishInputView(finishingInput)
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // The field moved the cursor or changed its text: nothing read before holds.
        reads.forget()
        // Hidden (a hardware keyboard, or the app moved the cursor with the keyboard down): only where the cursor
        // is matters, for when the keyboard comes back. Reading the field and asking for caps mode is not (R45).
        if (!isInputViewShown) {
            text.selectionMovedWhileHidden(newSelStart, newSelEnd)
            return
        }
        text.onSelectionChanged(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // The keyboard's own edits refreshed the letter odds already (afterEdit); their reports need not again.
        if (!text.lastReportWasOwn) text.refreshLetterPrior()
        // Mid-word the caps mode cannot change; asking the editor (an IPC) is only worth it at a boundary.
        if (!text.isComposing) updateAutoCaps()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    // ---- Autofill (Android 11+) ----------------------------------------------------------------------

    /**
     * Asks the autofill service (the user's password manager) for suggestions to show in the strip, drawn in
     * the keyboard's colours at the strip's height. The system decides when there are any.
     */
    // Lint reads the style builders' public setters as their restricted generic base class's.
    @SuppressLint("RestrictedApi")
    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreateInlineSuggestionsRequest(uiExtras: Bundle): InlineSuggestionsRequest? {
        val t = theme ?: KeyboardTheme.build(this, settings)
        val d = resources.displayMetrics.density
        val pad = (10 * d).toInt()
        val chip = ViewStyle.Builder()
            .setBackground(Icon.createWithResource(this, dev.shebang.devboard.R.drawable.autofill_chip).setTint(t.keyFunctional))
            .setPadding(pad, 0, pad, 0)
            .build()
        val style = InlineSuggestionUi.newStyleBuilder()
            .setSingleIconChipStyle(chip)
            .setChipStyle(chip)
            .setTitleStyle(TextViewStyle.Builder().setTextColor(t.stripText).setTextSize(15f).build())
            .setSubtitleStyle(TextViewStyle.Builder().setTextColor(t.keyTextSecondary).setTextSize(13f).build())
            .setStartIconStyle(ImageViewStyle.Builder().setPadding(0, 0, (6 * d).toInt(), 0).build())
            .build()
        val styles = UiVersions.newStylesBuilder().addStyle(style).build()
        val h = strip?.rowHeight ?: (44 * d).toInt()
        val chipHeight = h - (8 * d).toInt()
        val spec = InlinePresentationSpec.Builder(Size((48 * d).toInt(), chipHeight), Size(resources.displayMetrics.widthPixels, chipHeight))
            .setStyle(styles)
            .build()
        return InlineSuggestionsRequest.Builder(listOf(spec)).setMaxSuggestionCount(MAX_AUTOFILL).build()
    }

    /** Puts the service's chips in the strip; an empty response clears them. */
    @RequiresApi(Build.VERSION_CODES.R)
    override fun onInlineSuggestionsResponse(response: InlineSuggestionsResponse): Boolean {
        val suggestions = response.inlineSuggestions
        val s = strip ?: return false
        val generation = ++autofillGeneration
        if (suggestions.isEmpty()) {
            s.setAutofill(emptyList())
            return true
        }
        val chipHeight = s.rowHeight - (8 * resources.displayMetrics.density).toInt()
        // Pinned chips (the service's own entry points) go last, as the service expects them to stay put.
        val ordered = suggestions.sortedBy { it.info.isPinned }
        val views = arrayOfNulls<View>(ordered.size)
        var remaining = ordered.size
        ordered.forEachIndexed { i, suggestion ->
            suggestion.inflate(this, Size(LinearLayout.LayoutParams.WRAP_CONTENT, chipHeight), mainExecutor) { v ->
                // The chip is the service's surface; above the keyboard's window, or the strip's background hides it.
                v?.setZOrderedOnTop(true)
                views[i] = v
                if (--remaining == 0 && generation == autofillGeneration) s.setAutofill(views.filterNotNull())
            }
        }
        return true
    }

    private val ic: InputConnection? get() = reads.wrap(currentInputConnection)

    private fun updateAutoCaps() {
        val k = keyboard ?: return
        if (!settings.autoCaps || !field.allowsAutoCaps || mode == Mode.CODE) {
            if (autoShifted) {
                autoShifted = false
                k.setShift(ShiftState.OFF, notify = false)
            }
            return
        }
        if (k.shiftState == ShiftState.LOCKED) return
        // Inside a word the user pointed at, the field would answer that no capital is due (unless it wants
        // every letter in capitals); asking would wait on the word's underline, with the strip not yet drawn.
        val allCaps = field.inputType and android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS != 0
        val caps = if (text.cursorInTarget && !allCaps) 0 else ic?.getCursorCapsMode(field.inputType) ?: 0
        // "Hello." with its space still owed is a sentence's end too, though the field sees no space yet.
        val capsField = field.inputType and (android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS) != 0
        if (caps != 0 || (capsField && text.sentenceStartOwed)) {
            if (k.shiftState == ShiftState.OFF) {
                autoShifted = true
                k.setShift(ShiftState.ON, notify = false)
            }
        } else if (autoShifted) {
            autoShifted = false
            k.setShift(ShiftState.OFF, notify = false)
        }
    }

    /**
     * Housekeeping after an edit. The caps-mode query is an IPC to the editor, so it runs only at word
     * boundaries: never after a letter that is still being composed.
     */
    private fun afterEdit(wordBoundary: Boolean = true) {
        if (wordBoundary || !text.isComposing) updateAutoCaps()
        text.refreshLetterPrior()
        text.refreshEmails()
    }

    // ---- KeyboardView.Listener -----------------------------------------------------------------------

    override fun onKeyDown(key: Key) {
        feedback.keyPress(key.action)
    }

    override fun onKeyTap(key: Key, shift: ShiftState) {
        // Typing while listening ends the dictation; what was said is still written.
        if (voice.active) voice.stop()
        // A space made from a letter tap is taken back if this key is backspace, else kept.
        settleSpaceCheck(undone = key.action == KeyAction.BACKSPACE)
        if (key.action == KeyAction.SPACE && keyboard?.lastSpaceFromLetter == true) spaceCheckPending = true
        when (key.action) {
            KeyAction.SHIFT -> return
            KeyAction.BACKSPACE -> {
                if (sendWithStickyModifiers(KeyEvent.KEYCODE_DEL)) return
                text.backspace()
            }
            KeyAction.ENTER -> {
                if (sendWithStickyModifiers(KeyEvent.KEYCODE_ENTER)) return
                text.enter()
            }
            KeyAction.SPACE -> {
                if (sendWithStickyModifiers(KeyEvent.KEYCODE_SPACE)) return
                if (mode == Mode.CODE || !field.allowsComposing) {
                    text.finishComposing()
                    text.insert(" ")
                } else text.space()
            }
            KeyAction.MODE_CODE -> switchMode(Mode.CODE)
            KeyAction.MODE_TEXT -> switchMode(Mode.TEXT)
            KeyAction.NONE -> {
                if (key.keyCode != 0) {
                    text.finishComposing()
                    KeySender.send(ic, KeyEventMapper.planForKey(key.keyCode, 0, modifiers.consume()))
                    strip?.bar?.updateModifiers(modifiers)
                } else {
                    val t = (if (shift != ShiftState.OFF && mode == Mode.TEXT) key.shiftedText else key.def.text) ?: return
                    // A letter keeps where its tap came down, for weighing slips.
                    val kb = keyboard
                    if (key.def.isLetter && t.length == 1 && kb != null) typeFromKeyboard(t, kb.lastTapX, kb.lastTapY) else typeFromKeyboard(t)
                    if (shift == ShiftState.ON && !autoShifted) keyboard?.releaseOneShotShift()
                    if (autoShifted) {
                        autoShifted = false
                        keyboard?.setShift(ShiftState.OFF, notify = false)
                    }
                    afterEdit(wordBoundary = !key.def.isLetter)
                    return
                }
            }
        }
        afterEdit()
    }

    /** Ctrl/Alt/Meta held on the bar turn a main-keyboard key into a KeyEvent. Returns true when handled. */
    private fun sendWithStickyModifiers(keyCode: Int): Boolean {
        if (!modifiers.anyActive || modifiers.isShiftOnly) return false
        text.finishComposing()
        KeySender.send(ic, KeyEventPlan(keyCode, modifiers.consume()))
        strip?.bar?.updateModifiers(modifiers)
        return true
    }

    private fun typeFromKeyboard(t: String, tapX: Float = Float.NaN, tapY: Float = Float.NaN) {
        if (modifiers.anyActive) {
            when (val d = KeyEventMapper.dispatchChar(t, modifiers.consume())) {
                is CharDispatch.Text -> text.typeText(d.text)
                is CharDispatch.Event -> {
                    text.finishComposing()
                    KeySender.send(ic, d.plan)
                }
            }
            strip?.bar?.updateModifiers(modifiers)
        } else {
            text.typeText(t, tapX, tapY)
        }
    }

    override fun onKeyRepeat(key: Key) {
        settleSpaceCheck(undone = key.action == KeyAction.BACKSPACE)
        when (key.action) {
            KeyAction.BACKSPACE -> text.backspace()
            else -> if (key.keyCode != 0) {
                text.finishComposing()
                KeySender.sendPlain(ic, key.keyCode)
            }
        }
        feedback.keyRepeat(key.action)
        afterEdit()
    }

    override fun onBackspaceWordRepeat() {
        if (sendWithStickyModifiers(KeyEvent.KEYCODE_DEL)) return
        text.backspaceWord()
        feedback.keyRepeat(KeyAction.BACKSPACE)
        afterEdit()
    }

    override fun onAlternate(key: Key, text: String) {
        typeFromKeyboard(text)
        keyboard?.releaseOneShotShift()
        afterEdit()
    }

    private fun settleSpaceCheck(undone: Boolean) {
        if (!spaceCheckPending) return
        spaceCheckPending = false
        if (!spaceHabit.record(undone)) keyboard?.spaceFromLetters = false
    }

    override fun onGlideStart(points: FloatArray, times: LongArray, count: Int) {
        settleSpaceCheck(undone = false)
        if (voice.active) voice.stop()
        val g = geometry ?: return
        val lang = glideLanguage ?: return
        if (!isGlideAllowed() || count == 0) return
        val context = text.glideContext(lang.dictionary, lang.lm)
        glideCapitalize = keyboard?.shiftState != ShiftState.OFF
        glideTrailingSpace = false
        val offsets = if (settings.adaptGlide) adaptation.offsets() else null
        glideId = glideSession.start(glideModelFor(g), context, times[0], settings.phraseGlide, offsets)
        glideDownAt = times[0]
        for (i in 0 until count) glideSession.point(points[2 * i], points[2 * i + 1], times[i])
        background.execute { adaptation.recordGlide() }
        retireClipOffer()
        strip?.setComposing(true)
        strip?.suggestions?.showPreview("")
    }

    override fun onGlidePoint(x: Float, y: Float, t: Long) {
        if (glideId >= 0) glideSession.point(x, y, t)
    }

    override fun onGlideBoundary() {
        if (glideId >= 0) glideSession.boundary()
    }

    override fun onGlideEnd(x: Float, y: Float, t: Long, trailingSpace: Boolean) {
        if (glideId < 0) return
        glideTrailingSpace = trailingSpace
        glideUpAt = t
        // Lifting inside the space bar after a dip: that point belongs to no word.
        if (trailingSpace) glideSession.end(Float.NaN, Float.NaN, t) else glideSession.end(x, y, t)
    }

    override fun onGlideCancel() {
        if (glideId < 0) return
        glideSession.cancel()
        glideId = -1
        showCandidates(emptyList())
        setComposing(text.isComposing)
        applyPendingBundle()
    }

    override fun onGlidePreview(id: Int, result: GlideResult) {
        if (id != glideId || keyboard?.isGliding != true) return
        val lang = glideLanguage ?: return
        strip?.suggestions?.showPreview(text.previewText(result, lang.dictionary, glideCapitalize))
    }

    override fun onGlideResult(id: Int, result: GlideResult?, decodeMs: Float, language: GlideLanguage) {
        if (id != glideId) return
        glideId = -1
        Log.d(TAG, "glide decoded in %.1f ms after lift".format(decodeMs))
        if (result == null) {
            showCandidates(emptyList())
            setComposing(text.isComposing)
            applyPendingBundle()
            return
        }
        // The words index the dictionary they were decoded with.
        val duration = if (glideDownAt > 0L && glideUpAt >= glideDownAt) glideUpAt - glideDownAt else -1L
        text.commitGlide(result, language.dictionary, glideCapitalize, glideTrailingSpace, duration)
        if (language !== glideLanguage) text.onLanguageChanged()
        keyboard?.releaseOneShotShift()
        if (autoShifted) autoShifted = false
        afterEdit()
        applyPendingBundle()
    }

    override fun onSpaceLongPress() {
        // With the cursor in a word, holding space moves past it; elsewhere a hold is just a space.
        if (!text.spaceHeld()) text.space()
        afterEdit()
    }

    override fun onShiftLongPress() {
        // A second buzz says the hold took: caps lock is on.
        feedback.keyPress(KeyAction.SHIFT)
    }

    override fun onModeLongPress() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    override fun onCursorMove(steps: Int, select: Boolean) {
        text.finishComposing()
        val code = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        // With shift on, shift+arrow grows the selection, as on a hardware keyboard: only shift the user turned on,
        // not the automatic capital at a sentence start (B16).
        val meta = if (select && !autoShifted) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        repeat(kotlin.math.abs(steps)) { KeySender.send(ic, KeyEventPlan(code, meta)) }
    }

    override fun onDeleteWordsPreview(words: Int) {
        feedback.keyPress()
        text.previewDeleteWords(words)
    }

    override fun onDeleteWords(words: Int) {
        text.deleteWords(words)
        afterEdit()
    }

    override fun onShiftChanged(state: ShiftState) {
        autoShifted = false
    }

    override fun isGlideAllowed(): Boolean = settings.glide && mode == Mode.TEXT && field.allowsGlide && glideLanguage != null

    override fun onKeyboardWidthChanged(widthPx: Int) {
        rebuildGeometry()
    }

    private fun switchMode(m: Mode) {
        if (mode == m) return
        text.finishComposing()
        mode = m
        appProfiles.setMode(currentApp, if (m == Mode.CODE) AppProfiles.CODE else AppProfiles.TEXT)
        keyboard?.setShift(ShiftState.OFF, notify = false)
        autoShifted = false
        rebuildGeometry()
        updateAutoCaps()
        updateMic()
    }

    // ---- TerminalBarView.Listener --------------------------------------------------------------------

    override fun onBarPress() {
        feedback.keyPress()
    }

    override fun onBarKey(item: BarItem) {
        val code = KeyCodeNames.lookup(item.code ?: return) ?: return
        text.finishComposing()
        KeySender.send(ic, KeyEventMapper.planForKey(code, KeyEventMapper.metaFor(item.mods), modifiers.consume()))
        strip?.bar?.updateModifiers(modifiers)
        afterEdit()
    }

    override fun onBarKeyRepeat(item: BarItem) {
        val code = KeyCodeNames.lookup(item.code ?: return) ?: return
        text.finishComposing()
        KeySender.send(ic, KeyEventMapper.planForKey(code, KeyEventMapper.metaFor(item.mods), modifiers.metaState()))
    }

    override fun onBarModifier(item: BarItem, modifier: Modifier) {
        modifiers.tap(modifier, SystemClock.uptimeMillis())
        strip?.bar?.updateModifiers(modifiers)
    }

    override fun onBarSnippet(item: BarItem) {
        text.finishComposing()
        text.insert(item.text ?: return)
        afterEdit()
    }

    override fun onBarPanel(item: BarItem) {
        when (item.type) {
            BarItem.TYPE_EMOJI -> if (emojiPanel?.visibility == View.VISIBLE) closePanels() else openEmoji()
            BarItem.TYPE_CLIPBOARD -> if (clipPanel?.visibility == View.VISIBLE) closePanels() else openClipboard()
        }
    }

    override fun onBarAction(item: BarItem) {
        when (item.action) {
            BarItem.ACTION_SETTINGS -> openSettings()
            BarItem.ACTION_ONE_HANDED -> updateSettings { it.copy(oneHanded = !it.oneHanded) }
            else -> editAction(item.action ?: return)
        }
    }

    /**
     * Undo, redo, select all, cut, copy or paste, done by the app through its own context-menu actions, so a
     * terminal never receives a Ctrl key it would act on. An app that does not take them (most terminals)
     * gets nothing, except paste, which then types the clipboard's text.
     */
    private fun editAction(action: String) {
        val id = when (action) {
            BarItem.ACTION_UNDO -> android.R.id.undo
            BarItem.ACTION_REDO -> android.R.id.redo
            BarItem.ACTION_SELECT_ALL -> android.R.id.selectAll
            BarItem.ACTION_CUT -> android.R.id.cut
            BarItem.ACTION_COPY -> android.R.id.copy
            BarItem.ACTION_PASTE -> android.R.id.paste
            else -> return
        }
        val c = ic ?: return
        text.finishComposing()
        val done = c.performContextMenuAction(id)
        if (!done && id == android.R.id.paste) {
            val clip = (getSystemService(CLIPBOARD_SERVICE) as? android.content.ClipboardManager)?.primaryClip
            val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)
            if (!pasted.isNullOrEmpty()) text.insert(pasted)
        }
        afterEdit()
    }

    /**
     * The keyboard's settings, in the app's task (the keyboard has no activity of its own to start from). With
     * NEW_TASK alone Android only brings that task forward when it already exists (the setup screen left open),
     * without starting settings; CLEAR_TOP starts them on top of it, or goes back to them if they are open.
     */
    private fun openSettings() {
        text.finishComposing()
        val intent = android.content.Intent(this, dev.shebang.devboard.settings.SettingsActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
        runCatching { startActivity(intent) }.onFailure { Log.w(TAG, "could not open settings", it) }
        requestHideSelf(0)
    }

    /** Changes a setting from the keyboard itself; the change comes back through [applySettings]. */
    private fun updateSettings(transform: (Settings) -> Settings) {
        scope.launch { SettingsRepository.get(this@DevBoardService).update(transform) }
    }

    // ---- One-handed mode -----------------------------------------------------------------------------

    /**
     * Lays the keys out for [Settings.oneHanded]: [ONE_HANDED_WIDTH] of the width, docked on the chosen side,
     * the side panel in the rest; or the full width. The keys' new width comes back through
     * [onKeyboardWidthChanged], which rebuilds the geometry for it.
     */
    private fun applyOneHanded() {
        val row = keysRow ?: return
        val k = keyboard ?: return
        val side = oneHandPanel ?: return
        val on = settings.oneHanded
        val left = settings.oneHandedLeft
        row.removeAllViews()
        if (!on) {
            row.addView(k, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            return
        }
        side.setKeysOnLeft(left)
        val keysParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, ONE_HANDED_WIDTH)
        val sideParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f - ONE_HANDED_WIDTH)
        if (left) {
            row.addView(k, keysParams)
            row.addView(side, sideParams)
        } else {
            row.addView(side, sideParams)
            row.addView(k, keysParams)
        }
    }

    override fun onSwitchSide() {
        feedback.keyPress()
        updateSettings { it.copy(oneHandedLeft = !it.oneHandedLeft) }
    }

    override fun onFullWidth() {
        feedback.keyPress()
        updateSettings { it.copy(oneHanded = false) }
    }

    /** The panels' Enter does what the keyboard's does in this field, and wears its glyph. */
    private fun panelsEnter() {
        emojiPanel?.setEnter(field.enterKind, field.enterSpoken)
        clipPanel?.setEnter(field.enterKind, field.enterSpoken)
    }

    /** The emoji panel in place of the keys, the keyboard's height; the list is read once, off the main thread. */
    private fun openEmoji() {
        val k = keyboard ?: return
        val e = emojiPanel ?: return
        text.finishComposing()
        panelsEnter()
        loadEmoji(e)
        val height = keysHeight()
        clipPanel?.visibility = View.GONE
        e.layoutParams = e.layoutParams.apply { this.height = height }
        e.open()
        keysRow?.visibility = View.GONE
        e.visibility = View.VISIBLE
    }

    /** The emoji list into [e]: read once, off the main thread. */
    private fun loadEmoji(e: dev.shebang.devboard.view.EmojiPanelView) {
        emojiGroups?.let {
            e.setEmoji(it)
            return
        }
        if (emojiLoading) return
        emojiLoading = true
        background.execute {
            val loaded = e.loadEmoji()
            main.post {
                emojiGroups = loaded
                emojiLoading = false
                emojiPanel?.setEmoji(loaded)
            }
        }
    }

    private var emojiLoading = false

    /** The clipboard history in place of the keys; what is on the clipboard now is recorded first. */
    private fun openClipboard() {
        val k = keyboard ?: return
        val cp = clipPanel ?: return
        text.finishComposing()
        panelsEnter()
        val height = keysHeight()
        emojiPanel?.visibility = View.GONE
        cp.layoutParams = cp.layoutParams.apply { this.height = height }
        val keeps = keepsClips()
        val image = if (keeps) clipChip.imageToKeep() else null
        if (image != null) background.execute { keepImage(image.first, image.second) }
        refreshClipPanel(if (keeps) clipChip.textToKeep() else null)
        keysRow?.visibility = View.GONE
        cp.visibility = View.VISIBLE
    }

    /** The panel's height: the keys', remembered while they show (a panel may already hide them). */
    private var panelHeight = 0

    private fun keysHeight(): Int {
        val k = keyboard ?: return panelHeight
        if (keysRow?.visibility == View.VISIBLE && k.height > 0) panelHeight = k.height
        return if (panelHeight > 0) panelHeight else k.measuredHeight
    }

    /**
     * Whether a copy made now goes in the clipboard history: not when the history is off, nor when the field the
     * keyboard last served asked for no personalised learning (a private browser tab, B62) or is a password's,
     * where the copy most likely came from. The app that copied is not known to the keyboard.
     */
    private fun keepsClips(): Boolean = settings.clipboardHistory && !field.noPersonalizedLearning && !field.isPassword

    /** Copies a picture from the clipboard into the history (bigger than the cap: not kept). */
    private fun keepImage(uri: android.net.Uri, mime: String) {
        runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                val buf = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    buf.write(chunk, 0, n)
                    if (buf.size() > ClipboardHistory.MAX_IMAGE_BYTES) return
                }
                clipHistory.addImage(buf.toByteArray(), mime)
            }
        }.onFailure { Log.w(TAG, "could not keep a copied picture", it) }
    }

    /** Re-reads the history (recording [current], the clip now, first) and shows it. */
    private fun refreshClipPanel(current: String? = null) {
        val cp = clipPanel ?: return
        background.execute {
            current?.let { clipHistory.add(it) }
            val items = clipHistory.list()
            main.post { cp.show(items) }
        }
    }

    /** Back to the keys. */
    private fun closePanels() {
        emojiPanel?.visibility = View.GONE
        clipPanel?.visibility = View.GONE
        keysRow?.visibility = View.VISIBLE
    }

    override fun onClipPaste(item: ClipboardHistory.Item) {
        feedback.keyPress()
        text.finishComposing()
        if (!item.isImage) {
            text.insert(item.text)
            afterEdit()
            return
        }
        // A picture goes in through the editor's content insertion, where the field takes that kind of image.
        val file = clipHistory.imageFile(item) ?: return
        val mime = item.mime ?: "image/png"
        val info = currentInputEditorInfo
        val accepted = info != null && androidx.core.view.inputmethod.EditorInfoCompat.getContentMimeTypes(info)
            .any { android.content.ClipDescription.compareMimeTypes(mime, it) }
        val conn = ic
        if (!accepted || conn == null) {
            android.widget.Toast.makeText(this, R.string.no_pictures_here, android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(this, CLIP_AUTHORITY, file)
        val content = androidx.core.view.inputmethod.InputContentInfoCompat(uri, android.content.ClipDescription("Picture", arrayOf(mime)), null)
        androidx.core.view.inputmethod.InputConnectionCompat.commitContent(
            conn, info, content, androidx.core.view.inputmethod.InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null,
        )
        afterEdit()
    }

    override fun onClipPinned(key: String, pinned: Boolean) {
        feedback.keyPress()
        background.execute { clipHistory.setPinned(key, pinned) }
        refreshClipPanel()
    }

    override fun onClipRemove(key: String) {
        feedback.keyPress()
        background.execute { clipHistory.remove(key) }
        refreshClipPanel()
    }

    override fun onClipClear() {
        feedback.keyPress()
        background.execute { clipHistory.clear() }
        refreshClipPanel()
    }

    override fun onEmoji(emoji: String) {
        feedback.keyPress()
        text.typeText(emoji)
        afterEdit()
    }

    override fun onPanelSpace() {
        feedback.keyPress()
        text.space()
        afterEdit()
    }

    override fun onPanelBackspace(first: Boolean) {
        // One buzz per hold, as on the keyboard: the repeats only click.
        if (first) feedback.keyPress(KeyAction.BACKSPACE) else feedback.keyRepeat(KeyAction.BACKSPACE)
        text.backspace()
        afterEdit()
    }

    override fun onPanelEnter() {
        feedback.keyPress(KeyAction.ENTER)
        if (sendWithStickyModifiers(KeyEvent.KEYCODE_ENTER)) return
        text.enter()
        afterEdit()
    }

    override fun onPanelClose() {
        feedback.keyPress()
        closePanels()
    }

    // ---- TextInputController.Ui ----------------------------------------------------------------------

    override fun showCandidates(words: List<String>) {
        strip?.suggestions?.show(words)
    }

    override fun setLetterPrior(prior: FloatArray?) {
        keyboard?.letterPrior = prior
    }

    override fun setSpaceFromLetters(on: Boolean) {
        keyboard?.spaceFromLetters = on && spaceHabit.enabled()
    }

    override fun showCorrection(typed: String, fix: String, other: String?) {
        strip?.suggestions?.showCorrection(typed, fix, other)
    }

    override fun setComposing(composing: Boolean) {
        strip?.setComposing(composing)
    }

    override fun setPredicting() {
        strip?.setComposing(true, predicting = true)
    }

    override fun wordStarted() = retireClipOffer()

    // A pair's insides are where a paste goes: the chip comes back for a clip typing put away.
    override fun pairOpened() {
        if (clipOffer == null) updateClipChip(inPair = true)
    }

    override fun showEmails(addresses: List<String>) {
        val s = strip ?: return
        val t = theme
        if (addresses.isEmpty() || t == null) {
            s.setEmails(emptyList())
            return
        }
        val height = s.rowHeight - (8 * resources.displayMetrics.density).toInt()
        s.setEmails(addresses.map { emailCard(it, t, height) })
    }

    /**
     * A card for a remembered address, styled like the paste chip: the whole address at the strip's text size
     * (the row scrolls rather than shrinking it); tapping it puts it in place of what was typed of it.
     */
    private fun emailCard(address: String, t: KeyboardTheme, height: Int): android.widget.TextView {
        val density = resources.displayMetrics.density
        return android.widget.TextView(this).apply {
            text = address
            setTextColor(t.stripText)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = android.view.Gravity.CENTER
            maxLines = 1
            val pad = (12 * density).toInt()
            setPadding(pad, 0, pad, 0)
            minHeight = height
            layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, height)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 8 * density
                setColor(t.keyFunctional)
            }
            contentDescription = getString(R.string.email_fill, address)
            setOnClickListener {
                feedback.keyPress()
                this@DevBoardService.text.pickEmail(address)
                afterEdit()
            }
        }
    }

    /**
     * Typing or gliding a word: the paste chip has had its chance and goes, coming back for this clip only
     * inside a bracket or quote pair put down ([pairOpened]).
     */
    private fun retireClipOffer() {
        val offer = clipOffer ?: return
        clipChip.setAside(offer.stamp)
        clipOffer = null
        strip?.setClip(null)
    }

    // ---- For device tests (app/src/androidTest): read-only views and the key-tap entry the keyboard view uses ----

    internal val fieldForTest: FieldInfo get() = this.field
    internal val inputShownForTest: Boolean get() = isInputViewShown
    /** The dictionary and word model are loaded, so suggestions and autocorrect can run. */
    internal val languageReadyForTest: Boolean get() = bundle != null
    internal val keysForTest: List<Key> get() = geometry?.keys.orEmpty()
    /** The word a glide would replace now, if any. */
    internal val targetForTest: String? get() = text.targetText
    internal val enterKindForTest: EnterKind? get() = keyboard?.enterKind
    internal val keyboardForTest: KeyboardView? get() = keyboard

    /** Taps [key] as the keyboard view reports a tap: key down, then the tap with the shift state shown. */
    internal fun tapForTest(key: Key) {
        onKeyDown(key)
        onKeyTap(key, keyboard?.shiftState ?: ShiftState.OFF)
    }

    companion object {
        /** The keyboard while it runs, for device tests in the same process; null otherwise. */
        @Volatile
        internal var running: DevBoardService? = null

        /** Learned uses since the last build after which hiding the keyboard rebuilds the frequencies. */
        private const val REBUILD_AFTER_WORDS = 50
        private const val TAG = "DevBoard"
        /** The file provider that hands clipboard pictures to the app they are inserted into (manifest). */
        private const val CLIP_AUTHORITY = "dev.shebang.devboard.clips"
        /** Autofill chips asked of the service at most. */
        private const val MAX_AUTOFILL = 6
        /** In one-handed mode the keys take this share of the width; a thumb spans it from one side. */
        private const val ONE_HANDED_WIDTH = 0.77f
    }
}
