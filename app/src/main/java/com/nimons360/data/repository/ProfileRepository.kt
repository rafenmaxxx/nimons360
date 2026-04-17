package com.nimons360.data.repository

import com.nimons360.data.model.profile.CreateProfileRequest
import com.nimons360.data.model.profile.ProfileData
import com.nimons360.data.remote.ProfileApiService

class ProfileRepository(
	private val apiService: ProfileApiService
) {

	suspend fun getProfile(): Result<ProfileData> {
		return runCatching {
			val response = apiService.getProfile()
			if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

			val body = response.body() ?: throw IllegalStateException("Profile response empty")
			body.data
		}
	}

	suspend fun updateProfile(fullName: String): Result<ProfileData> {
		return runCatching {
			val response = apiService.updateProfile(CreateProfileRequest(fullName = fullName))
			if (!response.isSuccessful) throw IllegalStateException("error ${response.code()}")

			val body = response.body() ?: throw IllegalStateException("Profile update response empty")
			body.data
		}
	}
}