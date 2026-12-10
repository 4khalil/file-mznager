package com.example.ripplefiles;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;

public class CloudAdapter extends RecyclerView.Adapter<FileAdapter.VH> {
    public interface Listener { void onClick(CloudItem i); }
    private List<CloudItem> items = new ArrayList<>();
    private final Listener l;
    public CloudAdapter(Listener l) { this.l = l; }
    public void setItems(List<CloudItem> list) { items = list; notifyDataSetChanged(); }

    @NonNull @Override public FileAdapter.VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new FileAdapter.VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_file, p, false));
    }

    @Override public void onBindViewHolder(@NonNull FileAdapter.VH h, int pos) {
        CloudItem it = items.get(pos);
        android.content.Context c = h.itemView.getContext();
        Style.card(h.card, false);
        h.name.setTypeface(Style.nameFont(c), Typeface.BOLD);
        h.name.setTextSize(Style.textSize(c));
        h.meta.setTypeface(Typeface.MONOSPACE);
        h.idx.setTypeface(Typeface.MONOSPACE);
        h.idx.setText(String.format(Locale.US, "%02d", pos + 1));
        h.name.setText(it.name);
        h.icon.setText(it.folder ? "📁" : "📄");
        h.bar.setBackgroundColor(it.folder ? Style.accent(c) : Color.TRANSPARENT);
        h.meta.setText(it.folder ? "مجلد" : FileUtils.humanSize(it.size));
        FileAdapter.pressEffect(h.itemView);
        h.itemView.setOnClickListener(v -> l.onClick(it));
    }

    @Override public int getItemCount() { return items.size(); }
}
