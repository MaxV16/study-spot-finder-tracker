package org.setu.studyspotfinder.ui.picker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import org.setu.studyspotfinder.R
import org.setu.studyspotfinder.databinding.ActivityLocationPickerBinding
import java.util.Locale

// the picker screen. the user taps anywhere on the map (or drags the pin) and we hand the
// lat/lng back to the form, so a spot can be anywhere and not just where the phone is.
class LocationPickerActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityLocationPickerBinding
    private var map: GoogleMap? = null

    // where the pin is right now, null until the map is ready
    private var picked: LatLng? = null

    // the pin itself, moved instead of removed and re-added
    private var pin: Marker? = null

    // dublin as the starting point if the form had no usable coordinates
    private val fallback = LatLng(53.3498, -6.2603)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLocationPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.coordsText.text = getString(R.string.pick_location_hint)
        binding.useThisLocationButton.setOnClickListener { returnResult() }

        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.pickMapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        googleMap.uiSettings.isCompassEnabled = true

        // start where the map came from, if the form passed coordinates in
        val startLat = intent.getDoubleExtra("lat", Double.NaN)
        val startLng = intent.getDoubleExtra("lng", Double.NaN)
        val start = if (startLat.isFinite() && startLng.isFinite()) {
            LatLng(startLat, startLng)
        } else {
            fallback
        }

        movePin(start)
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(start, 15f))

        // tapping anywhere moves the pin there, so no dragging needed if tapping is easier
        googleMap.setOnMapClickListener { latLng -> movePin(latLng) }

        // dragging the pin works too, it updates the coordinates as you let go
        googleMap.setOnMarkerDragListener(object : GoogleMap.OnMarkerDragListener {
            override fun onMarkerDragStart(marker: Marker) {}
            override fun onMarkerDrag(marker: Marker) {}
            override fun onMarkerDragEnd(marker: Marker) {
                picked = marker.position
                showCoords(marker.position)
            }
        })
    }

    // drops the pin if there isnt one, otherwise just moves it
    private fun movePin(latLng: LatLng) {
        picked = latLng

        val marker = pin
        if (marker == null) {
            pin = map?.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .draggable(true)
                    .title(getString(R.string.pick_location_title))
            )
        } else {
            marker.position = latLng
        }

        showCoords(latLng)
    }

    private fun showCoords(latLng: LatLng) {
        binding.coordsText.text = String.format(
            Locale.US,
            "Lat %.6f, Lng %.6f",
            latLng.latitude,
            latLng.longitude
        )
    }

    // hands the pin position back to AddEditActivity
    private fun returnResult() {
        val latLng = picked ?: return

        val data = Intent()
            .putExtra("lat", latLng.latitude)
            .putExtra("lng", latLng.longitude)
        setResult(Activity.RESULT_OK, data)
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
