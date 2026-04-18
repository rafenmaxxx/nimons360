package com.nimons360.data.model.family

data class FamilyListResponse(
    val data: List<FamilyItem>
)

data class FamilyItem(
    val id: Int,
    val name: String,
    val iconUrl: String,
    val members: List<FamilyListMember> = emptyList(),
    val memberCount: Int? = null
)

data class FamilyListMember(
    val fullName: String? = null,
    val name: String? = null,
    val email: String? = null
)