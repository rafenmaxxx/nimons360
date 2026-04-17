package com.nimons360.data.remote

import com.nimons360.data.model.profile.CreateProfileRequest
import com.nimons360.data.model.profile.ProfileResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH

interface ProfileApiService {

    @GET("/api/me")
    suspend fun getProfile(
    ): Response<ProfileResponse>

    @PATCH("/api/me")
    suspend fun updateProfile(
        @Body request: CreateProfileRequest
    ): Response<ProfileResponse>

}