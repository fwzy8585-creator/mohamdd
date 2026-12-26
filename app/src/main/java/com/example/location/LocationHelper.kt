package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.domain.CalculationMethod
import com.example.domain.CityPresets
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val displayName: String,
    val countryName: String,
    val recommendedMethod: CalculationMethod
)

sealed class LocationResult {
    data class Success(val location: ResolvedLocation) : LocationResult()
    data class Error(val arabicMessage: String) : LocationResult()
}

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): LocationResult = withContext(Dispatchers.IO) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val loc = getBestLocation(client)
                ?: return@withContext LocationResult.Error("تعذر تحديد الموقع الآن، تأكد من تفعيل خدمة الموقع (GPS) أو اختر مدينتك يدوياً.")

            val (cityName, countryName, countryCode) = reverseGeocodeArabic(context, loc.latitude, loc.longitude)
            val fallbackCity = CityPresets.findNearest(loc.latitude, loc.longitude)
            val resolvedName = cityName.ifBlank { fallbackCity.arabicName }
            val resolvedCountry = countryName.ifBlank { fallbackCity.countryArabic }
            val recommended = if (!countryCode.isNullOrBlank()) {
                CalculationMethod.recommendedForCountry(countryCode)
            } else {
                CalculationMethod.recommendedForArabicCountry(resolvedCountry)
            }

            LocationResult.Success(
                ResolvedLocation(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    displayName = resolvedName,
                    countryName = resolvedCountry,
                    recommendedMethod = recommended
                )
            )
        } catch (_: SecurityException) {
            LocationResult.Error("لم يتم منح إذن الوصول للموقع الجغرافي.")
        } catch (_: Exception) {
            LocationResult.Error("حدث خطأ أثناء قراءة الموقع الجغرافي. يمكنك اختيار مدينتك من القائمة.")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestLocation(client: com.google.android.gms.location.FusedLocationProviderClient): android.location.Location? {
        val current = suspendCancellableCoroutine<android.location.Location?> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
        if (current != null) return current

        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    private fun reverseGeocodeArabic(
        context: Context,
        lat: Double,
        lon: Double
    ): Triple<String, String, String?> {
        return try {
            val geocoder = Geocoder(context, Locale("ar"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var out = Triple("", "", null as String?)
                val lock = Object()
                synchronized(lock) {
                    var done = false
                    geocoder.getFromLocation(lat, lon, 1) { list ->
                        val addr = list.firstOrNull()
                        if (addr != null) {
                            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea.orEmpty()
                            out = Triple(city, addr.countryName.orEmpty(), addr.countryCode)
                        }
                        synchronized(lock) {
                            done = true
                            lock.notifyAll()
                        }
                    }
                    if (!done) lock.wait(3000L)
                }
                out
            } else {
                @Suppress("DEPRECATION")
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                if (addr != null) {
                    val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea.orEmpty()
                    Triple(city, addr.countryName.orEmpty(), addr.countryCode)
                } else Triple("", "", null)
            }
        } catch (_: Exception) {
            Triple("", "", null)
        }
    }
}
