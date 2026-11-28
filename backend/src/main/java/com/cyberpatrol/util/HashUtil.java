package com.cyberpatrol.util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;

public final class HashUtil {

    private HashUtil() {
    }

    public static String sha256(byte[] data) {
        if (data == null) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            return bytesToHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute SHA-256 hash", e);
        }
    }

    public static String sha256(String text) {
        if (text == null) return null;
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256File(Path path) {
        try {
            return sha256(Files.readAllBytes(path));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash file: " + path, e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
