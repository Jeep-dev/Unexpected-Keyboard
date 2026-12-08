package org.fcitx.fcitx5.android.core;

public final class AddonInfo {
    public final String uniqueName;
    public final String name;
    public final String comment;
    public final int category;
    public final boolean isConfigurable;
    public final boolean enabled;
    public final boolean defaultEnabled;
    public final boolean onDemand;
    public final String[] dependencies;
    public final String[] optionalDependencies;

    public AddonInfo(String uniqueName, String name, String comment, int category,
                     boolean isConfigurable, boolean enabled, boolean defaultEnabled,
                     boolean onDemand, String[] dependencies, String[] optionalDependencies) {
        this.uniqueName = uniqueName;
        this.name = name;
        this.comment = comment;
        this.category = category;
        this.isConfigurable = isConfigurable;
        this.enabled = enabled;
        this.defaultEnabled = defaultEnabled;
        this.onDemand = onDemand;
        this.dependencies = dependencies;
        this.optionalDependencies = optionalDependencies;
    }
}
