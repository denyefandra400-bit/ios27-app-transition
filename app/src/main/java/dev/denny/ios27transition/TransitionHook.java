package dev.denny.ios27transition;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class TransitionHook implements IXposedHookLoadPackage {
    private static final long OPEN_DURATION_MS = 290L;
    private static final long CLOSE_DURATION_MS = 170L;
    private static final float OPEN_START_SCALE = 0.93f;
    private static final float CLOSE_END_SCALE = 0.975f;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam.packageName == null
                || lpparam.packageName.equals("dev.denny.ios27transition")
                || lpparam.packageName.equals("android")
                || lpparam.packageName.equals("com.android.systemui")) {
            return;
        }

        try {
            XposedBridge.hookAllMethods(Activity.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Activity activity = (Activity) param.thisObject;
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    View decor = activity.getWindow() != null
                            ? activity.getWindow().getDecorView() : null;
                    if (decor == null) return;

                    decor.post(() -> {
                        if (!decor.isAttachedToWindow()) return;
                        decor.animate().cancel();
                        decor.setAlpha(0.0f);
                        decor.setScaleX(OPEN_START_SCALE);
                        decor.setScaleY(OPEN_START_SCALE);
                        decor.setPivotX(decor.getWidth() / 2.0f);
                        decor.setPivotY(decor.getHeight() / 2.0f);
                        decor.animate()
                                .alpha(1.0f)
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(OPEN_DURATION_MS)
                                .setInterpolator(new OvershootInterpolator(0.85f))
                                .start();
                    });
                }
            });

            XposedBridge.hookAllMethods(Activity.class, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Activity activity = (Activity) param.thisObject;
                    if (activity.isFinishing() || activity.isChangingConfigurations()) return;
                    View decor = activity.getWindow() != null
                            ? activity.getWindow().getDecorView() : null;
                    if (decor == null || !decor.isAttachedToWindow()) return;

                    decor.animate().cancel();
                    decor.animate()
                            .alpha(0.90f)
                            .scaleX(CLOSE_END_SCALE)
                            .scaleY(CLOSE_END_SCALE)
                            .setDuration(CLOSE_DURATION_MS)
                            .setInterpolator(new DecelerateInterpolator(1.6f))
                            .start();
                }
            });
            XposedBridge.log("[iOS27Transition] hooks loaded for " + lpparam.packageName);
        } catch (Throwable t) {
            XposedBridge.log("[iOS27Transition] hook error in " + lpparam.packageName + ": " + t);
        }
    }
}
