package com.nimons360.ui.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.plugins.annotation.SymbolManager
import org.maplibre.android.plugins.annotation.SymbolOptions

import android.graphics.Bitmap.createBitmap

import android.graphics.*
import androidx.core.graphics.toColorInt
import com.nimons360.R

class MapFragment : Fragment() {

    private lateinit var mapView: MapView
    private var mapLibreMap: MapLibreMap? = null
    private var symbolManager: SymbolManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // inisialisasi MapLibre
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

        mapView = view.findViewById(R.id.mapView)
        mapView.onCreate(savedInstanceState)

        view.findViewById<View>(R.id.dummyMarker).setOnClickListener {
            showMemberDetail("Rafi Naufal", "rafi.naufal@example.com")
        }

        mapView.getMapAsync { map ->
            this.mapLibreMap = map

            val apiKey = "ClcFMcNEVbjv2x7EFAYL"
            val styleUrl = "https://api.maptiler.com/maps/streets-v2/style.json?key=$apiKey"

            map.setStyle(styleUrl) { style ->

                symbolManager = SymbolManager(mapView, map, style)
                symbolManager?.iconAllowOverlap = true
                symbolManager?.textAllowOverlap = true


                val userBitmap = createStoreMarkerBitmap("Rafi Naufal")
                style.addImage("icon-rafi", userBitmap)

                val symbolOptions = SymbolOptions()
                    .withLatLng(LatLng(-6.89148, 107.61065))
                    .withIconImage("icon-rafi") // Merujuk ke ID di style.addImage
                    .withIconSize(1.0f)
                    .withSymbolSortKey(10.0f)
                symbolManager?.create(symbolOptions)
                symbolManager?.addClickListener { symbol ->
                    showMemberDetail("Rafi Naufal", "rafi.naufal@example.com")
                    true
                }


                // Lokasi Ganesha ITB
                val itbLocation = LatLng(-6.89148, 107.61065)
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(itbLocation, 16.0))

            }
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroyView() {
        mapView.onDestroy()
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }

    private fun createStoreMarkerBitmap(name: String): Bitmap {
        val size = 100 // Ukuran marker dalam pixel
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Ambil warna berdasarkan nama (gunakan logika hash yang sama)
        val color = getColorForName(name)

        // 2. Gambar Lingkaran Background
        val paint = Paint().apply {
            this.color = color
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

        // 3. Gambar Border Putih (Opsional agar lebih cantik)
        val borderPaint = Paint().apply {
            this.color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        canvas.drawCircle(size / 2f, size / 2f, (size / 2f) - 2, borderPaint)

        // 4. Gambar Inisial Huruf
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
        val colorIndex = hash % colors.size
        return colors[colorIndex].toColorInt()
    }
}