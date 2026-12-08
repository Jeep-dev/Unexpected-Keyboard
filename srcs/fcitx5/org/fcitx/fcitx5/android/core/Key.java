package org.fcitx.fcitx5.android.core;

public final class Key {
    public final int sym;
    public final int states;
    public final String localizedString;
    public final String normalizedString;

    public Key(int sym, int states, String localizedString, String normalizedString) {
        this.sym = sym;
        this.states = states;
        this.localizedString = localizedString;
        this.normalizedString = normalizedString;
    }

    public static native Key create(int sym, int states);
    public static native Key parse(String s);
}
