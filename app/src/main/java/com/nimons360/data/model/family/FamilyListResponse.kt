package com.nimons360.data.model.family

data class FamilyListResponse(
    val data: List<FamilyItem>
)

data class FamilyItem(
    val id: Int,
    val name: String,
    val iconUrl: String
)