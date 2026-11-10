package dev.shebang.devboard.scratchpad

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.shebang.devboard.R

/**
 * The Scratchpad tile in Quick Settings: a tap opens [ScratchpadActivity], a box to type into with the keyboard
 * up, for when no app on screen offers a field. A keyboard can only open over a field an app focuses, so the
 * scratchpad is that field; what is typed there is copied or shared to where it is wanted.
 */
class ScratchpadTileService : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = getString(R.string.scratchpad_tile_subtitle)
        tile.updateTile()
    }

    override fun onClick() {
        // On the lock screen the phone is unlocked first: what is typed should not be left over the lock screen.
        if (isLocked) unlockAndRun { open() } else open()
    }

    private fun open() {
        val intent = Intent(this, ScratchpadActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            openBefore14(intent)
        }
    }

    /** Before Android 14 there is no PendingIntent form: the Intent one is the only one there. */
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun openBefore14(intent: Intent) = startActivityAndCollapse(intent)
}
