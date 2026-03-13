package com.medievalgps

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.medievalgps.api.ClaudeService
import com.medievalgps.api.NominatimService
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class LocationResult(
    val latitude: Double,
    val longitude: Double,
    val modernName: String,
    val medievalName: String,
    val medievalContext: String
)

sealed class UiState {
    object Idle : UiState()
    data class Loading(val message: String) : UiState()
    data class Success(val result: LocationResult) : UiState()
    data class Error(val message: String) : UiState()
}

class MedievalGpsViewModel : ViewModel() {

    private val _uiState = MutableLiveData<UiState>(UiState.Idle)
    val uiState: LiveData<UiState> = _uiState

    fun fetchLocation(context: Context) {
        viewModelScope.launch {
            try {
                _uiState.value = UiState.Loading(context.getString(R.string.status_getting_location))

                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                val cancellationToken = CancellationTokenSource()

                @Suppress("MissingPermission")
                val location = fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationToken.token
                ).await()

                if (location == null) {
                    _uiState.value = UiState.Error(context.getString(R.string.error_location_not_found))
                    return@launch
                }

                _uiState.value = UiState.Loading(context.getString(R.string.status_identifying_location))

                val nominatimResult = NominatimService.reverseGeocode(location.latitude, location.longitude)
                if (nominatimResult == null) {
                    _uiState.value = UiState.Error(context.getString(R.string.error_geocoding_failed))
                    return@launch
                }

                _uiState.value = UiState.Loading(context.getString(R.string.status_consulting_archives))

                val apiKey = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_API_KEY, "") ?: ""

                if (apiKey.isBlank()) {
                    _uiState.value = UiState.Error(context.getString(R.string.error_no_api_key))
                    return@launch
                }

                val medievalResult = ClaudeService.getMedievalName(
                    apiKey = apiKey,
                    neighbourhood = nominatimResult.neighbourhood,
                    suburb = nominatimResult.suburb,
                    city = nominatimResult.city,
                    county = nominatimResult.county,
                    country = nominatimResult.country,
                    latitude = location.latitude,
                    longitude = location.longitude
                )

                if (medievalResult == null) {
                    _uiState.value = UiState.Error(context.getString(R.string.error_medieval_lookup_failed))
                    return@launch
                }

                _uiState.value = UiState.Success(
                    LocationResult(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        modernName = nominatimResult.displayName,
                        medievalName = medievalResult.medievalName,
                        medievalContext = medievalResult.context
                    )
                )
            } catch (e: SecurityException) {
                _uiState.value = UiState.Error(context.getString(R.string.error_permission_denied))
            } catch (e: Exception) {
                _uiState.value = UiState.Error(
                    context.getString(R.string.error_generic, e.message ?: "Unknown error")
                )
            }
        }
    }

    companion object {
        const val PREFS_NAME = "medievalgps"
        const val KEY_API_KEY = "claude_api_key"
    }
}
