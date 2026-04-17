package com.nimons360.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.nimons360.R
import com.nimons360.MainActivity
import com.nimons360.data.local.security.EncryptedTokenStore
import com.nimons360.data.local.security.TokenStore
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.AuthRepository
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var authRepository: AuthRepository
    // Menggunakan interface TokenStore agar fleksibel
    private lateinit var tokenStore: TokenStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: started")

        runCatching {
            setContentView(R.layout.login_activity)

            // Inisialisasi Stores
            tokenStore = EncryptedTokenStore(applicationContext)

            // Inisialisasi Repository dengan 3 parameter sesuai diskusi sebelumnya
            authRepository = AuthRepository(
                apiService = RetrofitClient.loginApiService(applicationContext),
                tokenStore = tokenStore
            )

            // Cek sesi aktif sebelum menampilkan UI login
            if (authRepository.hasSession()) {
                navigateToHome()
                return@runCatching // Keluar dari block jika sudah login
            }

            val emailEditText = findViewById<TextInputEditText>(R.id.email_edit_text)
            val passwordEditText = findViewById<TextInputEditText>(R.id.password_edit_text)
            val signInButton = findViewById<MaterialButton>(R.id.sign_in_button)

            signInButton.setOnClickListener {
                val email = emailEditText.text?.toString()?.trim().orEmpty()
                val password = passwordEditText.text?.toString().orEmpty()

                if (email.isBlank() || password.isBlank()) {
                    Toast.makeText(this, getString(R.string.login_validation_error), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                signInButton.isEnabled = false
                lifecycleScope.launch {
                    val result = authRepository.login(email = email, password = password)
                    signInButton.isEnabled = true

                    result.onSuccess {
                        emailEditText.text = null
                        passwordEditText.text = null
                        navigateToHome()
                    }.onFailure { error ->
                        // Perbaikan penanganan error
                        Log.e(TAG, "Login failed", error)
                        Toast.makeText(
                            this@LoginActivity,
                            "Login Gagal: ${error.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.onFailure { error ->
            Log.e(TAG, "onCreate failed", error)
            Toast.makeText(this, "Gagal memuat halaman login", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun navigateToHome() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish() // Pastikan LoginActivity dihancurkan
    }

    companion object {
        private const val TAG = "LoginActivityDebug"
    }
}