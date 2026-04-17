package com.nimons360.data.model.auth

data class LoginResponse(
    val data: LoginData
)

data class LoginData(
    val token: String,
    val expiresAt: String,
    val user: UserData
)

data class UserData(
    val id: Int,
    val nim: String,
    val email: String,
    val fullName: String

)
/*
* "id": 12,
      "nim": "13522084",
      "email": "13522084@std.stei.itb.ac.id",
      "fullName": "Dhafin Fawwaz Ikramullah"
* */