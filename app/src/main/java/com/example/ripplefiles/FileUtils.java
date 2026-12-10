package com.example.ripplefiles;

import java.io.*;
import java.util.*;
import java.util.zip.*;

public final class FileUtils {
    private FileUtils() {}

    public static List<File> list(File dir) {
        File[] arr = dir.listFiles();
        List<File> out = new ArrayList<>();
        if (arr != null) out.addAll(Arrays.asList(arr));
        Collections.sort(out, (a, b) -> {
            if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });
        return out;
    }

    public static String ext(File f) {
        String n = f.getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    public static String humanSize(long b) {
        if (b < 1024) return b + " B";
        double v = b; String[] u = {"KB", "MB", "GB", "TB"}; int i = -1;
        do { v /= 1024; i++; } while (v >= 1024 && i < u.length - 1);
        return String.format(Locale.US, "%.1f %s", v, u[i]);
    }

    /** استخراج ZIP مع الحماية من Zip Slip */
    public static void unzip(File zip, File destDir) throws IOException {
        if (!destDir.exists() && !destDir.mkdirs()) throw new IOException("mkdir failed");
        String root = destDir.getCanonicalPath() + File.separator;
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)))) {
            ZipEntry e;
            byte[] buf = new byte[8192];
            while ((e = zis.getNextEntry()) != null) {
                File out = new File(destDir, e.getName());
                if (!out.getCanonicalPath().startsWith(root)) throw new IOException("Bad entry: " + e.getName());
                if (e.isDirectory()) { out.mkdirs(); continue; }
                out.getParentFile().mkdirs();
                try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out))) {
                    int n; while ((n = zis.read(buf)) > 0) os.write(buf, 0, n);
                }
            }
        }
    }

    /** إعادة تسمية دفعية: prefix_001.ext */
    public static int batchRename(List<File> files, String prefix) {
        int ok = 0, i = 1;
        for (File f : files) {
            String e = ext(f);
            String name = String.format(Locale.US, "%s_%03d%s", prefix, i++, e.isEmpty() ? "" : "." + e);
            File target = new File(f.getParentFile(), name);
            if (!target.exists() && f.renameTo(target)) ok++;
        }
        return ok;
    }

    public static boolean deleteRecursive(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursive(k);
        return f.delete();
    }

    public static String category(File f) {
        switch (ext(f)) {
            case "jpg": case "jpeg": case "png": case "gif": case "webp": case "heic": return "صور";
            case "mp4": case "mkv": case "avi": case "mov": case "webm": return "فيديو";
            case "mp3": case "wav": case "flac": case "m4a": case "ogg": return "صوت";
            case "pdf": case "doc": case "docx": case "txt": case "xls": case "xlsx": case "ppt": case "pptx": return "مستندات";
            case "zip": case "rar": case "7z": case "tar": case "gz": return "أرشيف";
            case "apk": return "تطبيقات";
            default: return "أخرى";
        }
    }

    public static void analyze(File dir, Map<String, Long> acc) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) analyze(k, acc);
            else { String c = category(k); Long old = acc.get(c); acc.put(c, (old == null ? 0 : old) + k.length()); }
        }
    }
}
