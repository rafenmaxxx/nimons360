package com.nimons360.ui.profile

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.textfield.TextInputEditText
import com.nimons360.R
import com.nimons360.data.local.security.EncryptedTokenStore
import com.nimons360.data.model.profile.ProfileData
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.repository.AuthRepository
import com.nimons360.data.repository.ProfileRepository
import com.nimons360.ui.auth.LoginActivity
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.profile_activity) {

    private lateinit var authRepository: AuthRepository
    private lateinit var profileRepository: ProfileRepository
    private lateinit var displayNameText: TextView
    private lateinit var emailText: TextView
    private lateinit var avatarInitialText: TextView
    private lateinit var backButton: ImageButton
    private lateinit var editButton: ImageButton
    private lateinit var signOutButton: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val appContext = requireContext().applicationContext
        authRepository = AuthRepository(
            apiService = RetrofitClient.loginApiService(appContext),
            tokenStore = EncryptedTokenStore(appContext)
        )
        profileRepository = ProfileRepository(
            apiService = RetrofitClient.profileApiService(appContext)
        )

        bindViews(view)
        bindActions()
    }

    override fun onResume() {
        super.onResume()
        fetchProfileFromApi()
    }

    private fun bindViews(root: View) {
        displayNameText = root.findViewById(R.id.profile_display_name)
        emailText = root.findViewById(R.id.profile_email)
        avatarInitialText = root.findViewById(R.id.profile_avatar_initial)
        backButton = root.findViewById(R.id.profile_back_button)
        editButton = root.findViewById(R.id.profile_edit_button)
        signOutButton = root.findViewById(R.id.profile_sign_out_button)
    }

    private fun renderProfile(displayName: String, email: String) {
        displayNameText.text = displayName
        emailText.text = email
        avatarInitialText.text = displayName.firstOrNull()?.uppercase() ?: getString(R.string.home_avatar_initial)
    }

    private fun renderProfile(profile: ProfileData) {
        renderProfile(displayName = profile.fullName, email = profile.email)
    }

    private fun fetchProfileFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            profileRepository.getProfile()
                .onSuccess { profile ->
                    renderProfile(profile)
                }
                .onFailure {
                    Toast.makeText(requireContext(), getString(R.string.profile_load_failed), Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun bindActions() {
        backButton.setOnClickListener {
            activity?.onBackPressedDispatcher?.onBackPressed()
        }

        editButton.setOnClickListener {
            showEditNameBottomSheet()
        }

        signOutButton.setOnClickListener {
            showSignOutDialog()
        }
    }

    private fun showEditNameBottomSheet() {
        val context = requireContext()
        val sheetView = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_edit_name, null)
        val dialog = BottomSheetDialog(context)
        dialog.setContentView(sheetView)

        val nameInput = sheetView.findViewById<TextInputEditText>(R.id.edit_name_input)
        val cancelButton = sheetView.findViewById<Button>(R.id.edit_name_cancel_button)
        val saveButton = sheetView.findViewById<Button>(R.id.edit_name_save_button)

        nameInput?.setText(displayNameText.text)
        nameInput?.setSelection(nameInput.text?.length ?: 0)

        cancelButton?.setOnClickListener {
            dialog.dismiss()
        }

        saveButton?.setOnClickListener {
            val newDisplayName = nameInput?.text?.toString()?.trim().orEmpty()
            if (newDisplayName.isBlank()) {
                Toast.makeText(context, getString(R.string.profile_name_required), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            saveButton.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                profileRepository.updateProfile(fullName = newDisplayName)
                    .onSuccess { profile ->
                        renderProfile(profile)
                        Toast.makeText(context, getString(R.string.profile_name_updated), Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    }
                    .onFailure {
                        Toast.makeText(context, getString(R.string.profile_update_failed), Toast.LENGTH_SHORT).show()
                    }
                saveButton.isEnabled = true
            }
        }

        dialog.show()
    }

    private fun showSignOutDialog() {
        val context = requireContext()
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_sign_out, null)
        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialogView.findViewById<Button>(R.id.sign_out_cancel_button).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<Button>(R.id.sign_out_confirm_button).setOnClickListener {
            authRepository.logout()

            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
            dialog.dismiss()
        }

        dialog.show()
    }
}







