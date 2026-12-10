package com.example.ripplefiles;

public class CloudItem {
    public final String id, name, mime;
    public final boolean folder;
    public final long size;
    public CloudItem(String id, String name, boolean folder, long size, String mime) {
        this.id = id; this.name = name; this.folder = folder; this.size = size; this.mime = mime;
    }
}
