package juloo.keyboard2;

import android.content.Context;
import android.media.AudioManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;

/**
 * Built-in Fcitx5-style 4-tone system keypress sound effects
 * (standard / spacebar / delete / return), following system touch sounds.
 */
public final class KeySoundCompat {
    private static AudioManager sAudioManager = null;
    private static boolean sSoundEnabled = true;
    private static long sLastCheckMs = 0L;

    public static void playForKey(View view, KeyValue key) {
        if (view == null || key == null) return;
        int effect = AudioManager.FX_KEYPRESS_STANDARD;
        switch (key.getKind()) {
            case Editing:
                switch (key.getEditing()) {
                    case SPACE_BAR:
                        effect = AudioManager.FX_KEYPRESS_SPACEBAR;
                        break;
                    case BACKSPACE:
                    case DELETE_WORD:
                    case FORWARD_DELETE_WORD:
                        effect = AudioManager.FX_KEYPRESS_DELETE;
                        break;
                    default:
                        break;
                }
                break;
            case Keyevent:
                switch (key.getKeyevent()) {
                    case KeyEvent.KEYCODE_ENTER:
                    case KeyEvent.KEYCODE_NUMPAD_ENTER:
                        effect = AudioManager.FX_KEYPRESS_RETURN;
                        break;
                    case KeyEvent.KEYCODE_DEL:
                    case KeyEvent.KEYCODE_FORWARD_DEL:
                        effect = AudioManager.FX_KEYPRESS_DELETE;
                        break;
                    case KeyEvent.KEYCODE_SPACE:
                        effect = AudioManager.FX_KEYPRESS_SPACEBAR;
                        break;
                    default:
                        break;
                }
                break;
            case Event:
                if (key.getEvent() == KeyValue.Event.ACTION) {
                    effect = AudioManager.FX_KEYPRESS_RETURN;
                }
                break;
            case Char:
                if (key.getChar() == ' ') {
                    effect = AudioManager.FX_KEYPRESS_SPACEBAR;
                }
                break;
            default:
                break;
        }
        play(view.getContext(), effect);
    }

    public static void playStandard(Context ctx) {
        play(ctx, AudioManager.FX_KEYPRESS_STANDARD);
    }

    public static void play(Context ctx, int effect) {
        if (ctx == null) return;
        try {
            long now = SystemClock.uptimeMillis();
            if (now - sLastCheckMs > 2000L) {
                sLastCheckMs = now;
                sSoundEnabled = Settings.System.getInt(
                        ctx.getContentResolver(),
                        Settings.System.SOUND_EFFECTS_ENABLED,
                        1) != 0;
            }
            if (!sSoundEnabled) return;

            AudioManager am = sAudioManager;
            if (am == null) {
                Context appCtx = ctx.getApplicationContext();
                am = (AudioManager) (appCtx != null ? appCtx : ctx)
                        .getSystemService(Context.AUDIO_SERVICE);
                sAudioManager = am;
            }
            if (am != null) {
                am.playSoundEffect(effect, -1.0f);
            }
        } catch (Throwable ignored) {
        }
    }
}
