package com.nimons360.data.remote

import android.content.Context
import com.nimons360.data.local.security.EncryptedTokenStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://mad.labpro.hmif.dev"

    @Volatile
    private var loginApiService: LoginApiService? = null

    @Volatile
    private var profileApiService: ProfileApiService? = null

    @Volatile
    private var familyApiService: FamilyApiService? = null

    fun loginApiService(context: Context): LoginApiService {
        return loginApiService ?: synchronized(this) {
            loginApiService ?: buildRetrofit(context.applicationContext, withAuth = false)
                .create(LoginApiService::class.java)
                .also { loginApiService = it }
        }
    }

    fun profileApiService(context: Context): ProfileApiService {
        return profileApiService ?: synchronized(this) {
            profileApiService ?: buildRetrofit(context.applicationContext, withAuth = true)
                .create(ProfileApiService::class.java)
                .also { profileApiService = it }
        }
    }


    fun familyApiService(context: Context): FamilyApiService {
        return familyApiService ?: synchronized(this) {
            familyApiService ?: buildRetrofit(context.applicationContext, withAuth = true)
                .create(FamilyApiService::class.java)
                .also { familyApiService = it }
        }
    }

    private fun buildRetrofit(context: Context, withAuth: Boolean): Retrofit {
        val okHttpClient = OkHttpClient.Builder()

        if (withAuth) {

            val tokenStore = EncryptedTokenStore(context)
            okHttpClient
//          get token
                    .addInterceptor(AuthInterceptor(tokenStore))
//          validate token
                .authenticator(TokenValidator(context.applicationContext, tokenStore))
        }

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient.build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun getAccessToken(context: Context): String? {
        return EncryptedTokenStore(context.applicationContext).getAccessToken()
    }

    fun getOkHttpClient(context: Context, withAuth: Boolean): OkHttpClient {
        val builder = OkHttpClient.Builder()
        val tokenStore = EncryptedTokenStore(context)
        builder.addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(TokenValidator(context.applicationContext, tokenStore))

        return builder.build()
    }
}