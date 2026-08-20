package com.example.runningtracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.google.android.gms.location.LocationServices
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.Marker
import androidx.compose.ui.graphics.Color

@Composable
fun RunScreen(navController: NavController) {
    val runViewModel: RunViewModel = viewModel()

    // Tracking state
    var isTracking by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }

    // Run data
    var distance by remember { mutableStateOf(0) }
    var time by remember { mutableStateOf(0L) }
    var speed by remember { mutableStateOf(0f) }
    var currentLocation by remember { mutableStateOf(LatLng(0.0, 0.0)) }

    // Data for charting
    val distanceList = remember { mutableStateListOf<Float>() }
    val timeList = remember { mutableStateListOf<Float>() }
    val locationPoints = remember { mutableStateListOf<LatLng>() }

    // Map setup
    val mapProperties by remember { mutableStateOf(MapProperties(isMyLocationEnabled = true)) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentLocation, 15f)
    }

    // Context and location provider
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Function to update location and calculate distance
    fun updateLocation() {
        if (ActivityCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val newLatLng = LatLng(location.latitude, location.longitude)

                if (locationPoints.isNotEmpty()) {
                    val lastPoint = locationPoints.last()
                    val results = FloatArray(1)
                    Location.distanceBetween(
                        lastPoint.latitude, lastPoint.longitude,
                        newLatLng.latitude, newLatLng.longitude,
                        results
                    )
                    if (results[0] > 2f) {
                        locationPoints.add(newLatLng)
                        distance += results[0].toInt()
                    }
                } else {
                    locationPoints.add(newLatLng)
                }

                currentLocation = newLatLng
                cameraPositionState.position = CameraPosition.fromLatLngZoom(currentLocation, 15f)
                runViewModel.appendLocation(newLatLng.latitude, newLatLng.longitude)
            }
        }
    }

    // Layout
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Run Tracking", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(16.dp))

        // Start, Pause/Resume, Stop controls
        if (!isTracking) {
            Button(onClick = {
                runViewModel.startRun()
                isTracking = true
                isPaused = false
            }) {
                Text("Start Run")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(onClick = {
                    isPaused = !isPaused
                }) {
                    Text(if (isPaused) "Resume" else "Pause")
                }

                Button(onClick = {
                    runViewModel.stopRun()
                    isTracking = false
                    isPaused = false
                }) {
                    Text("Stop Run")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Display metrics
        val distanceInMiles = distance / 1609.34f
        val speedInMph = speed * 2.23694f

        Text(text = "Distance: ${"%.2f".format(distanceInMiles)} miles")
        Text(text = "Time: $time seconds")
        Text(text = "Avg Speed: ${"%.2f".format(speedInMph)} mph")

        // Live tracking loop
        LaunchedEffect(isTracking) {
            while (isTracking) {
                delay(1000)

                if (!isPaused) {
                    time += 1
                    speed = if (time > 0) distance / time.toFloat() else 0f

                    runViewModel.updateRun(distance, time, speed)

                    distanceList.add(distance.toFloat())
                    timeList.add(time.toFloat())

                    updateLocation()
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Google Map with current location and route polyline
        GoogleMap(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            cameraPositionState = cameraPositionState,
            properties = mapProperties
        ) {
            val markerState = rememberMarkerState(position = currentLocation)
            Marker(
                state = markerState,
                title = "Current Location"
            )

            // 🔵 Polyline to show the path taken
            if (locationPoints.size > 1) {
                Polyline(
                    points = locationPoints,
                    color = Color.Blue,
                    width = 5f
                )
            }
        }
    }
}
