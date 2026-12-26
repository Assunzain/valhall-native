package dev.peanuts.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import dev.peanuts.build.PnkFeedClient;

/**
 * Game-page entry point for managing its build kit. Manual sync deliberately works even
 * when background feed downloads are disabled; the feed and archive still pass the
 * normal signature, anti-rollback and SHA-256 checks in PnkFeedClient.
 */
final class KitManageMenu {
    private KitManageMenu() {}

    static void open(Activity a, String titleId, String name, java.io.File pack, Runnable history) {
        if (a == null || a.isFinishing() || a.isDestroyed()) return;
        String[] actions = {
                "Check for Build Kit updates",
                "Update / download Build Kit now",
                "Version history",
                "Manage all Build Kits"
        };
        new AlertDialog.Builder(a)
                .setTitle("Build Kit · " + name)
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) check(a, titleId, false);
                    else if (which == 1) check(a, titleId, true);
                    else if (which == 2) { if (history != null) history.run(); }
                    else KitsPage.open(a, false);
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void check(Activity a, String titleId, boolean install) {
        if (a == null || a.isFinishing() || a.isDestroyed()) return;
        ProgressDialog progress = new ProgressDialog(a);
        progress.setMessage("Checking the signed Build Kit feed…");
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();
        Context app = a.getApplicationContext();
        new Thread(() -> {
            PnkFeedClient.FeedSnapshot snapshot = PnkFeedClient.syncFeedManual(app, null);
            PnkFeedClient.FeedEntry entry = snapshot.signatureVerified && snapshot.error == null
                    ? PnkFeedClient.entryFor(app, titleId) : null;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                progress.dismiss();
                if (!snapshot.signatureVerified || snapshot.error != null) {
                    message(a, "Could not check Build Kit updates",
                            snapshot.error == null ? "The feed could not be verified." : snapshot.error);
                    return;
                }
                KitsUi.kitChanged();
                if (entry == null || entry.newest() == null) {
                    message(a, "Build Kit", "No compatible Build Kit release was found for this game.");
                    return;
                }
                if (!install) {
                    String state = entry.hasUpdate ? "Update " + entry.newest().version + " is available."
                            : "The latest compatible Build Kit is " + entry.newest().version + ".";
                    message(a, "Build Kit checked", state);
                    return;
                }
                if (!KitsUi.pnkCanDownload(entry)) {
                    String detail = entry.hasUpdate
                            ? "A newer version is listed, but this app cannot download it yet. Check the app compatibility and Build Kit details."
                            : "Build Kit " + entry.newest().version + " is already the latest compatible version for this game.";
                    message(a, "No update to install", detail);
                    return;
                }
                KitsUi.downloadPnkUpdate(a, entry, () -> {
                    if (!a.isFinishing() && !a.isDestroyed()) Library.rescan(a);
                });
            });
        }, "kit-manual-update").start();
    }

    private static void message(Activity a, String title, String body) {
        if (a == null || a.isFinishing() || a.isDestroyed()) return;
        new AlertDialog.Builder(a).setTitle(title).setMessage(body)
                .setPositiveButton("OK", null).show();
    }
}
