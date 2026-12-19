package com.example.bookticket.ui;
import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.bookticket.R;
import com.example.bookticket.databinding.ActivityVenueBinding;
import java.text.NumberFormat;

public class VenueActivity extends AppCompatActivity {
    private static final double LATITUDE = -6.2183, LONGITUDE = 106.8018;
    private ActivityVenueBinding binding;
    private LocationManager manager;
    private LocationListener listener;
    private VenueMap venueMap;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> { stopUpdates(); binding.status.setText(R.string.location_unavailable); };
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) findLocation(); else binding.status.setText(R.string.location_denied);
            });
    @Override protected void onCreate(Bundle state) {
        VenueMap.configure(this);
        super.onCreate(state); binding = ActivityVenueBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        NativeNavigation.bind(this, binding.bottomNavigation, R.id.navLocation);
        venueMap = new VenueMap(this, binding.map, LATITUDE, LONGITUDE);
        binding.showStadium.setOnClickListener(v -> venueMap.showStadium());
        manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.location.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) findLocation();
            else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        });
        binding.directions.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=-6.2183,106.8018(Gelora%20Bung%20Karno%20Main%20Stadium)"))); }
            catch (ActivityNotFoundException ex) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=-6.2183%2C106.8018"))); }
                catch (ActivityNotFoundException noBrowser) { Toast.makeText(this, R.string.no_maps, Toast.LENGTH_LONG).show(); }
            }
        });
    }
    @SuppressWarnings("MissingPermission")
    private void findLocation() {
        stopUpdates();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        try {
            String fallback = fallbackProvider();
            if (fallback != null) { findWith(fallback); return; }
            if (manager == null || !manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { binding.status.setText(R.string.location_unavailable); return; }
            binding.status.setText(R.string.finding_location);
            Location cached = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (cached != null && System.currentTimeMillis() - cached.getTime() < 120000) { showDistance(cached); return; }
            listener = location -> { stopUpdates(); showDistance(location); };
            manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener, Looper.getMainLooper());
            handler.postDelayed(timeout, 15000);
        } catch (SecurityException | IllegalArgumentException ex) { binding.status.setText(R.string.location_unavailable); }
    }
    /** Another source to use when network location is off, or null when none is needed or allowed. */
    private String fallbackProvider() {
        if (manager == null || manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return null;
        // Approximate-location permission only covers these providers from Android 12.
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return null;
        // GPS first: with approximate permission the fused provider itself waits for network location.
        if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) return LocationManager.GPS_PROVIDER;
        return manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) ? LocationManager.FUSED_PROVIDER : null;
    }
    @SuppressWarnings("MissingPermission")
    private void findWith(String provider) {
        binding.status.setText(R.string.finding_location);
        Location cached = manager.getLastKnownLocation(provider);
        if (cached != null && System.currentTimeMillis() - cached.getTime() < 120000) { showDistance(cached); return; }
        listener = location -> { stopUpdates(); showDistance(location); };
        manager.requestLocationUpdates(provider, 0, 0, listener, Looper.getMainLooper());
        handler.postDelayed(timeout, 30000);
    }
    private void showDistance(Location location) {
        venueMap.showUser(location);
        float[] result = new float[1];
        Location.distanceBetween(location.getLatitude(), location.getLongitude(), LATITUDE, LONGITUDE, result);
        NumberFormat format = NumberFormat.getNumberInstance(); format.setMaximumFractionDigits(1);
        binding.status.setText(getString(R.string.distance, format.format(result[0] / 1000.0)));
    }
    private void stopUpdates() {
        handler.removeCallbacks(timeout);
        if (listener != null && manager != null) {
            try { manager.removeUpdates(listener); } catch (SecurityException ignored) {}
            listener = null;
        }
    }
    @Override protected void onStop() { stopUpdates(); super.onStop(); }
}
