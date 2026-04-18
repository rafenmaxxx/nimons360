package com.nimons360.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import com.nimons360.data.repository.FamilyRepository

import kotlin.math.*
class MapFragment : Fragment() {

    private data class LiveMemberMarker(
        val symbol: Symbol,
        var lastUpdateElapsedMs: Long
    )

    private data class MemberUiInfo(
        val name: String,
        val email: String,
        val battery: String,
        val location: String,
        val network: String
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

    // buat family
    private lateinit var familyRepository: FamilyRepository
    private val currentUserFamilyIds = mutableSetOf<Int>()
    private val memberFamilyIdsCache = mutableMapOf<String, Set<Int>>() // key: email

    // buat tap distance
    private val TAP_RADIUS = 25f

    private fun distance(ax: Float, ay: Float, bx: Float, by: Float): Float {
        // ax/ay = lat/lng titik A, bx/by = lat/lng titik B
        val r = 6371000.0 // meter
        val dLat = Math.toRadians((bx - ax).toDouble())
        val dLng = Math.toRadians((by - ay).toDouble())
        val lat1 = Math.toRadians(ax.toDouble())
        val lat2 = Math.toRadians(bx.toDouble())

        val h = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) *
                sin(dLng / 2) * sin(dLng / 2)

        return (2 * r * asin(sqrt(h))).toFloat()
    }

    private fun findNearestMemberAtTap(tap: LatLng, radius: Float): String? {
        // radiusPx tetap nama lama, tapi sekarang diperlakukan sebagai radius meter
        var nearestUserId: String? = null
        var nearestDist = Float.MAX_VALUE

        memberMarkers.forEach { (userId, live) ->
            val markerLatLng = live.symbol.latLng
            val d = distance(
                tap.latitude.toFloat(),
                tap.longitude.toFloat(),
                markerLatLng.latitude.toFloat(),
                markerLatLng.longitude.toFloat()
            )
            if (d <= radius && d < nearestDist) {
                nearestDist = d
                nearestUserId = userId
            }
        }
        return nearestUserId
    }

    private fun openMemberDetailByUserId(userId: String): Boolean {
        val info = memberInfoByUserId[userId] ?: return false
        showMemberDetail(
            name = info.name,
            email = info.email,
            battery = info.battery,
            location = info.location,
            network = info.network
        )
        return true
    }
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
                bottomBatteryValueText.text = "${status.batteryLevel}%"

                // Location
                val loc = locationProvider.location.value
                if (loc != null) {
                    bottomLocationValueText.text =
                        String.format("%.2f, %.2f", loc.latitude, loc.longitude)
                } else {
                    bottomLocationValueText.text = "-"
                }

                // Network: wajib wifi/mobile
                val network = normalizeInternetStatus(status.internetStatus)
                bottomNetworkValueText.text = "$network"

                delay(1000L)
            }
        }
    }

    private suspend fun refreshCurrentUserFamilyIds() {
        val myFamilies = familyRepository.getMyFamilies().getOrNull().orEmpty()
        currentUserFamilyIds.clear()
        currentUserFamilyIds.addAll(myFamilies.map { it.id }) // sesuaikan jika field bukan `id`
    }

    private suspend fun fetchFamilyIdsForUserByEmail(email: String): Set<Int> {
        val myFamilies = familyRepository.getMyFamilies().getOrNull().orEmpty()
        val result = mutableSetOf<Int>()

        for (family in myFamilies) {
            val detail = familyRepository.getFamilyDetail(family.id).getOrNull() ?: continue
            val exists = detail.members.any { it.email.equals(email, ignoreCase = true) }
            if (exists) result.add(family.id)
        }
        return result
    }

    private fun normalizeEmailKey(email: String): String {
        return email.trim().lowercase()
    }
    private suspend fun shouldShowMemberByFamily(otherUserEmail: String): Boolean {
        if (currentUserFamilyIds.isEmpty()) return false

        val key = normalizeEmailKey(otherUserEmail)
        val otherFamilyIds = memberFamilyIdsCache[key]
            ?: fetchFamilyIdsForUserByEmail(otherUserEmail).also {
                memberFamilyIdsCache[key] = it
            }

        return otherFamilyIds.any { it in currentUserFamilyIds }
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

                    viewLifecycleOwner.lifecycleScope.launch {
                        val email = p.email ?: return@launch
                        val canShow = shouldShowMemberByFamily(email)
                        if (!canShow) return@launch

                        val batteryText = p.batteryLevel?.let { "$it%" } ?: "-"
                        val networkText = p.internetStatus?.ifBlank { "-" } ?: "-"

                        upsertMemberMarker(
                            userId = p.userId,
                            name = p.fullName ?: "Unknown",
                            email = p.email ?: "-",
                            lat = p.latitude,
                            lng = p.longitude,
                            rotation = p.rotation,
                            battery = batteryText,
                            network = networkText
                        )
                    }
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

    private fun registerMarkerInfo(
        symbol: Symbol,
        userId: String,
        name: String,
        email: String,
        battery: String,
        location: String,
        network: String) {
        symbolIdToUserId[symbol.id] = userId
        memberInfoByUserId[userId] = MemberUiInfo(
            name = name,
            email = email,
            battery = battery,
            location = location,
            network = network
        )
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
        familyRepository = FamilyRepository(
            apiService = RetrofitClient.familyApiService(appContext)
        )

        viewLifecycleOwner.lifecycleScope.launch {
            refreshCurrentUserFamilyIds()
        }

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
                        .withIconSize(2.5f)
                        .withIconRotate(0.0f)
                        .withSymbolSortKey(100.0f)
                )

                // dummy mas rafi
                style.addImage("icon-rafi", createStoreMarkerBitmap("Rafi"))
                val symbolOptions = SymbolOptions()
                    .withLatLng(LatLng(-6.89148, 107.61065))
                    .withIconImage("icon-rafi")
                    .withIconSize(1.0f)
                    .withSymbolSortKey(10.0f)

                val symbol = symbolManager?.create(symbolOptions)
                symbol?.let {
                    registerMarkerInfo(
                        symbol = it,
                        userId = "dummy_rafi",
                        name = "Rafi",
                        email = "rafi@dummy.local",
                        battery = "85%",
                        location = "-6.89, 107.61",
                        network = "wifi"
                    )
                }

                symbolManager?.addClickListener { clickedSymbol ->
                    val userId = symbolIdToUserId[clickedSymbol.id] ?: return@addClickListener false
                    openMemberDetailByUserId(userId)
                }

                map.addOnMapClickListener { tapLatLng ->
                    val nearestUserId = findNearestMemberAtTap(tapLatLng, TAP_RADIUS)
                    if (nearestUserId != null) {
                        return@addOnMapClickListener openMemberDetailByUserId(nearestUserId)
                    }
                    false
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
                        .withIconSize(1f)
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
                        .withIconSize(1f)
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
        rotation: Double,
        battery: String = "-",
        network: String = "-"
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
            val location = String.format("%.2f, %.2f", lat, lng)

            val existing = memberMarkers[userId]
            if (existing == null) {
                val symbol = manager.create(
                    SymbolOptions()
                        .withLatLng(LatLng(lat, lng))
                        .withIconImage(iconId)
                        .withIconSize(1.0f)
                        .withSymbolSortKey(10.0f)
                )
                memberMarkers[userId] = LiveMemberMarker(symbol, now)
                registerMarkerInfo(symbol, userId, name, email, battery, location, network)
            } else {
                existing.symbol.latLng = LatLng(lat, lng)
                manager.update(existing.symbol)
                existing.lastUpdateElapsedMs = now
            }

            memberInfoByUserId[userId] = MemberUiInfo(
                name = name,
                email = email,
                battery = battery,
                location = location,
                network = network
            )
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
        val canvasSize = 1000
        val circleDiameter = 120
        val radius = circleDiameter / 2f

        val bitmap = createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = canvasSize / 2f
        val cy = canvasSize / 2f

        val color = getColorForName(name)

        val fillPaint = Paint().apply {
            this.color = color
            isAntiAlias = true
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        val borderPaint = Paint().apply {
            this.color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        canvas.drawCircle(cx, cy, radius - 2f, borderPaint)

        val textPaint = Paint().apply {
            this.color = Color.WHITE
            textSize = 45f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val initial = name.take(1).uppercase()
        val yPos = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initial, cx, yPos, textPaint)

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
        canvas.drawCircle(centerX, centerY, size / 2.5f, outerPaint)

        val bluePaint = Paint().apply {
            color = Color.parseColor("#1565C0")
            isAntiAlias = true
            style = Paint.Style.FILL
        }
        canvas.drawCircle(centerX, centerY, size / 2.85f, bluePaint)

        val personBitmap = BitmapFactory.decodeResource(resources, R.drawable.icon)
        val scaledBitmap = Bitmap.createScaledBitmap(personBitmap, 60, 60, true)

        val bitmapLeft = centerX - scaledBitmap.width / 2f
        val bitmapTop = centerY - scaledBitmap.height / 2f
        canvas.drawBitmap(scaledBitmap, bitmapLeft, bitmapTop, null)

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
            strokeWidth = 2f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(arrowPath, outlinePaint)

        return bitmap
    }
    private fun showMemberDetail(
        name: String,
        email: String,
        battery: String,
        location: String,
        network: String
    ) {
        val bottomSheet = MapMemberDetail.newInstance(
            name = name,
            email = email,
            battery = battery,
            location = location,
            network = network
        )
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