// Copyright (c) 2026. See LICENSE in the project root.
package com.jackil.pal3;

import android.app.Activity;
import android.os.Build;
import android.util.Log;
import android.view.Display;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import java.lang.ref.WeakReference;

/** Public Android APIs only: no root, private Oplus APIs or global settings. */
@SuppressWarnings("deprecation")
public final class DisplayRefreshRate {
    private static final String TAG = "PAL3RefreshRate";
    private static WeakReference<SurfaceView> watched = new WeakReference<>(null);
    private static int target;
    private static final SurfaceHolder.Callback SURFACE_CALLBACK = new SurfaceHolder.Callback() {
        @Override public void surfaceCreated(SurfaceHolder holder) { requestSurface(holder); }
        @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            requestSurface(holder);
        }
        @Override public void surfaceDestroyed(SurfaceHolder holder) { }
    };

    private DisplayRefreshRate() { }

    public static void apply(Activity activity, int fps) {
        if (activity == null || fps <= 0) return;
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            try {
                target = fps;
                Display display = activity.getWindowManager().getDefaultDisplay();
                Display.Mode current = display.getMode();
                Display.Mode[] modes = display.getSupportedModes();
                float[] rates = new float[modes.length];
                StringBuilder supported = new StringBuilder();
                for (int i = 0; i < modes.length; i++) {
                    Display.Mode mode = modes[i];
                    if (mode.getPhysicalWidth() == current.getPhysicalWidth() &&
                            mode.getPhysicalHeight() == current.getPhysicalHeight()) {
                        rates[i] = mode.getRefreshRate();
                        supported.append(mode.getModeId()).append(':')
                                .append(mode.getRefreshRate()).append("Hz ");
                    }
                }
                int index = RefreshRateModePolicy.choose(rates, fps);
                if (index < 0) {
                    Log.w(TAG, "No supported same-resolution mode for target=" + fps);
                    return;
                }
                Display.Mode selected = modes[index];
                WindowManager.LayoutParams attributes = activity.getWindow().getAttributes();
                attributes.preferredDisplayModeId = selected.getModeId();
                attributes.preferredRefreshRate = selected.getRefreshRate();
                activity.getWindow().setAttributes(attributes);

                SurfaceView view = findSurface(activity.getWindow().getDecorView());
                SurfaceView previous = watched.get();
                if (previous != view) {
                    if (previous != null) previous.getHolder().removeCallback(SURFACE_CALLBACK);
                    watched = new WeakReference<>(view);
                    if (view != null) view.getHolder().addCallback(SURFACE_CALLBACK);
                }
                if (view != null) requestSurface(view.getHolder());
                Log.i(TAG, "target=" + fps + " supported=[" + supported + "] requestedMode=" +
                        selected.getModeId() + " requestedHz=" + selected.getRefreshRate() +
                        " currentHz=" + current.getRefreshRate() + " surface=" + (view != null));
                // Observe the outcome once; a system policy can reject this preference.
                View decor = activity.getWindow().getDecorView();
                WeakReference<Activity> owner = new WeakReference<>(activity);
                decor.postDelayed(() -> {
                    Activity resumed = owner.get();
                    if (resumed != null && !resumed.isDestroyed() && resumed.hasWindowFocus()) {
                        Log.i(TAG, "observedHz=" + resumed.getWindowManager().getDefaultDisplay()
                                .getMode().getRefreshRate() + " target=" + target);
                    }
                }, 1000);
            } catch (RuntimeException error) {
                Log.w(TAG, "Display refresh preference could not be applied", error);
            }
        });
    }

    private static void requestSurface(SurfaceHolder holder) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        Surface surface = holder.getSurface();
        if (surface == null || !surface.isValid()) return;
        try {
            surface.setFrameRate(target, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
        } catch (RuntimeException error) {
            Log.w(TAG, "Surface frame-rate request rejected", error);
        }
    }

    private static SurfaceView findSurface(View view) {
        SurfaceView best = view instanceof SurfaceView ? (SurfaceView)view : null;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++) {
                SurfaceView candidate = findSurface(group.getChildAt(i));
                if (candidate != null && (best == null ||
                        (long)candidate.getWidth() * candidate.getHeight() >
                        (long)best.getWidth() * best.getHeight())) best = candidate;
            }
        }
        return best;
    }
}
