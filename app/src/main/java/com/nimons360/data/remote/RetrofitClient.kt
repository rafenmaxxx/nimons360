package com.nimons360.data.remote

import android.content.Context
import com.nimons360.data.local.security.EncryptedTokenStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://mad.labpro.hmif.dev/"

    @Volatile
    private var apiService: LoginApiService? = null

    fun loginApiService(context: Context): LoginApiService {
        return apiService ?: synchronized(this) {
            apiService ?: buildService(context.applicationContext).also { apiService = it }
        }
    }

    private fun buildService(context: Context): LoginApiService {
        val tokenStore = EncryptedTokenStore(context)
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(LoginApiService::class.java)
    }
    
    val instance:FamilyApiService by lazy {
        val retrofit= Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        retrofit.create(FamilyApiService::class.java)
    }
}