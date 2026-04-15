package com.nimons360.data.remote

import com.nimons360.data.model.family.CreateFamilyRequest
import com.nimons360.data.model.family.FamilyResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface FamilyApiService {
    @POST("/api/families")
    suspend fun createFamily(
        @Header("Authorization") token: String,
        @Body request: CreateFamilyRequest
    ): Response<FamilyResponse>
}