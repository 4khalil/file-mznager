package com.example.ripplefiles;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;
import org.json.JSONObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;

/** OAuth2 Authorization Code + PKCE (بدون سر عميل) مع تجديد الرمز تلقائياً. */
abstract class OAuthProvider implements CloudProvider {
    private static final SecureRandom RNG = new SecureRandom();

    protected abstract String authUrl();
    protected abstract String tokenUrl();
    protected abstract String clientId();
    protected abstract String redirectUri();
    protected Map<String, String> extraAuthParams() { return Collections.emptyMap(); }

    private String k(String s) { return id() + "_" + s; }

    private static String rand(int bytes) {
        byte[] b = new byte[bytes];
        RNG.nextBytes(b);
        return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
    }

    @Override public String setupProblem() {
        return clientId().startsWith("YOUR_") ? "أضف مفتاح " + name() + " في CloudConfig.java ثم أعد البناء." : null;
    }

    @Override public boolean isSignedIn(Context c) {
        return TokenStore.prefs(c).contains(k("refresh"));
    }

    @Override public Intent buildAuthIntent(Context c) {
        try {
            String verifier = rand(48);
            String challenge = Base64.encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)),
                    Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
            String state = rand(16);
            TokenStore.prefs(c).edit().putString(k("verifier"), verifier).putString(k("state"), state).apply();

            Uri.Builder b = Uri.parse(authUrl()).buildUpon()
                    .appendQueryParameter("client_id", clientId())
                    .appendQueryParameter("response_type", "code")
                    .appendQueryParameter("redirect_uri", redirectUri())
                    .appendQueryParameter("code_challenge", challenge)
                    .appendQueryParameter("code_challenge_method", "S256")
                    .appendQueryParameter("state", state);
            for (Map.Entry<String, String> e : extraAuthParams().entrySet())
                b.appendQueryParameter(e.getKey(), e.getValue());
            return new Intent(Intent.ACTION_VIEW, b.build());
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    @Override public void handleRedirect(Context c, Uri uri) throws Exception {
        SharedPreferences p = TokenStore.prefs(c);
        String err = uri.getQueryParameter("error");
        if (err != null) throw new IOException(err);
        if (!Objects.equals(p.getString(k("state"), null), uri.getQueryParameter("state")))
            throw new IOException("state mismatch");
        String code = uri.getQueryParameter("code");
        if (code == null) throw new IOException("no code");

        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "authorization_code");
        f.put("code", code);
        f.put("client_id", clientId());
        f.put("redirect_uri", redirectUri());
        f.put("code_verifier", p.getString(k("verifier"), ""));
        store(c, new JSONObject(Http.postForm(tokenUrl(), f)));
        p.edit().remove(k("verifier")).remove(k("state")).apply();
    }

    private void store(Context c, JSONObject j) throws Exception {
        SharedPreferences.Editor e = TokenStore.prefs(c).edit();
        e.putString(k("access"), j.getString("access_token"));
        e.putLong(k("exp"), System.currentTimeMillis() + (j.optLong("expires_in", 3600) - 60) * 1000);
        if (j.has("refresh_token")) e.putString(k("refresh"), j.getString("refresh_token"));
        e.apply();
    }

    protected synchronized String token(Context c) throws Exception {
        SharedPreferences p = TokenStore.prefs(c);
        String access = p.getString(k("access"), null);
        if (access != null && System.currentTimeMillis() < p.getLong(k("exp"), 0)) return access;
        String refresh = p.getString(k("refresh"), null);
        if (refresh == null) throw new IOException("غير مسجّل الدخول");
        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "refresh_token");
        f.put("refresh_token", refresh);
        f.put("client_id", clientId());
        JSONObject j = new JSONObject(Http.postForm(tokenUrl(), f));
        store(c, j);
        return j.getString("access_token");
    }

    @Override public void signOut(Context c) {
        TokenStore.prefs(c).edit().remove(k("access")).remove(k("exp")).remove(k("refresh")).apply();
    }
}
