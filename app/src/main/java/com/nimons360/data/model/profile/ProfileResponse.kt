package com.nimons360.data.model.profile

data class ProfileResponse (
    val data: ProfileData
)

data class ProfileData(
    val id: Int,
    val nim: String,
    val email: String,
    val fullName: String,
    val createdAt: String,
    val updatedAt: String

)