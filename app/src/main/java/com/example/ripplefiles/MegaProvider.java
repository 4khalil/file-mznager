package com.example.ripplefiles;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import java.io.InputStream;
import java.util.List;

/**
 * MEGA: تشفير الملفات يتم على جهة العميل (E2EE) ولا توجد واجهة REST بسيطة مثل Drive/Dropbox.
 * للتفعيل: ابنِ MEGA SDK الرسمي لأندرويد (github.com/meganz/sdk → bindings/java) أو أضف aar جاهزاً،
 * ثم نفّذ الدوال أدناه عبر MegaApiAndroid (login / getChildren / startDownload / startUpload).
 */
public class MegaProvider implements CloudProvider {
    @Override public String id() { return "mega"; }
    @Override public String name() { return "MEGA (يحتاج MEGA SDK)"; }
    @Override public String setupProblem() {
        return "MEGA يتطلب MEGA SDK الرسمي (مكتبة native) بسبب التشفير من جهة العميل.\nراجع التعليق في MegaProvider.java.";
    }
    private static UnsupportedOperationException nope() { return new UnsupportedOperationException("MEGA SDK غير مضاف"); }
    @Override public boolean isSignedIn(Context c) { return false; }
    @Override public Intent buildAuthIntent(Context c) { throw nope(); }
    @Override public void handleRedirect(Context c, Uri uri) { throw nope(); }
    @Override public List<CloudItem> list(Context c, String folderId) { throw nope(); }
    @Override public File download(Context c, CloudItem item, File dir) { throw nope(); }
    @Override public void upload(Context c, String folderId, String name, InputStream in) { throw nope(); }
    @Override public void signOut(Context c) {}
}
