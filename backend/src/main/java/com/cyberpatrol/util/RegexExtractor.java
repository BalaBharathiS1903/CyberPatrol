package com.cyberpatrol.util;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RegexExtractor {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)\\b((?:https?://|www\\.)[a-z0-9\\-]+(?:\\.[a-z0-9\\-]+)+(?::\\d+)?(?:/[^\\s\"'<>)]*)?)"
    );

    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "(?i)\\b([a-z0-9](?:[a-z0-9\\-]{0,61}[a-z0-9])?(?:\\.[a-z0-9\\-]+)*\\.(?:com|in|org|net|co\\.in|info|biz|xyz|online|site|shop|club|top|vip|cc|io|app|me|live|store|pro|win|bet|loan))\\b"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(?:\\+91[-\\s]?|0)?([6-9]\\d{9})\\b"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "(?i)\\b([a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,})\\b"
    );

    // UPI IDs typically have handle@bankpsp without a TLD dot (e.g., fraudster@ybl, pay@okicici)
    private static final Pattern UPI_PATTERN = Pattern.compile(
            "(?i)\\b([a-z0-9._\\-]{3,64}@[a-z]{2,20})\\b"
    );

    private static final Pattern HANDLE_PATTERN = Pattern.compile(
            "(?i)(?:^|\\s)(@[a-z0-9_]{4,32})\\b"
    );

    private RegexExtractor() {
    }

    public static Set<String> extractUrls(String text) {
        Set<String> results = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return results;
        Matcher m = URL_PATTERN.matcher(text);
        while (m.find()) {
            String url = m.group(1).replaceAll("[.,;:!?)]+$", "");
            if (!url.toLowerCase().startsWith("http")) {
                url = "https://" + url;
            }
            results.add(url);
        }
        return results;
    }

    public static Set<String> extractDomains(String text) {
        Set<String> results = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return results;
        Matcher m = DOMAIN_PATTERN.matcher(text);
        while (m.find()) {
            results.add(m.group(1).toLowerCase());
        }
        return results;
    }

    public static Set<String> extractPhones(String text) {
        Set<String> results = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return results;
        Matcher m = PHONE_PATTERN.matcher(text);
        while (m.find()) {
            results.add("+91" + m.group(1));
        }
        return results;
    }

    public static Set<String> extractEmails(String text) {
        Set<String> results = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return results;
        Matcher m = EMAIL_PATTERN.matcher(text);
        while (m.find()) {
            results.add(m.group(1).toLowerCase());
        }
        return results;
    }

    public static Set<String> extractUpiIds(String text) {
        Set<String> results = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return results;
        Set<String> emails = extractEmails(text);
        Matcher m = UPI_PATTERN.matcher(text);
        while (m.find()) {
            String candidate = m.group(1).toLowerCase();
            if (!emails.contains(candidate) && !candidate.endsWith(".com") && !candidate.endsWith(".in")) {
                results.add(candidate);
            }
        }
        return results;
    }

    public static Set<String> extractSocialHandles(String text) {
        Set<String> results = new LinkedHashSet<>();
        if (text == null || text.isBlank()) return results;
        Matcher m = HANDLE_PATTERN.matcher(text);
        while (m.find()) {
            results.add(m.group(1));
        }
        return results;
    }

    public static String extractDomainFromUrl(String urlOrDomain) {
        if (urlOrDomain == null || urlOrDomain.isBlank()) return null;
        try {
            String normalized = urlOrDomain.trim();
            if (!normalized.toLowerCase().startsWith("http")) {
                normalized = "https://" + normalized;
            }
            URI uri = URI.create(normalized);
            String host = uri.getHost();
            if (host == null) return null;
            return host.toLowerCase().replaceFirst("^www\\.", "");
        } catch (Exception e) {
            return null;
        }
    }
}
