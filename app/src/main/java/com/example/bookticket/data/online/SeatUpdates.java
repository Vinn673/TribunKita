package com.example.bookticket.data.online;

import android.os.Handler;
import android.os.Looper;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Keeps a foreground seat screen's REST snapshot synchronized with Realtime. */
public final class SeatUpdates {
    private static final long FALLBACK_REFRESH_MS = 15_000L;
    private static final long HEARTBEAT_MS = 25_000L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int eventId;
    private final Runnable refresh;
    private final Runnable openSocket = this::connect;
    private final Runnable refreshSnapshot = this::refresh;
    private final Runnable heartbeat = this::heartbeat;
    private WebSocket socket;
    private boolean active;
    private boolean joined;
    private boolean awaitingHeartbeat;
    private int retryDelay = 1_000;
    private int reference;
    private String joinRef;
    private String heartbeatRef;

    public SeatUpdates(int eventId, Runnable refresh) {
        this.eventId = eventId;
        this.refresh = refresh;
    }

    public void start() {
        if (active || !OnlineBooking.configured()) return;
        active = true;
        retryDelay = 1_000;
        connect();
        handler.postDelayed(refreshSnapshot, FALLBACK_REFRESH_MS);
    }

    public void stop() {
        active = false;
        handler.removeCallbacksAndMessages(null);
        close();
    }

    private void connect() {
        if (!active) return;
        Request request = new Request.Builder().url("wss://" + SupabaseApi.HOST
                + "/realtime/v1/websocket?apikey=" + SupabaseApi.KEY + "&vsn=1.0.0").build();
        socket = SupabaseApi.HTTP.newWebSocket(request, new WebSocketListener() {
            @Override public void onOpen(WebSocket ws, Response response) {
                handler.post(() -> {
                    if (ws != socket) return;
                    joinRef = nextRef();
                    JSONObject change = SupabaseApi.json("event", "*", "schema", "public",
                            "table", "seats", "filter", "event_id=eq." + eventId);
                    send(topic(), "phx_join", SupabaseApi.json("config", SupabaseApi.json(
                            "postgres_changes", new JSONArray().put(change))), joinRef);
                });
            }

            @Override public void onMessage(WebSocket ws, String text) {
                handler.post(() -> {
                    if (ws != socket) return;
                    try {
                        JSONObject message = new JSONObject(text);
                        String event = message.optString("event");
                        String ref = message.optString("ref");
                        JSONObject payload = message.optJSONObject("payload");
                        if ("phx_reply".equals(event) && ref.equals(joinRef)) {
                            if (payload == null || !"ok".equals(payload.optString("status"))) {
                                reconnect();
                                return;
                            }
                            joined = true;
                            retryDelay = 1_000;
                            scheduleRefresh(0);
                        } else if ("phx_reply".equals(event) && ref.equals(heartbeatRef)) {
                            awaitingHeartbeat = false;
                        } else if ("postgres_changes".equals(event)) {
                            scheduleRefresh(250);
                        } else if ("phx_error".equals(event) || "phx_close".equals(event)) {
                            reconnect();
                        }
                    } catch (JSONException ignored) {
                        // Unknown protocol messages are handled by the next snapshot refresh.
                    }
                });
            }

            @Override public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(code, reason);
                failed(ws);
            }

            @Override public void onFailure(WebSocket ws, Throwable error, Response response) {
                failed(ws);
            }
        });
        handler.postDelayed(heartbeat, HEARTBEAT_MS);
    }

    private void failed(WebSocket ws) {
        handler.post(() -> { if (ws == socket) reconnect(); });
    }

    private void reconnect() {
        close();
        if (active) {
            handler.removeCallbacks(openSocket);
            handler.postDelayed(openSocket, retryDelay);
            retryDelay = Math.min(retryDelay * 2, 30_000);
        }
    }

    private void close() {
        handler.removeCallbacks(heartbeat);
        joined = false;
        awaitingHeartbeat = false;
        WebSocket old = socket;
        socket = null;
        if (old != null) old.cancel();
    }

    private void heartbeat() {
        if (!active) return;
        if (!joined || awaitingHeartbeat) {
            reconnect();
            return;
        }
        awaitingHeartbeat = true;
        heartbeatRef = nextRef();
        send("phoenix", "heartbeat", SupabaseApi.json(), heartbeatRef);
        handler.postDelayed(heartbeat, HEARTBEAT_MS);
    }

    private String topic() { return "realtime:seats-" + eventId; }
    private String nextRef() { return Integer.toString(++reference); }

    private void send(String topic, String event, JSONObject payload, String ref) {
        if (socket != null) socket.send(SupabaseApi.json("topic", topic, "event", event,
                "payload", payload, "ref", ref).toString());
    }

    private void scheduleRefresh(long delay) {
        handler.removeCallbacks(refreshSnapshot);
        handler.postDelayed(refreshSnapshot, delay);
    }

    private void refresh() {
        if (!active) return;
        refresh.run();
        handler.postDelayed(refreshSnapshot, FALLBACK_REFRESH_MS);
    }
}
