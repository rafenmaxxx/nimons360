package com.nimons360.data.model.family

data class FamilyDetailResponse(
    val data: FamilyDetail
)

data class FamilyDetail(
    val id: Int,
    val name: String,
    val iconUrl: String,
    val isMember: Boolean,
    val familyCode: String?=null,
    val members: List<MemberDetail>,
    val createdAt: String
)

data class MemberDetail(
    val fullName: String,
    val email: String
)