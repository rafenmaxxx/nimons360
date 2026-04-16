package com.nimons360.data.local.security

interface TokenStore {
    fun saveAccessToken(token: String)
    fun getAccessToken(): String?
    fun clear()
}
