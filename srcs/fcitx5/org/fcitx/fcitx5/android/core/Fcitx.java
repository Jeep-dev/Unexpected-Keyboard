package org.fcitx.fcitx5.android.core;

public final class Fcitx {
    public interface EventListener {
        void onFcitxEvent(int type, Object[] params);
    }

    private static volatile EventListener sListener = null;
    private static volatile boolean sLoaded = false;

    public static synchronized void ensureLoaded() {
        if (sLoaded) return;
        System.loadLibrary("native-lib");
        sLoaded = true;
    }

    public static void setEventListener(EventListener listener) {
        sListener = listener;
    }

    public static void handleFcitxEvent(int type, Object[] params) {
        EventListener l = sListener;
        if (l != null) {
            l.onFcitxEvent(type, params);
        }
    }

    public static void showToast(String msg) {
        android.util.Log.i("UKPinyin", "Fcitx toast: " + msg);
    }

    public static native void startupFcitx(String locale, String appData, String appLib,
                                           String extData, String extCache, String[] extDomains);
    public static native void loopOnce();
    public static native void scheduleEmpty();
    public static native void exitFcitx();
    public static native void saveFcitxState();
    public static native void reloadFcitxConfig();
    public static native void setupLogStream(boolean verbose);

    public static native void activateInputContext(int uid, String pkg);
    public static native void deactivateInputContext(int uid);
    public static native void focusInputContext(boolean focus);
    public static native void focusInputContextOutIn();
    public static native void resetInputContext();
    public static native void setCapabilityFlags(long flags);
    public static native boolean isInputPanelEmpty();

    public static native void setEnabledInputMethods(String[] ims);
    public static native void setInputMethod(String im);
    public static native void nextInputMethod(boolean forward);
    public static native void toggleInputMethod();
    public static native InputMethodEntry inputMethodStatus();
    public static native InputMethodEntry[] listInputMethods();
    public static native InputMethodEntry[] availableInputMethods();

    public static native void sendKeyToFcitxChar(char c, int states, int code, boolean up, int timestamp);
    public static native void sendKeyToFcitxString(String key, int states, int code, boolean up, int timestamp);
    public static native void sendKeySymToFcitx(int sym, int states, int code, boolean up, int timestamp);

    public static native boolean selectCandidate(int idx);
    public static native CandidateWord[] getFcitxCandidates(int offset, int limit);
    public static native void offsetFcitxCandidatePage(int delta);
    public static native void setFcitxCandidatePagingMode(int mode);
    public static native void repositionCursor(int pos);

    public static native void setFcitxClipboard(String text, boolean isPassword);
    public static native RawConfig getFcitxGlobalConfig();
    public static native void setFcitxGlobalConfig(RawConfig config);
    public static native RawConfig getFcitxAddonConfig(String addon);
    public static native void setFcitxAddonConfig(String addon, RawConfig config);
    public static native RawConfig getFcitxAddonSubConfig(String addon, String path);
    public static native void setFcitxAddonSubConfig(String addon, String path, RawConfig config);
    public static native RawConfig getFcitxInputMethodConfig(String im);
    public static native void setFcitxInputMethodConfig(String im, RawConfig config);
    public static native AddonInfo[] getFcitxAddons();
    public static native void setFcitxAddonState(String[] names, boolean[] states);
    public static native Action[] getFcitxStatusAreaActions();
    public static native void activateUserInterfaceAction(int id);
    public static native CandidateAction[] getFcitxCandidateActions(int idx);
    public static native void triggerFcitxCandidateAction(int idx, int actionIdx);
    public static native void triggerFcitxCandidateListTabAction(int idx);
    public static native String getFcitxTranslation(String domain, String str);
    public static native void triggerQuickPhraseInput();
    public static native void triggerUnicodeInput();
}
