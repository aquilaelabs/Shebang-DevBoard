package dev.shebang.devboard.voice

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.widget.Toast

/**
 * Asks for the microphone permission. The keyboard opens this when the add-on reports it has none (a
 * keyboard cannot ask for permissions itself), and it closes as soon as the user answers. From Android 14, only
 * the keyboard may open it (an app signed with this one's key, which shares its identity when it does): any app
 * can start an exported activity, and could otherwise make Voice ask for the microphone when it likes (B64).
 */
class MicPermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!openedByKeyboard()) {
            finish()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            finish()
            return
        }
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        Toast.makeText(this, if (granted) "Voice typing is ready: tap the mic again" else "Voice typing needs the microphone", Toast.LENGTH_LONG).show()
        finish()
    }

    /** Whether the keyboard opened this; before Android 14 the opener cannot be known, and any may. */
    private fun openedByKeyboard(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val uid = launchedFromUid
        if (uid == Process.INVALID_UID) return false
        return uid == Process.myUid() || packageManager.checkSignatures(uid, Process.myUid()) == PackageManager.SIGNATURE_MATCH
    }

    private companion object {
        const val REQUEST = 1
    }
}
