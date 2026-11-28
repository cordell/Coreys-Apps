package com.corey.browser;

public final class AddressParserTest {
    public static void main(String[] args) {
        test("http://127.0.0.1:8765/health", "http://127.0.0.1:8765/health");
        test("127.0.0.1:8765/health", "http://127.0.0.1:8765/health");
        test("192.168.1.173:8765/health", "http://192.168.1.173:8765/health");
        test("localhost:8765", "http://localhost:8765");
        test("https://example.com/video", "https://example.com/video");
        test("example.com/video", "https://example.com/video");
        test("wheelchair elevator tosh", "https://www.google.com/search?q=wheelchair+elevator+tosh");
        test("", "");
        System.out.println("PASS: addresses, LAN hosts, and searches");
    }

    private static void test(String input, String expected) {
        String actual = AddressParser.resolve(input);
        if (!expected.equals(actual))
            throw new AssertionError("For '" + input + "': expected '" + expected + "' got '" + actual + "'");
    }
}
