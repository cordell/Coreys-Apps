package com.coreytv.app;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class BridgeSmokeTest {
    public static void main(String[] args) throws Exception {
        CountDownLatch listening = new CountDownLatch(1);
        CountDownLatch played = new CountDownLatch(1);
        AtomicReference<String> receivedUrl = new AtomicReference<>();
        ShieldBridge receiver = new ShieldBridge();
        try {
            receiver.start("123456", (title, url) -> {
                receivedUrl.set(url);
                played.countDown();
            }, (ready, status) -> {
                if (ready) listening.countDown();
                else throw new AssertionError(status);
            });
            check(listening.await(3, TimeUnit.SECONDS), "receiver did not start");

            HttpURLConnection health = (HttpURLConnection)
                new URL("http://127.0.0.1:8765/health").openConnection();
            check(health.getResponseCode() == 200, "health endpoint failed");
            String status = new BufferedReader(new InputStreamReader(health.getInputStream())).readLine();
            check(status.contains("receiver listening"), "wrong health body");
            health.disconnect();

            check(call(true, "123456") == null, "correct pairing PIN rejected");
            check("Incorrect pairing PIN".equals(call(true, "000000")), "incorrect PIN accepted");
            check(call(false, "123456") == null, "media send failed");
            check(played.await(3, TimeUnit.SECONDS), "media was not received");
            check("https://example.org/video?q=one&v=two".equals(receivedUrl.get()), "media link corrupted");
            System.out.println("PASS: health, pairing, wrong PIN, and media delivery");
        } finally {
            receiver.stop();
        }
    }

    private static String call(boolean pairing, String pin) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> error = new AtomicReference<>();
        ShieldBridge.Result result = message -> { error.set(message); done.countDown(); };
        if (pairing) ShieldBridge.test("127.0.0.1", pin, result);
        else ShieldBridge.send("127.0.0.1", pin, "https://example.org/video?q=one&v=two", "Test", result);
        check(done.await(5, TimeUnit.SECONDS), "request timed out");
        return error.get();
    }

    private static void check(boolean condition, String error) {
        if (!condition) throw new AssertionError(error);
    }
}
