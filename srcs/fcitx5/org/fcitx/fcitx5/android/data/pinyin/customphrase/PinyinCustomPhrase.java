package org.fcitx.fcitx5.android.data.pinyin.customphrase;

public final class PinyinCustomPhrase {
    public final String key;
    public final int order;
    public final String value;

    public PinyinCustomPhrase(String key, int order, String value) {
        this.key = key;
        this.order = order;
        this.value = value;
    }
}
