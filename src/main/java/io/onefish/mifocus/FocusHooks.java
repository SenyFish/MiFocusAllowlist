package io.onefish.mifocus;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.error.XposedFrameworkError;

public final class FocusHooks extends XposedModule {
    private static final String ROOT = Allowlist.TARGET + ".usagestats.";
    private static final String VERSION_NAME = "16.3.260120.00";
    private static final long VERSION_CODE = 260120300L;
    private static final String TAG = "MiFocusAllowlist";

    private String processName;
    private SharedPreferences remotePreferences;

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage() || !Allowlist.TARGET.equals(param.getPackageName())
                || !Allowlist.TARGET.equals(processName)) {
            return;
        }

        try {
            Method attach = Application.class.getDeclaredMethod("attach", Context.class);
            hook(attach).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                Context context = (Context) chain.getArg(0);
                if (Allowlist.TARGET.equals(context.getPackageName())) {
                    installForVersion(context, param.getClassLoader());
                }
                return result;
            });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            log(Log.ERROR, TAG, "无法注册白名单入口", error);
        }
    }

    private void installForVersion(Context context, ClassLoader loader) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(Allowlist.TARGET, 0);
            if (info.getLongVersionCode() != VERSION_CODE || !VERSION_NAME.equals(info.versionName)) {
                log(Log.INFO, TAG, "跳过小米设置版本 " + info.versionName + " / "
                        + info.getLongVersionCode());
                return;
            }
            install(context, loader);
            log(Log.INFO, TAG, "已加载小米设置 " + VERSION_NAME);
        } catch (PackageManager.NameNotFoundException | ReflectiveOperationException
                | RuntimeException | LinkageError error) {
            log(Log.ERROR, TAG, "无法安装白名单，请核对目标版本", error);
        }
    }

    private void install(Context context, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> monitor = Class.forName(
                ROOT + "focusmode.service.FocusModeForeBackGroundMonitorService", false, loader);
        Class<?> activity = Class.forName(ROOT + "focusmode.FocusModeActivityBase", false, loader);
        Class<?> settings = Class.forName(Allowlist.FOCUS_SETTINGS, false, loader);
        Class<?> utils = Class.forName("ld.c", false, loader);

        Method checkForeground = monitor.getDeclaredMethod("a", monitor, String.class);
        Method finishSession = utils.getDeclaredMethod("f", Context.class);
        Method countdownCreate = activity.getDeclaredMethod("onCreate", Bundle.class);
        Method settingsCreate = settings.getDeclaredMethod("onCreate", Bundle.class);
        if (!Modifier.isStatic(checkForeground.getModifiers())
                || !Modifier.isStatic(finishSession.getModifiers())
                || checkForeground.getReturnType() != void.class
                || finishSession.getReturnType() != void.class) {
            throw new NoSuchMethodException("Focus mode signature mismatch");
        }
        finishSession.setAccessible(true);
        Deadline deadline = new Deadline(context, finishSession);

        hook(checkForeground).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            String observed = (String) chain.getArg(1);
            if (isAllowedForeground(context, observed)) {
                deadline.request();
                return null;
            }
            return chain.proceed();
        });
        hook(countdownCreate).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            Object result = chain.proceed();
            Activity countdown = (Activity) chain.getThisObject();
            int cameraId = countdown.getResources().getIdentifier(
                    "id_take_photo", "id", Allowlist.TARGET);
            FocusUi.addButton(countdown, countdown.findViewById(cameraId),
                    () -> readPackages(countdown));
            return result;
        });
        hook(settingsCreate).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(chain -> {
            Object result = chain.proceed();
            Activity host = (Activity) chain.getThisObject();
            if (Allowlist.IMPORT_LEGACY.equals(host.getIntent().getAction())
                    && Allowlist.MODULE.equals(host.getCallingPackage())) {
                if (!Allowlist.isActive(host)) {
                    Intent response = new Intent().putStringArrayListExtra(
                            Allowlist.PACKAGES, new ArrayList<>(Allowlist.readLegacy(host)));
                    host.setResult(Activity.RESULT_OK, response);
                }
                host.finish();
            }
            return result;
        });
    }

    private synchronized SharedPreferences getPreferences() {
        if (remotePreferences == null) {
            try {
                remotePreferences = getRemotePreferences(Allowlist.PREFERENCES);
            } catch (RuntimeException | XposedFrameworkError error) {
                // The framework may be starting. Recheck on the next use.
                Log.w(TAG, "LSPosed 白名单配置暂不可用", error);
            }
        }
        return remotePreferences;
    }

    private Set<String> readPackages(Context context) {
        SharedPreferences preferences = getPreferences();
        return preferences != null && preferences.contains(Allowlist.PACKAGES)
                ? Allowlist.read(preferences) : Allowlist.readLegacy(context);
    }

    private boolean isAllowedForeground(Context context, String observedPackage) {
        long identity = Binder.clearCallingIdentity();
        try {
            Set<String> selected = readPackages(context);
            if (selected.isEmpty() || (observedPackage != null && !selected.contains(observedPackage))
                    || !Allowlist.isActive(context)) {
                return false;
            }
            String foreground = foregroundPackage(context);
            return selected.contains(foreground)
                    && (observedPackage == null || observedPackage.equals(foreground));
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    @SuppressWarnings("deprecation")
    private static String foregroundPackage(Context context) {
        ActivityManager activityManager = context.getSystemService(ActivityManager.class);
        if (activityManager == null) {
            return null;
        }
        List<ActivityManager.RunningTaskInfo> tasks = activityManager.getRunningTasks(1);
        ComponentName top = tasks.isEmpty() ? null : tasks.get(0).topActivity;
        return top == null ? null : top.getPackageName();
    }

    private final class Deadline {
        private final Context context;
        private final Method finishSession;
        private final Handler main = new Handler(Looper.getMainLooper());
        private final Runnable onTime = this::atDeadline;
        private final AlarmManager.OnAlarmListener alarm = this::atDeadline;
        private long session;
        private long finishAt;

        Deadline(Context context, Method finishSession) {
            this.context = context;
            this.finishSession = finishSession;
        }

        void request() {
            main.post(this::arm);
        }

        private void arm() {
            try {
                long start = Allowlist.sessionStart(context);
                long duration = Allowlist.sessionDuration(context);
                if (start <= 0 || duration <= 0 || !Allowlist.isActive(context)) {
                    return;
                }
                long end = start + duration;
                if (session == start && finishAt == end) {
                    return;
                }
                session = start;
                finishAt = end;
                schedule();
            } catch (RuntimeException error) {
                log(Log.WARN, TAG, "无法跟踪专注结束时间", error);
            }
        }

        private void schedule() {
            main.removeCallbacks(onTime);
            main.postDelayed(onTime, Math.max(0L, finishAt - System.currentTimeMillis()) + 250L);
            AlarmManager manager = context.getSystemService(AlarmManager.class);
            if (manager != null) {
                try {
                    manager.cancel(alarm);
                    manager.setExact(AlarmManager.RTC, finishAt + 250L, TAG, alarm, main);
                } catch (SecurityException error) {
                    // The in-process timer remains armed.
                    log(Log.DEBUG, TAG, "精确闹钟不可用");
                }
            }
        }

        private void atDeadline() {
            try {
                if (session == 0 || session != Allowlist.sessionStart(context)
                        || !Allowlist.isActive(context)) {
                    return;
                }
                if (System.currentTimeMillis() < finishAt) {
                    schedule();
                    return;
                }
                session = 0;
                main.removeCallbacks(onTime);
                String foreground = foregroundPackage(context);
                if (foreground != null && readPackages(context).contains(foreground)) {
                    finishSession.invoke(null, context.getApplicationContext());
                }
            } catch (ReflectiveOperationException | RuntimeException error) {
                log(Log.WARN, TAG, "系统专注收尾调用失败", error);
            }
        }
    }
}
