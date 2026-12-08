package org.fcitx.fcitx5.android.core;

public final class FormattedText {
    public final String[] strs;
    public final int[] formats;
    public final int cursor;
    public final String text;

    public FormattedText() {
        this(new String[0], new int[0], -1);
    }

    public FormattedText(String[] strs, int[] formats, int cursor) {
        this.strs = strs != null ? strs : new String[0];
        this.formats = formats != null ? formats : new int[0];
        this.cursor = cursor;
        StringBuilder sb = new StringBuilder();
        for (String s : this.strs) {
            if (s != null) sb.append(s);
        }
        this.text = sb.toString();
    }

    public static FormattedText fromByteCursor(String[] strs, int[] formats, int cursor) {
        return new FormattedText(strs, formats, cursor);
    }

    @Override
    public String toString() {
        return text;
    }
}
