package com.liskovsoft.smartyoutubetv2.tv.ui.main;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Panorama start screen in the style of the old Windows Phone YouTube app. */
public class MetroHubActivity extends Activity {
    private static final int RED = 0xFF9E2420, FOCUS = 0xFFD8352F, DARK = 0xFF1F1F1F, PAPER = 0xFFF4F4F4;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = box(LinearLayout.VERTICAL);
        root.setBackgroundColor(PAPER);

        LinearLayout bar = box(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(DARK);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(32), dp(8), dp(32), dp(8));
        bar.addView(icon(R.drawable.mt_7), dp(32), dp(32));
        FrameLayout logo = new FrameLayout(this);
        logo.addView(icon(R.drawable.mt_49), new FrameLayout.LayoutParams(dp(90), dp(48), Gravity.CENTER));
        bar.addView(logo, new LinearLayout.LayoutParams(0, dp(48), 1));
        bar.addView(button(R.drawable.mt_14, () -> SearchPresenter.instance(this).startSearch(null)), dp(44), dp(44));
        bar.addView(button(R.drawable.mt_24, () -> open(MediaGroup.TYPE_SETTINGS)), dp(44), dp(44));
        root.addView(bar);

        LinearLayout panorama = box(LinearLayout.HORIZONTAL);

        GridLayout account = panel(panorama, "account");
        View first = tile(account, "favorites", R.drawable.mt_9, MediaGroup.TYPE_USER_PLAYLISTS);
        tile(account, "watch later", R.drawable.mt_47, MediaGroup.TYPE_USER_PLAYLISTS);
        tile(account, "history", R.drawable.mt_44, MediaGroup.TYPE_HISTORY);
        tile(account, "likes", R.drawable.mt_18, MediaGroup.TYPE_USER_PLAYLISTS);
        tile(account, "playlists", R.drawable.mt_21, MediaGroup.TYPE_USER_PLAYLISTS);
        tile(account, "uploads", R.drawable.mt_41, MediaGroup.TYPE_MY_VIDEOS);
        tile(account, "subscriptions", R.drawable.mt_31, MediaGroup.TYPE_SUBSCRIPTIONS);
        tile(account, "sign in", R.drawable.mt_26, () -> YTSignInPresenter.instance(this).start());

        GridLayout browse = panel(panorama, "browse");
        tile(browse, "recommended", R.drawable.mt_32, MediaGroup.TYPE_HOME);
        tile(browse, "trending", R.drawable.mt_36, MediaGroup.TYPE_TRENDING);
        tile(browse, "live", R.drawable.icon_live, MediaGroup.TYPE_LIVE);
        tile(browse, "music", R.drawable.icon_music, MediaGroup.TYPE_MUSIC);
        tile(browse, "sports", R.drawable.icon_sports, MediaGroup.TYPE_SPORTS);
        tile(browse, "games", R.drawable.icon_gaming, MediaGroup.TYPE_GAMING);
        tile(browse, "news", R.drawable.icon_news, MediaGroup.TYPE_NEWS);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.addView(panorama);
        root.addView(scroll);
        setContentView(root);
        first.requestFocus();
    }

    private GridLayout panel(LinearLayout parent, String title) {
        LinearLayout column = box(LinearLayout.VERTICAL);
        column.setPadding(dp(32), dp(8), dp(32), dp(16));
        column.addView(text(title, 42, 0xFF222222, "sans-serif-light"));
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        column.addView(grid);
        parent.addView(column);
        return grid;
    }

    private View tile(GridLayout grid, String label, int res, int section) {
        return tile(grid, label, res, () -> open(section));
    }

    private View tile(GridLayout grid, String label, int res, Runnable action) {
        LinearLayout cell = box(LinearLayout.VERTICAL);
        cell.setPadding(dp(4), dp(4), dp(4), dp(4));
        ImageView image = button(res, action);
        image.setPadding(dp(22), dp(22), dp(22), dp(22));
        cell.addView(image, dp(96), dp(96));
        cell.addView(text(label, 13, 0xFF555555, "sans-serif"));
        grid.addView(cell);
        return image;
    }

    /** Red square that brightens and grows when the remote or mouse is on it. */
    private ImageView button(int res, Runnable action) {
        ImageView view = icon(res);
        view.setColorFilter(Color.WHITE);
        view.setBackgroundColor(RED);
        view.setPadding(dp(8), dp(8), dp(8), dp(8));
        view.setFocusable(true);
        view.setOnClickListener(v -> action.run());
        view.setOnFocusChangeListener((v, focused) -> {
            v.setBackgroundColor(focused ? FOCUS : RED);
            v.setScaleX(focused ? 1.08f : 1f);
            v.setScaleY(focused ? 1.08f : 1f);
        });
        return view;
    }

    private void open(int section) {
        BrowsePresenter.instance(this).selectSection(section);
        finish();
    }

    private ImageView icon(int res) {
        ImageView view = new ImageView(this);
        view.setImageResource(res);
        return view;
    }

    private TextView text(String value, int sp, int color, String font) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(font, Typeface.NORMAL));
        return view;
    }

    private LinearLayout box(int orientation) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(orientation);
        return layout;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
