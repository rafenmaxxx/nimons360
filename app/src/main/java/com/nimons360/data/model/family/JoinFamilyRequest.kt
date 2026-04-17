package com.nimons360.data.model.family

data class JoinFamilyRequest(
    val familyId: Int,
    val familyCode: String
)

data class JoinFamilyResponse(
    val data: JoinStatus
)

data class JoinStatus(
    val joined: Boolean
)