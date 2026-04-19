package com.nimons360

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.nimons360.data.local.security.EncryptedTokenStore
import com.nimons360.ui.auth.LoginActivity
import com.nimons360.ui.families.CreateFamilyFragment
import com.nimons360.ui.families.DetailFamilyFragment
import com.nimons360.ui.families.FamiliesFragment
import com.nimons360.ui.home.HomeFragment
import com.nimons360.ui.map.MapFragment
import com.nimons360.ui.profile.ProfileFragment
import com.nimons360.util.ConnectivityObserver
import com.nimons360.data.provider.DeviceStatusProvider
import com.nimons360.data.provider.LocationProvider
import com.nimons360.data.provider.OrientationProvider
import com.nimons360.data.provider.PresencePublisher
import com.nimons360.data.provider.PresenceSnapshotProvider
import com.nimons360.data.provider.TimeProvider
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.remote.WebSocketManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

// buat websocket
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity(), HomeFragment.Host {

    private lateinit var bottomNavContainer: LinearLayout
    private lateinit var navHomeIconView: ImageView
    private lateinit var navHomeLabelView: TextView
    private lateinit var navFamiliesIconView: ImageView
    private lateinit var navFamiliesLabelView: TextView
    private lateinit var navMapIconView: ImageView
    private lateinit var navMapLabelView: TextView
    private lateinit var mainAddButton: FloatingActionButton
    private lateinit var connectivityObserver: ConnectivityObserver
    private var disconnectedDialog: AlertDialog? = null

    // untuk websocket
    lateinit var locationProvider: LocationProvider
    lateinit var orientationProvider: OrientationProvider
    private lateinit var presencePublisher: PresencePublisher
    private var isPresenceStarted = false

    private val _liveMembersMap = MutableStateFlow<Map<String, CachedMemberPresence>>(emptyMap())
    val liveMembersMap: StateFlow<Map<String, CachedMemberPresence>> = _liveMembersMap.asStateFlow()

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fine || coarse) {
                startRealtimeTracking()
            } else {
                Toast.makeText(this, "Location permission is required for real-time tracking", Toast.LENGTH_LONG).show()
            }
        }

    data class CachedMemberPresence(
        val event: WebSocketManager.Event.MemberUpdated,
        val lastUpdateMs: Long
    )

    private fun hideSystemUI() {
//    nav&status
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hideSystemUI()
        Log.d(TAG, "onCreate: started")
        connectivityObserver = ConnectivityObserver(applicationContext)
        initializeDisconnectedDialog()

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

        // inisialisasi provider untuk websocket
        locationProvider = LocationProvider(applicationContext)
        orientationProvider = OrientationProvider(applicationContext)
        val timeProvider = TimeProvider()
        val deviceStatusProvider = DeviceStatusProvider(applicationContext)

        val snapshotProvider = PresenceSnapshotProvider(
            locationProvider = locationProvider,
            orientationProvider = orientationProvider,
            deviceStatusProvider = deviceStatusProvider,
            timeProvider = timeProvider,
            currentUserNameProvider = { "UserName" }
        )

        val wsManager = WebSocketManager(
            endpoint = "wss://mad.labpro.hmif.dev/ws/live",
            bearerTokenProvider = { RetrofitClient.getAccessToken(applicationContext) ?: "" }
        )

        presencePublisher = PresencePublisher(
            appContext = applicationContext,
            webSocketManager = wsManager,
            presenceSnapshotProvider = snapshotProvider,
            orientationProvider = orientationProvider,
            locationProvider = locationProvider,
            timeProvider = timeProvider
        )

        // 5. Cek izin dan mulai tracking
        requestLocationPermissionIfNeeded()
    }

    private fun requestLocationPermissionIfNeeded() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (fine || coarse) {
            startRealtimeTracking()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    private fun startRealtimeTracking() {
        if (isPresenceStarted) return
        isPresenceStarted = true

        startCachePruner()

        presencePublisher.start(
            scope = lifecycleScope,
            listener = object : PresencePublisher.Listener {
                override fun onConnected() { /* Handle UI if needed */ }
                override fun onDisconnected() { /* Handle UI if needed */ }
                override fun onError(message: String) { /* Handle UI if needed */ }

                override fun onMemberPresenceUpdated(event: WebSocketManager.Event.MemberUpdated) {
                    // Update cache state
                    val p = event.data
                    p.userId.let { userId ->
                        val currentMap = _liveMembersMap.value.toMutableMap()
                        currentMap[userId] = CachedMemberPresence(
                            event = event,
                            lastUpdateMs = android.os.SystemClock.elapsedRealtime()
                        )
                        _liveMembersMap.value = currentMap
                    }
                }
            }
        )
    }

    private fun startCachePruner() {
        lifecycleScope.launch {
            while (isActive) {
                val now = android.os.SystemClock.elapsedRealtime()
                val currentMap = _liveMembersMap.value

                // filter  user yang update terakhirnya kurang dari 5 detik lalu
                val freshMap = currentMap.filterValues { now - it.lastUpdateMs <= 5000L }

                // Update stateflow jika ada user yang offline
                if (freshMap.size != currentMap.size) {
                    _liveMembersMap.value = freshMap
                }
                kotlinx.coroutines.delay(1000L)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connectivityObserver.start { isConnected ->
            runOnUiThread {
                if (isConnected) {
                    dismissDisconnectedDialog()
                } else {
                    showDisconnectedDialog()
                }
            }
        }
    }

    override fun onStop() {
        connectivityObserver.stop()
        dismissDisconnectedDialog()
        super.onStop()
    }

    override fun onDestroy() {
        if (isPresenceStarted) {
            presencePublisher.stop()
        }
        super.onDestroy()
    }

    private fun bindNavigation() {
        bottomNavContainer = findViewById(R.id.containerMain)
        navHomeIconView = findViewById(R.id.nav_home_icon_view)
        navHomeLabelView = findViewById(R.id.nav_home_label_view)
        navFamiliesIconView = findViewById(R.id.nav_families_icon_view)
        navFamiliesLabelView = findViewById(R.id.nav_families_label_view)
        navMapIconView = findViewById(R.id.nav_map_icon_view)
        navMapLabelView = findViewById(R.id.nav_map_label_view)
        mainAddButton = findViewById(R.id.main_add_button)

        mainAddButton.setOnClickListener {
            replaceFragment(CreateFamilyFragment(), addToBackStack = true)
            syncBottomNavWithCurrentScreen()
        }

        findViewById<View>(R.id.nav_home).setOnClickListener {
            Log.d(TAG, "nav_home clicked")
            navigateToRoot(HomeFragment())
        }

        findViewById<View>(R.id.nav_families).setOnClickListener {
            Log.d(TAG, "nav_families clicked")
            navigateToRoot(FamiliesFragment())
        }

        findViewById<View>(R.id.nav_map).setOnClickListener {
            Log.d(TAG, "nav_map clicked")
            navigateToRoot(MapFragment())
        }
    }

    private fun showHome() {
        replaceFragment(HomeFragment(), addToBackStack = false)
        setBottomNavVisible(visible = true)
        setMainAddButtonVisible(visible = true)
        setSelectedTab(Tab.HOME)
        Log.d(TAG, "showHome: fragment loaded")
    }

    private fun navigateToRoot(fragment: Fragment) {
        if (supportFragmentManager.isStateSaved) {
            Log.w(TAG, "navigateToRoot skipped because state is already saved")
            return
        }

        supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        replaceFragment(fragment, addToBackStack = false)
        setBottomNavVisible(visible = true)
        setMainAddButtonVisible(visible = fragment is HomeFragment || fragment is FamiliesFragment)

        when (fragment) {
            is FamiliesFragment -> setSelectedTab(Tab.FAMILIES)
            is MapFragment -> setSelectedTab(Tab.MAP)
            else -> setSelectedTab(Tab.HOME)
        }
    }

    private fun showProfile() {
        if (supportFragmentManager.findFragmentById(R.id.main_fragment_container) is ProfileFragment) {
            return
        }

        replaceFragment(ProfileFragment(), addToBackStack = true, backStackTag = PROFILE_BACK_STACK)
        setBottomNavVisible(visible = false)
        setMainAddButtonVisible(visible = false)
        Log.d(TAG, "showProfile: fragment loaded")
    }

    fun replaceFragment(fragment: Fragment, addToBackStack: Boolean, backStackTag: String? = null) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.main_fragment_container, fragment)

        if (addToBackStack) {
            transaction.addToBackStack(backStackTag)
        }

        transaction.commit()
    }

    override fun onHomeProfileIconClicked() {
        Log.d(TAG, "onHomeProfileIconClicked received")
        showProfile()
    }

    override fun onHomeFamilySelected(familyId: Int) {
        replaceFragment(DetailFamilyFragment.newInstance(familyId), addToBackStack = true)
        syncBottomNavWithCurrentScreen()
    }

    private fun syncBottomNavWithCurrentScreen() {
        val current = supportFragmentManager.findFragmentById(R.id.main_fragment_container)
        setBottomNavVisible(visible = shouldShowBottomNav(current))
        setMainAddButtonVisible(visible = shouldShowMainAddButton(current))

        if (shouldShowBottomNav(current)) {
            when (current) {
                is FamiliesFragment -> setSelectedTab(Tab.FAMILIES)
                is MapFragment -> setSelectedTab(Tab.MAP)
                else -> setSelectedTab(Tab.HOME)
            }
        }

        Log.d(TAG, "syncBottomNavWithCurrentScreen: current=${current?.javaClass?.simpleName}")
    }

    private fun shouldShowBottomNav(current: Fragment?): Boolean {
        return current !is ProfileFragment &&
            current !is CreateFamilyFragment &&
            current !is DetailFamilyFragment
    }

    private fun shouldShowMainAddButton(current: Fragment?): Boolean {
        return current is HomeFragment || current is FamiliesFragment
    }

    private fun setSelectedTab(tab: Tab) {
        val selectedBg = getDrawable(R.drawable.home_tab_selected_bg)
        val selectedColor = getColor(R.color.teks_hitam)
        val unselectedColor = getColor(R.color.teks_hitam_agak_abu)

        navHomeIconView.background = if (tab == Tab.HOME) selectedBg else null
        navFamiliesIconView.background = if (tab == Tab.FAMILIES) selectedBg else null
        navMapIconView.background = if (tab == Tab.MAP) selectedBg else null

        navHomeIconView.setImageResource(if (tab == Tab.HOME) R.drawable.homeiconcolored else R.drawable.homeicon)
        navFamiliesIconView.setImageResource(if (tab == Tab.FAMILIES) R.drawable.familiesiconcolored else R.drawable.familiesicon)
        navMapIconView.setImageResource(if (tab == Tab.MAP) R.drawable.mapiconcolored else R.drawable.mapicon)

        navHomeLabelView.setTextColor(if (tab == Tab.HOME) selectedColor else unselectedColor)
        navFamiliesLabelView.setTextColor(if (tab == Tab.FAMILIES) selectedColor else unselectedColor)
        navMapLabelView.setTextColor(if (tab == Tab.MAP) selectedColor else unselectedColor)

        navHomeLabelView.setTypeface(null, if (tab == Tab.HOME) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        navFamiliesLabelView.setTypeface(null, if (tab == Tab.FAMILIES) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        navMapLabelView.setTypeface(null, if (tab == Tab.MAP) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
    }

    private fun setBottomNavVisible(visible: Boolean) {
        bottomNavContainer.visibility = if (visible) View.VISIBLE else View.GONE
        bottomNavContainer.isEnabled = visible
        for (index in 0 until bottomNavContainer.childCount) {
            bottomNavContainer.getChildAt(index).isEnabled = visible
            bottomNavContainer.getChildAt(index).isClickable = visible
        }
    }

    private fun setMainAddButtonVisible(visible: Boolean) {
        mainAddButton.visibility = if (visible) View.VISIBLE else View.GONE
        mainAddButton.isEnabled = visible
        mainAddButton.isClickable = visible
    }

    private fun showDisconnectedDialog() {
        if (isFinishing || isDestroyed) return
        val dialog = disconnectedDialog ?: return
        if (dialog.isShowing) return
        dialog.show()
    }

    private fun dismissDisconnectedDialog() {
        disconnectedDialog?.dismiss()
    }

    private fun initializeDisconnectedDialog() {
        if (disconnectedDialog != null) return
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_disconnected, null)
        disconnectedDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()
            .also { dialog ->
                dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val PROFILE_BACK_STACK = "profile"
    }

    private enum class Tab {
        HOME,
        FAMILIES,
        MAP
    }
}