package com.nimons360.data.repository

import com.nimons360.data.local.security.TokenStore
import com.nimons360.data.model.auth.CreateLoginRequest
import com.nimons360.data.model.auth.LoginResponse
import com.nimons360.data.remote.LoginApiService

class AuthRepository(
    private val apiService: LoginApiService,
    private val tokenStore: TokenStore
) {

    suspend fun login(email: String, password: String): Result<LoginResponse> {
        return runCatching {
            val response = apiService.login(CreateLoginRequest(email = email, password = password))
            if(!response.isSuccessful){
                throw IllegalStateException("error ${response.code()}")
            }

            val body = response.body() ?: throw IllegalStateException("Login response empty")
            tokenStore.saveAccessToken(body.data.token)
            body
        }
    }

    fun hasSession(): Boolean = !tokenStore.getAccessToken().isNullOrBlank()

    fun logout() {
        tokenStore.clear()
    }
}
