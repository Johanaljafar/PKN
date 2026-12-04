package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.ClassLeaderboardEntry
import com.example.data.CurriculumFase
import com.example.data.LeaderboardRepository
import com.example.data.QuizBanks
import com.example.data.QuizSubject
import com.example.data.SchoolGrade
import com.example.game.ClassLeaderboardUiState
import com.example.game.QuizLevelMode
import com.example.game.ThemeMode
import com.example.ui.components.batikBackdrop
import com.example.ui.theme.LocalAkidahColors
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest

private const val AUTH_TAG = "Auth"
private const val AUTO_SIGN_IN_TIMEOUT_MS = 4_000L
private const val RAPID_CANCEL_THRESHOLD_MS = 600L

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
private fun getRuntimeSigningSha1(context: Context): String? {
    return runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signers = info.signingInfo?.apkContentsSigners
                ?: info.signingInfo?.signingCertificateHistory
            signers?.firstOrNull()?.toByteArray()
        } else {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrNull()
}

private fun formatGoogleSignInError(
    context: Context,
    error: Throwable,
    clientId: String = "",
): String {
    val rawMessage = error.message.orEmpty().trim()
    val lower = rawMessage.lowercase()
    val sha1 = getRuntimeSigningSha1(context)
    val detailLine = if (rawMessage.isNotBlank()) {
        "\nDetail: ${error::class.simpleName}: ${rawMessage.take(180)}"
    } else {
        "\nDetail: ${error::class.simpleName}"
    }
    val clientLine = if (clientId.isNotBlank()) "\nClient ID: $clientId" else ""
    val appInfoSuffix = buildString {
        append("\nPackage: ${context.packageName}")
        if (sha1 != null) append("\nSHA-1 perangkat ini: $sha1")
        append(clientLine)
        append(detailLine)
    }
    return when {
        error is GetCredentialProviderConfigurationException ||
            (lower.contains("provider") && lower.contains("not found")) ->
            "Layanan Google Play / pengelola kredensial belum tersedia atau perlu diperbarui di perangkat ini.$appInfoSuffix"
        lower.contains("api_key_android_app_blocked") ||
            lower.contains("requests from this android client") ||
            lower.contains("api key") && lower.contains("blocked") ->
            "API Key Firebase/Google Cloud diblokir untuk aplikasi ini. Pastikan SHA-1 ini ditambahkan di Google Cloud Credentials & Identity Toolkit API diizinkan.$appInfoSuffix"
        lower.contains("developer console") ||
            lower.contains("28444") ||
            lower.contains("10:") ||
            lower.contains("sha") ||
            lower.contains("configuration") ->
            "Konfigurasi OAuth / SHA-1 belum cocok di Firebase Console atau Google Cloud.$appInfoSuffix"
        error is NoCredentialException || lower.contains("no credentials available") ->
            "Tidak ditemukan akun Google yang aktif di perangkat ini. Tambahkan akun Google di Setelan HP lalu coba lagi.$appInfoSuffix"
        lower.contains("temporarily blocked") ->
            "Permintaan login Google diblokir sementara oleh Google Play Services karena beberapa kali gagal berturut-turut. Tunggu beberapa menit lalu coba lagi.$appInfoSuffix"
        lower.contains("network") || lower.contains("timeout") || lower.contains("16:") ->
            "Koneksi internet atau layanan Google sedang bermasalah. Periksa jaringan lalu coba lagi.$appInfoSuffix"
        error is FirebaseAuthException ->
            "Autentikasi Firebase gagal (${error.errorCode}): ${error.localizedMessage ?: "silakan coba lagi."}$appInfoSuffix"
        else ->
            "${error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Gagal masuk dengan Google."}$appInfoSuffix"
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val targetContext = context.findActivity() ?: context
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val response = withTimeoutOrNull(AUTO_SIGN_IN_TIMEOUT_MS) {
                credentialManager.getCredential(targetContext, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Konfigurasi Google Sign-In belum tersedia.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Activity tidak tersedia untuk proses masuk.")
        return
    }
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
        .build()

    scope.launch {
        val startedAtMs = System.currentTimeMillis()
        try {
            val response = try {
                credentialManager.getCredential(activity, primaryRequest)
            } catch (e: GetCredentialException) {
                if (e is NoCredentialException || e is GetCredentialUnsupportedException) {
                    Log.w(AUTH_TAG, "Primary SignInWithGoogle returned ${e::class.simpleName}, trying GoogleIdOption fallback", e)
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest)
                } else {
                    throw e
                }
            }
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipe kredensial tidak dikenali.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val elapsedMs = System.currentTimeMillis() - startedAtMs
            Log.w(AUTH_TAG, "Google Sign-In cancelled (${elapsedMs}ms): ${e.message}", e)
            val msgLower = e.message.orEmpty().lowercase()
            val isExplicitUserCancel = msgLower.contains("user cancel") ||
                msgLower.contains("cancelled by the user") ||
                msgLower.contains("canceled by the user") ||
                msgLower.contains("cancel the operation")
            val isConfigOrPlayError = msgLower.contains("developer console") ||
                msgLower.contains("28444") ||
                msgLower.contains("10:") ||
                msgLower.contains("16:") ||
                msgLower.contains("configuration") ||
                msgLower.contains("temporarily blocked") ||
                msgLower.contains("reauth") ||
                msgLower.contains("failed") ||
                msgLower.contains("error")
            when {
                isConfigOrPlayError -> onAuthError(formatGoogleSignInError(activity, e, clientId))
                !isExplicitUserCancel && (elapsedMs < RAPID_CANCEL_THRESHOLD_MS || msgLower.isNotBlank()) -> {
                    onAuthError(formatGoogleSignInError(activity, e, clientId))
                }
                else -> onAuthCancelled()
            }
        } catch (e: GetCredentialException) {
            Log.e(AUTH_TAG, "Google Sign-In CredentialException", e)
            onAuthError(formatGoogleSignInError(activity, e, clientId))
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(formatGoogleSignInError(activity, e, clientId))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onPlayOffline: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val akidahColors = LocalAkidahColors.current

    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .batikBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .testTag("auth_card"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, akidahColors.gold.copy(alpha = 0.7f)),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.pkn_pak_joe_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = akidahColors.gold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                if (isCheckingAutoSignIn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                        )
                        Text(
                            text = stringResource(R.string.auth_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                },
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.auth_google_button),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onPlayOffline,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, akidahColors.gold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("offline_guest_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = akidahColors.gold,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.auth_offline_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Text(
                    text = stringResource(R.string.auth_offline_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun PlayerSetupScreen(
    currentUserId: String,
    defaultDisplayName: String,
    selectedGrade: SchoolGrade,
    selectedSubject: QuizSubject,
    classPlayerEntry: ClassLeaderboardEntry?,
    classLeaderboardState: ClassLeaderboardUiState,
    isSavingName: Boolean,
    nameError: String?,
    themeMode: ThemeMode,
    quizLevelMode: QuizLevelMode,
    onClearNameError: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onSelectFase: (CurriculumFase) -> Unit,
    onSelectGrade: (SchoolGrade) -> Unit,
    onSelectSubject: (QuizSubject) -> Unit,
    onSelectQuizLevelMode: (QuizLevelMode) -> Unit,
    onSaveAndStartPuzzle: (String) -> Unit,
    onSaveAndStartKahoot: (String) -> Unit,
    onOpenLeaderboard: (SchoolGrade) -> Unit,
    onSignedOut: () -> Unit,
    isOfflineMode: Boolean = false,
    localSavedName: String = "",
    localPuzzleBestScore: Int = 0,
    localKahootBestScore: Int = 0,
    onRequestGoogleSignIn: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val akidahColors = LocalAkidahColors.current
    val selectedFase = selectedGrade.fase

    val cloudName = classPlayerEntry?.playerName
    var playerNameInput by rememberSaveable(currentUserId, isOfflineMode) {
        mutableStateOf(
            localSavedName
                .ifBlank { defaultDisplayName }
                .trim()
                .take(LeaderboardRepository.MAX_NAME_LENGTH),
        )
    }
    var hasSyncedInitialCloudName by rememberSaveable(currentUserId, isOfflineMode) { mutableStateOf(false) }

    LaunchedEffect(cloudName, localSavedName) {
        if (!hasSyncedInitialCloudName) {
            val preferred = cloudName?.takeIf { it.isNotBlank() } ?: localSavedName.takeIf { it.isNotBlank() }
            if (preferred != null) {
                playerNameInput = preferred
                hasSyncedInitialCloudName = true
            }
        }
    }

    val isNameValid = playerNameInput.trim().length >= LeaderboardRepository.MIN_NAME_LENGTH

    Box(
        modifier = Modifier
            .fillMaxSize()
            .batikBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with theme toggle and sign out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pkn_pak_joe_logo),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = akidahColors.gold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${selectedFase.label} · ${selectedGrade.shortLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                IconButton(
                    onClick = onCycleThemeMode,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("setup_theme_toggle"),
                ) {
                    Icon(
                        imageVector = when (themeMode) {
                            ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                            ThemeMode.DARK -> Icons.Filled.DarkMode
                            ThemeMode.LIGHT -> Icons.Filled.LightMode
                        },
                        contentDescription = stringResource(R.string.action_toggle_theme),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isOfflineMode) {
                    IconButton(
                        onClick = onRequestGoogleSignIn,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("setup_sign_in_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = stringResource(R.string.setup_sign_in_google),
                            tint = akidahColors.gold,
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.setup_sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Setup Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("player_setup_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, akidahColors.gold.copy(alpha = 0.65f)),
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.setup_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.setup_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // 1. Fase Kurikulum Selector
                    FaseSelector(
                        selectedFase = selectedFase,
                        onSelectFase = onSelectFase,
                    )

                    // 2. Kelas Selector inside chosen Fase
                    GradeSelector(
                        selectedFase = selectedFase,
                        selectedGrade = selectedGrade,
                        onSelectGrade = onSelectGrade,
                    )

                    if (classPlayerEntry != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = akidahColors.goldContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_profile_summary"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = akidahColors.gold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${selectedGrade.label} · ${classPlayerEntry.playerName} · Terbaik ${classPlayerEntry.bestScore} · Ujian ${classPlayerEntry.kahootBestScore}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else if (isOfflineMode) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = akidahColors.goldContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_profile_summary"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = akidahColors.gold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${selectedGrade.label} · Skor Lokal: Puzzle $localPuzzleBestScore · Ujian $localKahootBestScore",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.setup_offline_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = playerNameInput,
                        onValueChange = { updated ->
                            if (updated.length <= LeaderboardRepository.MAX_NAME_LENGTH) {
                                playerNameInput = updated
                                onClearNameError()
                            }
                        },
                        label = { Text(stringResource(R.string.setup_name_label)) },
                        placeholder = { Text(stringResource(R.string.setup_name_placeholder)) },
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = {
                            Text(
                                text = nameError ?: stringResource(R.string.setup_name_helper),
                                color = if (nameError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isSavingName && isNameValid) {
                                    onSaveAndStartPuzzle(playerNameInput)
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_name_input"),
                    )

                    // 3. Quiz Subject Selector (scoped to selectedGrade)
                    QuizSubjectSelector(
                        selectedGrade = selectedGrade,
                        selectedSubject = selectedSubject,
                        onSelectSubject = onSelectSubject,
                    )

                    QuizLevelSelector(
                        selectedSubject = selectedSubject,
                        selectedMode = quizLevelMode,
                        onSelectMode = onSelectQuizLevelMode,
                    )

                    // Primary Action: Start Puzzle PKN
                    Button(
                        onClick = { onSaveAndStartPuzzle(playerNameInput) },
                        enabled = !isSavingName && isNameValid,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("start_game_button"),
                    ) {
                        if (isSavingName) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.setup_start_button,
                                    "${selectedGrade.label} · ${selectedSubject.label}",
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Prominent Kahoot Exam Button
                    FilledTonalButton(
                        onClick = { onSaveAndStartKahoot(playerNameInput) },
                        enabled = !isSavingName && isNameValid,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF46178F),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("start_kahoot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = Color(0xFFFFD166),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.setup_start_kahoot_button, selectedGrade.label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Per-Class Leaderboard Preview Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable { onOpenLeaderboard(selectedGrade) }
                    .testTag("setup_leaderboard_preview"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                tonalElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = akidahColors.gold,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.leaderboard_preview_title,
                                selectedGrade.label,
                                selectedFase.label,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { onOpenLeaderboard(selectedGrade) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_full_leaderboard_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Leaderboard,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Semua",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    if (isOfflineMode) {
                        Text(
                            text = stringResource(R.string.leaderboard_offline_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onRequestGoogleSignIn,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("setup_leaderboard_signin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.auth_google_button))
                        }
                    } else {
                        when (classLeaderboardState) {
                            ClassLeaderboardUiState.Loading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.leaderboard_loading),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            is ClassLeaderboardUiState.Error -> {
                                Text(
                                    text = classLeaderboardState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            is ClassLeaderboardUiState.Success -> {
                                val topThree = classLeaderboardState.entries.take(3)
                                if (topThree.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.leaderboard_empty, selectedGrade.label),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    topThree.forEachIndexed { idx, entry ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (idx == 0) akidahColors.gold else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.width(32.dp),
                                            )
                                            Text(
                                                text = entry.playerName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (entry.userId == currentUserId) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = entry.bestScore.toString(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = akidahColors.gold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FaseSelector(
    selectedFase: CurriculumFase,
    onSelectFase: (CurriculumFase) -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.setup_fase_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(CurriculumFase.entries) { fase ->
                val isSelected = selectedFase == fase
                Surface(
                    onClick = { onSelectFase(fase) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        },
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("setup_fase_${fase.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${fase.label} · ${fase.jenjang}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = fase.gradeRangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeSelector(
    selectedFase: CurriculumFase,
    selectedGrade: SchoolGrade,
    onSelectGrade: (SchoolGrade) -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val gradesInFase = selectedFase.grades
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.setup_grade_title, selectedFase.label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gradesInFase.forEach { grade ->
                val isSelected = selectedGrade == grade
                val count = QuizBanks.byGrade(grade).size
                Surface(
                    onClick = { onSelectGrade(grade) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("setup_grade_${grade.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = grade.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        Text(
                            text = "$count soal",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizSubjectSelector(
    selectedGrade: SchoolGrade,
    selectedSubject: QuizSubject,
    onSelectSubject: (QuizSubject) -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.setup_subject_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuizSubject.entries.forEach { subject ->
                val isSelected = selectedSubject == subject
                val gradeCount = QuizBanks.byGradeAndSubject(selectedGrade, subject).size
                val subjectIcon = when (subject) {
                    QuizSubject.PANCASILA -> Icons.Filled.AutoAwesome
                    QuizSubject.UUD_NKRI -> Icons.AutoMirrored.Filled.MenuBook
                    QuizSubject.BHINNEKA_TUNGGAL_IKA -> Icons.Filled.Public
                }
                Surface(
                    onClick = { onSelectSubject(subject) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("setup_subject_${subject.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = subjectIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = subject.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$gradeCount soal ${selectedGrade.shortLabel} · 3 level",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = subject.shortDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizLevelSelector(
    selectedSubject: QuizSubject,
    selectedMode: QuizLevelMode,
    onSelectMode: (QuizLevelMode) -> Unit,
) {
    val akidahColors = LocalAkidahColors.current
    val modes = QuizLevelMode.entries
    val rows = modes.chunked(2)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.setup_level_title, selectedSubject.label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        rows.forEach { rowModes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowModes.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("setup_level_${mode.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = mode.fullLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = mode.fixedLevel?.let { "+${it.bonusPoints} poin/kuis" } ?: "Otomatis naik"
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) akidahColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        val hint = selectedMode.fixedLevel?.let { fixed ->
            stringResource(R.string.setup_level_hint_fixed, fixed.displayLabel(), fixed.bonusPoints)
        } ?: stringResource(R.string.setup_level_hint_progressive)
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
