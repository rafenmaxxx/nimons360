package com.nimons360.data.model.auth

data class CreateLoginRequest (
    val email: String,
    val password: String
)