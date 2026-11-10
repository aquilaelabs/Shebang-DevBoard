package dev.shebang.devboard.scratchpad

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.shebang.devboard.R
import dev.shebang.devboard.settings.DevBoardTheme
import dev.shebang.devboard.settings.Settings
import dev.shebang.devboard.settings.SettingsRepository
import java.io.File

/**
 * The scratchpad, opened from its Quick Settings tile ([ScratchpadTileService]): a box over whatever was on
 * screen with the keyboard up, for typing when no app offers a field. Copy puts the text on the clipboard and
 * Share sends it to an app, each closing the box; a tap outside it or back closes it and keeps the text for next
 * time ([ScratchpadDraft]).
 */
class ScratchpadActivity : ComponentActivity() {
    private lateinit var draft: ScratchpadDraft
    /** The text as it stands, saved as the draft when the box goes away without being copied or shared. */
    private var current = ""
    private var used = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Drawn edge to edge, so the box can sit right above the keyboard (imePadding).
        WindowCompat.setDecorFitsSystemWindows(window, false)
        draft = ScratchpadDraft(File(filesDir, ScratchpadDraft.FILE))
        current = draft.read()
        val repo = SettingsRepository.get(this)
        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle(initialValue = Settings())
            DevBoardTheme(settings.palette) {
                ScratchpadBox(
                    initial = current,
                    onChange = { current = it },
                    onCopy = ::copy,
                    onShare = ::share,
                    onDismiss = ::finish,
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (!used) draft.write(current)
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(getString(R.string.scratchpad_tile), text))
        // Android 13 and later confirm a copy themselves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(this, R.string.scratchpad_copied, Toast.LENGTH_SHORT).show()
        done()
    }

    private fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, null))
        done()
    }

    private fun done() {
        used = true
        current = ""
        draft.clear()
        finish()
    }
}

@Composable
private fun ScratchpadBox(
    initial: String,
    onChange: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    val text = value.text
    // The scrim: a tap on it closes the box (the text is kept).
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        onChange(it.text)
                    },
                    placeholder = { Text(stringResource(R.string.scratchpad_hint)) },
                    shape = RoundedCornerShape(6.dp),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).focusRequester(focus).testTag("scratchpad"),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        onClick = {
                            value = TextFieldValue("")
                            onChange("")
                        },
                        enabled = text.isNotEmpty(),
                        shape = RoundedCornerShape(6.dp),
                    ) { Text(stringResource(R.string.scratchpad_clear)) }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = { onShare(text) }, enabled = text.isNotBlank(), shape = RoundedCornerShape(6.dp)) {
                        Text(stringResource(R.string.scratchpad_share))
                    }
                    Button(onClick = { onCopy(text) }, enabled = text.isNotBlank(), shape = RoundedCornerShape(6.dp)) {
                        Text(stringResource(R.string.scratchpad_copy))
                    }
                }
            }
        }
    }
}
