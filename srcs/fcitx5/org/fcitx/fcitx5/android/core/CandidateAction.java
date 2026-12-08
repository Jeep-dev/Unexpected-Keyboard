package org.fcitx.fcitx5.android.core;

public final class CandidateAction {
    public final int id;
    public final String text;
    public final boolean isSeparator;
    public final String icon;
    public final boolean isCheckable;
    public final boolean isChecked;

    public CandidateAction(int id, String text, boolean isSeparator,
                           String icon, boolean isCheckable, boolean isChecked) {
        this.id = id;
        this.text = text;
        this.isSeparator = isSeparator;
        this.icon = icon;
        this.isCheckable = isCheckable;
        this.isChecked = isChecked;
    }
}
