package com.example.ripplefiles;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

/** تخزين الرموز مشفّراً عبر Android Keystore. */
final class TokenStore {
    private static SharedPreferences cached;
    private TokenStore() {}

    static synchronized SharedPreferences prefs(Context c) {
        if (cached == null) {
            try {
                Context app = c.getApplicationContext();
                MasterKey mk = new MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
                cached = EncryptedSharedPreferences.create(app, "cloud_tokens", mk,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        return cached;
    }
}
