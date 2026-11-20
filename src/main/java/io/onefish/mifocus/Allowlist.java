package io.onefish.mifocus;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Allowlist {
    static final String MODULE = "io.onefish.mifocus";
    static final String TARGET = "com.xiaomi.misettings";
    static final String FOCUS_SETTINGS = TARGET + ".usagestats.FocusSettingsMainActivity";
    static final String IMPORT_LEGACY = MODULE + ".IMPORT_LEGACY";
    static final String PREFERENCES = MODULE + ".allowlist";
    static final String PACKAGES = "packages";

    private static final String ACTIVE = "settings_focus_mode_status";
    private static final String START = "misettings_key_enter_focus_time";
    private static final String DURATION = "misettings_focus_limit_milli";
    private static final String DURATION_MINUTES = "misettings_focus_limit_time";
    private static final int BOOT_FLAGS = PackageManager.MATCH_DIRECT_BOOT_AWARE
            | PackageManager.MATCH_DIRECT_BOOT_UNAWARE;
    private static final Set<String> EXCLUDED = Set.of(
            "android",
            "com.android.settings",
            "com.android.systemui",
            "com.android.camera",
            "com.mlab.cam",
            "com.android.phone",
            "com.android.incallui",
            "com.android.shell",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.miui.home",
            "com.mi.android.globallauncher",
            "com.miui.securitycenter",
            TARGET,
            MODULE,
            "org.lsposed.manager",
            "me.weishu.kernelsu",
            "com.topjohnwu.magisk");

    private Allowlist() {}

    static boolean isActive(Context context) {
        return Settings.Global.getInt(context.getContentResolver(), ACTIVE, 0) == 1;
    }

    static long sessionStart(Context context) {
        return Settings.System.getLong(context.getContentResolver(), START, 0L);
    }

    static long sessionDuration(Context context) {
        long minutes = Settings.System.getInt(context.getContentResolver(), DURATION_MINUTES, 20);
        return Settings.System.getLong(context.getContentResolver(), DURATION, minutes * 60_000L);
    }

    static Set<String> read(SharedPreferences preferences) {
        Set<String> packages = new HashSet<>(
                preferences.getStringSet(PACKAGES, Collections.emptySet()));
        packages.removeAll(EXCLUDED);
        return packages;
    }

    static Set<String> readLegacy(Context context) {
        SharedPreferences preferences = context.createDeviceProtectedStorageContext()
                .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        return read(preferences);
    }

    static List<Entry> launchable(Context context, Set<String> filter) {
        PackageManager manager = context.getPackageManager();
        Set<String> excluded = new HashSet<>(EXCLUDED);
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo resolved : manager.queryIntentActivities(home, BOOT_FLAGS)) {
            excluded.add(resolved.activityInfo.packageName);
        }

        // Include launchers installed for this user even before their credential storage is unlocked.
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, Entry> entries = new LinkedHashMap<>();
        for (ResolveInfo resolved : manager.queryIntentActivities(launch, BOOT_FLAGS)) {
            ActivityInfo info = resolved.activityInfo;
            String pkg = info.packageName;
            if (!info.exported || excluded.contains(pkg) || entries.containsKey(pkg)
                    || (filter != null && !filter.contains(pkg))) {
                continue;
            }
            CharSequence label = info.applicationInfo.loadLabel(manager);
            Intent frontDoor = new Intent(launch).setClassName(pkg, info.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            entries.put(pkg, new Entry(pkg, label == null ? pkg : label.toString(), frontDoor));
        }

        Collator collator = Collator.getInstance();
        List<Entry> sorted = new ArrayList<>(entries.values());
        sorted.sort((left, right) -> {
            int result = collator.compare(left.name, right.name);
            return result == 0 ? left.pkg.compareTo(right.pkg) : result;
        });
        return sorted;
    }

    static final class Entry {
        final String pkg;
        final String name;
        final Intent launch;

        Entry(String pkg, String name, Intent launch) {
            this.pkg = pkg;
            this.name = name;
            this.launch = launch;
        }

        @Override
        public String toString() {
            return name + "\n" + pkg;
        }
    }
}
