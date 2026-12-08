package com.example.bookticket.ui;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.bookticket.R;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.SectionAvailability;
import com.example.bookticket.data.online.SeatUpdates;
import androidx.core.view.WindowCompat;
import com.example.bookticket.databinding.ActivityStadiumBinding;
import java.util.List;

public class StadiumActivity extends AppCompatActivity {
    private ActivityStadiumBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean ready, failed, opening;
    private int eventId;
    private SectionAdapter sectionAdapter;
    private SeatUpdates updates;
    private boolean refreshing;
    private final Runnable timeout = () -> { if (!ready) showFailure(); };
    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); binding = ActivityStadiumBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        eventId = getIntent().getIntExtra("eventId", -1);
        if (eventId < 1) { finish(); return; }
        binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        WindowCompat.getInsetsController(getWindow(), binding.getRoot()).setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), binding.getRoot()).setAppearanceLightNavigationBars(false);
        sectionAdapter = new SectionAdapter(this::openSection);
        updates = new SeatUpdates(eventId, this::refreshSections);
        binding.sections.setLayoutManager(new LinearLayoutManager(this));
        binding.sections.setAdapter(sectionAdapter);
        WebView view = binding.viewer;
        view.setOnTouchListener((touched, event) -> {
            int action = event.getActionMasked();
            touched.getParent().requestDisallowInterceptTouchEvent(
                    action != android.view.MotionEvent.ACTION_UP && action != android.view.MotionEvent.ACTION_CANCEL);
            return false;
        });
        view.getSettings().setJavaScriptEnabled(true);
        view.getSettings().setAllowContentAccess(false);
        view.getSettings().setBlockNetworkLoads(true);
        view.getSettings().setAllowFileAccess(false);
        view.getSettings().setAllowFileAccessFromFileURLs(false);
        view.getSettings().setAllowUniversalAccessFromFileURLs(false);
        view.addJavascriptInterface(new Bridge(), "Android");
        view.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedError(WebView v, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) showFailure();
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) { return true; }
        });
        view.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.stadium_navy));
        view.loadUrl("file:///android_asset/stadium.html");
    }
    @Override protected void onStart() {
        super.onStart();
        if (sectionAdapter == null) return;
        refreshSections();
        updates.start();
    }

    @Override protected void onStop() {
        if (updates != null) updates.stop();
        super.onStop();
    }

    private void refreshSections() {
        if (refreshing || isFinishing() || isDestroyed()) return;
        refreshing = true;
        BookingStore.IO.execute(() -> {
            try {
                BookingStore store = BookingStore.get(this);
                store.seed();
                List<SectionAvailability> rows = store.sectionAvailability(eventId);
                runOnUiThread(() -> {
                    refreshing = false;
                    if (!isFinishing() && !isDestroyed()) sectionAdapter.setSections(rows);
                });
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    refreshing = false;
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.online_error, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
    private void openSection(int section) {
        if (opening || section < 1 || section > 6 || isFinishing() || isDestroyed()) return;
        opening = true;
        startActivity(new Intent(this, SeatSelectionActivity.class).putExtra("eventId", eventId).putExtra("sectionId", section));
    }
    private void showFailure() {
        if (failed || isDestroyed()) return;
        failed = true;
        handler.removeCallbacks(timeout);
        binding.viewer.evaluateJavascript("window.pauseViewer?.()", null);
        binding.status.setText(R.string.viewer_failed);
        binding.status.setVisibility(View.VISIBLE);
        binding.viewerFrame.setVisibility(View.GONE);
    }
    private class Bridge {
        @JavascriptInterface public void fitFrame(int cssHeight, int cssWidth) {
            runOnUiThread(() -> {
                if (isDestroyed() || failed || cssWidth <= 0 || cssHeight <= 0) return;
                int width = binding.viewerFrame.getWidth();
                int height = Math.round(width * ((float) cssHeight / cssWidth));
                android.view.ViewGroup.LayoutParams params = binding.viewerFrame.getLayoutParams();
                if (height > 0 && params.height != height) {
                    params.height = height;
                    binding.viewerFrame.setLayoutParams(params);
                }
            });
        }
        @JavascriptInterface public void viewerReady() { runOnUiThread(() -> { if (!failed && !isDestroyed()) { ready = true; handler.removeCallbacks(timeout); binding.status.setVisibility(View.GONE); } }); }
        @JavascriptInterface public void viewerFailed() { runOnUiThread(StadiumActivity.this::showFailure); }
        @JavascriptInterface public void selectSection(int id) { runOnUiThread(() -> { if (ready && !failed) openSection(id); }); }
    }
    @Override protected void onResume() { super.onResume(); opening = false; if (binding != null && !failed) { if (!ready) handler.postDelayed(timeout, 30000); binding.viewer.onResume(); binding.viewer.evaluateJavascript("window.resumeViewer && window.resumeViewer()", null); } }
    @Override protected void onPause() { handler.removeCallbacks(timeout); if (binding != null) { binding.viewer.evaluateJavascript("window.pauseViewer && window.pauseViewer()", null); binding.viewer.onPause(); } super.onPause(); }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (binding != null) { binding.viewer.removeJavascriptInterface("Android"); ((android.view.ViewGroup) binding.viewer.getParent()).removeView(binding.viewer); binding.viewer.destroy(); }
        super.onDestroy();
    }
}
