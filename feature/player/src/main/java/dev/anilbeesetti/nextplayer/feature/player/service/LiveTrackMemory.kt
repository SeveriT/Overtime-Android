package dev.anilbeesetti.nextplayer.feature.player.service

import android.content.Context
import androidx.core.content.edit
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import dev.anilbeesetti.nextplayer.feature.player.extensions.getManuallySelectedTrackIndex
import dev.anilbeesetti.nextplayer.feature.player.extensions.switchTrack
import java.util.Locale
import java.util.MissingResourceException

/**
 * Overtime: live TV keeps the last audio and subtitle language picked (like Overtime PC), so the next
 * channel opens with the same language when it has it. Subtitles turned off stay off.
 *
 * Languages are matched by code ("fi", "fin") and by name for untagged tracks ("Finnish", "Suomi").
 */
@UnstableApi
internal class LiveTrackMemory(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Saves what the user picked on a live channel. */
    fun remember(player: Player) {
        save(player, C.TRACK_TYPE_AUDIO, KEY_AUDIO)
        save(player, C.TRACK_TYPE_TEXT, KEY_TEXT)
    }

    /** Switches the live channel to the remembered languages, if it has them. */
    fun apply(player: Player, tracks: Tracks) {
        apply(player, tracks, C.TRACK_TYPE_AUDIO, KEY_AUDIO)
        apply(player, tracks, C.TRACK_TYPE_TEXT, KEY_TEXT)
    }

    private fun save(player: Player, trackType: @C.TrackType Int, prefKey: String) {
        val index = player.getManuallySelectedTrackIndex(trackType) ?: return
        val value = if (index < 0) {
            if (trackType == C.TRACK_TYPE_TEXT) OFF else return
        } else {
            val group = player.currentTracks.groups.filter { it.type == trackType }.getOrNull(index)
                ?: return
            group.getTrackFormat(0).trackKey() ?: return
        }
        if (prefs.getString(prefKey, null) != value) prefs.edit { putString(prefKey, value) }
    }

    private fun apply(player: Player, tracks: Tracks, trackType: @C.TrackType Int, prefKey: String) {
        val wanted = prefs.getString(prefKey, null) ?: return
        val disabled = player.trackSelectionParameters.disabledTrackTypes.contains(trackType)
        if (wanted == OFF) {
            if (!disabled) player.switchTrack(trackType, -1)
            return
        }
        val groups = tracks.groups.filter { it.type == trackType }
        if (groups.isEmpty()) return
        val index = groups.indexOfFirst { it.isSupported && it.getTrackFormat(0).matches(wanted) }
        if (index < 0) return
        if (!disabled && groups[index].isSelected) return
        player.switchTrack(trackType, index)
    }

    private companion object {
        const val PREFS = "live_tracks"
        const val KEY_AUDIO = "audio"
        const val KEY_TEXT = "subtitle"
        const val OFF = "off"
    }
}

/** A 3-letter language code when the track is tagged, else its lower-case name. */
private fun Format.trackKey(): String? =
    normalizedLanguage(language) ?: label?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

private fun Format.matches(key: String): Boolean {
    val own = trackKey() ?: return false
    if (own == key) return true
    val texts = listOfNotNull(own, label?.lowercase()) + languageNames(own)
    val wanted = languageNames(key) + key
    return wanted.any { name -> name.length >= 3 && texts.any { it == name || it.contains(name) } }
}

private fun normalizedLanguage(code: String?): String? {
    val tag = code?.trim()?.replace('_', '-')?.takeIf {
        it.isNotEmpty() && !it.equals("und", ignoreCase = true)
    } ?: return null
    return try {
        Locale.forLanguageTag(tag).isO3Language.lowercase().takeIf { it.isNotEmpty() }
    } catch (_: MissingResourceException) {
        null
    } ?: tag.lowercase()
}

/** "fin" → "finnish", "suomi"; anything that isn't a language code → nothing. */
private fun languageNames(key: String): List<String> {
    if (key.length != 3 || !key.all { it.isLetter() }) return emptyList()
    val locale = Locale.forLanguageTag(key)
    return listOf(
        locale.getDisplayLanguage(Locale.ENGLISH),
        locale.getDisplayLanguage(locale),
    ).map { it.lowercase() }.filter { it.isNotEmpty() && it != key }
}
