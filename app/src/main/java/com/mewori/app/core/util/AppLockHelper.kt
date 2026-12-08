package com.mewori.app.core.util

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.mewori.app.R

object AppLockHelper {

    fun isDeviceSecure(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    @Suppress("DEPRECATION")
    fun createLegacyCredentialIntent(context: Context): Intent? {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            ?: return null
        return km.createConfirmDeviceCredentialIntent(
            context.getString(R.string.app_lock_prompt_title),
            context.getString(R.string.app_lock_prompt_subtitle),
        )
    }

    fun authenticate(
        context: Context,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
        onLegacyCredentialRequired: ((Intent) -> Unit)? = null,
    ): CancellationSignal? {
        if (!isDeviceSecure(context)) {
            onSuccess()
            return null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val builder = BiometricPrompt.Builder(context)
                .setTitle(context.getString(R.string.app_lock_prompt_title))
                .setSubtitle(context.getString(R.string.app_lock_prompt_subtitle))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }

            val cancellationSignal = CancellationSignal()
            val prompt = builder.build()
            prompt.authenticate(
                cancellationSignal,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onFailure()
                    }
                },
            )
            return cancellationSignal
        } else {
            val legacyIntent = createLegacyCredentialIntent(context)
            if (legacyIntent != null && onLegacyCredentialRequired != null) {
                onLegacyCredentialRequired(legacyIntent)
            } else {
                onFailure()
            }
            return null
        }
    }
}
