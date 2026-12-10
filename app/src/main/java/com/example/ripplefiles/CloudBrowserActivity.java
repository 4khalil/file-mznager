package com.example.ripplefiles;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import java.io.File;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CloudBrowserActivity extends AppCompatActivity {
    private CloudProvider provider;
    private final Deque<String> ids = new ArrayDeque<>();
    private final Deque<String> names = new ArrayDeque<>();
    private CloudAdapter adapter;
    private RecyclerView rv;
    private TextView crumb, msg;
    private View signInBox, progress;
    private MaterialButton signInBtn;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<String[]> picker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::upload);

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_cloud);
        provider = CloudProviders.byId(getIntent().getStringExtra("provider"));
        if (provider == null) { finish(); return; }
        ids.push(""); names.push(provider.name());

        MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.setTitle(provider.name());
        tb.inflateMenu(R.menu.cloud_menu);
        tb.setOnMenuItemClickListener(i -> {
            if (i.getItemId() == R.id.action_upload) picker.launch(new String[]{"*/*"});
            else if (i.getItemId() == R.id.action_signout) { provider.signOut(this); refreshState(); }
            return true;
        });
        crumb = findViewById(R.id.crumb);
        crumb.setTypeface(Typeface.MONOSPACE);
        msg = findViewById(R.id.msg);
        signInBox = findViewById(R.id.signInBox);
        signInBtn = findViewById(R.id.signInBtn);
        progress = findViewById(R.id.progress);
        rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CloudAdapter(this::onItem);
        rv.setAdapter(adapter);
        signInBtn.setOnClickListener(v -> startActivity(provider.buildAuthIntent(this)));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (ids.size() > 1) { ids.pop(); names.pop(); load(); } else finish();
            }
        });
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); }
    @Override protected void onResume() { super.onResume(); if (provider != null) refreshState(); }

    private void refreshState() {
        String problem = provider.setupProblem();
        if (problem != null) { show(problem, false); return; }
        if (!provider.isSignedIn(this)) { show("سجّل الدخول للوصول إلى ملفاتك في " + provider.name(), true); return; }
        signInBox.setVisibility(View.GONE);
        load();
    }

    private void show(String text, boolean button) {
        signInBox.setVisibility(View.VISIBLE);
        msg.setText(text);
        signInBtn.setVisibility(button ? View.VISIBLE : View.GONE);
        adapter.setItems(new ArrayList<>());
        crumb.setText("");
    }

    private void load() {
        List<String> parts = new ArrayList<>(names);
        Collections.reverse(parts);
        crumb.setText(android.text.TextUtils.join(" / ", parts));
        progress.setVisibility(View.VISIBLE);
        String folder = ids.peek();
        io.execute(() -> {
            try {
                List<CloudItem> list = provider.list(this, folder);
                ui.post(() -> { progress.setVisibility(View.GONE); adapter.setItems(list); rv.scheduleLayoutAnimation(); });
            } catch (Exception e) {
                ui.post(() -> { progress.setVisibility(View.GONE); toast("تعذّر التحميل: " + e.getMessage()); });
            }
        });
    }

    private void onItem(CloudItem it) {
        if (it.folder) { ids.push(it.id); names.push(it.name); load(); return; }
        new AlertDialog.Builder(this).setTitle("تنزيل؟")
                .setMessage(it.name + "\n" + FileUtils.humanSize(it.size))
                .setPositiveButton("تنزيل", (d, w) -> download(it))
                .setNegativeButton("إلغاء", null).show();
    }

    private void download(CloudItem it) {
        progress.setVisibility(View.VISIBLE);
        io.execute(() -> {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "RippleFiles");
                if (!dir.exists() && !dir.mkdirs()) throw new Exception("تعذّر إنشاء المجلد");
                File f = provider.download(this, it, dir);
                ui.post(() -> { progress.setVisibility(View.GONE); toast("تم الحفظ: " + f.getAbsolutePath()); });
            } catch (Exception e) {
                ui.post(() -> { progress.setVisibility(View.GONE); toast("فشل التنزيل: " + e.getMessage()); });
            }
        });
    }

    private void upload(Uri uri) {
        if (uri == null) return;
        String name = "file";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = c.getString(i);
            }
        }
        final String fname = name;
        final String folder = ids.peek();
        progress.setVisibility(View.VISIBLE);
        io.execute(() -> {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                provider.upload(this, folder, fname, in);
                ui.post(() -> { toast("تم الرفع: " + fname); load(); });
            } catch (Exception e) {
                ui.post(() -> { progress.setVisibility(View.GONE); toast("فشل الرفع: " + e.getMessage()); });
            }
        });
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    @Override protected void onDestroy() { super.onDestroy(); io.shutdownNow(); }
}
