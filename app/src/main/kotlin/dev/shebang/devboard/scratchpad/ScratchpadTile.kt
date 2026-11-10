package dev.shebang.devboard.scratchpad

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import dev.shebang.devboard.R

/** Settings' ways to the scratchpad: asking the system to add its tile, or opening it directly. */
object ScratchpadTile {
    /** Asks the system to put the Scratchpad tile in Quick Settings (it shows its own confirmation). */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun requestAdd(context: Context) {
        val bar = context.getSystemService(StatusBarManager::class.java) ?: return
        bar.requestAddTileService(
            ComponentName(context, ScratchpadTileService::class.java),
            context.getString(R.string.scratchpad_tile),
            Icon.createWithResource(context, R.drawable.ic_tile_scratchpad),
            context.mainExecutor,
        ) { result ->
            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                Toast.makeText(context, R.string.scratchpad_tile_added, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun open(context: Context) {
        context.startActivity(Intent(context, ScratchpadActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
