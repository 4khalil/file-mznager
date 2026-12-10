package com.example.ripplefiles;

import android.os.Bundle;
import android.util.Xml;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import org.xmlpull.v1.XmlPullParser;
import java.io.File;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** عرض نصي لملفات DOCX (يستخرج النص من word/document.xml). */
public class DocxViewerActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView tv = new TextView(this);
        int p = (int) (16 * getResources().getDisplayMetrics().density);
        tv.setPadding(p, p * 2, p, p);
        tv.setTextSize(16);
        tv.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        setContentView(sv);
        try { tv.setText(extract(new File(getIntent().getStringExtra("path")))); }
        catch (Exception e) { tv.setText("تعذّر فتح الملف: " + e.getMessage()); }
    }

    private String extract(File f) throws Exception {
        try (ZipFile zf = new ZipFile(f)) {
            ZipEntry e = zf.getEntry("word/document.xml");
            if (e == null) throw new Exception("ملف غير صالح");
            try (InputStream in = zf.getInputStream(e)) {
                XmlPullParser xp = Xml.newPullParser();
                xp.setInput(in, "UTF-8");
                StringBuilder sb = new StringBuilder();
                boolean inText = false;
                for (int t = xp.getEventType(); t != XmlPullParser.END_DOCUMENT; t = xp.next()) {
                    if (t == XmlPullParser.START_TAG) {
                        if ("t".equals(xp.getName())) inText = true;
                        else if ("tab".equals(xp.getName())) sb.append('\t');
                        else if ("br".equals(xp.getName())) sb.append('\n');
                    } else if (t == XmlPullParser.TEXT && inText) sb.append(xp.getText());
                    else if (t == XmlPullParser.END_TAG) {
                        if ("t".equals(xp.getName())) inText = false;
                        else if ("p".equals(xp.getName())) sb.append("\n\n");
                    }
                }
                return sb.toString();
            }
        }
    }
}
