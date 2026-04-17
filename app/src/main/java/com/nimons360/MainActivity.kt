package com.nimons360

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.nimons360.data.local.security.EncryptedTokenStore
import com.nimons360.ui.auth.LoginActivity
import com.nimons360.ui.home.HomeFragment
import com.nimons360.ui.profile.ProfileFragment

class MainActivity : AppCompatActivity(), HomeFragment.Host {

    private lateinit var bottomNavContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: started")

        val hasToken = runCatching {
            !EncryptedTokenStore(applicationContext).getAccessToken().isNullOrBlank()
        }.onFailure { error ->
            Log.e(TAG, "token read failed", error)
        }.getOrDefault(false)

        if (!hasToken) {
            Log.d(TAG, "routing: hasToken=false destination=LoginActivity")
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        Log.d(TAG, "routing: hasToken=true destination=MainFragmentHost")
        setContentView(R.layout.activity_main)
        bindNavigation()

        if (savedInstanceState == null) {
            showHome()
        } else {
            syncBottomNavWithCurrentScreen()
        }

        supportFragmentManager.addOnBackStackChangedListener {
            syncBottomNavWithCurrentScreen()
        }
    }

    private fun bindNavigation() {
        bottomNavContainer = findViewById(R.id.containerMain)

        findViewById<View>(R.id.nav_home).setOnClickListener {
            Log.d(TAG, "nav_home clicked")
            supportFragmentManager.popBackStack()
            showHome()
        }

        findViewById<View>(R.id.nav_families).setOnClickListener {
            Log.d(TAG, "nav_families clicked")
//            TODO
        }

        findViewById<View>(R.id.nav_map).setOnClickListener {
            Log.d(TAG, "nav_map clicked")
//            TODO
        }
    }

    private fun showHome() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.main_fragment_container, HomeFragment())
            .commit()
        setBottomNavVisible(visible = true)
        Log.d(TAG, "showHome: fragment loaded")
    }

    private fun showProfile() {
        if (supportFragmentManager.findFragmentById(R.id.main_fragment_container) is ProfileFragment) {
            return
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.main_fragment_container, ProfileFragment())
            .addToBackStack(PROFILE_BACK_STACK)
            .commit()
        setBottomNavVisible(visible = false)
        Log.d(TAG, "showProfile: fragment loaded")
    }

    override fun onHomeProfileIconClicked() {
        showProfile()
    }

    private fun syncBottomNavWithCurrentScreen() {
        val isProfileOpen = supportFragmentManager.findFragmentById(R.id.main_fragment_container) is ProfileFragment
        setBottomNavVisible(visible = !isProfileOpen)
        Log.d(TAG, "syncBottomNavWithCurrentScreen: isProfileOpen=$isProfileOpen")
    }

    private fun setBottomNavVisible(visible: Boolean) {
        bottomNavContainer.visibility = if (visible) View.VISIBLE else View.GONE
        bottomNavContainer.isEnabled = visible
        for (index in 0 until bottomNavContainer.childCount) {
            bottomNavContainer.getChildAt(index).isEnabled = visible
            bottomNavContainer.getChildAt(index).isClickable = visible
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val PROFILE_BACK_STACK = "profile"
    }
}