package org.fcitx.fcitx5.android.core;

public final class RawConfig {
    public String name;
    public String value;
    public String comment;
    public RawConfig[] subItems;

    public RawConfig() {
        this("", "", "", null);
    }

    public RawConfig(String name, String value, String comment, RawConfig[] subItems) {
        this.name = name;
        this.value = value;
        this.comment = comment;
        this.subItems = subItems;
    }

    public void setSubItems(RawConfig[] items) {
        this.subItems = items;
    }
}
