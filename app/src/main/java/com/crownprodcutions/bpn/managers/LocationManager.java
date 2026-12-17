package com.crownprodcutions.bpn.managers;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class LocationManager {
    private static volatile LocationManager instance;

    public interface CoordinatesCallback {
        void onLocationAvailable(double latitude, double longitude);
        void onLocationUnavailable(String reason);
    }

    private LocationManager() {}

    public static LocationManager getInstance() {
        if (instance == null) {
            synchronized (LocationManager.class) {
                if (instance == null) {
                    instance = new LocationManager();
                }
            }
        }
        return instance;
    }

    public boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    public void getLastKnownLocation(Context context, CoordinatesCallback callback) {
        if (!hasLocationPermission(context)) {
            callback.onLocationUnavailable("Location permission not granted. Showing all active shops.");
            return;
        }
        FusedLocationProviderClient fusedClient = LocationServices.getFusedLocationProviderClient(context);
        fusedClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        callback.onLocationAvailable(location.getLatitude(), location.getLongitude());
                    } else {
                        callback.onLocationUnavailable("GPS fix unavailable. Enter city or search manually.");
                    }
                })
                .addOnFailureListener(e -> callback.onLocationUnavailable(e.getMessage()));
    }
}
