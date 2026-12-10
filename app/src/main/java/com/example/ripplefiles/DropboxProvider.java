package com.example.ripplefiles;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.util.*;

public class DropboxProvider extends OAuthProvider {
    @Override public String id() { return "dropbox"; }
    @Override public String name() { return "Dropbox"; }
    @Override protected String authUrl() { return "https://www.dropbox.com/oauth2/authorize"; }
    @Override protected String tokenUrl() { return "https://api.dropboxapi.com/oauth2/token"; }
    @Override protected String clientId() { return CloudConfig.DROPBOX_APP_KEY; }
    @Override protected String redirectUri() { return CloudConfig.DROPBOX_REDIRECT; }
    @Override protected Map<String, String> extraAuthParams() {
        return Collections.singletonMap("token_access_type", "offline");
    }

    /** Dropbox-API-Arg يجب أن يكون ASCII فقط. */
    private static String ascii(String json) {
        StringBuilder sb = new StringBuilder();
        for (char ch : json.toCharArray()) {
            if (ch < 128) sb.append(ch); else sb.append(String.format("\\u%04x", (int) ch));
        }
        return sb.toString();
    }

    @Override public List<CloudItem> list(Context c, String folderId) throws Exception {
        String tk = token(c);
        List<CloudItem> out = new ArrayList<>();
        String res = Http.postJson("https://api.dropboxapi.com/2/files/list_folder", tk,
                new JSONObject().put("path", folderId).put("limit", 500).toString());
        while (true) {
            JSONObject j = new JSONObject(res);
            JSONArray arr = j.getJSONArray("entries");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject e = arr.getJSONObject(i);
                boolean folder = "folder".equals(e.getString(".tag"));
                out.add(new CloudItem(e.optString("path_display"), e.getString("name"), folder, e.optLong("size", 0), null));
            }
            if (!j.optBoolean("has_more")) break;
            res = Http.postJson("https://api.dropboxapi.com/2/files/list_folder/continue", tk,
                    new JSONObject().put("cursor", j.getString("cursor")).toString());
        }
        Collections.sort(out, (a, b) -> a.folder != b.folder ? (a.folder ? -1 : 1) : a.name.compareToIgnoreCase(b.name));
        return out;
    }

    @Override public File download(Context c, CloudItem item, File dir) throws Exception {
        HttpURLConnection con = Http.open("https://content.dropboxapi.com/2/files/download", "POST", token(c));
        con.setRequestProperty("Dropbox-API-Arg", ascii(new JSONObject().put("path", item.id).toString()));
        File dest = Http.unique(dir, item.name);
        try (InputStream in = Http.stream(con); OutputStream out = new FileOutputStream(dest)) { Http.copy(in, out); }
        return dest;
    }

    @Override public void upload(Context c, String folderId, String name, InputStream in) throws Exception {
        HttpURLConnection con = Http.open("https://content.dropboxapi.com/2/files/upload", "POST", token(c));
        String path = folderId + "/" + name;
        con.setRequestProperty("Dropbox-API-Arg", ascii(new JSONObject()
                .put("path", path).put("mode", "add").put("autorename", true).toString()));
        con.setRequestProperty("Content-Type", "application/octet-stream");
        con.setDoOutput(true);
        con.setChunkedStreamingMode(0);
        try (OutputStream out = con.getOutputStream()) { Http.copy(in, out); }
        Http.text(con); // الحد: 150MB للطلب الواحد
    }
}
