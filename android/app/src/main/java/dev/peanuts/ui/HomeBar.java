package dev.peanuts.ui;

import dev.nxnative.android.R;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small action item used by the home header. Kept local to the Peanuts UI. */
final class HomeBar {
    private HomeBar() {}

    static Item item(Activity activity, int iconRes, String description, String label, Runnable action, Object unused) {
        return new Item(activity, iconRes, description, label);
    }

    static final class Item extends LinearLayout {
        final TextView word;
        Item(Context context, int iconRes, String description, String label) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER);
            setClickable(true);
            setFocusable(true);
            setContentDescription(description);
            int pad = PUi.dp(context, 8);
            setPadding(pad, PUi.dp(context, 6), pad, PUi.dp(context, 6));
            ImageView icon = new ImageView(context);
            icon.setImageDrawable(PUi.icon(context, iconRes, R.color.bn_text));
            addView(icon, new LayoutParams(PUi.dp(context, 22), PUi.dp(context, 22)));
            word = new TextView(context);
            word.setText(label);
            word.setTextColor(PUi.col(context, R.color.bn_text));
            word.setTextSize(13);
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            lp.leftMargin = PUi.dp(context, 6);
            addView(word, lp);
        }
    }
}
