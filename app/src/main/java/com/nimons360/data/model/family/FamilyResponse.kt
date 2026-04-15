package com.nimons360.data.model.family

data class FamilyResponse(
    val data: FamilyDetail
)

data class FamilyDetail(
    val id: Int,
    val name: String,
    val iconUrl: String,
    val familyCode: String,
    val members: List<Member>
)

data class Member(
    val fullName: String,
    val email: String
)