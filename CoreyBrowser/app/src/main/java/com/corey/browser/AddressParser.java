package com.corey.browser;

import java.net.URLEncoder;

/** Explicit address-or-search parsing, including HTTP for literal LAN addresses. */
final class AddressParser {
    private AddressParser() { }

    static String resolve(String input) {
        String value = input == null ? "" : input.trim();
        if (value.isEmpty()) return "";
        if (value.matches("(?i)^https?://.+")) return value;

        String compactHost = "(?i)^[a-z0-9-]+(\\.[a-z0-9-]+)*(:[0-9]{1,5})?(/[^\\s]*)?$";
        boolean literalIpv4 = value.matches("^([0-9]{1,3}\\.){3}[0-9]{1,3}(:[0-9]{1,5})?(/[^\\s]*)?$");
        boolean localhost = value.matches("(?i)^localhost(:[0-9]{1,5})?(/[^\\s]*)?$");
        if (literalIpv4 || localhost) return "http://" + value;
        if (value.matches(compactHost) && value.contains(".")) return "https://" + value;
        try {
            return "https://www.google.com/search?q=" + URLEncoder.encode(value, "UTF-8");
        } catch (Exception ignored) {
            return "https://www.google.com/";
        }
    }
}
