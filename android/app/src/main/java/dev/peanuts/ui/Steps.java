package dev.peanuts.ui;

import dev.nxnative.android.R;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Main-thread progress dialog for a short sequence of import and verification steps. */
final class Steps {
    private final Activity activity;
    private final AlertDialog dialog;
    private final View[][] marks;
    private final TextView[] labels;
    private boolean closed;

    Steps(Activity activity, String icon, String title, CharSequence subtitle, String note, Runnable cancel, String... steps) {
        this.activity = activity;
        Sheet.Body body = new Sheet.Body(activity);
        if (subtitle != null) body.group(PUi.small(activity, subtitle));
        marks = new View[steps.length][];
        labels = new TextView[steps.length];
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < steps.length; i++) {
            LinearLayout row = PUi.row(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(PUi.dp(activity, 38));
            ImageView done = new ImageView(activity);
            done.setImageDrawable(Icons.get(activity, "check", Icons.Ink.NORMAL));
            View dot = new View(activity);
            dot.setBackground(PUi.round(PUi.col(activity, R.color.bn_text_2), PUi.dp(activity, 4), 0, 0));
            marks[i] = new View[] {done, ring(activity, 20), dot};
            FrameLayout frame = new FrameLayout(activity);
            for (View mark : marks[i]) {
                int size = PUi.dp(activity, mark == dot ? 8 : 20);
                frame.addView(mark, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
            }
            row.addView(frame, new LinearLayout.LayoutParams(PUi.dp(activity, 24), PUi.dp(activity, 24)));
            labels[i] = PUi.body(activity, steps[i]);
            labels[i].setPadding(PUi.dp(activity, 12), 0, 0, 0);
            row.addView(labels[i], PUi.weight());
            list.addView(row);
        }
        body.add(list, 10);
        if (note != null) body.add(PUi.small(activity, note), 12);
        Sheet sheet = new Sheet(activity).setTitle(title).setView(body);
        sheet.setCancelable(false);
        if (cancel != null) sheet.setNegativeButton("Cancel", (d, w) -> { closed = true; cancel.run(); });
        dialog = sheet.show();
        to(0);
    }

    static ProgressBar ring(Context context, int dp) {
        ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleSmall);
        bar.setIndeterminateTintList(ColorStateList.valueOf(PUi.col(context, R.color.bn_accent)));
        bar.setMinimumWidth(PUi.dp(context, dp));
        bar.setContentDescription("Working");
        return bar;
    }

    void to(int at) {
        for (int i = 0; i < marks.length; i++) {
            marks[i][0].setVisibility(i < at ? View.VISIBLE : View.GONE);
            marks[i][1].setVisibility(i == at ? View.VISIBLE : View.GONE);
            marks[i][2].setVisibility(i > at ? View.VISIBLE : View.GONE);
            labels[i].setTextColor(PUi.col(activity, i <= at ? R.color.bn_text : R.color.bn_text_2));
        }
    }

    boolean closed() { return closed || activity.isFinishing() || activity.isDestroyed(); }

    void close() {
        closed = true;
        if (!activity.isFinishing() && !activity.isDestroyed() && dialog.isShowing()) dialog.dismiss();
    }
}
