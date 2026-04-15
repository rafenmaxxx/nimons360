package com.nimons360.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.nimons360.R
import com.nimons360.data.local.security.EncryptedTokenStore
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.AuthRepository
import com.nimons360.ui.home.HomeActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.login_activity)

        val tokenStore = EncryptedTokenStore(applicationContext)
        authRepository = AuthRepository(
            apiService = RetrofitClient.loginApiService(applicationContext),
            tokenStore = tokenStore
        )

        if (authRepository.hasSession()) {
            navigateToHome()
            return
        }

        val emailEditText = findViewById<TextInputEditText>(R.id.email_edit_text)
        val passwordEditText = findViewById<TextInputEditText>(R.id.password_edit_text)
        val signInButton = findViewById<MaterialButton>(R.id.sign_in_button)

        signInButton.setOnClickListener {
            val email = emailEditText.text?.toString()?.trim().orEmpty()
            val password = passwordEditText.text?.toString().orEmpty()

            if (email.isBlank() || password.isBlank()) {
                Toast.makeText(this, getString(R.string.login_validation_error), Toast.LENGTH_SHORT)
                    .show()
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
                }.onFailure {
                    Toast.makeText(
                        this@LoginActivity,
                        getString(R.string.login_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
    }
}