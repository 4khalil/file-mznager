package com.example.ripplefiles;

import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.os.*;
import android.view.*;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;

public class PdfViewerActivity extends AppCompatActivity {
    private PdfRenderer renderer;
    private ParcelFileDescriptor pfd;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        setContentView(rv);
        try {
            pfd = ParcelFileDescriptor.open(new File(getIntent().getStringExtra("path")), ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(pfd);
        } catch (Exception e) { finish(); return; }
        final int width = getResources().getDisplayMetrics().widthPixels;
        rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int t) {
                ImageView iv = new ImageView(p.getContext());
                iv.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
                iv.setAdjustViewBounds(true);
                iv.setPadding(0, 0, 0, 8);
                return new RecyclerView.ViewHolder(iv) {};
            }
            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
                synchronized (PdfViewerActivity.this) {
                    PdfRenderer.Page page = renderer.openPage(pos);
                    int height = width * page.getHeight() / page.getWidth();
                    Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                    bmp.eraseColor(0xFFFFFFFF);
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    page.close();
                    ((ImageView) h.itemView).setImageBitmap(bmp);
                }
            }
            @Override public int getItemCount() { return renderer.getPageCount(); }
        });
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { if (renderer != null) renderer.close(); if (pfd != null) pfd.close(); } catch (Exception ignored) {}
    }
}
