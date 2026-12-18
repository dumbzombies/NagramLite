/*
 * NagramLite: per-account device identity spoofing.
 *
 * Telegram binds a device identity to (device_model, system_version, app_version,
 * lang_code) at initConnection time, and the client normally reports the same
 * Build.MANUFACTURER + Build.MODEL for every account in the same APK. That makes
 * multiple accounts on one device trivially correlatable server-side.
 *
 * This class lets each account slot (0..N) carry its own identity, stored in a
 * dedicated "device_spoof" SharedPreferences file, so initConnection sends a
 * different device_model / system_version / app_version per account.
 */
package tw.nekomimi.nekogram.devicespoof;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;

import java.util.Random;

public class DeviceSpoof {

    public static final String PREFS = "device_spoof";

    // A pool of plausible device identities. Extend freely; strings are what the
    // server sees as device_model / system_version.
    private static final String[][] POOL = {
            {"Google Pixel 7 Pro", "SDK 34"},
            {"Google Pixel 6a", "SDK 33"},
            {"Google Pixel 8", "SDK 34"},
            {"samsung SM-S918B", "SDK 34"},
            {"samsung SM-A546B", "SDK 33"},
            {"samsung SM-G991B", "SDK 33"},
            {"Xiaomi 2201123G", "SDK 33"},
            {"Xiaomi M2101K6G", "SDK 33"},
            {"OnePlus LE2123", "SDK 33"},
            {"OnePlus CPH2451", "SDK 34"},
            {"motorola edge 40", "SDK 34"},
            {"Nothing A065", "SDK 34"},
            {"HUAWEI ELS-NX9", "SDK 31"},
            {"OPPO CPH2211", "SDK 33"},
    };

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled() {
        return prefs().getBoolean("enabled", false);
    }

    public static void setEnabled(boolean enabled) {
        prefs().edit().putBoolean("enabled", enabled).apply();
    }

    private static String key(int account, String field) {
        return "a" + account + "_" + field;
    }

    public static boolean hasIdentity(int account) {
        return prefs().contains(key(account, "model"));
    }

    /**
     * Assign a fresh random-but-plausible identity to an account slot.
     * Call this when a new account is added, or from settings, before login.
     */
    public static void randomize(int account) {
        Random r = new Random(System.nanoTime() ^ (account * 0x9E3779B97F4A7C15L));
        String[] pick = POOL[r.nextInt(POOL.length)];
        // app_version must look like a real Telegram version string.
        String appVersion = BuildConfig.VERSION_NAME.contains("-")
                ? BuildConfig.VERSION_NAME.substring(0, BuildConfig.VERSION_NAME.indexOf('-'))
                : BuildConfig.VERSION_NAME;
        prefs().edit()
                .putString(key(account, "model"), pick[0])
                .putString(key(account, "system_version"), pick[1])
                .putString(key(account, "app_version"), appVersion + " (" + BuildConfig.VERSION_CODE + ")")
                .apply();
    }

    public static void clear(int account) {
        prefs().edit()
                .remove(key(account, "model"))
                .remove(key(account, "system_version"))
                .remove(key(account, "app_version"))
                .apply();
    }

    /** device_model for this account, or the real one when spoofing is off/unset. */
    public static String deviceModel(int account, String real) {
        if (!isEnabled()) return real;
        String v = prefs().getString(key(account, "model"), null);
        return v != null ? v : real;
    }

    /** system_version ("SDK nn") for this account. */
    public static String systemVersion(int account, String real) {
        if (!isEnabled()) return real;
        String v = prefs().getString(key(account, "system_version"), null);
        return v != null ? v : real;
    }

    /** app_version for this account. */
    public static String appVersion(int account, String real) {
        if (!isEnabled()) return real;
        String v = prefs().getString(key(account, "app_version"), null);
        return v != null ? v : real;
    }

    /** Diagnostic string for the settings screen / logs. */
    public static String describe(int account) {
        String model = prefs().getString(key(account, "model"), null);
        String sys = prefs().getString(key(account, "system_version"), null);
        if (model == null) return "real device";
        return model + " / " + sys;
    }
}
