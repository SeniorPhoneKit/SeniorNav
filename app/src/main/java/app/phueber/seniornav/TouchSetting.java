package app.phueber.seniornav;

import android.content.Context;

/**
 * The helper's touch setting for the bar and TouchGuard: SeniorLauncher's when
 * it shares one, so the whole phone feels alike, else this app's own.
 */
final class TouchSetting {
    private TouchSetting() {}

    static Touch.Setting now(Context c) {
        Touch.Setting s = LauncherTouch.last();
        return s == null ? NavStore.touch(c) : s;
    }
}
