package org.fcitx.fcitx5.android.core;

public final class InputMethodEntry {
    public final String uniqueName;
    public final String name;
    public final String icon;
    public final String nativeName;
    public final String label;
    public final String languageCode;
    public final String addon;
    public final boolean isConfigurable;
    public final String subMode;
    public final String subModeLabel;
    public final String subModeIcon;

    public InputMethodEntry(String uniqueName, String name, String icon, String nativeName,
                            String label, String languageCode, String addon, boolean isConfigurable) {
        this(uniqueName, name, icon, nativeName, label, languageCode, addon, isConfigurable, "", "", "");
    }

    public InputMethodEntry(String uniqueName, String name, String icon, String nativeName,
                            String label, String languageCode, String addon, boolean isConfigurable,
                            String subMode, String subModeLabel, String subModeIcon) {
        this.uniqueName = uniqueName;
        this.name = name;
        this.icon = icon;
        this.nativeName = nativeName;
        this.label = label;
        this.languageCode = languageCode;
        this.addon = addon;
        this.isConfigurable = isConfigurable;
        this.subMode = subMode;
        this.subModeLabel = subModeLabel;
        this.subModeIcon = subModeIcon;
    }
}
