package com.ovelinmall.nativeapp

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** The website's public OAuth client id: the server checks it as the token audience. */
private const val WEB_CLIENT_ID = "270514835837-ig0thqplqd78ppm2dreg7k1cnqisvg4d.apps.googleusercontent.com"

/** Shows the phone's Google accounts. Returns null on success or cancel, otherwise a message. */
suspend fun googleLogin(activity: Context): String? {
    val token = try {
        val request = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()).build()
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) return "تعذر قراءة حساب Google"
        GoogleIdTokenCredential.createFrom(credential.data).idToken
    } catch (e: GetCredentialCancellationException) {
        return null
    } catch (e: Exception) {
        return "تعذر فتح حسابات Google — تأكد من إعداد عميل أندرويد (SHA-1)"
    }
    return Session.googleSignIn(token)
}
