package app.phueber.seniornav;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The app's settings, in one SharedPreferences file so that the running
 * {@link NavBarService} can listen to it (OnSharedPreferenceChangeListener; the
 * service, the screen and the automation receiver share one process, so they
 * share one SharedPreferences instance and every change reaches the listener).
 *
 * - paused: the bar is hidden because an automation app asked for it
 *   (BAR_HIDE), until BAR_SHOW or the button on the main screen. Kept on disk,
 *   so it survives a restart of the service or the phone.
 * - back_right: the button order. Default Back on the left, Home on the right.
 * - light_bar: white bar with dark icons. Default dark bar with white icons.
 * - touch_ignore_sliding, touch_hold_ms: which touches count (Touch.Setting).
 *   Default every tap. Only used while SeniorLauncher shares no setting of its own.
 * - hide_unlocked: the bar steps aside while SeniorLauncher's lock is in use
 *   but open (the helper has the phone). Default on.
 * - block_pulldown: while SeniorLauncher is locked, the notifications and
 *   Quick Settings cannot be pulled down (PullDown). Default off.
 * - pattern: the volume-button pattern ("UUDD"), absent when none.
 * - volume_keys: what the volume buttons do while locked (VolumeKeys.Mode).
 * - ring_min/ring_max, media_min/media_max, alarm_min: the volume limits while
 *   locked, in the stream's steps; a max of VolumeLimits.NO_MAX is the top.
 */
final class NavStore {
    static final String PREFS = "nav";
    static final String KEY_PAUSED = "paused";
    static final String KEY_BACK_RIGHT = "back_right";
    static final String KEY_LIGHT_BAR = "light_bar";
    static final String KEY_TOUCH_SLIDING = "touch_ignore_sliding";
    static final String KEY_TOUCH_HOLD = "touch_hold_ms";
    static final String KEY_HIDE_UNLOCKED = "hide_unlocked";
    static final String KEY_BLOCK_PULLDOWN = "block_pulldown";
    static final String KEY_PATTERN = "pattern";
    static final String KEY_VOLUME_KEYS = "volume_keys";

    private NavStore() {}

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean paused(Context c) {
        return prefs(c).getBoolean(KEY_PAUSED, false);
    }

    /** No-op when unchanged, so repeated BAR_HIDE/BAR_SHOW do not wake the other apps' observers. */
    static void setPaused(Context c, boolean paused) {
        if (paused(c) == paused) return;
        prefs(c).edit().putBoolean(KEY_PAUSED, paused).apply();
        BarProvider.notifyChanged(c); // the bar shows or hides: other apps' Back follows
    }

    static boolean backRight(Context c) {
        return prefs(c).getBoolean(KEY_BACK_RIGHT, false);
    }

    static void setBackRight(Context c, boolean right) {
        prefs(c).edit().putBoolean(KEY_BACK_RIGHT, right).apply();
    }

    static boolean lightBar(Context c) {
        return prefs(c).getBoolean(KEY_LIGHT_BAR, false);
    }

    static void setLightBar(Context c, boolean light) {
        prefs(c).edit().putBoolean(KEY_LIGHT_BAR, light).apply();
    }

    static Touch.Setting touch(Context c) {
        SharedPreferences p = prefs(c);
        return new Touch.Setting(p.getBoolean(KEY_TOUCH_SLIDING, false), p.getInt(KEY_TOUCH_HOLD, 0));
    }

    static void setTouch(Context c, Touch.Setting s) {
        prefs(c).edit().putBoolean(KEY_TOUCH_SLIDING, s.slidingChoice()).putInt(KEY_TOUCH_HOLD, s.holdMs).apply();
    }

    static boolean hideUnlocked(Context c) {
        return prefs(c).getBoolean(KEY_HIDE_UNLOCKED, true);
    }

    static void setHideUnlocked(Context c, boolean hide) {
        prefs(c).edit().putBoolean(KEY_HIDE_UNLOCKED, hide).apply();
    }

    static boolean blockPullDown(Context c) {
        return prefs(c).getBoolean(KEY_BLOCK_PULLDOWN, false);
    }

    static void setBlockPullDown(Context c, boolean block) {
        prefs(c).edit().putBoolean(KEY_BLOCK_PULLDOWN, block).apply();
    }

    /** The usable pattern, or null. */
    static String pattern(Context c) {
        return VolumePattern.normalize(prefs(c).getString(KEY_PATTERN, null));
    }

    /** Stores a pattern (null removes it). */
    static void setPattern(Context c, String pattern) {
        String p = VolumePattern.normalize(pattern);
        if (p == null) prefs(c).edit().remove(KEY_PATTERN).apply();
        else prefs(c).edit().putString(KEY_PATTERN, p).apply();
    }

    static VolumeKeys.Mode volumeKeys(Context c) {
        VolumeKeys.Mode m = VolumeKeys.parse(prefs(c).getString(KEY_VOLUME_KEYS, null));
        return m == null ? VolumeKeys.Mode.NORMAL : m;
    }

    static void setVolumeKeys(Context c, VolumeKeys.Mode mode) {
        prefs(c).edit().putString(KEY_VOLUME_KEYS, mode.id).apply();
    }

    static String minKey(VolumeLimits.Stream s) {
        return s.id + "_min";
    }

    static String maxKey(VolumeLimits.Stream s) {
        return s.id + "_max";
    }

    static boolean isLimitKey(String key) {
        if (key == null) return false;
        for (VolumeLimits.Stream s : VolumeLimits.Stream.values()) {
            if (key.equals(minKey(s)) || key.equals(maxKey(s))) return true;
        }
        return false;
    }

    static VolumeLimits limits(Context c, VolumeLimits.Stream s) {
        SharedPreferences p = prefs(c);
        return new VolumeLimits(p.getInt(minKey(s), 0),
                s.hasMax ? p.getInt(maxKey(s), VolumeLimits.NO_MAX) : VolumeLimits.NO_MAX);
    }

    static void setLimits(Context c, VolumeLimits.Stream s, VolumeLimits l) {
        SharedPreferences.Editor e = prefs(c).edit().putInt(minKey(s), Math.max(0, l.min));
        if (s.hasMax) e.putInt(maxKey(s), l.max);
        e.apply();
    }

    /** The saved settings (see NavBackup); never paused, never the service switch. */
    static NavBackup snapshot(Context c) {
        VolumeLimits.Stream[] streams = VolumeLimits.Stream.values();
        VolumeLimits[] limits = new VolumeLimits[streams.length];
        for (VolumeLimits.Stream s : streams) limits[s.ordinal()] = limits(c, s);
        return new NavBackup(backRight(c), lightBar(c), touch(c), hideUnlocked(c), blockPullDown(c), pattern(c),
                volumeKeys(c), limits);
    }

    /**
     * Replaces every saved setting at once (one edit, so a restore is never
     * half done). The listeners of the service and the screen see the changes
     * as if the helper had made them; paused is left as it is.
     */
    static void restore(Context c, NavBackup b) {
        SharedPreferences.Editor e = prefs(c).edit()
                .putBoolean(KEY_BACK_RIGHT, b.backRight)
                .putBoolean(KEY_LIGHT_BAR, b.lightBar)
                .putBoolean(KEY_TOUCH_SLIDING, b.touch.slidingChoice())
                .putInt(KEY_TOUCH_HOLD, b.touch.holdMs)
                .putBoolean(KEY_HIDE_UNLOCKED, b.hideUnlocked)
                .putBoolean(KEY_BLOCK_PULLDOWN, b.blockPullDown)
                .putString(KEY_VOLUME_KEYS, b.volumeKeys.id);
        if (b.pattern == null) e.remove(KEY_PATTERN);
        else e.putString(KEY_PATTERN, b.pattern);
        for (VolumeLimits.Stream s : VolumeLimits.Stream.values()) {
            VolumeLimits l = b.limits(s);
            e.putInt(minKey(s), Math.max(0, l.min));
            if (s.hasMax) e.putInt(maxKey(s), l.max);
        }
        e.apply(); // one edit: every key changes together, like the helper's taps
    }
}
