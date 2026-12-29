package io.onefish.mifocus;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

record MiSettingsVersion(String name, long code) {
    static final MiSettingsVersion VERIFIED = new MiSettingsVersion("16.3.260120.00", 260120300L);

    static MiSettingsVersion installed(PackageManager manager) throws PackageManager.NameNotFoundException {
        PackageInfo info = manager.getPackageInfo(Allowlist.TARGET, 0);
        return new MiSettingsVersion(info.versionName, info.getLongVersionCode());
    }

    String key() {
        return name == null ? Long.toString(code) : code + ":" + name;
    }

    @Override
    public String toString() {
        return (name == null || name.isEmpty() ? "未知版本名" : name) + "（" + code + "）";
    }
}
