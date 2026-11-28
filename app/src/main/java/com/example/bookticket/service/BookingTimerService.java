package com.example.bookticket.service;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import com.example.bookticket.data.BookingTime;

public class BookingTimerService extends Service {
    public interface Listener { void onTick(long remaining); }
    public class LocalBinder extends Binder {
        public void start(long expiresAt, Listener listener) {
            stop(); BookingTimerService.this.expiresAt = expiresAt; BookingTimerService.this.listener = listener; handler.post(tick);
        }
        public void stop() { handler.removeCallbacks(tick); BookingTimerService.this.listener = null; }
    }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LocalBinder binder = new LocalBinder();
    private Listener listener;
    private long expiresAt;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long remaining = BookingTime.remaining(expiresAt, System.currentTimeMillis());
            if (listener != null) listener.onTick(remaining);
            if (remaining > 0 && listener != null) handler.postDelayed(this, 1000);
        }
    };
    @Override public IBinder onBind(Intent intent) { return binder; }
    @Override public void onDestroy() { binder.stop(); super.onDestroy(); }
}
