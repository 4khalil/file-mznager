package com.example.ripplefiles;

import java.util.*;

public final class CloudProviders {
    private CloudProviders() {}
    public static final List<CloudProvider> ALL = Collections.unmodifiableList(
            Arrays.asList(new DriveProvider(), new DropboxProvider(), new MegaProvider()));

    public static CloudProvider byId(String id) {
        for (CloudProvider p : ALL) if (p.id().equals(id)) return p;
        return null;
    }
}
