package com.example.core.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.NavinApplication
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val TAG = "GoogleAuthHelper"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    null -> null
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
    data class Error(val message: String) : AuthResult
}

data class SigningFingerprints(
    val sha1: String = "",
    val sha256: String = ""
)

object GoogleAuthHelper {

    fun currentUser(): FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()

    fun currentUserId(): String? = currentUser()?.uid?.takeIf { it.isNotBlank() }

    private fun webClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        val generated = if (resId != 0) context.getString(resId).trim() else ""
        if (generated.isNotBlank()) return generated
        return runCatching { context.getString(R.string.google_web_client_id).trim() }.getOrDefault("")
    }

    @Suppress("DEPRECATION")
    fun appSigningFingerprints(context: Context): SigningFingerprints {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val rawCertBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = when {
                    signingInfo == null -> null
                    signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                    else -> signingInfo.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching SigningFingerprints()

            SigningFingerprints(
                sha1 = digestHex(rawCertBytes, "SHA-1"),
                sha256 = digestHex(rawCertBytes, "SHA-256")
            )
        }.getOrDefault(SigningFingerprints())
    }

    private fun digestHex(bytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(bytes)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    fun formatAuthError(context: Context, detail: String, errorType: String? = null): String {
        val fingerprints = appSigningFingerprints(context)
        return buildString {
            append(detail.ifBlank { "Google Sign-In failed." })
            if (!errorType.isNullOrBlank() && !detail.contains(errorType, ignoreCase = true)) {
                append(" ($errorType)")
            }
            if (fingerprints.sha1.isNotBlank()) {
                append("\n\nIf login closes after picking Gmail, add this app SHA-1 & SHA-256 in Firebase Console → Project Settings → Android App (com.aistudio.navinapp.gpscqa):")
                append("\nSHA-1: ${fingerprints.sha1}")
                if (fingerprints.sha256.isNotBlank()) {
                    append("\nSHA-256: ${fingerprints.sha256}")
                }
            }
        }
    }

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val existing = currentUser()
        if (existing != null) return existing
        val activity = context.findActivity() ?: return null
        if (!NavinApplication.ensureFirebaseInitialized(activity)) return null
        val clientId = webClientId(context)
        if (clientId.isBlank()) return null

        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .setServerClientId(clientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            signInWithCredential(activity, result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            null
        } catch (_: GetCredentialException) {
            null
        } catch (t: Throwable) {
            Log.d(TAG, "Silent sign-in skipped: ${t.message}")
            null
        }
    }

    suspend fun signInWithGoogle(context: Context): AuthResult {
        val activity = context.findActivity()
            ?: return AuthResult.Error("No active screen found for Google Sign-In.")
        if (!NavinApplication.ensureFirebaseInitialized(activity)) {
            val missing = NavinApplication.missingGoogleServicesResources(activity)
            val detail = if (missing.isNotEmpty()) {
                "Firebase is not initialized in this APK. Missing Google Services resources: ${missing.joinToString(", ")}. Ensure app/google-services.json is committed in the app/ folder and rebuild."
            } else {
                "Firebase is not initialized in this APK. Verify app/google-services.json is processed by the com.google.gms.google-services plugin and rebuild."
            }
            return AuthResult.Error(detail)
        }
        val clientId = webClientId(context)
        if (clientId.isBlank()) {
            return AuthResult.Error("Google Sign-In client ID is missing from configuration.")
        }

        return try {
            val credentialManager = CredentialManager.create(activity)
            val option = GetSignInWithGoogleOption.Builder(clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val user = signInWithCredential(activity, result.credential)
                ?: return AuthResult.Error(formatAuthError(activity, "Invalid Google credential returned."))
            AuthResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val msg = e.errorMessage?.toString().orEmpty().trim()
            Log.w(TAG, "Google sign-in cancelled: type=${e.type} msg=$msg")
            if (msg.isNotBlank() && (msg.contains("28444") || msg.contains("reauth", true) || msg.contains("developer", true) || msg.contains("SHA", true) || msg.contains("configured", true))) {
                AuthResult.Error(formatAuthError(activity, msg, e.type))
            } else {
                AuthResult.Error(formatAuthError(activity, msg.ifBlank { "Google Sign-In was cancelled or rejected by Google Play Services." }, e.type))
            }
        } catch (e: GetCredentialException) {
            val msg = e.errorMessage?.toString().orEmpty().ifBlank { e.message ?: "Google Sign-In failed." }
            Log.e(TAG, "Google credential error: type=${e.type} msg=$msg", e)
            AuthResult.Error(formatAuthError(activity, msg, e.type))
        } catch (t: Throwable) {
            val msg = t.message ?: t.javaClass.simpleName
            Log.e(TAG, "Google Sign-In failed: $msg", t)
            AuthResult.Error(formatAuthError(activity, msg, t.javaClass.simpleName))
        }
    }

    private suspend fun signInWithCredential(
        context: Context,
        credential: androidx.credentials.Credential
    ): FirebaseUser? {
        if (!NavinApplication.ensureFirebaseInitialized(context)) {
            throw IllegalStateException("Default FirebaseApp is not initialized. Check app/google-services.json processing.")
        }
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
            return Firebase.auth.signInWithCredential(firebaseCred).await().user
        }
        return null
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching { Firebase.auth.signOut() }
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    label: String,
    isLoading: Boolean,
    onResult: (AuthResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inFlight by remember { mutableStateOf(false) }
    val busy = isLoading || inFlight

    Button(
        onClick = {
            if (!busy) {
                inFlight = true
                scope.launch {
                    try {
                        val result = GoogleAuthHelper.signInWithGoogle(context)
                        onResult(result)
                    } finally {
                        inFlight = false
                    }
                }
            }
        },
        enabled = !busy,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("google_sign_in_button")
    ) {
        if (busy) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
