package ai.maidmatch.base

import ai.maidmatch.R
import ai.maidmatch.api.request.SocialRequest
import ai.maidmatch.interfaces.SocialLoginCallback
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.reportNonFatal
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.PasswordCredential
import androidx.credentials.PublicKeyCredential
import androidx.lifecycle.lifecycleScope
import com.facebook.AccessToken
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.GraphRequest
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.launch
import org.json.JSONException

/**
 * Owns the Facebook / Google / Apple sign-in flows extracted from [BaseActivity].
 *
 * BaseActivity keeps thin public methods (`fbLogin()`, `googleLogin()`, …) that delegate
 * here, so the ~86 activity subclasses that call them are unaffected. The controller holds
 * the Facebook [CallbackManager] and the [SocialLoginCallback], and reaches back into the
 * activity for shared helpers (preferences, loading bar, navigation) via [activity].
 *
 * Lifecycle wiring: the hosting activity must forward `onActivityResult` to
 * [handleActivityResult] so Facebook's CallbackManager receives sign-in results.
 */
class SocialAuthController(private val activity: BaseActivity) {

    private val callbackManager: CallbackManager = CallbackManager.Factory.create()
    private var socialLoginCallback: SocialLoginCallback? = null

    fun setSocialLoginCallback(callback: SocialLoginCallback) {
        socialLoginCallback = callback
    }

    /** Forward [BaseActivity.onActivityResult] so the Facebook CallbackManager is notified. */
    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        callbackManager.onActivityResult(requestCode, resultCode, data)
    }

    fun fbLogin() {
        try {
            // Register callback BEFORE initiating login
            LoginManager.getInstance().registerCallback(callbackManager,
                object : FacebookCallback<LoginResult> {
                    override fun onSuccess(result: LoginResult) {
                        getUserProfile(result.accessToken)
                    }

                    override fun onCancel() {
                        Log.d("FacebookLogin", "Facebook onCancel.")
                        Toast.makeText(activity, activity.getString(R.string.facebook_login_cancelled), Toast.LENGTH_SHORT).show()
                    }

                    override fun onError(error: FacebookException) {
                        Log.d("FacebookLogin", "Facebook onError: ${error.message}")
                        Toast.makeText(activity, activity.getString(R.string.facebook_login_error), Toast.LENGTH_SHORT).show()
                    }
                })

            // Use the Activity Result API approach for SDK 18+
            LoginManager.getInstance().logIn(
                activity as ActivityResultRegistryOwner,
                callbackManager,
                listOf("public_profile", "email")
            )
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    private fun getUserProfile(currentAccessToken: AccessToken?) {
        try {
            val request = GraphRequest.newMeRequest(
                currentAccessToken
            ) { `object`, _ ->
                try {
                    val socialRequest = SocialRequest().apply {
                        socialId = `object`?.optString("id", "")
                        email = `object`?.optString("email", "")
                        countryCodeName = activity.getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
                        countryCode = activity.getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
                        roleId = activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
                        socialType = "facebook"
                    }
                    // Send the socialRequest back to the activity via callback
                    socialLoginCallback?.onSocialLoginSuccess(socialRequest)
                } catch (e: JSONException) {
                    e.reportNonFatal()
                }
            }
            val parameters = Bundle()
            parameters.putString("fields", "first_name,last_name,email,id")
            request.parameters = parameters
            request.executeAsync()

        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    fun googleLogin() {
        if (!Utils.isNetworkAvailableWithoutMessage(activity)) {
            activity.internetDialogShow()
            return
        }

        activity.enableLoadingBar(true)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false) // Show all accounts + Add Account
            .setAutoSelectEnabled(false)
            .setNonce(null)
            .setServerClientId(activity.getString(R.string.google_web_client_id))
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .setPreferImmediatelyAvailableCredentials(false) // Always show UI
            .build()

        val credentialManager = CredentialManager.create(activity)

        activity.lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                handleSignIn(result)
            } catch (e: Exception) {
                activity.enableLoadingBar(false)
                Log.e("SignIn", "Google Sign-In failed", e)
            }
        }
    }

    private fun handleSignIn(result: GetCredentialResponse) {
        when (val credential = result.credential) {

            is CustomCredential -> {
                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    try {
                        val googleToken = GoogleIdTokenCredential.createFrom(credential.data)

                        val socialRequest = SocialRequest().apply {
                            socialId = googleToken.idToken
                            email = googleToken.id
                            countryCodeName = activity.getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
                            countryCode = activity.getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
                            roleId = activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
                            socialType = "google"
                        }

                        activity.putIntDataInPreferences(
                            Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED, 1
                        )

                        socialLoginCallback?.onSocialLoginSuccess(socialRequest)

                    } catch (e: GoogleIdTokenParsingException) {
                        Log.e("SignIn", "Invalid Google ID token", e)
                    }
                } else {
                    Log.e("SignIn", "Unexpected CustomCredential type: ${credential.type}")
                }
            }

            is PublicKeyCredential -> {
                Log.d("SignIn", "Passkey credential received")
            }

            is PasswordCredential -> {
                Log.d("SignIn", "Password credential received: ${credential.id}")
            }

            else -> {
                Log.e("SignIn", "Unexpected credential type: ${credential::class.java}")
            }
        }

        activity.enableLoadingBar(false)
    }

    fun promptAppleSignIn() {
        val auth = FirebaseAuth.getInstance()

        // Sign out any existing Firebase user to ensure a fresh Apple sign-in flow
        auth.currentUser?.let {
            auth.signOut()
        }

        val signInConfig = OAuthProvider.newBuilder("apple.com")
            .addCustomParameter("locale", "en")
            .setScopes(listOf("email", "name"))
            .build()

        val storedEmail = activity.getStringDataFromPreferences("apple_email")

        // Check if there's a pending sign-in result (e.g., after activity recreation)
        val pendingResult = auth.pendingAuthResult
        if (pendingResult != null) {
            pendingResult
                .addOnSuccessListener { authResult ->
                    handleAppleSignInResult(authResult, storedEmail)
                }
                .addOnFailureListener { e ->
                    Log.d("AppleSignIn", "Pending sign-in failed: ${e.message}")
                }
        } else {
            auth.startActivityForSignInWithProvider(activity, signInConfig)
                .addOnSuccessListener { authResult ->
                    handleAppleSignInResult(authResult, storedEmail)
                }
                .addOnFailureListener { e ->
                    Log.d("AppleSignIn", "Sign-in failed: ${e.message}")
                }
        }
    }

    private fun handleAppleSignInResult(authResult: com.google.firebase.auth.AuthResult, storedEmail: String) {
        val user = authResult.user

        var appleId = user?.email ?: ""

        // On first sign-in, Apple provides email; on subsequent sign-ins it may be empty
        if (appleId.isNotEmpty()) {
            activity.putStringDataInPreferences("apple_email", appleId)
        } else {
            appleId = storedEmail
        }

        Log.d("AppleSignIn", "UID: ${user?.uid}")
        Log.d("AppleSignIn", "Email: $appleId")

        val socialRequest = SocialRequest().apply {
            socialId = user?.uid
            email = appleId
            countryCodeName = activity.getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
            countryCode = activity.getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
            roleId = activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
            socialType = "apple"
            type = Constants.LOGIN
        }
        // Send the socialRequest back to the activity via callback
        socialLoginCallback?.onSocialLoginSuccess(socialRequest)
    }

    // Identity SignInClient.signOut() returns a deprecated Task type; behaviour is unchanged.
    @Suppress("DEPRECATION")
    fun googleAuthLogout() {
        activity.putIntDataInPreferences(
            Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED,
            0
        )
        val signInClient = Identity.getSignInClient(activity)

        signInClient.signOut()
            .addOnSuccessListener {
                Log.d("GoogleLogout", "User signed out")
                activity.goToLogin()
            }
            .addOnFailureListener {
                Log.e("GoogleLogout", "Sign-out failed", it)
            }
    }
}
