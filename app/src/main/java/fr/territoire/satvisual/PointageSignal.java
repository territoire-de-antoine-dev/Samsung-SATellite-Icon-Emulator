package fr.territoire.satvisual;

import android.app.BroadcastOptions;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class PointageSignal {
    static final String PACKAGE = "fr.antoine.orbite";
    static final String ACTION = "fr.territoire.satvisual.POINTAGE";

    // A completed session can still be on screen. Track the activity independently
    // from the signal, with a heartbeat so SystemUI also recovers after process death.
    private static void observeActivity(ClassLoader loader) throws Exception {
        Class<?> activity = XposedHelpers.findClass(PACKAGE + ".MainActivity", loader);
        class Presence extends XC_MethodHook implements Runnable {
            android.os.Handler main;
            Context resumed;
            void send(boolean open) {
                Intent message = new Intent(ACTION).setPackage("com.android.systemui")
                        .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                        .putExtra("foreground", open).putExtra("time", SystemClock.elapsedRealtime());
                BroadcastOptions options = BroadcastOptions.makeBasic();
                options.setShareIdentityEnabled(true);
                resumed.sendBroadcast(message, null, options.toBundle());
            }
            @Override public void run() {
                send(true);
                main.postDelayed(this, 1000);
            }
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (main == null) main = new android.os.Handler(android.os.Looper.getMainLooper());
                if (p.method.getName().equals("onResume")) {
                    resumed = (Context) p.thisObject;
                    main.removeCallbacks(this);
                    run();
                } else if (resumed == p.thisObject) {
                    main.removeCallbacks(this);
                    send(false);
                    resumed = null;
                }
            }
        }
        Presence presence = new Presence();
        XposedBridge.hookMethod(activity.getDeclaredMethod("onResume"), presence);
        XposedBridge.hookMethod(activity.getDeclaredMethod("onPause"), presence);
    }

    static void install(ClassLoader loader) {
        try {
            observeActivity(loader);
            Class<?> tracking = XposedHelpers.findClass(PACKAGE + ".Tracking", loader);
            Field visible = tracking.getDeclaredField("visible");
            Field running = tracking.getDeclaredField("running");
            Method strength = tracking.getDeclaredMethod("strength");
            visible.setAccessible(true);
            running.setAccessible(true);
            strength.setAccessible(true);
            PointagePhase phase = new PointagePhase();
            Class<?> guidance = XposedHelpers.findClass(PACKAGE + ".Guidance", loader);
            Field state = guidance.getDeclaredField("state");
            state.setAccessible(true);
            Object displayGuidance = XposedHelpers.newInstance(guidance);
            Method updateGuidance = guidance.getDeclaredMethod("update", tracking, long.class);
            updateGuidance.setAccessible(true);
            XC_MethodHook observe = new XC_MethodHook() {
                private int previous = -1;
                private long sent;

                @Override protected void afterHookedMethod(MethodHookParam p) throws Throwable {
                    Object session = p.thisObject;
                    boolean active = visible.getBoolean(session) && running.getBoolean(session);
                    long now = SystemClock.elapsedRealtime();
                    if (active) updateGuidance.invoke(displayGuidance, session, now);
                    phase.update(active ? (String) state.get(displayGuidance) : null, now);
                    int level = active ? phase.level((int) strength.invoke(session), now) : -1;
                    if (level == previous && (!active || now - sent < 1000)) return;
                    Intent signal = new Intent(ACTION).setPackage("com.android.systemui")
                            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                            .putExtra("displayLevel", level).putExtra("time", now);
                    BroadcastOptions options = BroadcastOptions.makeBasic();
                    options.setShareIdentityEnabled(true);
                    ((Context) session).sendBroadcast(signal, null, options.toBundle());
                    previous = level;
                    sent = now;
                }
            };
            XposedBridge.hookMethod(tracking.getDeclaredMethod("sync"), observe);
            XposedBridge.hookMethod(tracking.getDeclaredMethod("update", long.class), observe);
        } catch (Throwable e) {
            XposedBridge.log("SATIconEmul: Pointage-Satellite integration unavailable: " + e);
        }
    }
}
