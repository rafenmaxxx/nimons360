package com.nimons360.data.remote

import com.nimons360.data.model.auth.CreateLoginRequest
import com.nimons360.data.model.auth.LoginResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface LoginApiService {
    @POST("/api/login")
    suspend fun login(
        @Body request: CreateLoginRequest
    ): Response<LoginResponse>
}