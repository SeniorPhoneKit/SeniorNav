package app.phueber.seniornav;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.util.function.Supplier;

/**
 * The try-out field of the touch setting: says how long the last press on it
 * lasted and whether it would count, also when it was too short, so the helper
 * can find the right value together with the senior. Follows a changed setting
 * without a new press ({@link #refresh}). The same class in every Senior app
 * that has the setting on a screen.
 */
@SuppressLint({"ViewConstructor", "AppCompatCustomView"})
final class TouchTrial extends TextView {
    private final Supplier<Touch.Setting> setting;
    private Touch touch;
    private Touch last;
    private long lastMs;

    TouchTrial(Context c, Supplier<Touch.Setting> setting) {
        super(c);
        this.setting = setting;
        TouchGuard.rule(this, Touch.Rule.ALWAYS); // it judges by itself
        setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        refresh();
    }

    void refresh() {
        String prompt = getContext().getString(R.string.touch_trial);
        if (last == null) {
            setText(prompt);
            return;
        }
        Touch.Setting s = setting.get();
        int said = !last.drops(s, Touch.Rule.FULL, lastMs) ? R.string.touch_trial_counts
                : last.slid() ? R.string.touch_trial_slid : R.string.touch_trial_short;
        setText(prompt + "\n" + getContext().getString(said, lastMs));
    }

    /** Measures only; there is nothing to click. */
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touch = new Touch(e.getX(), e.getY(), TouchGuard.wanderPx(getContext()));
                // A slide is measured here, not taken by the scrolling page.
                getParent().requestDisallowInterceptTouchEvent(true);
                setPressed(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (touch != null) touch.move(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_UP:
                setPressed(false);
                if (touch == null) return true;
                touch.move(e.getX(), e.getY());
                last = touch;
                lastMs = e.getEventTime() - e.getDownTime();
                touch = null;
                refresh();
                Touch.Setting s = setting.get();
                if (s.vibrate && !last.drops(s, Touch.Rule.FULL, lastMs)) TouchGuard.vibrate(this);
                return true;
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                touch = null;
                return true;
            default:
                return true;
        }
    }
}
