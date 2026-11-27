package aistudyhub.android.ui;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import aistudyhub.android.R;

/** Umple un rand din item_row.xml: iconita, titlul, subtitlul (ascuns cand lipseste) si sageata. */
final class RowBinder {

    private RowBinder() {
    }

    static void bind(View row, @DrawableRes int icon, String title, @Nullable String subtitle, boolean chevron) {
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.rowTitle)).setText(title);
        TextView sub = row.findViewById(R.id.rowSubtitle);
        boolean hasSubtitle = subtitle != null && !subtitle.isEmpty();
        sub.setText(hasSubtitle ? subtitle : "");
        sub.setVisibility(hasSubtitle ? View.VISIBLE : View.GONE);
        row.findViewById(R.id.rowChevron).setVisibility(chevron ? View.VISIBLE : View.GONE);
    }
}
