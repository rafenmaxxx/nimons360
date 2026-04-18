package com.nimons360.data.repository

import com.nimons360.data.model.family.CreateFamilyRequest
import com.nimons360.data.model.family.FamilyDetail
import com.nimons360.data.model.family.FamilyItem
import com.nimons360.data.model.family.JoinFamilyRequest
import com.nimons360.data.model.family.JoinStatus
import com.nimons360.data.model.family.LeaveFamilyRequest
import com.nimons360.data.model.family.LeaveStatus
import com.nimons360.data.remote.FamilyApiService

class FamilyRepository(
    private val apiService: FamilyApiService
) {

    suspend fun getAllFamilies(): Result<List<FamilyItem>> {
        return runCatching {
            val response = apiService.getAllFamilies()
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("Families response empty")
            body.data
        }
    }

    suspend fun getMyFamilies(): Result<List<FamilyItem>> {
        return runCatching {
            val response = apiService.getMyFamilies()
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("My families response empty")
            body.data
        }
    }

    suspend fun getDiscoverFamilies(): Result<List<FamilyItem>> {
        return runCatching {
            val response = apiService.getDiscoverFamilies()
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("Discover families response empty")
            body.data
        }
    }

    suspend fun createFamily(name: String, iconUrl: String): Result<FamilyDetail> {
        return runCatching {
            val response = apiService.createFamily(CreateFamilyRequest(name = name, iconUrl = iconUrl))
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("Create family response empty")
            body.data
        }
    }

    suspend fun getFamilyDetail(familyId: Int): Result<FamilyDetail> {
        return runCatching {
            val response = apiService.getFamilyDetail(familyId)
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("Family detail response empty")
            body.data
        }
    }

    suspend fun joinFamily(familyId: Int, familyCode: String): Result<JoinStatus> {
        return runCatching {
            val response = apiService.joinFamily(JoinFamilyRequest(familyId = familyId, familyCode = familyCode))
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("Join family response empty")
            body.data
        }
    }

    suspend fun leaveFamily(familyId: Int): Result<LeaveStatus> {
        return runCatching {
            val response = apiService.leaveFamily(LeaveFamilyRequest(familyId = familyId))
            if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

            val body = response.body() ?: throw IllegalStateException("Leave family response empty")
            body.data
        }
    }
}

