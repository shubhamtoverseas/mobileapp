package ai.maidmatch.interfaces

import ai.maidmatch.api.request.SocialRequest

interface SocialLoginCallback {
    fun onSocialLoginSuccess(socialRequest: SocialRequest)
}