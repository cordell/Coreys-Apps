package com.coreytv.app;

import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

final class ShieldBridge {
    interface Listener { void received(String title, String url); }
    interface StatusListener { void changed(boolean listening, String message); }
    interface Result { void done(String error); }
    static final int PORT = 8765;
    private volatile boolean running;
    private ServerSocket server;

    void start(String pin, Listener listener, StatusListener status) {
        if (running) return;
        running = true;
        new Thread(() -> {
            try (ServerSocket local = new ServerSocket()) {
                local.setReuseAddress(true);
                local.bind(new InetSocketAddress(PORT));
                server = local;
                local.setSoTimeout(1000);
                report(status, true, "Listening on port " + PORT);
                while (running) {
                    try (Socket socket = local.accept()) {
                        socket.setSoTimeout(4000);
                        handle(socket, pin, listener);
                    } catch (SocketTimeoutException ignored) { }
                    catch (Exception e) {
                        if (running) report(status, true, "Listening; last request error: " + readable(e));
                    }
                }
            } catch (Exception e) {
                if (running) report(status, false, "Receiver failed: " + readable(e));
            }
            finally { running = false; server = null; }
        }, "CoreyTV-LAN-Receiver").start();
    }

    private static void report(StatusListener status, boolean ready, String message) {
        new Handler(Looper.getMainLooper()).post(() -> status.changed(ready, message));
    }

    void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (Exception ignored) { }
    }

    private void handle(Socket socket, String pin, Listener listener) throws Exception {
        BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        String first = input.readLine();
        if (first != null && first.startsWith("GET /health HTTP/")) {
            respond(socket, 200, "CoreyTV receiver listening on port " + PORT);
            return;
        }
        boolean isPair = first != null && first.startsWith("POST /pair HTTP/");
        boolean isPlay = first != null && first.startsWith("POST /play HTTP/");
        if (!isPair && !isPlay) { respond(socket, 404, "Unknown endpoint"); return; }
        int size = 0;
        for (String line = input.readLine(); line != null && !line.isEmpty(); line = input.readLine()) {
            if (line.toLowerCase(java.util.Locale.US).startsWith("content-length:")) {
                try { size = Integer.parseInt(line.substring(line.indexOf(':') + 1).trim()); }
                catch (NumberFormatException ignored) { }
            }
        }
        if (size < 1 || size > 8192) { respond(socket, 400, "Invalid request"); return; }
        char[] body = new char[size];
        int received = 0;
        while (received < size) {
            int count = input.read(body, received, size - received);
            if (count == -1) break;
            received += count;
        }
        if (received != size) { respond(socket, 400, "Incomplete request"); return; }
        Map<String, String> form = new LinkedHashMap<>();
        for (String part : new String(body).split("&")) {
            int equals = part.indexOf('=');
            if (equals > 0) form.put(URLDecoder.decode(part.substring(0, equals), "UTF-8"),
                URLDecoder.decode(part.substring(equals + 1), "UTF-8"));
        }
        if (!pin.equals(form.get("pin"))) { respond(socket, 403, "Incorrect pairing PIN"); return; }
        if (isPair) { respond(socket, 200, "Pairing verified"); return; }
        String link = form.get("url");
        if (!MediaCatalog.validUrl(link)) { respond(socket, 400, "Invalid URL"); return; }
        respond(socket, 200, "Sent to Shield");
        new Handler(Looper.getMainLooper()).post(() -> listener.received(form.get("title"), link));
    }

    private void respond(Socket socket, int status, String value) throws Exception {
        byte[] body = value.getBytes("UTF-8");
        OutputStream output = socket.getOutputStream();
        String headers = "HTTP/1.1 " + status + " " + (status == 200 ? "OK" : "Error") + "\r\n"
            + "Content-Type: text/plain; charset=utf-8\r\nContent-Length: " + body.length
            + "\r\nConnection: close\r\n\r\n";
        output.write(headers.getBytes("UTF-8"));
        output.write(body);
        output.flush();
    }

    static void send(String ip, String pin, String url, String title, Result result) {
        request(ip, pin, url, title, "/play", result);
    }

    static void test(String ip, String pin, Result result) {
        request(ip, pin, null, null, "/pair", result);
    }

    private static void request(String ip, String pin, String url, String title, String path, Result result) {
        new Thread(() -> {
            String error = null;
            HttpURLConnection connection = null;
            try {
                if (ip == null || !ip.matches("[0-9.]+")) throw new Exception("Enter the Shield's IPv4 address");
                if (pin == null || !pin.matches("[0-9]{6}")) throw new Exception("Enter the 6-digit pairing PIN");
                if ("/play".equals(path) && !MediaCatalog.validUrl(url)) throw new Exception("Enter a media URL first");
                connection = (HttpURLConnection) new URL("http://" + ip + ":" + PORT + path).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(4500);
                connection.setReadTimeout(4500);
                connection.setDoOutput(true);
                String body = "pin=" + URLEncoder.encode(pin, "UTF-8");
                if ("/play".equals(path)) {
                    body += "&url=" + URLEncoder.encode(url, "UTF-8")
                        + "&title=" + URLEncoder.encode(title == null ? "Shared video" : title, "UTF-8");
                }
                byte[] bytes = body.getBytes("UTF-8");
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
                connection.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
                int status = connection.getResponseCode();
                if (status != 200) {
                    InputStream stream = connection.getErrorStream();
                    if (stream != null) {
                        byte[] message = new byte[160];
                        int length = stream.read(message);
                        throw new Exception(length > 0 ? new String(message, 0, length, "UTF-8") : "Shield rejected the link");
                    }
                    throw new Exception("Shield rejected the link (HTTP " + status + ")");
                }
            } catch (Exception e) {
                if (e instanceof ConnectException) error = "Connection refused at " + ip + ":" + PORT + " (receiver not listening or blocked)";
                else if (e instanceof SocketTimeoutException) error = "Timed out contacting " + ip + ":" + PORT;
                else error = readable(e);
            }
            finally { if (connection != null) connection.disconnect(); }
            String finalError = error;
            new Handler(Looper.getMainLooper()).post(() -> result.done(finalError));
        }, "CoreyTV-LAN-Send").start();
    }

    private static String readable(Exception e) {
        return e.getMessage() == null || e.getMessage().trim().isEmpty()
            ? e.getClass().getSimpleName() : e.getMessage();
    }

    static String localIpv4() {
        try {
            for (Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
                 interfaces.hasMoreElements();) {
                NetworkInterface adapter = interfaces.nextElement();
                String name = adapter.getName();
                if (!adapter.isUp() || adapter.isLoopback() || name.startsWith("tun")) continue;
                for (Enumeration<java.net.InetAddress> addresses = adapter.getInetAddresses();
                     addresses.hasMoreElements();) {
                    java.net.InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) return addr.getHostAddress();
                }
            }
        } catch (Exception ignored) { }
        return "Check Shield network settings";
    }
}
