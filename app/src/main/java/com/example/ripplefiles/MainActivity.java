package com.example.ripplefiles;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.*;
import androidx.appcompat.view.ActionMode;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private final File root = Environment.getExternalStorageDirectory();
    private File current = root;
    private FileAdapter adapter;
    private RecyclerView rv;
    private SkylineView skyline;
    private TextView pathView;
    private ActionMode actionMode;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        AppCompatDelegate.setDefaultNightMode(getSharedPreferences("prefs", 0).getInt("night", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        TextView title = findViewById(R.id.title);
        title.setTypeface(Style.nameFont(this), Typeface.BOLD);
        skyline = findViewById(R.id.skyline);
        pathView = findViewById(R.id.pathView);
        pathView.setTypeface(Typeface.MONOSPACE);

        MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.inflateMenu(R.menu.main_menu);
        tb.setOnMenuItemClickListener(i -> {
            int id = i.getItemId();
            if (id == R.id.action_analysis) startActivity(new Intent(this, StorageAnalysisActivity.class));
            else if (id == R.id.action_settings) startActivity(new Intent(this, SettingsActivity.class));
            else if (id == R.id.action_cloud) pickCloud();
            return true;
        });

        rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FileAdapter(new FileAdapter.Listener() {
            @Override public void onClick(File f) { handleClick(f); }
            @Override public void onLongClick(File f) { handleLongClick(f); }
        });
        rv.setAdapter(adapter);
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(RecyclerView r, int dx, int dy) { skyline.addParallax(-dy * 0.6f); }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (actionMode != null) { actionMode.finish(); return; }
                File parent = current.getParentFile();
                if (!current.equals(root) && parent != null) load(parent); else finish();
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        skyline.refreshColors();
        ((TextView) findViewById(R.id.title)).setTypeface(Style.nameFont(this), Typeface.BOLD);
        if (hasAccess()) load(current); else requestAccess();
    }

    private void pickCloud() {
        List<CloudProvider> all = CloudProviders.ALL;
        String[] names = new String[all.size()];
        for (int i = 0; i < names.length; i++) names[i] = all.get(i).name();
        new AlertDialog.Builder(this).setTitle("التخزين السحابي").setItems(names, (d, w) ->
                startActivity(new Intent(this, CloudBrowserActivity.class).putExtra("provider", all.get(w).id()))).show();
    }

    private boolean hasAccess() {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName())));
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        super.onRequestPermissionsResult(rc, p, r);
        if (hasAccess()) load(current);
    }

    private void load(File dir) {
        current = dir;
        pathView.setText(dir.getAbsolutePath());
        io.execute(() -> {
            List<File> list = FileUtils.list(dir);
            ui.post(() -> { adapter.setItems(list); rv.scheduleLayoutAnimation(); });
        });
    }

    private void handleClick(File f) {
        if (actionMode != null) { adapter.toggle(f); updateTitle(); return; }
        if (f.isDirectory()) { load(f); return; }
        switch (FileUtils.ext(f)) {
            case "pdf": startActivity(new Intent(this, PdfViewerActivity.class).putExtra("path", f.getAbsolutePath())); break;
            case "docx": startActivity(new Intent(this, DocxViewerActivity.class).putExtra("path", f.getAbsolutePath())); break;
            case "zip": askUnzip(f); break;
            default: openExternal(f);
        }
    }

    private void handleLongClick(File f) {
        if (actionMode == null) actionMode = startSupportActionMode(callback);
        adapter.toggle(f);
        updateTitle();
    }

    private void updateTitle() {
        if (actionMode == null) return;
        if (!adapter.hasSelection()) { actionMode.finish(); return; }
        actionMode.setTitle(adapter.getSelected().size() + " محدد");
    }

    private final ActionMode.Callback callback = new ActionMode.Callback() {
        @Override public boolean onCreateActionMode(ActionMode m, Menu menu) { m.getMenuInflater().inflate(R.menu.selection_menu, menu); return true; }
        @Override public boolean onPrepareActionMode(ActionMode m, Menu menu) { return false; }
        @Override public boolean onActionItemClicked(ActionMode m, MenuItem i) {
            if (i.getItemId() == R.id.action_rename) askRename();
            else if (i.getItemId() == R.id.action_delete) askDelete();
            return true;
        }
        @Override public void onDestroyActionMode(ActionMode m) { actionMode = null; adapter.clearSelection(); }
    };

    private void askRename() {
        EditText et = new EditText(this);
        et.setHint("البادئة، مثل: photo");
        new AlertDialog.Builder(this).setTitle("إعادة تسمية دفعية").setView(et)
                .setPositiveButton("تنفيذ", (d, w) -> {
                    String prefix = et.getText().toString().trim();
                    if (prefix.isEmpty()) return;
                    List<File> sel = adapter.getSelected();
                    io.execute(() -> {
                        int n = FileUtils.batchRename(sel, prefix);
                        ui.post(() -> {
                            Toast.makeText(this, "تمت إعادة تسمية " + n + " ملف", Toast.LENGTH_SHORT).show();
                            if (actionMode != null) actionMode.finish();
                            load(current);
                        });
                    });
                }).setNegativeButton("إلغاء", null).show();
    }

    private void askDelete() {
        List<File> sel = adapter.getSelected();
        new AlertDialog.Builder(this).setTitle("حذف " + sel.size() + " عنصر؟")
                .setMessage("لا يمكن التراجع عن هذا الإجراء.")
                .setPositiveButton("حذف", (d, w) -> io.execute(() -> {
                    for (File f : sel) FileUtils.deleteRecursive(f);
                    ui.post(() -> { if (actionMode != null) actionMode.finish(); load(current); });
                })).setNegativeButton("إلغاء", null).show();
    }

    private void askUnzip(File zip) {
        String base = zip.getName().replaceAll("\\.zip$", "");
        new AlertDialog.Builder(this).setTitle("استخراج الأرشيف؟").setMessage(zip.getName())
                .setPositiveButton("استخراج هنا", (d, w) -> io.execute(() -> {
                    try {
                        FileUtils.unzip(zip, new File(zip.getParentFile(), base));
                        ui.post(() -> { Toast.makeText(this, "تم الاستخراج", Toast.LENGTH_SHORT).show(); load(current); });
                    } catch (Exception e) {
                        ui.post(() -> Toast.makeText(this, "فشل: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                })).setNegativeButton("إلغاء", null).show();
    }

    private void openExternal(File f) {
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(FileUtils.ext(f));
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", f);
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime == null ? "*/*" : mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(i); } catch (Exception e) { Toast.makeText(this, "لا يوجد تطبيق لفتح الملف", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onDestroy() { super.onDestroy(); io.shutdownNow(); }
}
