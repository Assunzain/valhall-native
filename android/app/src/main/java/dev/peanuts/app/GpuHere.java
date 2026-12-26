package dev.peanuts.app;

import android.os.Build;

import dev.nxnative.android.GpuGl;

/** Minimal adapter exposing the launcher GPU identity to Build Kit compatibility reports. */
public final class GpuHere {
    private GpuHere() {}

    /** GLES renderer name, null until the launcher's one-time GPU probe has completed. */
    public static String name() { return GpuGl.name(); }

    /** Device model recorded with a local test report. */
    public static String device() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        return (manufacturer + " " + model).trim();
    }

    /** Driver ID is unknown until a game Vulkan readiness probe records it. */
    public static int driverId(android.content.Context context, String titleId) { return 0; }

    /** This adapter reports the currently selected system driver only. */
    public static boolean ownDriver(android.content.Context context, String titleId) { return true; }

    /** Human-readable driver label when no per-game driver probe is available. */
    public static String label(android.content.Context context, String titleId) { return "System driver"; }
}
