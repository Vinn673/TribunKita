package com.example.bookticket.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.ColorMatrixColorFilter;
import android.location.Location;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.bookticket.BuildConfig;
import com.example.bookticket.R;

import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.CopyrightOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.Arrays;

/** OpenStreetMap view of the stadium, plus the user's position once they share it. */
final class VenueMap implements DefaultLifecycleObserver {
    private static final double STADIUM_ZOOM = 16;
    /** Inverts brightness but keeps hues, so parks stay green and water stays blue. */
    private static final ColorMatrixColorFilter NIGHT = new ColorMatrixColorFilter(new float[]{
            0.574f, -1.43f, -0.144f, 0, 255,
            -0.426f, -0.43f, -0.144f, 0, 255,
            -0.426f, -1.43f, 0.856f, 0, 255,
            0, 0, 0, 1, 0});
    private final MapView map;
    private final GeoPoint stadium;
    private Marker user;

    /** Must run before the layout with the MapView is inflated. */
    static void configure(Context context) {
        IConfigurationProvider config = org.osmdroid.config.Configuration.getInstance();
        // OpenStreetMap's tile policy requires a user agent that identifies the app.
        config.setUserAgentValue("TribunKita/" + BuildConfig.VERSION_NAME + " (Android)");
        config.setOsmdroidBasePath(new File(context.getCacheDir(), "osmdroid"));
        config.setOsmdroidTileCache(new File(context.getCacheDir(), "osmdroid/tiles"));
    }

    @SuppressLint("ClickableViewAccessibility")
    VenueMap(AppCompatActivity activity, MapView map, double latitude, double longitude) {
        this.map = map;
        stadium = new GeoPoint(latitude, longitude);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setTilesScaledToDpi(true);
        map.setMinZoomLevel(4.0);
        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (night) map.getOverlayManager().getTilesOverlay().setColorFilter(NIGHT);
        CopyrightOverlay credit = new CopyrightOverlay(activity);
        if (night) credit.setTextColor(Color.WHITE);
        map.getOverlays().add(credit);
        pin(stadium, R.string.stadium_name);
        map.getController().setZoom(STADIUM_ZOOM);
        map.getController().setCenter(stadium);
        // Let the map pan vertically even though it sits inside a ScrollView.
        map.setOnTouchListener((view, event) -> {
            int action = event.getActionMasked();
            view.getParent().requestDisallowInterceptTouchEvent(
                    action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL);
            return false;
        });
        activity.getLifecycle().addObserver(this);
    }

    private Marker pin(GeoPoint point, int title) {
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setIcon(ContextCompat.getDrawable(map.getContext(), R.drawable.ic_map_pin));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle(map.getContext().getString(title));
        map.getOverlays().add(marker);
        return marker;
    }

    void showUser(Location location) {
        GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
        if (user == null) {
            user = pin(point, R.string.map_you);
            user.setIcon(ContextCompat.getDrawable(map.getContext(), R.drawable.ic_map_user));
            user.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        }
        user.setPosition(point);
        BoundingBox both = BoundingBox.fromGeoPoints(Arrays.asList(stadium, point));
        int border = Math.round(48 * map.getResources().getDisplayMetrics().density);
        map.zoomToBoundingBox(both, false, border, STADIUM_ZOOM, null);
        map.invalidate();
    }

    void showStadium() {
        map.getController().animateTo(stadium, STADIUM_ZOOM, 400L);
    }

    @Override public void onResume(@NonNull LifecycleOwner owner) { map.onResume(); }
    @Override public void onPause(@NonNull LifecycleOwner owner) { map.onPause(); }
}
