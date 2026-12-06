package dev.anilbeesetti.nextplayer

import android.app.Activity
import android.app.ActivityManager
import android.graphics.BitmapFactory

/**
 * Overtime: the recents screen gets a flat picture of the app icon (drawable/ic_recents, made by
 * the Windows repo's tools/make_icon.py). Left to itself, One UI crops the wavy adaptive icon into
 * a circle with a dark ring there. It's handed over as a bitmap: recents ignores an icon given as a
 * resource id (TaskDescription.Builder.setIcon), it only reads the in-memory bitmap.
 */
internal fun Activity.setRecentsIcon() {
    val icon = BitmapFactory.decodeResource(
        resources,
        R.drawable.ic_recents,
    ) ?: return
    @Suppress("DEPRECATION")
    setTaskDescription(
        ActivityManager.TaskDescription(
            null,
            icon,
        ),
    )
}
