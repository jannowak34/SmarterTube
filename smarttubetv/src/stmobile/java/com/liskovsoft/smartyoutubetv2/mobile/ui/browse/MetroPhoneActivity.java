package com.liskovsoft.smartyoutubetv2.mobile.ui.browse;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;

import com.bumptech.glide.Glide;
import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.List;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;

/** Portrait panorama home screen in Windows Phone Metro style. */
public class MetroPhoneActivity extends Activity {
    private static final int RED = 0xFF9E2420, DARK = 0xFF1F1F1F, PAPER = 0xFFF4F4F4, INK = 0xFF222222, GREY = 0xFF777777;
    private final CompositeDisposable mLoads = new CompositeDisposable();
    private LinearLayout mPanels;
    private int mPageWidth;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        mPageWidth = getResources().getDisplayMetrics().widthPixels * 92 / 100;

        LinearLayout root = box(LinearLayout.VERTICAL);
        root.setBackgroundColor(PAPER);
        LinearLayout bar = box(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(DARK);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(8), dp(16), dp(8));
        bar.addView(image(R.drawable.mt_7), dp(28), dp(28));
        bar.addView(image(R.drawable.mt_49), new LinearLayout.LayoutParams(0, dp(36), 1));
        ImageView search = image(R.drawable.mt_14);
        search.setOnClickListener(v -> SearchPresenter.instance(this).startSearch(null));
        bar.addView(search, dp(28), dp(28));
        root.addView(bar);

        mPanels = box(LinearLayout.HORIZONTAL);
        HorizontalScrollView panorama = new HorizontalScrollView(this);
        panorama.setHorizontalScrollBarEnabled(false);
        panorama.addView(mPanels, -2, -1);
        // Snap to the nearest panel when the finger is lifted
        panorama.setOnTouchListener((v, event) -> {
            if (event.getAction() != MotionEvent.ACTION_UP) return false;
            int page = Math.round(panorama.getScrollX() / (float) mPageWidth);
            panorama.post(() -> panorama.smoothScrollTo(page * mPageWidth, 0));
            return false;
        });
        root.addView(panorama, -1, -1);
        setContentView(root);

        ContentService content = YouTubeServiceManager.instance().getContentService();
        videos("recommended", content.getHomeObserve(), MediaGroup.TYPE_HOME);
        videos("trending", content.getTrendingObserve(), MediaGroup.TYPE_TRENDING);
        videos("subscriptions", content.getSubscriptionsObserve().map(java.util.Collections::singletonList), MediaGroup.TYPE_SUBSCRIPTIONS);

        GridLayout account = grid("account");
        tile(account, "history", R.drawable.mt_44, () -> open(MediaGroup.TYPE_HISTORY));
        tile(account, "playlists", R.drawable.mt_21, () -> open(MediaGroup.TYPE_USER_PLAYLISTS));
        tile(account, "uploads", R.drawable.mt_41, () -> open(MediaGroup.TYPE_MY_VIDEOS));
        tile(account, "sign in", R.drawable.mt_26, () -> YTSignInPresenter.instance(this).start());

        GridLayout browse = grid("browse");
        tile(browse, "live", R.drawable.icon_live, () -> open(MediaGroup.TYPE_LIVE));
        tile(browse, "music", R.drawable.icon_music, () -> open(MediaGroup.TYPE_MUSIC));
        tile(browse, "sports", R.drawable.icon_sports, () -> open(MediaGroup.TYPE_SPORTS));
        tile(browse, "games", R.drawable.icon_gaming, () -> open(MediaGroup.TYPE_GAMING));
        tile(browse, "news", R.drawable.icon_news, () -> open(MediaGroup.TYPE_NEWS));
        tile(browse, "settings", R.drawable.mt_24, () -> open(MediaGroup.TYPE_SETTINGS));
    }

    @Override
    protected void onDestroy() {
        mLoads.clear();
        super.onDestroy();
    }

    private LinearLayout panel(String title) {
        LinearLayout column = box(LinearLayout.VERTICAL);
        column.setPadding(dp(12), 0, 0, 0);
        TextView header = text(title, 40, INK);
        header.setTypeface(android.graphics.Typeface.create("sans-serif-light", 0));
        header.setSingleLine();
        column.addView(header);
        mPanels.addView(column, mPageWidth, -1);
        return column;
    }

    private GridLayout grid(String title) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        panel(title).addView(grid);
        return grid;
    }

    private void videos(String title, Observable<? extends List<MediaGroup>> source, int section) {
        LinearLayout list = box(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        panel(title).addView(scroll);
        TextView status = text("loading…", 16, GREY);
        list.addView(status);

        mLoads.add(source.subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread()).subscribe(groups -> {
            list.removeAllViews();
            int count = 0;
            for (MediaGroup group : groups) {
                if (group == null || group.getMediaItems() == null) continue;
                for (MediaItem item : group.getMediaItems()) {
                    Video video = Video.from(item);
                    if (video.videoId == null || count == 20) continue;
                    list.addView(row(video));
                    count++;
                }
            }
            if (count == 0) list.addView(text("nothing here yet, try signing in", 16, GREY));
            Button more = new Button(this);
            more.setText("more");
            more.setAllCaps(false);
            more.setTextColor(-1);
            more.setBackgroundColor(RED);
            more.setOnClickListener(v -> open(section));
            list.addView(more, -1, dp(48));
        }, error -> status.setText("couldn't load, check your connection or sign in")));
    }

    /** Thumbnail with channel, title and length on top of it, details in a side column. */
    private View row(Video video) {
        LinearLayout row = box(LinearLayout.HORIZONTAL);
        row.setPadding(0, 0, 0, dp(6));
        FrameLayout thumb = new FrameLayout(this);
        ImageView picture = new ImageView(this);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        picture.setBackgroundColor(DARK);
        Glide.with(this).load(video.getCardImageUrl()).into(picture);
        thumb.addView(picture, -1, -1);
        overlay(thumb, video.getAuthor(), Gravity.TOP | Gravity.LEFT);
        overlay(thumb, video.badge, Gravity.TOP | Gravity.RIGHT);
        overlay(thumb, video.getTitle(), Gravity.BOTTOM | Gravity.LEFT);
        row.addView(thumb, new LinearLayout.LayoutParams(0, dp(132), 1));

        TextView details = text(video.getSecondTitle(), 11, GREY);
        details.setPadding(dp(6), dp(6), dp(4), 0);
        details.setBackgroundColor(0xFFE4E4E4);
        row.addView(details, dp(84), dp(132));
        row.setOnClickListener(v -> PlaybackPresenter.instance(this).openVideo(video));
        return row;
    }

    private void overlay(FrameLayout parent, CharSequence value, int gravity) {
        if (value == null) return;
        TextView view = text(value, 12, -1);
        view.setMaxLines(2);
        view.setShadowLayer(4, 1, 1, 0xFF000000);
        view.setPadding(dp(6), dp(4), dp(6), dp(4));
        parent.addView(view, new FrameLayout.LayoutParams(-2, -2, gravity));
    }

    private void tile(GridLayout grid, String label, int res, Runnable action) {
        LinearLayout cell = box(LinearLayout.VERTICAL);
        cell.setPadding(0, 0, dp(8), dp(8));
        ImageView icon = image(res);
        icon.setColorFilter(-1);
        icon.setBackgroundColor(RED);
        icon.setPadding(dp(24), dp(24), dp(24), dp(24));
        icon.setOnClickListener(v -> action.run());
        cell.addView(icon, dp(100), dp(100));
        cell.addView(text(label, 13, GREY));
        grid.addView(cell);
    }

    private void open(int section) {
        BrowsePresenter.instance(this).selectSection(section);
    }

    private ImageView image(int res) {
        ImageView view = new ImageView(this);
        view.setImageResource(res);
        return view;
    }

    private TextView text(CharSequence value, int sp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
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
