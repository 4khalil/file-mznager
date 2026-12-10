package com.example.ripplefiles;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.widget.Toast;
import java.util.concurrent.Executors;

/** تستقبل عودة المتصفح بعد تسجيل الدخول وتبدّل الرمز. */
public class OAuthRedirectActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Uri u = getIntent().getData();
        if (u == null) { finish(); return; }
        CloudProvider p = CloudProviders.byId("ripplefiles".equals(u.getScheme()) ? "dropbox" : "google");
        Handler ui = new Handler(Looper.getMainLooper());
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                p.handleRedirect(getApplicationContext(), u);
                ui.post(() -> {
                    startActivity(new Intent(this, CloudBrowserActivity.class)
                            .putExtra("provider", p.id())
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                    finish();
                });
            } catch (Exception e) {
                ui.post(() -> { Toast.makeText(this, "فشل تسجيل الدخول: " + e.getMessage(), Toast.LENGTH_LONG).show(); finish(); });
            }
        });
    }
}
