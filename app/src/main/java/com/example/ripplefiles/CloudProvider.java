package com.example.ripplefiles;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import java.io.InputStream;
import java.util.List;

/** واجهة موحّدة للتخزين السحابي. جميع دوال الشبكة تُستدعى من خيط خلفي. */
public interface CloudProvider {
    String id();
    String name();
    /** null إن كان جاهزاً، وإلا رسالة تشرح ما ينقص. */
    String setupProblem();
    boolean isSignedIn(Context c);
    Intent buildAuthIntent(Context c);
    void handleRedirect(Context c, Uri uri) throws Exception;
    /** folderId فارغ = الجذر. */
    List<CloudItem> list(Context c, String folderId) throws Exception;
    File download(Context c, CloudItem item, File dir) throws Exception;
    void upload(Context c, String folderId, String name, InputStream in) throws Exception;
    void signOut(Context c);
}
