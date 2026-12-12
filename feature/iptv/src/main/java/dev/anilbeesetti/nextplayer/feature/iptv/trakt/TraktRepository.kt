package dev.anilbeesetti.nextplayer.feature.iptv.trakt

import android.content.Context
import dev.anilbeesetti.nextplayer.feature.iptv.data.IptvRepository
import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryItem
import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryKind
import dev.anilbeesetti.nextplayer.feature.iptv.model.WatchEntry
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.koin.core.annotation.Single

/** Settings > Trakt: the user's own API app, the sign-in, and what to send. */
@Serializable
data class TraktConfig(
    val clientId: String = "",
    val clientSecret: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    /** Epoch ms. */
    val expiresAt: Long = 0,
    val username: String = "",
    /** Scrobble start/pause/stop, so Trakt shows what's playing and keeps progress. */
    val scrobble: Boolean = true,
    /** A movie or episode played past 80 % goes to the Trakt history. */
    val markWatched: Boolean = true,
) {
    /** New Trakt apps (PKCE) get no secret: the Client ID alone signs in. */
    val hasApp: Boolean get() = clientId.isNotBlank()
    val signedIn: Boolean get() = hasApp && accessToken.isNotBlank()
}

/** The code to enter at [verificationUrl] to sign in (OAuth device flow). */
data class TraktDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val intervalSec: Int,
    val expiresAt: Long,
)

enum class TraktSignIn { PENDING, SLOW_DOWN, DONE, DENIED, EXPIRED, FAILED }

/**
 * Trakt (api.trakt.tv) for Movies & series: the watchlist, and scrobbling what plays. The user
 * registers their own API app; its keys and the sign-in are kept in the app's private storage and
 * are left out of settings backups.
 */
@Single
class TraktRepository(context: Context, private val iptv: IptvRepository) {
    private val dir = File(
        context.filesDir,
        "iptv",
    ).apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }
    private val client = OkHttpClient.Builder()
        .connectTimeout(
            15,
            TimeUnit.SECONDS,
        )
        .readTimeout(
            30,
            TimeUnit.SECONDS,
        )
        .build()
    private val userAgent = "Overtime/" + runCatching {
        context.packageManager.getPackageInfo(
            context.packageName,
            0,
        ).versionName
    }.getOrNull().orEmpty()

    private val _config = MutableStateFlow(
        runCatching {
            json.decodeFromString(
                TraktConfig.serializer(),
                File(dir, CONFIG).readText(),
            )
        }.getOrDefault(TraktConfig()),
    )
    val config: StateFlow<TraktConfig> = _config.asStateFlow()

    /** Library titles (by WatchEntry.titleKey) already found on Trakt. */
    private val ids = runCatching {
        json.decodeFromString(
            MapSerializer(String.serializer(), TraktIds.serializer()),
            File(dir, IDS).readText(),
        )
    }.getOrDefault(emptyMap()).toMutableMap()
    private val idsLock = Any()

    private val tokenLock = Mutex()

    /** Scrobbles go out one at a time, in order, and outlive the player. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val scrobbleScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO.limitedParallelism(1),
    )

    private var watchlistCache: Pair<Long, List<TraktTitle>>? = null

    // ---- settings ----------------------------------------------------------------------

    fun setApp(clientId: String, clientSecret: String) {
        val id = clientId.trim()
        val secret = clientSecret.trim()
        updateConfig {
            if (it.clientId == id && it.clientSecret == secret) {
                it
            } else {
                // Tokens belong to the old app.
                TraktConfig(
                    clientId = id,
                    clientSecret = secret,
                    scrobble = it.scrobble,
                    markWatched = it.markWatched,
                )
            }
        }
    }

    fun setScrobble(enabled: Boolean) = updateConfig { it.copy(scrobble = enabled) }

    fun setMarkWatched(enabled: Boolean) = updateConfig { it.copy(markWatched = enabled) }

    fun signOut() {
        val token = _config.value.accessToken
        val config = _config.value
        updateConfig {
            it.copy(
                accessToken = "",
                refreshToken = "",
                expiresAt = 0,
                username = "",
            )
        }
        watchlistCache = null
        if (token.isNotBlank()) {
            scrobbleScope.launch {
                runCatching {
                    post(
                        "/oauth/revoke",
                        buildJsonObject {
                            put("token", token)
                            put("client_id", config.clientId)
                            putSecret(config)
                        },
                        auth = false,
                    )
                }
            }
        }
    }

    private fun updateConfig(change: (TraktConfig) -> TraktConfig) {
        _config.update(change)
        File(dir, CONFIG).writeText(json.encodeToString(TraktConfig.serializer(), _config.value))
    }

    // ---- sign-in (device flow) ------------------------------------------------------------

    suspend fun startSignIn(): TraktDeviceCode = withContext(Dispatchers.IO) {
        val config = _config.value
        val response = post(
            "/oauth/device/code",
            buildJsonObject { put("client_id", config.clientId) },
            auth = false,
        )
        if (response.code !in 200..299) throw IOException(errorText(response.code))
        val obj = json.parseToJsonElement(response.body).jsonObject
        TraktDeviceCode(
            deviceCode = obj.str("device_code"),
            userCode = obj.str("user_code"),
            verificationUrl = obj.str("verification_url").ifBlank { "https://trakt.tv/activate" },
            intervalSec = obj.long("interval")?.toInt() ?: 5,
            expiresAt = System.currentTimeMillis() + (obj.long("expires_in") ?: 600L) * 1000,
        )
    }

    /** One poll: whether the code has been entered yet. */
    suspend fun checkSignIn(code: TraktDeviceCode): TraktSignIn = withContext(Dispatchers.IO) {
        val config = _config.value
        val response = try {
            post(
                "/oauth/device/token",
                buildJsonObject {
                    put("code", code.deviceCode)
                    put("client_id", config.clientId)
                    putSecret(config)
                },
                auth = false,
            )
        } catch (e: IOException) {
            return@withContext TraktSignIn.PENDING
        }
        when (response.code) {
            200 -> {
                saveTokens(json.parseToJsonElement(response.body).jsonObject)
                loadUsername()
                TraktSignIn.DONE
            }
            400 -> TraktSignIn.PENDING
            429 -> TraktSignIn.SLOW_DOWN
            410 -> TraktSignIn.EXPIRED
            418 -> TraktSignIn.DENIED
            else -> TraktSignIn.FAILED
        }
    }

    private fun saveTokens(obj: JsonObject) {
        val created = obj.long("created_at")?.times(1000) ?: System.currentTimeMillis()
        val expiresIn = obj.long("expires_in") ?: (24 * 60 * 60L)
        updateConfig {
            it.copy(
                accessToken = obj.str("access_token"),
                refreshToken = obj.str("refresh_token"),
                expiresAt = created + expiresIn * 1000,
            )
        }
    }

    private fun loadUsername() {
        runCatching {
            val response = get("/users/settings")
            if (response.code == 200) {
                val user = json.parseToJsonElement(response.body).jsonObject["user"] as? JsonObject
                val name = user?.str("name")?.ifBlank { null } ?: user?.str("username").orEmpty()
                updateConfig { it.copy(username = name) }
            }
        }
    }

    /** Renews the sign-in a day before it runs out (or now, after a 401). */
    private suspend fun ensureFreshToken(force: Boolean = false): Boolean = tokenLock.withLock {
        val config = _config.value
        if (!config.signedIn) return false
        if (!force && config.expiresAt - System.currentTimeMillis() > REFRESH_AHEAD_MS) return true
        if (config.refreshToken.isBlank()) return false
        val response = runCatching {
            post(
                "/oauth/token",
                buildJsonObject {
                    put("refresh_token", config.refreshToken)
                    put("client_id", config.clientId)
                    putSecret(config)
                    put("redirect_uri", "urn:ietf:wg:oauth:2.0:oob")
                    put("grant_type", "refresh_token")
                },
                auth = false,
            )
        }.getOrNull() ?: return config.expiresAt > System.currentTimeMillis()
        if (response.code == 200) {
            saveTokens(json.parseToJsonElement(response.body).jsonObject)
            return true
        }
        if (response.code in 400..403) {
            // The refresh token was revoked: sign in again.
            updateConfig { it.copy(accessToken = "", refreshToken = "", expiresAt = 0) }
        }
        return false
    }

    /** An authorised call, renewing the sign-in once if Trakt turns the token down. */
    private suspend fun authed(call: () -> Response): Response? {
        if (!ensureFreshToken()) return null
        val first = call()
        if (first.code != 401) return first
        if (!ensureFreshToken(force = true)) return first
        return call()
    }

    // ---- watchlist -----------------------------------------------------------------------

    /** The watchlist, movies and shows, newest first; kept for a few minutes. */
    suspend fun watchlist(force: Boolean = false): List<TraktTitle> = withContext(Dispatchers.IO) {
        val cached = watchlistCache
        val fresh = cached != null && System.currentTimeMillis() - cached.first < WATCHLIST_TTL_MS
        if (!force && cached != null && fresh) {
            return@withContext cached.second
        }
        val titles = listOf(
            LibraryKind.MOVIES to "movies",
            LibraryKind.SERIES to "shows",
        ).flatMap { (kind, type) ->
            val response = authed { get("/sync/watchlist/$type/added?limit=1000") }
                ?: throw IOException("Sign in to Trakt in Settings")
            if (response.code != 200) throw IOException(errorText(response.code))
            parseTitles(response.body, kind)
        }
        watchlistCache = System.currentTimeMillis() to titles
        titles
    }

    /** Watchlist titles of [kind], each with the items of [library] that are it. */
    suspend fun watchlistIn(
        sourceId: String,
        kind: LibraryKind,
        library: List<LibraryItem>,
    ): List<WatchlistMatch> {
        val matches = TraktMatch.match(
            watchlist().filter { it.kind == kind },
            library,
        )
        // Remembered so playing one scrobbles the right title without a search.
        synchronized(idsLock) {
            matches.forEach { match ->
                match.items.forEach { ids["$sourceId:$kind:${it.id}"] = match.title.ids }
            }
        }
        saveIds()
        return matches
    }

    private fun parseTitles(body: String, kind: LibraryKind): List<TraktTitle> {
        val key = if (kind == LibraryKind.MOVIES) "movie" else "show"
        return (json.parseToJsonElement(body) as? JsonArray).orEmpty().mapNotNull { element ->
            val row = element as? JsonObject ?: return@mapNotNull null
            val media = row[key] as? JsonObject ?: return@mapNotNull null
            val ids = parseIds(media["ids"]) ?: return@mapNotNull null
            TraktTitle(
                kind = kind,
                title = media.str("title"),
                year = media.long("year")?.toInt(),
                ids = ids,
                listedAt = row.str("listed_at").ifBlank { null },
            )
        }
    }

    private fun parseIds(element: JsonElement?): TraktIds? {
        val obj = element as? JsonObject ?: return null
        return TraktIds(
            trakt = obj.long("trakt") ?: return null,
            slug = obj.str("slug").ifBlank { null },
            imdb = obj.str("imdb").ifBlank { null },
            tmdb = obj.long("tmdb"),
        )
    }

    // ---- scrobbling ----------------------------------------------------------------------
    // Same rules as Nuvio's Trakt scrobbler: a pause is sent as a stop (Trakt keeps it as paused
    // progress below 80 %), a start past 80 % is skipped (resuming the credits isn't a new watch),
    // one playback counts as watched once, and repeats within a few seconds are dropped.

    private data class Stamp(val action: String, val url: String, val progress: Float, val at: Long)

    private var lastStamp: Stamp? = null

    /** The url whose finish was already sent, until it's started again from below 80 %. */
    private var completedUrl: String? = null

    /** Playback of [url] started, resumed or was seeked, at [progress] percent. */
    fun onPlaying(url: String, progress: Float) = scrobble(url, START, progress)

    fun onPaused(url: String, progress: Float) = scrobble(url, STOP, progress)

    /** [url] was closed, skipped or played to the end, at [progress] percent. */
    fun onStopped(url: String, progress: Float) = scrobble(url, STOP, progress)

    private fun scrobble(url: String, action: String, progress: Float) {
        val config = _config.value
        if (!config.signedIn || (!config.scrobble && !config.markWatched)) return
        // Only movies and episodes opened from Movies & series; live channels never are.
        val entry = iptv.watching.value.lastOrNull { it.url == url } ?: return
        val percent = progress.coerceIn(0f, 100f)
        scrobbleScope.launch {
            try {
                val completes = action == STOP && percent >= WATCHED_PERCENT
                if (action == START) {
                    if (percent >= WATCHED_PERCENT) return@launch
                    if (completedUrl == url) completedUrl = null
                }
                if (completes && completedUrl == url) return@launch
                if (isRepeat(action, url, percent)) return@launch
                val target = target(entry) ?: return@launch
                val sent = if (config.scrobble) {
                    sendScrobble(action, target, percent)
                } else {
                    false
                }
                if (sent) {
                    lastStamp = Stamp(action, url, percent, System.currentTimeMillis())
                } else if (completes && config.markWatched) {
                    // Scrobbling off, or Trakt didn't take it: add the watch to the history.
                    addToHistory(entry, target)
                }
                if (completes) {
                    completedUrl = url
                    watchlistCache = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline or Trakt down: nothing to do; playback is unaffected.
            }
        }
    }

    private fun isRepeat(action: String, url: String, progress: Float): Boolean {
        val last = lastStamp ?: return false
        if (last.url != url) return false
        // A stop after a start always goes out: Trakt has to hear playback ended.
        if (action == STOP && last.action == START) return false
        return last.action == action &&
            System.currentTimeMillis() - last.at < REPEAT_WINDOW_MS &&
            abs(last.progress - progress) <= REPEAT_PROGRESS
    }

    /** Sends one scrobble; a stop is retried, since it's the one that records the watch. */
    private suspend fun sendScrobble(
        action: String,
        target: Map<String, JsonElement>,
        percent: Float,
    ): Boolean {
        val body = buildJsonObject {
            target.forEach { (k, v) -> put(k, v) }
            put("progress", percent)
            put("app_version", userAgent.substringAfter('/'))
        }
        val attempts = if (action == STOP) STOP_ATTEMPTS else 1
        repeat(attempts) { attempt ->
            val response = try {
                authed { post("/scrobble/$action", body) } ?: return false
            } catch (e: IOException) {
                null
            }
            // 409: the same scrobble went through moments ago, which counts.
            if (response != null && (response.code in 200..299 || response.code == 409)) return true
            if (response != null && response.code !in 500..599) return false
            if (attempt < attempts - 1) {
                delay(if ((response?.code ?: 0) in 502..504) 5_000L else 1_500L * (attempt + 1))
            }
        }
        return false
    }

    /** {"movie": {...}} or {"show": {...}, "episode": {...}} for [entry]. */
    private fun target(entry: WatchEntry): Map<String, JsonElement>? {
        val ids = idsFor(entry) ?: return null
        val item = entry.item
        val idsJson = buildJsonObject {
            put("title", TraktMatch.cleanTitle(item.name))
            item.year?.toIntOrNull()?.let { put("year", it) }
            put("ids", buildJsonObject { put("trakt", ids.trakt) })
        }
        if (!entry.isEpisode) return mapOf("movie" to idsJson)
        val season = entry.season ?: return null
        val number = entry.episode ?: return null
        return mapOf(
            "show" to idsJson,
            "episode" to buildJsonObject {
                put("season", season)
                put("number", number)
            },
        )
    }

    private suspend fun addToHistory(entry: WatchEntry, target: Map<String, JsonElement>) {
        val body = if (!entry.isEpisode) {
            buildJsonObject { put("movies", buildJsonArray { add(target.getValue("movie")) }) }
        } else {
            val show = target.getValue("show").jsonObject
            buildJsonObject {
                put(
                    "shows",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                show.forEach { (k, v) -> put(k, v) }
                                put(
                                    "seasons",
                                    buildJsonArray {
                                        add(
                                            buildJsonObject {
                                                put("number", entry.season ?: 0)
                                                put(
                                                    "episodes",
                                                    buildJsonArray {
                                                        add(
                                                            buildJsonObject {
                                                                put("number", entry.episode ?: 0)
                                                            },
                                                        )
                                                    },
                                                )
                                            },
                                        )
                                    },
                                )
                            },
                        )
                    },
                )
            }
        }
        authed { post("/sync/history", body) }
        watchlistCache = null
    }

    /** The Trakt title [entry] is: from the watchlist, else a TMDB lookup, else a name search. */
    private fun idsFor(entry: WatchEntry): TraktIds? {
        synchronized(idsLock) { ids[entry.titleKey] }?.let { return it }
        val item = entry.item
        val type = if (item.kind == LibraryKind.MOVIES) "movie" else "show"
        val found = item.tmdb?.let { tmdb ->
            searchFirst("/search/tmdb/$tmdb?type=$type", type)
        } ?: run {
            val query = encode(TraktMatch.cleanTitle(item.name))
            val year = item.year?.toIntOrNull()?.let { "&years=$it" }.orEmpty()
            searchFirst("/search/$type?query=$query$year&fields=title", type)
        } ?: return null
        synchronized(idsLock) { ids[entry.titleKey] = found }
        saveIds()
        return found
    }

    private fun searchFirst(path: String, type: String): TraktIds? {
        val response = get(path)
        if (response.code != 200) return null
        val results = json.parseToJsonElement(response.body) as? JsonArray
        val first = results?.firstOrNull() as? JsonObject
        return parseIds((first?.get(type) as? JsonObject)?.get("ids"))
    }

    private fun saveIds() {
        val snapshot = synchronized(idsLock) { HashMap(ids) }
        runCatching {
            File(dir, IDS).writeText(
                json.encodeToString(
                    MapSerializer(String.serializer(), TraktIds.serializer()),
                    snapshot,
                ),
            )
        }
    }

    // ---- http ----------------------------------------------------------------------------

    private class Response(val code: Int, val body: String)

    private fun get(path: String): Response = execute(
        Request.Builder().url(API + path).get(),
    )

    private fun post(path: String, body: JsonObject, auth: Boolean = true): Response = execute(
        Request.Builder().url(API + path).post(
            json.encodeToString(JsonObject.serializer(), body)
                .toRequestBody("application/json".toMediaType()),
        ),
        auth,
    )

    private fun execute(builder: Request.Builder, auth: Boolean = true): Response {
        val config = _config.value
        builder
            .header("Content-Type", "application/json")
            .header("User-Agent", userAgent)
            .header("trakt-api-version", "2")
            .header("trakt-api-key", config.clientId)
        if (auth && config.accessToken.isNotBlank()) {
            builder.header("Authorization", "Bearer ${config.accessToken}")
        }
        client.newCall(builder.build()).execute().use { response ->
            return Response(response.code, response.body?.string().orEmpty())
        }
    }

    private fun errorText(code: Int) = when (code) {
        401, 403 -> "Trakt rejected the Client ID or secret"
        429 -> "Trakt is busy, try again in a moment"
        in 500..599 -> "Trakt is down (HTTP $code)"
        else -> "Trakt error (HTTP $code)"
    }

    /** Older Trakt apps have a secret; PKCE apps don't, and the calls work without one. */
    private fun JsonObjectBuilder.putSecret(config: TraktConfig) {
        if (config.clientSecret.isNotBlank()) put("client_secret", config.clientSecret)
    }

    private fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun JsonObject.str(key: String): String =
        (get(key) as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.long(key: String): Long? = (get(key) as? JsonPrimitive)?.longOrNull

    private companion object {
        const val API = "https://api.trakt.tv"
        const val CONFIG = "trakt.json"
        const val IDS = "trakt_ids.json"
        const val REFRESH_AHEAD_MS = 24 * 60 * 60_000L
        const val WATCHLIST_TTL_MS = 5 * 60_000L

        /** Trakt's own line: a scrobble stop past this marks it watched. */
        const val WATCHED_PERCENT = 80f
        const val START = "start"
        const val STOP = "stop"
        const val STOP_ATTEMPTS = 3
        const val REPEAT_WINDOW_MS = 8_000L
        const val REPEAT_PROGRESS = 1.5f
    }
}
