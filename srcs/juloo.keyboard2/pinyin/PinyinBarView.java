package juloo.keyboard2.pinyin;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import juloo.keyboard2.KeySoundCompat;
import juloo.keyboard2.R;

/**
 * Compact horizontal Chinese Pinyin preedit + scrollable candidate bar.
 * Visible ONLY while actively composing pinyin; hidden (GONE) when idle.
 */
public final class PinyinBarView extends LinearLayout {
    public interface Listener {
        void onCandidateSelected(int index);
        void onPreeditClicked();
        void onClearClicked();
    }

    private final TextView _preeditView;
    private final HorizontalScrollView _scrollView;
    private final LinearLayout _itemsContainer;
    private final TextView _clearBtn;

    private Listener _listener;
    private int _colorBg;
    private int _colorChip;
    private int _colorLabel;
    private int _colorSubLabel;
    private int _colorAccent;

    private String _lastPreedit = "";
    private String[] _lastCandidates = new String[0];

    public PinyinBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);

        resolveThemeColors(context);
        setBackgroundColor(_colorBg);

        int padH = dp(6);
        int padV = dp(3);
        setPadding(padH, padV, padH, padV);

        // Scrollable candidates container FIRST on the left so candidate #1 is the first item
        _scrollView = new HorizontalScrollView(context);
        _scrollView.setHorizontalScrollBarEnabled(false);
        _scrollView.setOverScrollMode(OVER_SCROLL_NEVER);
        _itemsContainer = new LinearLayout(context);
        _itemsContainer.setOrientation(HORIZONTAL);
        _itemsContainer.setGravity(Gravity.CENTER_VERTICAL);
        _scrollView.addView(_itemsContainer,
                new ViewGroup.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        LayoutParams scrollLp = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
        addView(_scrollView, scrollLp);

        // Subtle raw pinyin indicator on the right before clear button (tap to commit raw English)
        _preeditView = new TextView(context);
        _preeditView.setSingleLine(true);
        _preeditView.setEllipsize(TextUtils.TruncateAt.START);
        _preeditView.setMaxWidth(dp(84));
        _preeditView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        _preeditView.setTextColor(_colorSubLabel);
        _preeditView.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        _preeditView.setGravity(Gravity.CENTER);
        _preeditView.setPadding(dp(6), dp(2), dp(4), dp(2));
        _preeditView.setOnClickListener(v -> {
            KeySoundCompat.playStandard(getContext());
            if (_listener != null && !_lastPreedit.isEmpty()) {
                _listener.onPreeditClicked();
            }
        });
        LayoutParams preLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT);
        preLp.leftMargin = dp(4);
        addView(_preeditView, preLp);

        // Clear button on the far right
        _clearBtn = new TextView(context);
        _clearBtn.setText("✕");
        _clearBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        _clearBtn.setTextColor(_colorSubLabel);
        _clearBtn.setGravity(Gravity.CENTER);
        _clearBtn.setPadding(dp(8), dp(3), dp(8), dp(3));
        _clearBtn.setOnClickListener(v -> {
            KeySoundCompat.playStandard(getContext());
            if (_listener != null) _listener.onClearClicked();
        });
        addView(_clearBtn, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));

        render();
    }

    private void resolveThemeColors(Context ctx) {
        TypedArray ta = ctx.obtainStyledAttributes(new int[]{
                R.attr.colorKeyboard,
                R.attr.colorKey,
                R.attr.colorLabel,
                R.attr.colorSubLabel
        });
        _colorBg = ta.getColor(0, 0xFF1B1B1B);
        _colorChip = ta.getColor(1, 0xFF2E2E2E);
        _colorLabel = ta.getColor(2, 0xFFFFFFFF);
        _colorSubLabel = ta.getColor(3, 0xFFAAAAAA);
        ta.recycle();

        double lum = (0.299 * Color.red(_colorBg) + 0.587 * Color.green(_colorBg) + 0.114 * Color.blue(_colorBg));
        _colorAccent = (lum < 128) ? 0xFF64B5F6 : 0xFF1565C0;
    }

    public void setListener(Listener listener) {
        _listener = listener;
    }

    public void setPreedit(String preedit) {
        _lastPreedit = preedit != null ? preedit : "";
        render();
    }

    public void setCandidates(String[] candidates) {
        _lastCandidates = candidates != null ? candidates : new String[0];
        render();
    }

    public boolean shouldBeVisible() {
        return !_lastPreedit.isEmpty();
    }

    private void render() {
        boolean active = !_lastPreedit.isEmpty() || _lastCandidates.length > 0;
        _preeditView.setText(_lastPreedit);
        _preeditView.setVisibility(!_lastPreedit.isEmpty() ? VISIBLE : GONE);
        _clearBtn.setVisibility(active ? VISIBLE : GONE);
        _itemsContainer.removeAllViews();
        _scrollView.scrollTo(0, 0);

        for (int i = 0; i < _lastCandidates.length; i++) {
            final int idx = i;
            final String word = _lastCandidates[i];
            TextView tv = new TextView(getContext());
            tv.setText(word);
            tv.setSingleLine(true);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            tv.setGravity(Gravity.CENTER);
            tv.setMinWidth(dp(38));
            tv.setPadding(dp(11), dp(3), dp(11), dp(3));
            if (i == 0) {
                tv.setTextColor(_colorAccent);
                tv.setTypeface(null, Typeface.BOLD);
                tv.setBackground(makeRoundedBg(_colorChip, dp(6)));
            } else {
                tv.setTextColor(_colorLabel);
            }
            tv.setOnClickListener(v -> {
                KeySoundCompat.playStandard(getContext());
                if (_listener != null) _listener.onCandidateSelected(idx);
            });
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT);
            lp.rightMargin = dp(2);
            _itemsContainer.addView(tv, lp);
        }
    }

    private GradientDrawable makeRoundedBg(int color, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
