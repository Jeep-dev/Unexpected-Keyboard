package juloo.keyboard2.pinyin;

import android.content.Context;
import android.content.res.AssetManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;

import org.fcitx.fcitx5.android.core.CandidateWord;
import org.fcitx.fcitx5.android.core.Fcitx;
import org.fcitx.fcitx5.android.core.FormattedText;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Embedded Fcitx5 native Pinyin engine (libime-pinyin + zh_CN.lm + sc.dict).
 * Runs all Fcitx5 JNI calls on a single dedicated worker thread.
 */
public final class PinyinEngine implements Fcitx.EventListener {
    private static final String TAG = "UKPinyin";
    private static final String ASSET_VERSION_MARKER = "v2_fcitx5_pinyin";
    private static final int FETCH_CANDIDATES_LIMIT = 40;

    // FcitxEvent.EventType ordinals
    private static final int EVT_CANDIDATE = 0;
    private static final int EVT_COMMIT = 1;
    private static final int EVT_CLIENT_PREEDIT = 2;
    private static final int EVT_INPUT_PANEL = 3;
    private static final int EVT_READY = 4;
    private static final int EVT_KEY = 5;
    private static final int EVT_PAGED_CANDIDATE = 9;

    // Capability flags: ClientSideUI | Preedit | FormattedPreedit | ClientSideInputPanel
    private static final long CAP_FLAGS = (1L << 0) | (1L << 1) | (1L << 4) | (1L << 39);

    public static final int KEYSYM_BACKSPACE = 0xff08;
    public static final int KEYSYM_RETURN = 0xff0d;
    public static final int KEYSYM_ESCAPE = 0xff1b;
    public static final int KEYSYM_SPACE = 0x0020;

    public interface Callback {
        void onEngineReady();
        void onCommit(String text);
        void onPreedit(String preedit);
        void onCandidates(String[] candidates);
        void onForwardKey(int keyCode, String text);
    }

    private static PinyinEngine sInstance;

    public static synchronized PinyinEngine getInstance(Context ctx) {
        if (sInstance == null) {
            sInstance = new PinyinEngine(ctx.getApplicationContext());
        }
        return sInstance;
    }

    private final Context _appCtx;
    private final Handler _mainHandler = new Handler(Looper.getMainLooper());
    private final ConcurrentLinkedQueue<Runnable> _queue = new ConcurrentLinkedQueue<>();

    private volatile Callback _callback;
    private volatile boolean _started = false;
    private volatile boolean _ready = false;
    private volatile boolean _pendingComposing = false;
    private volatile String _clientPreedit = "";
    private volatile String _panelPreedit = "";
    private volatile String _currentPreedit = "";
    private volatile String[] _currentCandidates = new String[0];
    private Thread _worker;

    private PinyinEngine(Context appCtx) {
        _appCtx = appCtx;
    }

    public void setCallback(Callback cb) {
        _callback = cb;
        if (_ready && cb != null) {
            _mainHandler.post(cb::onEngineReady);
        }
    }

    public boolean isReady() {
        return _ready;
    }

    public boolean hasPreedit() {
        String p = _currentPreedit;
        return p != null && !p.isEmpty();
    }

    public boolean hasPreeditOrPending() {
        return _pendingComposing || hasPreedit();
    }

    public String getCurrentPreedit() {
        return _currentPreedit;
    }

    public String[] getCurrentCandidates() {
        return _currentCandidates;
    }

    public synchronized void start() {
        if (_started) return;
        _started = true;
        _worker = new Thread(this::runEngineLoop, "Fcitx5PinyinThread");
        _worker.setDaemon(true);
        _worker.start();
    }

    private void runEngineLoop() {
        try {
            File dataRoot = new File(_appCtx.getFilesDir(), "fcitx5_data");
            File userRoot = new File(_appCtx.getFilesDir(), "fcitx5_user");
            File cacheRoot = new File(_appCtx.getCacheDir(), "fcitx5_cache");
            dataRoot.mkdirs();
            userRoot.mkdirs();
            cacheRoot.mkdirs();

            boolean upgraded = extractAssetsIfNeeded(dataRoot);
            ensureDefaultConfig(userRoot, upgraded);

            Fcitx.setEventListener(this);
            Fcitx.ensureLoaded();

            String nativeLibDir = _appCtx.getApplicationInfo().nativeLibraryDir;
            Log.i(TAG, "Starting embedded Fcitx5: data=" + dataRoot + " lib=" + nativeLibDir);

            Fcitx.startupFcitx(
                    "zh_CN:zh:en_US:en",
                    dataRoot.getAbsolutePath(),
                    nativeLibDir,
                    userRoot.getAbsolutePath(),
                    cacheRoot.getAbsolutePath(),
                    new String[0]
            );

            while (!Thread.currentThread().isInterrupted()) {
                Runnable task;
                while ((task = _queue.poll()) != null) {
                    try {
                        task.run();
                    } catch (Throwable t) {
                        Log.e(TAG, "Task error", t);
                    }
                }
                Fcitx.loopOnce();
            }
        } catch (Throwable t) {
            Log.e(TAG, "Fcitx5 engine failed", t);
        }
    }

    private void postToEngine(Runnable r) {
        if (!_started) start();
        _queue.offer(r);
        if (_ready) {
            try {
                Fcitx.scheduleEmpty();
            } catch (Throwable ignored) {
            }
        }
    }

    public void onFocusIn(String pkgName) {
        clearLocalState();
        postToEngine(() -> {
            Fcitx.activateInputContext(1, pkgName != null ? pkgName : "unexpected");
            Fcitx.setCapabilityFlags(CAP_FLAGS);
            Fcitx.focusInputContext(true);
            Fcitx.setInputMethod("pinyin");
            Fcitx.resetInputContext();
        });
    }

    public void reset() {
        clearLocalState();
        postToEngine(Fcitx::resetInputContext);
    }

    public void sendChar(final char c) {
        if ((c >= 'a' && c <= 'z') || c == '\'') {
            _pendingComposing = true;
        }
        postToEngine(() -> {
            Fcitx.sendKeyToFcitxChar(c, 0, 0, false, 0);
            Fcitx.sendKeyToFcitxChar(c, 0, 0, true, 0);
        });
    }

    public void sendKeySym(final int sym) {
        postToEngine(() -> {
            Fcitx.sendKeySymToFcitx(sym, 0, 0, false, 0);
            Fcitx.sendKeySymToFcitx(sym, 0, 0, true, 0);
        });
    }

    public void selectCandidate(final int index) {
        postToEngine(() -> {
            Fcitx.selectCandidate(index);
        });
    }

    public void commitFirstAndAppend(final String suffix) {
        postToEngine(() -> {
            Fcitx.selectCandidate(0);
            if (suffix != null && !suffix.isEmpty()) {
                Callback cb = _callback;
                if (cb != null) {
                    _mainHandler.post(() -> cb.onCommit(suffix));
                }
            }
        });
    }

    public void commitRawPreedit() {
        String raw = _currentPreedit;
        clearLocalState();
        postToEngine(Fcitx::resetInputContext);
        if (raw != null && !raw.isEmpty()) {
            String clean = raw.replace("'", "").replace(" ", "");
            Callback cb = _callback;
            if (cb != null && !clean.isEmpty()) {
                _mainHandler.post(() -> cb.onCommit(clean));
            }
        }
    }

    private void clearLocalState() {
        _pendingComposing = false;
        _clientPreedit = "";
        _panelPreedit = "";
        _currentPreedit = "";
        _currentCandidates = new String[0];
        Callback cb = _callback;
        if (cb != null) {
            _mainHandler.post(() -> {
                cb.onPreedit("");
                cb.onCandidates(new String[0]);
            });
        }
    }

    @Override
    public void onFcitxEvent(int type, Object[] params) {
        try {
            switch (type) {
                case EVT_READY:
                    Log.i(TAG, "Fcitx5 Pinyin engine READY!");
                    _ready = true;
                    Fcitx.setEnabledInputMethods(new String[]{"pinyin"});
                    Fcitx.setInputMethod("pinyin");
                    Fcitx.activateInputContext(1, "unexpected");
                    Fcitx.setCapabilityFlags(CAP_FLAGS);
                    Fcitx.focusInputContext(true);
                    Callback rcb = _callback;
                    if (rcb != null) {
                        _mainHandler.post(rcb::onEngineReady);
                    }
                    break;

                case EVT_COMMIT:
                    if (params != null && params.length >= 1 && params[0] instanceof String) {
                        final String committed = (String) params[0];
                        Log.i(TAG, "commit=" + committed);
                        _pendingComposing = false;
                        _clientPreedit = "";
                        _panelPreedit = "";
                        _currentPreedit = "";
                        _currentCandidates = new String[0];
                        Callback ccb = _callback;
                        if (ccb != null) {
                            _mainHandler.post(() -> {
                                ccb.onPreedit("");
                                ccb.onCandidates(new String[0]);
                                ccb.onCommit(committed);
                            });
                        }
                    }
                    break;

                case EVT_CLIENT_PREEDIT:
                    if (params != null && params.length >= 1 && params[0] instanceof FormattedText) {
                        String s = ((FormattedText) params[0]).text;
                        _clientPreedit = s != null ? s : "";
                        publishMergedPreedit();
                    }
                    break;

                case EVT_INPUT_PANEL:
                    if (params != null && params.length >= 1) {
                        String pre = (params[0] instanceof FormattedText) ? ((FormattedText) params[0]).text : "";
                        _panelPreedit = pre != null ? pre : "";
                        publishMergedPreedit();
                    }
                    break;

                case EVT_CANDIDATE:
                    if (params != null && params.length >= 2) {
                        int total = (params[0] instanceof Integer) ? (Integer) params[0] : 0;
                        CandidateWord[] words = (params[1] instanceof CandidateWord[])
                                ? (CandidateWord[]) params[1] : new CandidateWord[0];
                        if (total > words.length && total > 0) {
                            int fetch = Math.min(total, FETCH_CANDIDATES_LIMIT);
                            CandidateWord[] more = Fcitx.getFcitxCandidates(0, fetch);
                            if (more != null && more.length > words.length) {
                                words = more;
                            }
                        }
                        publishCandidates(words);
                    }
                    break;

                case EVT_PAGED_CANDIDATE:
                    if (params != null && params.length >= 1 && params[0] instanceof CandidateWord[]) {
                        publishCandidates((CandidateWord[]) params[0]);
                    }
                    break;

                case EVT_KEY:
                    if (params != null && params.length >= 4) {
                        int sym = (params[0] instanceof Integer) ? (Integer) params[0] : 0;
                        int unicode = (params[2] instanceof Integer) ? (Integer) params[2] : 0;
                        boolean isUp = (params[3] instanceof Boolean) && (Boolean) params[3];
                        if (!isUp) {
                            _pendingComposing = false;
                            Callback kcb = _callback;
                            if (kcb != null) {
                                if (sym == KEYSYM_BACKSPACE) {
                                    _mainHandler.post(() -> kcb.onForwardKey(KeyEvent.KEYCODE_DEL, null));
                                } else if (sym == KEYSYM_RETURN) {
                                    _mainHandler.post(() -> kcb.onForwardKey(KeyEvent.KEYCODE_ENTER, null));
                                } else if (sym == KEYSYM_SPACE) {
                                    _mainHandler.post(() -> kcb.onForwardKey(0, " "));
                                } else if (unicode >= 0x20 && unicode < 0x110000) {
                                    final String s = new String(Character.toChars(unicode));
                                    _mainHandler.post(() -> kcb.onForwardKey(0, s));
                                }
                            }
                        }
                    }
                    break;

                default:
                    break;
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error handling Fcitx event " + type, t);
        }
    }

    private void publishMergedPreedit() {
        final String p = !_panelPreedit.isEmpty() ? _panelPreedit : _clientPreedit;
        _currentPreedit = p;
        if (p.isEmpty()) {
            _pendingComposing = false;
        }
        Callback cb = _callback;
        if (cb != null) {
            _mainHandler.post(() -> cb.onPreedit(p));
        }
    }

    private void publishCandidates(CandidateWord[] words) {
        if (words == null || words.length == 0) {
            _currentCandidates = new String[0];
        } else {
            String[] out = new String[words.length];
            int n = 0;
            for (CandidateWord w : words) {
                if (w != null && w.text != null && !w.text.isEmpty()) {
                    out[n++] = w.text;
                }
            }
            if (n == words.length) {
                _currentCandidates = out;
            } else {
                String[] trimmed = new String[n];
                System.arraycopy(out, 0, trimmed, 0, n);
                _currentCandidates = trimmed;
            }
        }
        final String[] snapshot = _currentCandidates;
        Callback cb = _callback;
        if (cb != null) {
            _mainHandler.post(() -> cb.onCandidates(snapshot));
        }
    }

    private boolean extractAssetsIfNeeded(File dataRoot) throws IOException {
        File marker = new File(dataRoot, ".extracted_" + ASSET_VERSION_MARKER);
        if (marker.exists()) return false;
        Log.i(TAG, "Extracting Fcitx5 Pinyin assets to " + dataRoot);
        copyAssetTree(_appCtx.getAssets(), "fcitx5", dataRoot);
        try (FileOutputStream fos = new FileOutputStream(marker)) {
            fos.write("ok".getBytes(StandardCharsets.UTF_8));
        }
        return true;
    }

    private static void copyAssetTree(AssetManager am, String assetPath, File outDir) throws IOException {
        String[] list = am.list(assetPath);
        if (list == null || list.length == 0) {
            File parent = outDir.getParentFile();
            if (parent != null) parent.mkdirs();
            try (InputStream in = am.open(assetPath);
                 FileOutputStream out = new FileOutputStream(outDir)) {
                byte[] buf = new byte[32768];
                int r;
                while ((r = in.read(buf)) != -1) {
                    out.write(buf, 0, r);
                }
            }
        } else {
            outDir.mkdirs();
            for (String child : list) {
                copyAssetTree(am, assetPath + "/" + child, new File(outDir, child));
            }
        }
    }

    private void ensureDefaultConfig(File userRoot, boolean forceOverwrite) throws IOException {
        File cfgDir = new File(userRoot, "config");
        File confDir = new File(cfgDir, "conf");
        confDir.mkdirs();
        new File(userRoot, "data/pinyin").mkdirs();

        File profile = new File(cfgDir, "profile");
        if (forceOverwrite || !profile.exists()) {
            String content =
                    "[Groups/0]\n" +
                    "Name=Default\n" +
                    "Default Layout=us\n" +
                    "DefaultIM=pinyin\n\n" +
                    "[Groups/0/Items/0]\n" +
                    "Name=pinyin\n\n" +
                    "[GroupOrder]\n" +
                    "0=Default\n";
            writeString(profile, content);
        }

        File pinyinConf = new File(confDir, "pinyin.conf");
        if (forceOverwrite || !pinyinConf.exists()) {
            String content =
                    "PageSize=30\n" +
                    "SpellEnabled=False\n" +
                    "SymbolsEnabled=False\n" +
                    "ChaiziEnabled=False\n" +
                    "CloudPinyinEnabled=False\n" +
                    "PreeditMode=\"Do not show\"\n" +
                    "PinyinInPreedit=True\n" +
                    "Prediction=False\n" +
                    "PredictionSize=0\n" +
                    "BackSpaceToUnselect=True\n" +
                    "Number of sentence=2\n" +
                    "WordCandidateLimit=15\n" +
                    "FirstRun=False\n\n" +
                    "[Fuzzy]\n" +
                    "VE_UE=True\n" +
                    "NG_GN=True\n" +
                    "Inner=True\n" +
                    "InnerShort=True\n" +
                    "PartialFinal=True\n" +
                    "Correction=QWERTY\n";
            writeString(pinyinConf, content);
        }
    }

    private static void writeString(File f, String s) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(s.getBytes(StandardCharsets.UTF_8));
        }
    }
}
