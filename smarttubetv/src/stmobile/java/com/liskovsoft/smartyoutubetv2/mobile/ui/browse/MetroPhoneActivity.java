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
    private FrameLayout mStage;
    private View mOverlay;
    private LinearLayout mMenu;
    private ContentService mContent;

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
        ImageView person = image(R.drawable.mt_7);
        person.setOnClickListener(v -> showAccount());
        bar.addView(person, dp(28), dp(28));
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
        mStage = new FrameLayout(this);
        mStage.addView(panorama);
        root.addView(mStage, new LinearLayout.LayoutParams(-1, 0, 1));

        // Windows Phone app bar: the dots unfold upload and settings
        LinearLayout appBar = box(LinearLayout.VERTICAL);
        appBar.setBackgroundColor(DARK);
        TextView dots = text("•••", 20, -1);
        dots.setGravity(Gravity.RIGHT);
        dots.setPadding(dp(16), dp(6), dp(16), dp(10));
        dots.setOnClickListener(v -> mMenu.setVisibility(mMenu.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
        appBar.addView(dots, -1, -2);
        mMenu = box(LinearLayout.VERTICAL);
        mMenu.setVisibility(View.GONE);
        menuItem("upload", () -> startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://www.youtube.com/upload"))));
        menuItem("settings", () -> startActivity(new android.content.Intent(this, MobileSettingsActivity.class)));
        appBar.addView(mMenu);
        root.addView(appBar);
        setContentView(root);

        mContent = YouTubeServiceManager.instance().getContentService();
        // browse sits left of the start page, so it slides in from the left
        GridLayout browse = grid("browse");
        section(browse, "live", R.drawable.icon_live, mContent.getLiveObserve());
        section(browse, "music", R.drawable.icon_music, mContent.getMusicObserve());
        section(browse, "sports", R.drawable.icon_sports, mContent.getSportsObserve());
        section(browse, "games", R.drawable.icon_gaming, mContent.getGamingObserve());
        section(browse, "news", R.drawable.icon_news, mContent.getNewsObserve());

        feed(panel("recommended"), mContent.getHomeObserve());
        feed(panel("trending"), mContent.getTrendingObserve());
        feed(panel("subscriptions"), one(mContent.getSubscriptionsObserve()));
        panorama.post(() -> panorama.scrollTo(mPageWidth, 0));
    }

    private static Observable<List<MediaGroup>> one(Observable<MediaGroup> source) {
        return source.map(java.util.Collections::singletonList);
    }

    private void section(GridLayout grid, String title, int res, Observable<List<MediaGroup>> source) {
        tile(grid, title, res, () -> feed(overlay(title), source));
    }

    /** Full screen page above the panorama; back closes it. */
    private LinearLayout overlay(String title) {
        closeOverlay();
        LinearLayout column = column(title);
        column.setBackgroundColor(PAPER);
        column.setClickable(true);
        mStage.addView(column, -1, -1);
        mOverlay = column;
        return column;
    }

    private void closeOverlay() {
        if (mOverlay != null) mStage.removeView(mOverlay);
        mOverlay = null;
    }

    private void showAccount() {
        LinearLayout page = overlay("account");
        GridLayout account = new GridLayout(this);
        account.setColumnCount(3);
        page.addView(account);
        section(account, "history", R.drawable.mt_44, one(mContent.getHistoryObserve()));
        section(account, "playlists", R.drawable.mt_21, one(mContent.getPlaylistsObserve()));
        section(account, "uploads", R.drawable.mt_41, one(mContent.getMyVideosObserve()));
        tile(account, "sign in", R.drawable.mt_26, () -> YTSignInPresenter.instance(this).start());
    }

    private void menuItem(String label, Runnable action) {
        TextView item = text(label, 22, -1);
        item.setPadding(dp(20), dp(8), dp(20), dp(12));
        item.setOnClickListener(v -> {
            mMenu.setVisibility(View.GONE);
            action.run();
        });
        mMenu.addView(item, -1, -2);
    }

    @Override
    public void onBackPressed() {
        if (mMenu.getVisibility() == View.VISIBLE) mMenu.setVisibility(View.GONE);
        else if (mOverlay != null) closeOverlay();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        mLoads.clear();
        super.onDestroy();
    }

    private LinearLayout column(String title) {
        LinearLayout column = box(LinearLayout.VERTICAL);
        column.setPadding(dp(12), 0, 0, 0);
        TextView header = text(title, 40, INK);
        header.setTypeface(android.graphics.Typeface.create("sans-serif-light", 0));
        header.setSingleLine();
        column.addView(header);
        return column;
    }

    private LinearLayout panel(String title) {
        LinearLayout column = column(title);
        mPanels.addView(column, mPageWidth, -1);
        return column;
    }

    private GridLayout grid(String title) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        panel(title).addView(grid);
        return grid;
    }

    private void feed(LinearLayout page, Observable<List<MediaGroup>> source) {
        new Feed(page).start(source);
    }

    /** Video list that loads the next part when scrolled near the bottom. */
    private class Feed {
        private final LinearLayout mList = box(LinearLayout.VERTICAL);
        private final ScrollView mScroll = new ScrollView(MetroPhoneActivity.this);
        private final java.util.ArrayDeque<MediaGroup> mMore = new java.util.ArrayDeque<>();
        private final java.util.Set<String> mSeen = new java.util.HashSet<>();
        private final TextView mStatus = text("loading…", 16, GREY);
        private boolean mBusy = true;

        Feed(LinearLayout page) {
            LinearLayout content = box(LinearLayout.VERTICAL);
            content.addView(mList);
            content.addView(mStatus);
            mScroll.addView(content);
            page.addView(mScroll, -1, -1);
            mScroll.getViewTreeObserver().addOnScrollChangedListener(this::loadMore);
        }

        void start(Observable<List<MediaGroup>> source) {
            mLoads.add(source.subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread()).subscribe(groups -> {
                for (MediaGroup group : groups) add(group);
                mBusy = false;
                mStatus.setText(mSeen.isEmpty() ? "nothing here yet, try signing in" : "");
                mScroll.post(this::loadMore);
            }, error -> mStatus.setText("couldn't load, check your connection or sign in")));
        }

        private void add(MediaGroup group) {
            if (group == null || group.getMediaItems() == null) return;
            int before = mSeen.size();
            for (MediaItem item : group.getMediaItems()) {
                Video video = Video.from(item);
                String key = video.videoId != null ? video.videoId : video.getTitle() + video.getCardImageUrl();
                if (mSeen.add(key)) mList.addView(row(video, item));
            }
            if (mSeen.size() > before) mMore.add(group);
        }

        private void loadMore() {
            View content = mScroll.getChildAt(0);
            if (mBusy || mMore.isEmpty() || !mScroll.isShown() || content.getBottom() - mScroll.getHeight() - mScroll.getScrollY() > dp(600)) return;
            mBusy = true;
            mStatus.setText("loading…");
            mLoads.add(mContent.continueGroupObserve(mMore.poll()).subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::add, error -> next(), this::next));
        }

        private void next() {
            mBusy = false;
            mStatus.setText("");
            mScroll.post(this::loadMore);
        }
    }

    /** Thumbnail with channel, title and length on top of it, details in a side column. */
    private View row(Video video, MediaItem item) {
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
        row.setOnClickListener(v -> {
            if (video.videoId != null) PlaybackPresenter.instance(this).openVideo(video);
            else feed(overlay(video.getTitle()), one(mContent.getGroupObserve(item)));
        });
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
