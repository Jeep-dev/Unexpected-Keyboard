package org.fcitx.fcitx5.android.core;

public final class Action {
    public final int id;
    public final boolean isSeparator;
    public final boolean isCheckable;
    public final boolean isChecked;
    public final String name;
    public final String icon;
    public final String shortText;
    public final String longText;
    public final Action[] menu;

    public Action(int id, boolean isSeparator, boolean isCheckable, boolean isChecked,
                  String name, String icon, String shortText, String longText, Action[] menu) {
        this.id = id;
        this.isSeparator = isSeparator;
        this.isCheckable = isCheckable;
        this.isChecked = isChecked;
        this.name = name;
        this.icon = icon;
        this.shortText = shortText;
        this.longText = longText;
        this.menu = menu;
    }
}
