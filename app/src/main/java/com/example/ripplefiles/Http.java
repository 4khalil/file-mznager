package com.example.ripplefiles;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class Http {
    private Http() {}

    static HttpURLConnection open(String url, String method, String token) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
        return c;
    }

    static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        copy(in, out);
        return out.toString("UTF-8");
    }

    /** يفتح تدفق الاستجابة أو يرمي IOException برمز الحالة. */
    static InputStream stream(HttpURLConnection c) throws IOException {
        int code = c.getResponseCode();
        if (code >= 400) throw new IOException("HTTP " + code + ": " + readAll(c.getErrorStream()));
        return c.getInputStream();
    }

    static String text(HttpURLConnection c) throws IOException {
        try (InputStream in = stream(c)) { return readAll(in); }
    }

    static String postForm(String url, Map<String, String> form) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), "UTF-8")).append('=').append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        HttpURLConnection c = open(url, "POST", null);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try (OutputStream o = c.getOutputStream()) { o.write(sb.toString().getBytes(StandardCharsets.UTF_8)); }
        return text(c);
    }

    static String postJson(String url, String token, String json) throws IOException {
        HttpURLConnection c = open(url, "POST", token);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        try (OutputStream o = c.getOutputStream()) { o.write(json.getBytes(StandardCharsets.UTF_8)); }
        return text(c);
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }

    /** اسم ملف آمن وغير مكرّر داخل المجلد. */
    static File unique(File dir, String name) {
        String safe = name.replaceAll("[\\\\/]", "_").replace("..", "_");
        if (safe.isEmpty()) safe = "file";
        File f = new File(dir, safe);
        String base = safe, ext = "";
        int i = safe.lastIndexOf('.');
        if (i > 0) { base = safe.substring(0, i); ext = safe.substring(i); }
        for (int n = 1; f.exists(); n++) f = new File(dir, base + " (" + n + ")" + ext);
        return f;
    }
}
