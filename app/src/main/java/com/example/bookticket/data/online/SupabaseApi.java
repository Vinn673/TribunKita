package com.example.bookticket.data.online;

import android.content.Context;
import android.util.AtomicFile;
import com.example.bookticket.BuildConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

final class SupabaseApi {
    static final String HOST = "ghwawlaudzsrdqlikjxa.supabase.co";
    static final String KEY = BuildConfig.SUPABASE_KEY;
    static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .callTimeout(12, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build();
    private static final MediaType JSON = MediaType.get("application/json");
    private final AtomicFile savedSession;
    private volatile JSONObject session;
    private long expiresAt;

    SupabaseApi(Context context) {
        savedSession = new AtomicFile(new File(context.getNoBackupFilesDir(), "supabase-session.json"));
        try {
            session = new JSONObject(new String(savedSession.readFully(), StandardCharsets.UTF_8));
            expiresAt = session.optLong("stored_expires_at");
        } catch (IOException | JSONException ignored) {
            session = null;
        }
    }

    boolean signedIn() {
        return session != null;
    }

    synchronized void signIn(String email, String password) {
        JSONObject response = object(request("/auth/v1/token?grant_type=password",
                json("email", email, "password", password), null));
        if (response.isNull("access_token")) {
            throw new Failure(0, "missing_session");
        }
        save(response);
    }

    boolean createAccount(String email, String password) {
        JSONObject response = object(request("/auth/v1/signup",
                json("email", email, "password", password), null));
        return !response.isNull("access_token");
    }

    synchronized boolean restoreSession() {
        if (session == null) return false;
        token();
        return true;
    }

    synchronized void signOut() {
        try {
            if (session != null) request("/auth/v1/logout?scope=local", json(), token());
        } finally {
            clear();
        }
    }

    JSONArray query(String path, boolean authenticated) {
        Object response = request("/rest/v1/" + path, null, authenticated ? token() : null);
        if (response instanceof JSONArray) return (JSONArray) response;
        throw new Failure(0, "invalid_response");
    }

    JSONObject rpc(String name, JSONObject body) {
        Object response = request("/rest/v1/rpc/" + name, body, token());
        if (response instanceof JSONArray) {
            response = ((JSONArray) response).optJSONObject(0);
        }
        return object(response);
    }

    void rpcVoid(String name, JSONObject body) {
        request("/rest/v1/rpc/" + name, body, token());
    }

    private synchronized String token() {
        if (session == null) throw new Failure(401, "sign_in_required");
        if (System.currentTimeMillis() >= expiresAt - 30_000L) {
            try {
                save(object(request("/auth/v1/token?grant_type=refresh_token",
                        json("refresh_token", session.optString("refresh_token")), null)));
            } catch (Failure failure) {
                if (failure.status == 400 || failure.status == 401) clear();
                throw failure;
            }
        }
        return session.optString("access_token");
    }

    private void clear() {
        session = null;
        savedSession.delete();
    }

    private void save(JSONObject value) {
        session = value;
        expiresAt = System.currentTimeMillis() + value.optLong("expires_in", 3600) * 1000L;
        FileOutputStream stream = null;
        try {
            value.put("stored_expires_at", expiresAt);
            stream = savedSession.startWrite();
            stream.write(value.toString().getBytes(StandardCharsets.UTF_8));
            savedSession.finishWrite(stream);
        } catch (IOException | JSONException error) {
            savedSession.failWrite(stream);
        }
    }

    private static Object request(String path, JSONObject body, String token) {
        if (KEY.isEmpty()) throw new Failure(0, "project_not_configured");
        Request.Builder builder = new Request.Builder().url("https://" + HOST + path)
                .header("apikey", KEY)
                .header("Accept", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.post(RequestBody.create(body.toString(), JSON));

        try (Response response = HTTP.newCall(builder.build()).execute()) {
            String content = response.body() == null ? "" : response.body().string();
            if (!response.isSuccessful()) {
                String code = "request_failed";
                try {
                    JSONObject error = new JSONObject(content);
                    code = error.optString("error_code", error.optString("message", code));
                } catch (JSONException ignored) {
                    // Some HTTP failures only include a status code.
                }
                throw new Failure(response.code(), code);
            }
            return content.isEmpty() ? new JSONObject() : new JSONTokener(content).nextValue();
        } catch (IOException error) {
            throw new Failure(0, "connection_failed");
        } catch (JSONException error) {
            throw new Failure(0, "invalid_response");
        }
    }

    static JSONObject object(Object value) {
        if (value instanceof JSONObject) return (JSONObject) value;
        throw new Failure(0, "invalid_response");
    }

    static JSONObject json(Object... entries) {
        try {
            JSONObject value = new JSONObject();
            for (int i = 0; i < entries.length; i += 2) value.put((String) entries[i], entries[i + 1]);
            return value;
        } catch (JSONException error) {
            throw new IllegalArgumentException(error);
        }
    }

    static final class Failure extends RuntimeException {
        final int status;
        Failure(int status, String code) {
            super(code);
            this.status = status;
        }
    }
}
