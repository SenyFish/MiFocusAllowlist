package io.onefish.mifocus;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.HashSet;
import java.util.Set;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

public final class ModuleApplication extends Application
        implements XposedServiceHelper.OnServiceListener {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<Runnable> observers = new HashSet<>();
    private XposedService connected;
    private SharedPreferences preferences;
    private int apiVersion;

    @Override
    public void onCreate() {
        super.onCreate();
        XposedServiceHelper.registerListener(this);
    }

    @Override
    public void onServiceBind(XposedService service) {
        main.post(() -> {
            if (connected != null) {
                return;
            }
            try {
                int version = service.getApiVersion();
                if (version < 101) {
                    return;
                }
                preferences = service.getRemotePreferences(Allowlist.PREFERENCES);
                connected = service;
                apiVersion = version;
                notifyObservers();
            } catch (RuntimeException error) {
                Log.w("MiFocusAllowlist", "无法连接 LSPosed 白名单配置", error);
            }
        });
    }

    @Override
    public void onServiceDied(XposedService service) {
        main.post(() -> {
            if (service == connected) {
                connected = null;
                preferences = null;
                apiVersion = 0;
                notifyObservers();
            }
        });
    }

    SharedPreferences preferences() {
        return preferences;
    }

    int apiVersion() {
        return apiVersion;
    }

    void observe(Runnable observer) {
        observers.add(observer);
        observer.run();
    }

    void removeObserver(Runnable observer) {
        observers.remove(observer);
    }

    private void notifyObservers() {
        Set.copyOf(observers).forEach(Runnable::run);
    }
}
