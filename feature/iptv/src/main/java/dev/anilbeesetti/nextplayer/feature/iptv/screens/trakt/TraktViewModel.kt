package dev.anilbeesetti.nextplayer.feature.iptv.screens.trakt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.anilbeesetti.nextplayer.feature.iptv.trakt.TraktConfig
import dev.anilbeesetti.nextplayer.feature.iptv.trakt.TraktDeviceCode
import dev.anilbeesetti.nextplayer.feature.iptv.trakt.TraktRepository
import dev.anilbeesetti.nextplayer.feature.iptv.trakt.TraktSignIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

data class TraktUiState(
    val config: TraktConfig = TraktConfig(),
    /** The code to enter on trakt.tv while signing in. */
    val code: TraktDeviceCode? = null,
    val working: Boolean = false,
    val error: String? = null,
)

private data class SignInState(
    val code: TraktDeviceCode? = null,
    val working: Boolean = false,
    val error: String? = null,
)

@KoinViewModel
class TraktViewModel(private val trakt: TraktRepository) : ViewModel() {
    private val signIn = MutableStateFlow(SignInState())
    private var pollJob: Job? = null

    val state: StateFlow<TraktUiState> = combine(
        trakt.config,
        signIn,
    ) { config, signIn ->
        TraktUiState(
            config = config,
            code = signIn.code,
            working = signIn.working,
            error = signIn.error,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        TraktUiState(config = trakt.config.value),
    )

    fun setApp(clientId: String, clientSecret: String) {
        cancelSignIn()
        trakt.setApp(
            clientId,
            clientSecret,
        )
    }

    fun setScrobble(enabled: Boolean) = trakt.setScrobble(enabled)

    fun setMarkWatched(enabled: Boolean) = trakt.setMarkWatched(enabled)

    fun signOut() = trakt.signOut()

    /** Gets a code, then asks Trakt every few seconds whether it has been entered. */
    fun startSignIn() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            signIn.value = SignInState(working = true)
            val code = try {
                trakt.startSignIn()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                signIn.value = SignInState(error = e.message ?: e::class.simpleName)
                return@launch
            }
            signIn.value = SignInState(code = code)
            var interval = code.intervalSec.coerceAtLeast(1)
            while (System.currentTimeMillis() < code.expiresAt) {
                delay(interval * 1000L)
                when (trakt.checkSignIn(code)) {
                    TraktSignIn.PENDING -> Unit
                    TraktSignIn.SLOW_DOWN -> interval = (interval + 5).coerceAtMost(60)
                    TraktSignIn.DONE -> {
                        signIn.value = SignInState()
                        return@launch
                    }
                    TraktSignIn.DENIED -> {
                        signIn.value = SignInState(error = "Sign-in was declined on Trakt")
                        return@launch
                    }
                    TraktSignIn.EXPIRED -> break
                    TraktSignIn.FAILED -> {
                        signIn.value = SignInState(error = "Trakt sign-in failed, try again")
                        return@launch
                    }
                }
            }
            signIn.value = SignInState(error = "The code expired, sign in again")
        }
    }

    fun cancelSignIn() {
        pollJob?.cancel()
        pollJob = null
        signIn.value = SignInState()
    }
}
