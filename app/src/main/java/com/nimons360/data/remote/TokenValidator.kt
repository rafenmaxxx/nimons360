package com.nimons360.data.remote

import android.content.Context
import android.content.Intent
import com.nimons360.data.local.security.TokenStore
import com.nimons360.ui.auth.LoginActivity
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenValidator(
    private val context: Context,
    private val tokenStore: TokenStore
) : Authenticator {

//    dh built in okhttp, otomatis cek 401 jd gausah pke if
    override fun authenticate(route: Route?, response: Response): Request? {

        tokenStore.clear()

        val intent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)

        return null
    }
}