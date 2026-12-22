package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.model.ColorPalette
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetPreset
import com.example.model.WidgetSurfaceStyle
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

data class AccountSummary(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val isSignedIn: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class CloudWidgetPresetDoc(
    @com.google.firebase.firestore.DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Custom",
    val description: String = "",
    val cornerRadiusDp: Double = 28.0,
    val squircleSmoothing: Double = 0.68,
    val surfaceStyle: String = WidgetSurfaceStyle.FROSTED_GLASS.name,
    val glassOpacity: Double = 0.78,
    val accentBorder: Boolean = false,
    val blurEnabled: Boolean = true,
    val blurStrength: Double = 0.28,
    val backdrop: String = WidgetBackdrop.AURORA.name,
    val preferredPalette: String = ColorPalette.NOCTURNE_COBALT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toWidgetPreset(): WidgetPreset {
        val styleEnum = enumValues<WidgetSurfaceStyle>().firstOrNull { it.name == surfaceStyle }
            ?: WidgetSurfaceStyle.FROSTED_GLASS
        val backdropEnum = enumValues<WidgetBackdrop>().firstOrNull { it.name == backdrop }
            ?: WidgetBackdrop.AURORA
        val paletteEnum = enumValues<ColorPalette>().firstOrNull { it.name == preferredPalette }
            ?: ColorPalette.NOCTURNE_COBALT
        return WidgetPreset(
            id = id.ifBlank { "cloud_${name.hashCode()}" },
            name = name.ifBlank { "Cloud Preset" },
            category = category.ifBlank { "Custom" },
            description = description,
            config = WidgetConfig(
                cornerRadiusDp = cornerRadiusDp.toFloat().coerceIn(10f, 42f),
                squircleSmoothing = squircleSmoothing.toFloat().coerceIn(0f, 1f),
                surfaceStyle = styleEnum,
                glassOpacity = glassOpacity.toFloat().coerceIn(0.35f, 1f),
                useAccentBorder = accentBorder,
                blurEnabled = blurEnabled,
                blurStrength = blurStrength.toFloat().coerceIn(0f, 1f),
                backdrop = backdropEnum,
            ),
            preferredPalette = paletteEnum,
            isUserCreated = true,
        )
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existing != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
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
            val cred = credentialManager.getCredential(activity, request).credential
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
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Sign-In")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed")
        }
    }
}

fun signOutFromGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}

class CloudAccountRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be connected with Google before accessing Firestore.")
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val current = runCatching { auth.currentUser }.getOrNull()
        val uid = current?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val displayName = (current.displayName?.takeIf { it.isNotBlank() } ?: "Forma Creator").take(80)
            val email = current.email?.takeIf { it.isNotBlank() }?.take(160)
            val photoUrl = current.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500)

            if (!snap.exists()) {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("displayName", displayName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePresets(uid: String): Flow<List<WidgetPreset>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/presets"
        emitAll(
            db.collection("users").document(uid).collection("presets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudWidgetPresetDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toWidgetPreset() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun upsertPreset(preset: WidgetPreset): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = preset.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "preset_1" }
        val docPath = "users/$uid/presets/$safeId"
        return try {
            ensureUserProfile().getOrThrow()
            val docRef = db.collection("users").document(uid).collection("presets").document(safeId)
            val snap = docRef.get().await()
            val cfg = preset.config
            val common = mapOf(
                "name" to preset.name.take(60).ifBlank { "Preset" },
                "category" to preset.category.take(24).ifBlank { "Custom" },
                "description" to preset.description.take(180),
                "cornerRadiusDp" to cfg.cornerRadiusDp.coerceIn(10f, 42f).toDouble(),
                "squircleSmoothing" to cfg.squircleSmoothing.coerceIn(0f, 1f).toDouble(),
                "surfaceStyle" to cfg.surfaceStyle.name,
                "glassOpacity" to cfg.glassOpacity.coerceIn(0.35f, 1f).toDouble(),
                "accentBorder" to cfg.useAccentBorder,
                "blurEnabled" to cfg.blurEnabled,
                "blurStrength" to cfg.blurStrength.coerceIn(0f, 1f).toDouble(),
                "backdrop" to cfg.backdrop.name,
                "preferredPalette" to preset.preferredPalette.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!snap.exists()) {
                val createPayload = common + mapOf(
                    "userId" to requireUserId(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
            } else {
                docRef.update(common).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePreset(presetId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = presetId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        if (safeId.isBlank()) return Result.failure(IllegalArgumentException("Blank preset ID"))
        val docPath = "users/$uid/presets/$safeId"
        return try {
            db.collection("users").document(uid).collection("presets").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
