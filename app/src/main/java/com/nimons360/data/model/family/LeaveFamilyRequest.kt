package com.nimons360.data.model.family

data class LeaveFamilyRequest(
    val familyId: Int
)

data class LeaveFamilyResponse(
    val data: LeaveStatus
)

data class LeaveStatus(
    val left: Boolean
)