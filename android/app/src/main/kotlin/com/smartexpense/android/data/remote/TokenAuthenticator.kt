package com.smartexpense.android.data.remote

import com.smartexpense.android.data.remote.api.AuthApi
import com.smartexpense.android.data.remote.dto.request.RefreshTokenRequestDto
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TokenAuthenticator(private val tokenManager: TokenManager) : Authenticator {
    private var previousAccessToken: String? = null
    private var refreshedAccessToken: String? = null

    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? {
        // If the request itself was a refresh token request, and it failed with 401, don't try to refresh again
        if (response.request.url.encodedPath.endsWith("/api/auth/refresh")) {
            tokenManager.clearToken()
            return null
        }

        if (response.request.url.encodedPath.contains("/api/auth/")) return null
        if (generateSequence(response.priorResponse) { it.priorResponse }.any { it.code == 401 }) return null
        if (!response.request.header("Authorization").orEmpty().startsWith("Bearer ")) return null

        val currentToken = tokenManager.getToken() ?: return null
        val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")
        if (requestToken != currentToken) {
            // Reuse a token renewed by a concurrent request in the same session.
            if (requestToken != previousAccessToken || currentToken != refreshedAccessToken) return null
            return response.request.newBuilder()
                .header("Authorization", "Bearer $currentToken")
                .build()
        }

        val refreshToken = tokenManager.getRefreshToken()
        if (refreshToken.isNullOrEmpty()) {
            return null
        }

        // Use a separate Retrofit instance to avoid circular dependency and interceptor loops
        val retrofit = Retrofit.Builder()
            .baseUrl(RetrofitClient.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val authApi = retrofit.create(AuthApi::class.java)

        try {
            val refreshResponse = authApi.refreshToken(RefreshTokenRequestDto(refreshToken)).execute()

            if (tokenManager.getRefreshToken() != refreshToken) return null

            if (refreshResponse.isSuccessful) {
                val newTokens = refreshResponse.body()
                if (newTokens != null) {
                    previousAccessToken = currentToken
                    refreshedAccessToken = newTokens.token
                    tokenManager.saveToken(newTokens.token)
                    tokenManager.saveRefreshToken(newTokens.refreshToken)
                    
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer ${newTokens.token}")
                        .build()
                }
            } else if (refreshResponse.code() in listOf(400, 401, 403)) {
                tokenManager.clearToken()
            }
        } catch (e: java.io.IOException) {
            return null
        }
        
        return null
    }
}
