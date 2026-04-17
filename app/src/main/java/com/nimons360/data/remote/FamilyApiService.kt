package com.nimons360.data.remote

import com.nimons360.data.model.family.*
import retrofit2.Response
import retrofit2.http.*

interface FamilyApiService {
    @POST("/api/families")
    suspend fun createFamily(
        @Header("Authorization") token: String,
        @Body request: CreateFamilyRequest
    ): Response<FamilyDetailResponse>

    @GET("/api/families/{familyId}")
    suspend fun getFamilyDetail(
        @Header("Authorization") token: String,
        @Path("familyId") familyId: Int
    ): Response<FamilyDetailResponse>

    @POST("api/families/join")
    suspend fun joinFamily(
        @Header("Authorization") token: String,
        @Body request: JoinFamilyRequest
    ): Response<JoinFamilyResponse>

    @POST("api/families/leave")
    suspend fun leaveFamily(
        @Header("Authorization") token: String,
        @Body request: LeaveFamilyRequest
    ): Response<LeaveFamilyResponse>

    @GET("/api/families")
    suspend fun getAllFamilies(
        @Header("Authorization") token: String,
    ): Response<FamilyListResponse>

    @GET("/api/me/families")
    suspend fun getMyFamilies(
        @Header("Authorization") token: String
    ): Response<FamilyListResponse>
}