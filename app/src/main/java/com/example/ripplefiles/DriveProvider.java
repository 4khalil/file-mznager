package com.example.ripplefiles;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class DriveProvider extends OAuthProvider {
    private static final String API = "https://www.googleapis.com/drive/v3/files";
    private static final String GDOC = "application/vnd.google-apps.";

    @Override public String id() { return "google"; }
    @Override public String name() { return "Google Drive"; }
    @Override protected String authUrl() { return "https://accounts.google.com/o/oauth2/v2/auth"; }
    @Override protected String tokenUrl() { return "https://oauth2.googleapis.com/token"; }
    @Override protected String clientId() { return CloudConfig.GOOGLE_CLIENT_ID; }
    @Override protected String redirectUri() { return CloudConfig.GOOGLE_REDIRECT; }
    @Override protected Map<String, String> extraAuthParams() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("scope", "https://www.googleapis.com/auth/drive");
        m.put("access_type", "offline");
        m.put("prompt", "consent");
        return m;
    }

    private static String enc(String s) throws UnsupportedEncodingException { return URLEncoder.encode(s, "UTF-8"); }

    @Override public List<CloudItem> list(Context c, String folderId) throws Exception {
        String tk = token(c);
        String parent = folderId.isEmpty() ? "root" : folderId;
        List<CloudItem> out = new ArrayList<>();
        String page = null;
        do {
            String url = API + "?q=" + enc("'" + parent + "' in parents and trashed=false")
                    + "&fields=" + enc("nextPageToken,files(id,name,mimeType,size)")
                    + "&pageSize=200&orderBy=" + enc("folder,name")
                    + (page == null ? "" : "&pageToken=" + enc(page));
            JSONObject j = new JSONObject(Http.text(Http.open(url, "GET", tk)));
            JSONArray arr = j.getJSONArray("files");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject e = arr.getJSONObject(i);
                String mime = e.optString("mimeType");
                out.add(new CloudItem(e.getString("id"), e.getString("name"),
                        mime.equals(GDOC + "folder"), e.optLong("size", 0), mime));
            }
            page = j.optString("nextPageToken", null);
        } while (page != null && !page.isEmpty());
        return out;
    }

    @Override public File download(Context c, CloudItem item, File dir) throws Exception {
        String tk = token(c);
        boolean isDoc = item.mime != null && item.mime.startsWith(GDOC);
        String url = isDoc
                ? API + "/" + enc(item.id) + "/export?mimeType=" + enc("application/pdf")
                : API + "/" + enc(item.id) + "?alt=media";
        File dest = Http.unique(dir, isDoc ? item.name + ".pdf" : item.name);
        try (InputStream in = Http.stream(Http.open(url, "GET", tk)); OutputStream out = new FileOutputStream(dest)) {
            Http.copy(in, out);
        }
        return dest;
    }

    @Override public void upload(Context c, String folderId, String name, InputStream in) throws Exception {
        String boundary = "ripple" + System.nanoTime();
        HttpURLConnection con = Http.open("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", "POST", token(c));
        con.setRequestProperty("Content-Type", "multipart/related; boundary=" + boundary);
        con.setDoOutput(true);
        con.setChunkedStreamingMode(0);
        JSONObject meta = new JSONObject().put("name", name)
                .put("parents", new JSONArray().put(folderId.isEmpty() ? "root" : folderId));
        try (OutputStream out = con.getOutputStream()) {
            out.write(("--" + boundary + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" + meta
                    + "\r\n--" + boundary + "\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            Http.copy(in, out);
            out.write(("\r\n--" + boundary + "--").getBytes(StandardCharsets.UTF_8));
        }
        Http.text(con);
    }
}
