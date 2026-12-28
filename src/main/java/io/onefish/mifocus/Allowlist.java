package io.onefish.mifocus;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.telecom.TelecomManager;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Allowlist {
    static final String MODULE = BuildConfig.APPLICATION_ID;
    static final String TARGET = "com.xiaomi.misettings";
    static final String FOCUS_SETTINGS = TARGET + ".usagestats.FocusSettingsMainActivity";
    static final String IMPORT_LEGACY = MODULE + ".IMPORT_LEGACY";
    static final String PREFERENCES = MODULE + ".allowlist";
    static final String PACKAGES = "packages";
    static final String CUSTOM_DURATION = "custom_duration_enabled";
    static final String PHONE_SHORTCUT = "phone_shortcut_enabled";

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
            BuildConfig.LSPOSED_REPO ? "io.onefish.mifocus" : "io.github.senyfish.mifocus",
            "org.lsposed.manager",
            "me.weishu.kernelsu",
            "com.topjohnwu.magisk");

    private Allowlist() {}

    static boolean isActive(Context context) {
        return Settings.Global.getInt(context.getContentResolver(), ACTIVE, 0) == 1;
    }

    static String defaultDialer(Context context) {
        TelecomManager telecom = context.getSystemService(TelecomManager.class);
        return telecom == null ? null : telecom.getDefaultDialerPackage();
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
        if (BuildConfig.LSPOSED_REPO) {
            return Collections.emptySet();
        }
        SharedPreferences preferences = context.createDeviceProtectedStorageContext()
                .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        return read(preferences);
    }

    static List<Entry> launchable(Context context, Set<String> filter) {
        if (filter != null && filter.isEmpty()) {
            return List.of();
        }
        return catalog(context.getPackageManager(), filter, false);
    }

    static List<Entry> selectable(Context context) {
        return catalog(context.getPackageManager(), null, true);
    }

    private static List<Entry> catalog(PackageManager manager, Set<String> filter,
            boolean includeSystemComponents) {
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
            Intent frontDoor = new Intent(launch).setClassName(pkg, info.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            entries.put(pkg, new Entry(manager, pkg, info.applicationInfo, frontDoor, Availability.SELECTABLE));
        }
        if (includeSystemComponents) {
            int flags = BOOT_FLAGS | PackageManager.MATCH_DISABLED_COMPONENTS
                    | PackageManager.MATCH_UNINSTALLED_PACKAGES | PackageManager.MATCH_APEX;
            for (PackageInfo info : manager.getInstalledPackages(flags)) {
                String pkg = info.packageName;
                ApplicationInfo app = info.applicationInfo;
                if (entries.containsKey(pkg)) {
                    continue;
                }
                Availability availability;
                if (info.isApex) {
                    availability = Availability.APEX;
                } else if (app == null || !isSystemApp(app)) {
                    continue;
                } else if ((app.flags & ApplicationInfo.FLAG_INSTALLED) == 0) {
                    availability = Availability.NOT_INSTALLED;
                } else {
                    availability = excluded.contains(pkg) ? Availability.RESERVED : Availability.SELECTABLE;
                }
                entries.put(pkg, new Entry(manager, pkg, app, null, availability));
            }
        }

        Collator collator = Collator.getInstance();
        List<Entry> sorted = new ArrayList<>(entries.values());
        sorted.sort((left, right) -> {
            int result = collator.compare(left.name, right.name);
            return result == 0 ? left.pkg.compareTo(right.pkg) : result;
        });
        return sorted;
    }

    static boolean isSystemApp(ApplicationInfo app) {
        return (app.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
    }

    enum Availability {
        SELECTABLE, RESERVED, NOT_INSTALLED, APEX
    }

    static final class Entry {
        final String pkg;
        final String name;
        final Intent launch;
        final ApplicationInfo application;
        final boolean system;
        final Availability availability;

        Entry(PackageManager manager, String pkg, ApplicationInfo application, Intent launch,
                Availability availability) {
            this.pkg = pkg;
            CharSequence label = application == null ? null : application.loadLabel(manager);
            this.name = label == null ? pkg : label.toString();
            this.launch = launch;
            this.application = application;
            this.system = availability == Availability.APEX || isSystemApp(application);
            this.availability = availability;
        }

        @Override
        public String toString() {
            return name + "\n" + pkg;
        }
    }
}
