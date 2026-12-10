package com.example.ripplefiles;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import java.io.File;
import java.text.DateFormat;
import java.util.*;

public class FileAdapter extends RecyclerView.Adapter<FileAdapter.VH> {
    public interface Listener { void onClick(File f); void onLongClick(File f); }

    private List<File> items = new ArrayList<>();
    private final Set<File> selected = new LinkedHashSet<>();
    private final Listener listener;

    public FileAdapter(Listener l) { this.listener = l; }

    public void setItems(List<File> list) { items = list; selected.clear(); notifyDataSetChanged(); }
    public void toggle(File f) { if (!selected.remove(f)) selected.add(f); notifyDataSetChanged(); }
    public void clearSelection() { selected.clear(); notifyDataSetChanged(); }
    public List<File> getSelected() { return new ArrayList<>(selected); }
    public boolean hasSelection() { return !selected.isEmpty(); }

    static class VH extends RecyclerView.ViewHolder {
        MaterialCardView card; TextView idx, icon, name, meta; View bar;
        VH(View v) {
            super(v);
            card = v.findViewById(R.id.card); idx = v.findViewById(R.id.idx);
            icon = v.findViewById(R.id.icon); name = v.findViewById(R.id.name);
            meta = v.findViewById(R.id.meta); bar = v.findViewById(R.id.bar);
        }
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
        return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_file, p, false));
    }

    /** ضغط بصري: يصغر عند اللمس ثم يرتد بنابض عند الإفلات. */
    static void pressEffect(View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();
                    spring(view, DynamicAnimation.SCALE_X);
                    spring(view, DynamicAnimation.SCALE_Y);
                    break;
            }
            return false;
        });
    }

    private static void spring(View v, DynamicAnimation.ViewProperty prop) {
        SpringAnimation s = new SpringAnimation(v, prop, 1f);
        s.getSpring().setDampingRatio(SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY)
                .setStiffness(SpringForce.STIFFNESS_MEDIUM);
        s.start();
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        File f = items.get(pos);
        Context c = h.itemView.getContext();
        boolean sel = selected.contains(f);

        Style.card(h.card, sel);
        h.name.setTypeface(Style.nameFont(c), Typeface.BOLD);
        h.name.setTextSize(Style.textSize(c));
        h.meta.setTypeface(Typeface.MONOSPACE);
        h.idx.setTypeface(Typeface.MONOSPACE);
        h.idx.setText(String.format(Locale.US, "%02d", pos + 1));
        h.name.setText(f.getName());
        h.icon.setText(icon(f));
        h.bar.setBackgroundColor(f.isDirectory() ? Style.accent(c) : Color.TRANSPARENT);

        if (f.isDirectory()) {
            String[] kids = f.list();
            h.meta.setText((kids == null ? 0 : kids.length) + " عنصر");
        } else {
            h.meta.setText(FileUtils.humanSize(f.length()) + "  ·  "
                    + DateFormat.getDateInstance().format(new Date(f.lastModified())));
        }
        pressEffect(h.itemView);
        h.itemView.setOnClickListener(v -> listener.onClick(f));
        h.itemView.setOnLongClickListener(v -> { listener.onLongClick(f); return true; });
    }

    private String icon(File f) {
        if (f.isDirectory()) return "📁";
        switch (FileUtils.category(f)) {
            case "صور": return "🖼️"; case "فيديو": return "🎬"; case "صوت": return "🎵";
            case "مستندات": return "📄"; case "أرشيف": return "📦"; case "تطبيقات": return "🤖";
            default: return "📎";
        }
    }

    @Override public int getItemCount() { return items.size(); }
}
