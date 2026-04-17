package com.nimons360

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.nimons360.data.local.security.EncryptedTokenStore
import com.nimons360.ui.auth.LoginActivity
import com.nimons360.ui.home.HomeActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: mainActivity started")

        val hasToken = runCatching {
            !EncryptedTokenStore(applicationContext).getAccessToken().isNullOrBlank()
        }.onFailure { error ->
            Log.e(TAG, "token read failed", error)
        }.getOrDefault(false)

        val destination = if (hasToken) {
            HomeActivity::class.java
        } else {
            LoginActivity::class.java
        }

        Log.d(TAG, "routing: hasToken=$hasToken destination=${destination.simpleName}")

        runCatching {
            startActivity(Intent(this, destination))
            Log.d(TAG, "startActivity success: ${destination.simpleName}")
            finish()
            Log.d(TAG, "router finished")
        }.onFailure { error ->
            Log.e(TAG, "mainActivity failed for ${destination.simpleName}", error)
        }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}