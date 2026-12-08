package org.fcitx.fcitx5.android.core;

public final class CandidateWord {
    public final String label;
    public final String text;
    public final String comment;
    public final boolean spaceBetweenComment;

    public CandidateWord(String label, String text, String comment, boolean spaceBetweenComment) {
        this.label = label;
        this.text = text;
        this.comment = comment;
        this.spaceBetweenComment = spaceBetweenComment;
    }

    public CandidateWord(String label, String text, String comment) {
        this(label, text, comment, true);
    }
}
