package dev.voiceflow.local;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

/** One in-flight chat completion per client. Call request on a worker thread. */
public final class AiClient {
    public final String base;
    public final String model;
    private final String key;
    private final AtomicReference<HttpURLConnection> active = new AtomicReference<>();
    private static final int MAX_RESPONSE_BYTES = 256 * 1024;

    public AiClient(String base, String model, String key) {
        if (invalid(base, 2048)) throw new IllegalArgumentException("Enter an HTTPS API base URL.");
        try {
            URI uri = new URI(base);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || uri.getRawAuthority().endsWith(":")
                    || uri.getPort() == 0 || uri.getPort() > 65535 || controls(uri.getPath())) {
                throw new URISyntaxException("", "Invalid endpoint");
            }
        } catch (URISyntaxException ignored) {
            throw new IllegalArgumentException("Use an HTTPS base URL without credentials, query or fragment.");
        }
        if (invalid(model, 256)) throw new IllegalArgumentException("Enter a valid model name.");
        if (key != null && !key.matches("[!-~]{0,4096}"))
            throw new IllegalArgumentException("Check the API key for spaces or invalid characters.");
        this.base = base.replaceFirst("/+$", "");
        this.model = model;
        this.key = key == null ? "" : key;
    }

    private static boolean invalid(String text, int max) {
        return text == null || text.isEmpty() || text.length() > max
                || !text.equals(text.trim()) || controls(text);
    }

    private static boolean controls(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isISOControl(text.charAt(i))) return true;
        }
        return false;
    }

    /** Detach before disconnecting so an old request cannot clear a newer request. */
    public void cancel() {
        HttpURLConnection connection = active.getAndSet(null);
        if (connection != null) connection.disconnect();
    }

    private void checkActive(HttpURLConnection connection) throws Failure {
        if (active.get() != connection || Thread.currentThread().isInterrupted())
            throw new Failure("Request canceled.");
    }

    public String request(String system, String user) throws IOException {
        if (system == null || user == null || system.trim().isEmpty() || user.trim().isEmpty())
            throw new IOException("Both messages are required.");
        HttpURLConnection connection;
        try {
            connection = (HttpURLConnection) new URL(base + "/chat/completions").openConnection();
        } catch (IOException | RuntimeException ignored) {
            throw new IOException("Could not open the AI endpoint.");
        }
        if (!active.compareAndSet(null, connection)) {
            connection.disconnect();
            throw new IOException("Another request is already running.");
        }
        try {
            JSONArray messages = new JSONArray()
                    .put(new JSONObject().put("role", "system").put("content", system))
                    .put(new JSONObject().put("role", "user").put("content", user));
            byte[] body = new JSONObject().put("model", model).put("messages", messages)
                    .toString().getBytes(StandardCharsets.UTF_8);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(30_000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(body.length);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");
            if (!key.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + key);

            checkActive(connection);
            try (OutputStream out = connection.getOutputStream()) {
                checkActive(connection);
                out.write(body);
            }
            checkActive(connection);
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300)
                throw new Failure("AI endpoint returned HTTP " + status + ".");

            ByteArrayOutputStream response = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    checkActive(connection);
                    if (n > MAX_RESPONSE_BYTES - response.size())
                        throw new Failure("AI response exceeded the size limit.");
                    response.write(buffer, 0, n);
                }
            }
            Object content = new JSONObject(response.toString("UTF-8"))
                    .getJSONArray("choices").getJSONObject(0).getJSONObject("message").get("content");
            if (!(content instanceof String) || ((String) content).trim().isEmpty())
                throw new Failure("AI response contained no text.");
            checkActive(connection);
            return (String) content;
        } catch (Failure safe) {
            throw safe;
        } catch (JSONException ignored) {
            throw new IOException("Unexpected AI response format.");
        } catch (SocketTimeoutException ignored) {
            throw new IOException("AI request timed out.");
        } catch (IOException | RuntimeException ignored) {
            checkActive(connection);
            throw new IOException("Could not reach the AI endpoint over HTTPS.");
        } finally {
            if (active.compareAndSet(connection, null)) connection.disconnect();
        }
    }

    // Only messages constructed here may cross into the UI. Transport and JSON
    // exceptions can include the endpoint, headers or provider response text.
    private static final class Failure extends IOException {
        Failure(String message) { super(message); }
    }
}
