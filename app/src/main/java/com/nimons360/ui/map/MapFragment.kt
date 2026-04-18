package com.nimons360.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Bitmap.createBitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.nimons360.R
import com.nimons360.data.provider.DeviceStatusProvider
import com.nimons360.data.provider.LocationProvider
import com.nimons360.data.provider.OrientationProvider
import com.nimons360.data.provider.PresencePublisher
import com.nimons360.data.provider.PresenceSnapshotProvider
import com.nimons360.data.provider.TimeProvider
import com.nimons360.data.remote.RetrofitClient
import com.nimons360.data.remote.WebSocketManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.plugins.annotation.Symbol
import org.maplibre.android.plugins.annotation.SymbolManager
import org.maplibre.android.plugins.annotation.SymbolOptions

import com.nimons360.data.model.profile.ProfileData
import com.nimons360.data.repository.ProfileRepository

class MapFragment : Fragment() {

    private data class LiveMemberMarker(
        val symbol: Symbol,
        var lastUpdateElapsedMs: Long
    )

    private data class MemberUiInfo(
        val name: String,
        val email: String
    )

    private lateinit var mapView: MapView
    private var mapLibreMap: MapLibreMap? = null
    private var symbolManager: SymbolManager? = null
    private lateinit var presencePublisher: PresencePublisher

    private val memberMarkers = mutableMapOf<String, LiveMemberMarker>()
    private val memberInfoByUserId = mutableMapOf<String, MemberUiInfo>()
    private val symbolIdToUserId = mutableMapOf<Long, String>()
    private var pruneJob: Job? = null
    private var isPresenceStarted = false

    private var currentUserSymbol: Symbol? = null
    private var currentUserHeadingSymbol: Symbol? = null
    private var currentUserLastLocation: LatLng? = null
    private var hasCenteredOnCurrentUser = false

    private var currentUserLocationJob: Job? = null
    private var currentUserOrientationJob: Job? = null

    private lateinit var locationProvider: LocationProvider
    private lateinit var orientationProvider: OrientationProvider

    private lateinit var profileRepository: ProfileRepository
    private lateinit var bottomUserNameText: TextView
    private lateinit var bottomUserEmailText: TextView

    private lateinit var bottomAvatarInitialText: TextView
    private lateinit var bottomBatteryValueText: TextView
    private lateinit var bottomLocationValueText: TextView
    private lateinit var bottomNetworkValueText: TextView
    private var bottomInfoJob: Job? = null

    private fun bindBottomViews(root: View) {
        bottomUserNameText = root.findViewById(R.id.bottom_user_name)
        bottomUserEmailText = root.findViewById(R.id.bottom_user_email)
        bottomAvatarInitialText = root.findViewById(R.id.bottom_avatar_initial)
        bottomBatteryValueText = root.findViewById(R.id.bottom_battery_value)
        bottomLocationValueText = root.findViewById(R.id.bottom_location_value)
        bottomNetworkValueText = root.findViewById(R.id.bottom_network_value)
    }

    private fun renderProfile(profile: ProfileData) {
        bottomUserNameText.text = profile.fullName
        bottomUserEmailText.text = profile.email

        val displayName = profile.fullName.trim()
        val initial = displayName.firstOrNull()?.uppercase() ?: "U"
        bottomAvatarInitialText.text = initial

        // Optional: warna avatar konsisten dari nama
        val color = getColorForName(displayName)
        bottomAvatarInitialText.background?.mutate()?.setTint(color)
    }
    private fun fetchProfileFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            profileRepository.getProfile()
                .onSuccess { profile ->
                    renderProfile(profile)
                }
                .onFailure {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.profile_load_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    private fun normalizeInternetStatus(status: String): String {
        return when (status.lowercase()) {
            "wifi" -> "wifi"
            "mobile" -> "mobile"
            else -> "mobile"
        }
    }

    private fun startBottomInfoUpdates(deviceStatusProvider: DeviceStatusProvider) {
        bottomInfoJob?.cancel()
        bottomInfoJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                val status = deviceStatusProvider.snapshot()

                // Battery
                bottomBatteryValueText.text = "🔋 ${status.batteryLevel}%"

                // Location
                val loc = locationProvider.location.value
                if (loc != null) {
                    bottomLocationValueText.text =
                        String.format("📍 %.2f, %.2f", loc.latitude, loc.longitude)
                } else {
                    bottomLocationValueText.text = "-"
                }

                // Network: wajib wifi/mobile
                val network = normalizeInternetStatus(status.internetStatus)
                bottomNetworkValueText.text = "🌐 $network"

                delay(1000L)
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    private fun requestLocationPermissionIfNeeded() {
        if (hasLocationPermission()) {
            startPresenceIfNeeded()
            startCurrentUserTrackingIfNeeded()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun startPresenceIfNeeded() {
        if (isPresenceStarted) return
        isPresenceStarted = true

        presencePublisher.start(
            scope = viewLifecycleOwner.lifecycleScope,
            listener = object : PresencePublisher.Listener {
                override fun onConnected() {
                    startOfflinePruner()
                }

                override fun onDisconnected() {
                    if (isAdded) {
                        Toast.makeText(
                            requireContext(),
                            "Koneksi realtime terputus, mencoba reconnect...",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onError(message: String) {
                    if (isAdded) {
                        Toast.makeText(
                            requireContext(),
                            "Realtime error: $message",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onMemberPresenceUpdated(event: WebSocketManager.Event.MemberUpdated) {
                    val p = event.data
                    upsertMemberMarker(
                        userId = p.userId,
                        name = p.fullName ?: "Unknown",
                        email = p.email ?: "-",
                        lat = p.latitude,
                        lng = p.longitude,
                        rotation = p.rotation
                    )
                }
            }
        )
    }

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fine || coarse) {
                startPresenceIfNeeded()
                startCurrentUserTrackingIfNeeded()
            } else {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Izin lokasi ditolak. Realtime lokasi tidak bisa dikirim.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(requireContext())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.map_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val appContext = requireContext().applicationContext
        profileRepository = ProfileRepository(
            apiService = RetrofitClient.profileApiService(appContext)
        )

        bindBottomViews(view)
        fetchProfileFromApi()

        val timeProvider = TimeProvider()
        locationProvider = LocationProvider(requireContext())
        orientationProvider = OrientationProvider(requireContext())
        val deviceStatusProvider = DeviceStatusProvider(requireContext())

        startBottomInfoUpdates(deviceStatusProvider)

        val snapshotProvider = PresenceSnapshotProvider(
            locationProvider = locationProvider,
            orientationProvider = orientationProvider,
            deviceStatusProvider = deviceStatusProvider,
            timeProvider = timeProvider,
            currentUserNameProvider = { "Current User Name" }
        )

        val wsManager = WebSocketManager(
            endpoint = "wss://mad.labpro.hmif.dev/ws/live",
            bearerTokenProvider = { RetrofitClient.getAccessToken(requireContext()) ?: "" }
        )

        presencePublisher = PresencePublisher(
            appContext = requireContext().applicationContext,
            webSocketManager = wsManager,
            presenceSnapshotProvider = snapshotProvider,
            orientationProvider = orientationProvider,
            locationProvider = locationProvider,
            timeProvider = timeProvider
        )

        mapView = view.findViewById(R.id.mapView)
        mapView.onCreate(savedInstanceState)

        mapView.getMapAsync { map ->
            mapLibreMap = map

            val apiKey = "ClcFMcNEVbjv2x7EFAYL"
            val styleUrl = "https://api.maptiler.com/maps/streets-v2/style.json?key=$apiKey"

            map.setStyle(styleUrl) { style ->

                symbolManager = SymbolManager(mapView, map, style).apply {
                    iconAllowOverlap = true
                    textAllowOverlap = true
                }

                // Current user icons
                style.addImage("icon-current-user-body", createCurrentUserBodyBitmap())
                style.addImage("icon-current-user-arrow", createCurrentUserArrowBitmap())

                // Placeholder current user body
                val initialLocation = LatLng(-6.89148, 107.61065)
                currentUserSymbol = symbolManager?.create(
                    SymbolOptions()
                        .withLatLng(initialLocation)
                        .withIconImage("icon-current-user-body")
                        .withIconSize(1.0f)
                        .withSymbolSortKey(101.0f)
                )

                // Placeholder current user arrow (independent symbol)
                currentUserHeadingSymbol = symbolManager?.create(
                    SymbolOptions()
                        .withLatLng(initialLocation)
                        .withIconImage("icon-current-user-arrow")
                        .withIconSize(3.0f)
                        .withIconRotate(0.0f)
                        .withSymbolSortKey(100.0f)
                )


                val symbolOptions = SymbolOptions()
                    .withLatLng(LatLng(-6.89148, 107.61065))
                    .withIconImage("icon-rafi")
                    .withIconSize(1.0f)
                    .withSymbolSortKey(10.0f)

                val symbol = symbolManager?.create(symbolOptions)

                symbolManager?.addClickListener { clickedSymbol ->
                    val userId = symbolIdToUserId[clickedSymbol.id]
                    val info = userId?.let { memberInfoByUserId[it] }


                    if (info != null) {
                        showMemberDetail(info.name, info.email)
                        true
                    } else {
                        false
                    }
                }

                map.addOnMapClickListener {
                    val userLocation = currentUserLastLocation
                    if (userLocation != null) {
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 17.0))
                    }
                    true
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
        requestLocationPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        startCurrentUserTrackingIfNeeded()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onStop() {
        stopOfflinePruner()
        stopCurrentUserTracking()

        bottomInfoJob?.cancel()
        bottomInfoJob = null

        if (isPresenceStarted) {
            presencePublisher.stop()
            isPresenceStarted = false
        }
        mapView.onStop()
        super.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroyView() {
        stopCurrentUserTracking()
        mapView.onDestroy()
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }

    private fun startCurrentUserTrackingIfNeeded() {
        if (!hasLocationPermission()) return
        if (currentUserLocationJob?.isActive == true) return
        if (currentUserOrientationJob?.isActive == true) return


        currentUserLocationJob = viewLifecycleOwner.lifecycleScope.launch {
            locationProvider.location.collect { location ->
                if (location != null) {
                    val latLng = LatLng(location.latitude, location.longitude)
                    currentUserLastLocation = latLng
                    updateCurrentUserMarker(latLng)
                }
            }
        }

        currentUserOrientationJob = viewLifecycleOwner.lifecycleScope.launch {
            orientationProvider.headingDeg.collect { heading ->
                updateCurrentUserMarker(currentUserLastLocation, heading)
            }
        }
    }

    private fun stopCurrentUserTracking() {
        currentUserLocationJob?.cancel()
        currentUserLocationJob = null

        currentUserOrientationJob?.cancel()
        currentUserOrientationJob = null
    }

    private fun updateCurrentUserMarker(
        latLng: LatLng?,
        heading: Double? = null
    ) {
        val map = mapLibreMap ?: run {
            return
        }
        val manager = symbolManager ?: run {
            return
        }

        val currentLatLng = latLng ?: currentUserLastLocation ?: return
        val rotation = heading ?: orientationProvider.headingDeg.value

        map.getStyle { style ->
            if (style.getImage("icon-current-user-body") == null) {
                style.addImage("icon-current-user-body", createCurrentUserBodyBitmap())
            }
            if (style.getImage("icon-current-user-arrow") == null) {
                style.addImage("icon-current-user-arrow", createCurrentUserArrowBitmap())
            }

            if (currentUserSymbol == null) {
                currentUserSymbol = manager.create(
                    SymbolOptions()
                        .withLatLng(currentLatLng)
                        .withIconImage("icon-current-user-body")
                        .withIconSize(1.0f)
                        .withSymbolSortKey(100.0f)
                )
            } else {
                currentUserSymbol?.latLng = currentLatLng
                currentUserSymbol?.let { manager.update(it) }
            }

            if (currentUserHeadingSymbol == null) {
                currentUserHeadingSymbol = manager.create(
                    SymbolOptions()
                        .withLatLng(currentLatLng)
                        .withIconImage("icon-current-user-arrow")
                        .withIconSize(1.0f)
                        .withIconRotate(rotation.toFloat())
                        .withSymbolSortKey(101.0f)
                )
            } else {
                currentUserHeadingSymbol?.latLng = currentLatLng
                currentUserHeadingSymbol?.iconRotate = rotation.toFloat()
                currentUserHeadingSymbol?.let { manager.update(it) }
            }

            if (!hasCenteredOnCurrentUser) {
                hasCenteredOnCurrentUser = true
                map.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(currentLatLng, 17.0)
                )
            }

        }
    }

    private fun ensureMemberIcon(style: Style, userId: String, name: String): String {
        val iconId = "member-$userId"
        if (style.getImage(iconId) == null) {
            style.addImage(iconId, createStoreMarkerBitmap(name))
        }
        return iconId
    }

    private fun upsertMemberMarker(
        userId: String,
        name: String,
        email: String,
        lat: Double,
        lng: Double,
        rotation: Double
    ) {


        val map = mapLibreMap ?: run {
            Log.w(TAG, "mapLibreMap is null")
            return
        }
        val manager = symbolManager ?: run {
            Log.w(TAG, "symbolManager is null")
            return
        }

        map.getStyle { style ->
            val iconId = ensureMemberIcon(style, userId, name)
            val now = SystemClock.elapsedRealtime()

            val existing = memberMarkers[userId]
            if (existing == null) {
                val symbol = manager.create(
                    SymbolOptions()
                        .withLatLng(LatLng(lat, lng))
                        .withIconImage(iconId)
                        .withIconSize(1.0f)
                        .withIconRotate(rotation.toFloat())
                        .withSymbolSortKey(10.0f)
                )
                memberMarkers[userId] = LiveMemberMarker(symbol, now)
                symbolIdToUserId[symbol.id] = userId
            } else {
                existing.symbol.latLng = LatLng(lat, lng)
                existing.symbol.iconRotate = rotation.toFloat()
                manager.update(existing.symbol)
                existing.lastUpdateElapsedMs = now
            }

            memberInfoByUserId[userId] = MemberUiInfo(name, email)
        }
    }

    private fun startOfflinePruner() {
        pruneJob?.cancel()
        pruneJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                removeOfflineMembers()
                delay(1_000L)
            }
        }
    }

    private fun stopOfflinePruner() {
        pruneJob?.cancel()
        pruneJob = null
    }

    private fun removeOfflineMembers() {
        val manager = symbolManager ?: return
        val now = SystemClock.elapsedRealtime()

        val staleUserIds = memberMarkers
            .filterValues { now - it.lastUpdateElapsedMs > 5_000L }
            .keys
            .toList()

        if (staleUserIds.isNotEmpty()) {
            Log.d(TAG, "Removing stale members: $staleUserIds")
        }

        staleUserIds.forEach { userId ->
            memberMarkers.remove(userId)?.let { marker ->
                manager.delete(marker.symbol)
                symbolIdToUserId.remove(marker.symbol.id)
            }
            memberInfoByUserId.remove(userId)
        }
    }

    private fun createStoreMarkerBitmap(name: String): Bitmap {
        val size = 100
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val color = getColorForName(name)

        val paint = Paint().apply {
            this.color = color
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

        val borderPaint = Paint().apply {
            this.color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 2, borderPaint)

        val textPaint = Paint().apply {
            this.color = Color.WHITE
            textSize = 45f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val initial = name.take(1).uppercase()
        val xPos = canvas.width / 2f
        val yPos = (canvas.height / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initial, xPos, yPos, textPaint)

        return bitmap
    }

    private fun createCurrentUserBodyBitmap(): Bitmap {
        val size = 160
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val centerX = size / 2f
        val centerY = size / 2f

        val outerPaint = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        canvas.drawCircle(centerX, centerY, size / 2.15f, outerPaint)

        val bluePaint = Paint().apply {
            color = Color.parseColor("#1565C0")
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        canvas.drawCircle(centerX, centerY, size / 2.85f, bluePaint)

        val personPaint = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        canvas.drawCircle(centerX, centerY - 14f, 14f, personPaint)

        val bodyPath = Path().apply {
            moveTo(centerX, centerY + 8f)
            lineTo(centerX - 18f, centerY + 34f)
            lineTo(centerX + 18f, centerY + 34f)
            close()
        }
        canvas.drawPath(bodyPath, personPaint)

        return bitmap
    }

    private fun createCurrentUserArrowBitmap(): Bitmap {
        val size = 1200
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val centerX = size / 2f
        val centerY = size / 2f

        // badan panah panjang ke atas
        val arrowPaint = Paint().apply {
            color = Color.parseColor("#1565C0")
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        val arrowPath = Path().apply {
            // ujung atas
            moveTo(centerX, centerY - 40f)
            // sisi kiri kepala panah
            lineTo(centerX - 16f, centerY - 10f)
            lineTo(centerX - 6f, centerY - 10f)
            // batang kiri
            lineTo(centerX - 6f, centerY + 18f)
            // batang kanan
            lineTo(centerX + 6f, centerY + 18f)
            lineTo(centerX + 6f, centerY - 10f)
            // sisi kanan kepala panah
            lineTo(centerX + 16f, centerY - 10f)
            close()
        }
        canvas.drawPath(arrowPath, arrowPaint)

        // outline putih
        val outlinePaint = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 4f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(arrowPath, outlinePaint)

        return bitmap
    }

    private fun showMemberDetail(name: String, email: String) {
        val bottomSheet = MapMemberDetail.newInstance(name, email)
        bottomSheet.show(parentFragmentManager, "MemberDetail")
    }

    fun getColorForName(name: String): Int {
        val colors = listOf(
            "#F44336", "#E91E63", "#9C27B0", "#673AB7",
            "#3F51B5", "#2196F3", "#03A9F4", "#00BCD4",
            "#009688", "#4CAF50", "#8BC34A", "#CDDC39"
        )

        val hash = name.hashCode()
        val colorIndex = Math.floorMod(hash, colors.size)
        return colors[colorIndex].toColorInt()
    }

    companion object {
        private const val TAG = "MapFragment"
    }
}