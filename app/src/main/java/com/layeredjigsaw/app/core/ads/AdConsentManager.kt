package com.layeredjigsaw.app.core.ads

import android.app.Activity
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/**
 * Encapsulates Google User Messaging Platform (UMP) consent gathering required for AdMob in EEA/UK.
 * Fails gracefully offline so gameplay is never blocked.
 */
class AdConsentManager {

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    fun gatherConsent(activity: Activity, onCanRequestAds: () -> Unit) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Timber.w("UMP consent form error (%d): %s", formError.errorCode, formError.message)
                    }
                    updatePrivacyRequirement(consentInfo)
                    if (consentInfo.canRequestAds()) {
                        onCanRequestAds()
                    }
                }
            },
            { requestError ->
                Timber.w(
                    "UMP consent info update failed (%d): %s",
                    requestError.errorCode,
                    requestError.message
                )
                updatePrivacyRequirement(consentInfo)
                if (consentInfo.canRequestAds()) {
                    onCanRequestAds()
                }
            }
        )

        if (consentInfo.canRequestAds()) {
            onCanRequestAds()
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                Timber.w("UMP privacy options error (%d): %s", formError.errorCode, formError.message)
            }
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            updatePrivacyRequirement(consentInfo)
            onDismissed()
        }
    }

    private fun updatePrivacyRequirement(consentInfo: ConsentInformation) {
        _isPrivacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }
}
