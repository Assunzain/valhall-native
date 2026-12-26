package dev.peanuts.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;

import java.util.List;
import java.util.Map;

import dev.peanuts.settings.CompanionSection;

/**
 * A game's build kit and its companion on the game's own page: a {@link KitRow} for each, the same as on Settings' two pages, and under an installed companion
 * the switch that shows it. What they say is read off the main thread, and again after a change.
 */
public final class KitRows {
    private final Activity a;
    private final String titleId, name;
    private final Runnable changed;
    private final KitRow kit, companion;
    private final PUi.Setting show;
    private final Button findKit;
    private KitShelf.Item last;

    /** changed: the game's kit is another one now (the page says whether the game needs a build), null for a page without the kit's row */
    KitRows(Activity a, LinearLayout list, String titleId, String name, boolean withKit, Runnable changed) {
        this.a = a;
        this.titleId = titleId.toUpperCase(java.util.Locale.ROOT);
        this.name = name;
        this.changed = changed;
        kit = withKit ? new KitRow(a, waiting(false), true, this::load) : null;
        companion = new KitRow(a, waiting(true), true, this::load);
        if (kit != null) list.addView(kit, PUi.fill());
        findKit = withKit ? new Button(a) : null;
        if (findKit != null) {
            findKit.setText("Find / update Build Kit");
            findKit.setAllCaps(false);
            findKit.setOnClickListener(v -> findBuildKit());
            list.addView(findKit, PUi.fill());
        }
        list.addView(companion, PUi.fill());
        show = new PUi.Setting(a, "", "Show the companion", null).value("On the second screen, a TV or beside the game")
                .toggle(a, !CompanionSection.secondScreen(a, titleId).equals(CompanionSection.OFF), (b, on) -> {
                    Feel.toggled(b, on);
                    CompanionSection.secondScreen(a, titleId, on ? CompanionSection.PHYSICAL : CompanionSection.OFF);
                });
        show.view.setOnClickListener(v -> show.toggle.toggle());
        Icons.tile((TextView) show.view.getChildAt(0), "tv-companion");
        show.view.setVisibility(View.GONE);
        list.addView(show.view);
        load();
    }

    /** The companion alone, for the game's settings (dev.peanuts.settings.CompanionSection) */
    public static void companion(Activity a, LinearLayout list, String titleId, String name) { new KitRows(a, list, titleId, name, false, null); }

    View kit() { return kit; }
    View companion() { return companion; }

    private KitShelf.Item waiting(boolean companion) {
        KitShelf.Item i = new KitShelf.Item(companion, titleId, name, true);
        i.state = null;   // not read yet
        return i;
    }

    private void load() {
        Context c = a.getApplicationContext();
        new Thread(() -> {
            LibraryScanner.Title t = KitShelf.titleOf(c, titleId);
            KitShelf.Item k = kit == null ? null : KitShelf.kitOf(c, dev.peanuts.build.PnkFeedClient.entryFor(c, titleId), titleId, name, t);
            if (k != null && k.state == KitShelf.State.NONE && Upstream.profiles().containsKey(titleId)) k.state = KitShelf.State.DONE;
            post(k, KitShelf.companionOf(c, null, titleId, name, t));   // what is installed at once; the catalog may take the network
            Map<String, List<CompanionPort.Item>> all = KitShelf.catalog(false);
            post(k, KitShelf.companionOf(c, all == null ? null : all.get(titleId), titleId, name, t));
            // Check signed releases for games which have no built-in profile.
            if (kit != null && t != null && t.status == LibraryScanner.Status.NO_PROFILE) {
                // A game-specific kit lookup is a user-facing action on this game's page.
                // Do not tie it to the optional background "Look for new kits" preference:
                // that preference controls automatic checks, not whether the player can get support.
                dev.peanuts.build.PnkFeedClient.FeedSnapshot snap = dev.peanuts.build.PnkFeedClient.syncFeedManual(c, null);
                if (snap.signatureVerified && snap.error == null) {
                    dev.peanuts.build.PnkFeedClient.FeedEntry fresh = dev.peanuts.build.PnkFeedClient.entryFor(c, titleId);
                    KitShelf.Item offered = KitShelf.kitOf(c, fresh, titleId, name, t);
                    post(offered, KitShelf.companionOf(c, all == null ? null : all.get(titleId), titleId, name, t));
                    if (offered.state == KitShelf.State.GET && offered.entry != null && offered.entry.newest() != null)
                        offerUnsupportedKit(c, offered);
                }
            }
        }, "kit-rows").start();
    }



    /**
     * An explicit per-game catalog lookup, independent of scanner status and the optional
     * automatic-feed preference. PnkFeedClient still verifies signatures and rollback state.
     */
    private void findBuildKit() {
        findKit.setEnabled(false);
        findKit.setText("Checking signed Build Kits…");
        Context c = a.getApplicationContext();
        new Thread(() -> {
            dev.peanuts.build.PnkFeedClient.FeedSnapshot snap =
                    dev.peanuts.build.PnkFeedClient.syncFeedManual(c, null);
            dev.peanuts.build.PnkFeedClient.FeedEntry entry =
                    snap.signatureVerified && snap.error == null
                            ? dev.peanuts.build.PnkFeedClient.entryFor(c, titleId) : null;
            LibraryScanner.Title title = KitShelf.titleOf(c, titleId);
            KitShelf.Item item = KitShelf.kitOf(c, entry, titleId, name, title);
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                findKit.setEnabled(true);
                findKit.setText("Find / update Build Kit");
                if (!snap.signatureVerified || snap.error != null) {
                    new Sheet(a).setTitle("Build Kit catalog unavailable")
                            .setMessage(snap.error == null ? "The signed catalog could not be verified. No kit was installed." : snap.error)
                            .setPositiveButton("OK", null).show();
                    return;
                }
                if (entry == null) {
                    String skipped = dev.peanuts.build.PnkFeedClient.skipped(c, titleId);
                    new Sheet(a).setTitle("No Build Kit listed")
                            .setMessage(skipped == null
                                    ? "The verified catalog does not contain a Build Kit for this game's title ID (" + titleId + ")."
                                    : "This game's kit was not included in the catalog: " + skipped)
                            .setPositiveButton("OK", null).show();
                    return;
                }
                if (entry.newest() == null) {
                    new Sheet(a).setTitle("Build Kit needs a newer app")
                            .setMessage("A kit exists for this game, but none of its versions is compatible with this app version.")
                            .setPositiveButton("OK", null).show();
                    return;
                }
                KitVersions.open(a, item, this::load);
            });
        }, "pnk-game-lookup").start();
    }

    /** Offers a newly published signed kit when this game has no profile in the app. */
    private void offerUnsupportedKit(Context c, KitShelf.Item offered) {
        android.content.SharedPreferences p = c.getSharedPreferences("pnk_game_kit_offers", Context.MODE_PRIVATE);
        String version = offered.entry.newest().version;
        String key = offered.titleId + "_" + version;
        if (p.getBoolean(key, false)) return;
        p.edit().putBoolean(key, true).apply();
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            new KitAsk(a, "kit", "Kit available for " + offered.name, "Build Kit " + version)
                    .say("This game is not supported by the profiles built into this app yet. A signed Build Kit is available and may add the game-specific data needed to build it.")
                    .card(false, "What this can do", "The kit can add supported game profiles, settings and shader data. It cannot add missing emulator-core features, so a successful build or playable result is not guaranteed.")
                    .show("Details", () -> KitVersions.open(a, offered, this::load),
                            "Get kit", () -> KitAsk.get(a, offered, offered.says, version, () -> {
                                KitRow.start(a, offered, error -> {
                                    if (error == null) {
                                        KitsUi.kitChanged();
                                        Library.rescan(a);
                                        load();
                                    } else {
                                        new Sheet(a).setTitle("Kit download failed").setMessage(KitWork.words(error)).setPositiveButton("OK", null).show();
                                    }
                                });
                                KitAsk.fetching(a, "Getting the Build Kit", offered.name + ", version " + version, offered.key());
                            }), "Not now", null);
        });
    }

    private void post(KitShelf.Item k, KitShelf.Item c) {
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            companion.show(c);
            // This Valhall GamePage revision has no companion-line update hook.
            show.view.setVisibility(c.have != null ? View.VISIBLE : View.GONE);
            if (k == null) return;
            KitShelf.Item was = last;
            last = k;
            kit.show(k);
            if (changed != null && was != null && (was.state != k.state || !java.util.Objects.equals(was.have, k.have))) changed.run();
        });
    }
}
