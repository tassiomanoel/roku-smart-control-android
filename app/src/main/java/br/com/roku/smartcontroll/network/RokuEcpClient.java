package br.com.roku.smartcontroll.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RokuEcpClient {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private String ipRoku;

    public RokuEcpClient(String ipRoku) {
        this.ipRoku = ipRoku;
    }

    public void setIpRoku(String ipRoku) {
        this.ipRoku = ipRoku;
    }

    public String getIpRoku() {
        return ipRoku;
    }

    private String baseUrl() {
        return "http://" + ipRoku.trim() + ":8060";
    }

    public void sendKeypress(String key, Callback<Integer> callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(baseUrl() + "/keypress/" + key);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);
                conn.setDoOutput(true);
                conn.setFixedLengthStreamingMode(0);

                int code = conn.getResponseCode();
                callback.onSuccess(code);
            } catch (IOException e) {
                callback.onError("Falha ao enviar '" + key + "': " + e.getMessage());
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    public void queryGet(String path, Callback<String> callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(baseUrl() + path);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);

                int code = conn.getResponseCode();
                InputStream stream = (code >= 200 && code < 300)
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                String body = readStream(stream);
                if (code >= 200 && code < 300) {
                    callback.onSuccess(body);
                } else {
                    callback.onError("HTTP " + code + ": " + body);
                }
            } catch (IOException e) {
                callback.onError("Erro na consulta " + path + ": " + e.getMessage());
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private String readStream(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString().trim();
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
