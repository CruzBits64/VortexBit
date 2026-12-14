package com.kdt.mcgui;


import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.constraintlayout.widget.ConstraintLayout;

import git.artdeell.mojo.R;

import git.artdeell.mojo.progresskeeper.ProgressKeeper;
import git.artdeell.mojo.progresskeeper.ProgressListener;
import git.artdeell.mojo.progresskeeper.TaskCountListener;

import java.text.NumberFormat;
import java.util.ArrayList;


/** Class staring at specific values and automatically show something if the progress is present
 * Since progress is posted in a specific way, The packing/unpacking is handheld by the class
 *
 * This class relies on ExtraCore for its behavior.
 */
public class ProgressLayout extends ConstraintLayout implements View.OnClickListener, TaskCountListener{
    public static final String UNPACK_RUNTIME = "unpack_runtime";
    public static final String DOWNLOAD_GAME = "download_minecraft";
    public static final String DOWNLOAD_VERSION_LIST = "download_verlist";
    public static final String AUTHENTICATE = "authenticate";
    public static final String INSTALL_MODPACK = "install_modpack";
    public static final String EXTRACT_COMPONENTS = "extract_components";
    public static final String EXTRACT_SINGLE_FILES = "extract_single_files";
    public static final String INSTANCE_INSTALL = "instance_install";
    public static final String DATA_MIGRATION = "data_migration";
    public static final String DRIVER_INSTALL = "driver_install";

    public ProgressLayout(@NonNull Context context) {
        super(context);
        init();
    }
    public ProgressLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    public ProgressLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }
    public ProgressLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private final ArrayList<LayoutProgressListener> mMap = new ArrayList<>();
    private LinearLayout mLinearLayout;
    private TextView mTaskNumberDisplayer;
    private ImageView mFlipArrow;
    private View mFocusDetails;
    private View mFocusScrim;
    private View mFocusContent;
    private Button mFocusToggle;
    private boolean mFocusExpanded = true;



    public void observe(String progressKey){
        mMap.add(new LayoutProgressListener(progressKey));
    }

    public void cleanUpObservers() {
        for(LayoutProgressListener progressListener : mMap) {
            ProgressKeeper.removeListener(progressListener.progressKey, progressListener);
        }
    }

    public boolean hasProcesses(){
        return ProgressKeeper.getTaskCount() > 0;
    }


    private void init(){
        inflate(getContext(), R.layout.view_progress, this);
        mLinearLayout = findViewById(R.id.progress_linear_layout);
        mTaskNumberDisplayer = findViewById(R.id.progress_textview);
        mFlipArrow = findViewById(R.id.progress_flip_arrow);
        mFocusDetails = findViewById(R.id.frost_progress_details);
        mFocusToggle = findViewById(R.id.frost_progress_toggle);
        if (mFocusDetails == null) {
            setBackgroundColor(getResources().getColor(R.color.background_bottom_bar));
            setOnClickListener(this);
        } else {
            setBackgroundResource(R.drawable.dashboard_frost_surface);
            setClickable(true); // Don't pass taps inside the card through to the dashboard.
            mFocusToggle.setOnClickListener(this);
        }
    }


    /** Update the progress bar content */
    public static void setProgress(String progressKey, int progress){
        ProgressKeeper.submitProgress(progressKey, progress, -1, (Object)null);
    }

    /** Update the text and progress content */
    public static void setProgress(String progressKey, int progress, @StringRes int resource, Object... message){
        ProgressKeeper.submitProgress(progressKey, progress, resource, message);
    }

    /** Update the text and progress content */
    public static void setProgress(String progressKey, int progress, String message){
        setProgress(progressKey,progress, -1, message);
    }

    /** Update the text and progress content */
    public static void clearProgress(String progressKey){
        setProgress(progressKey, -1, -1);
    }

    public static boolean ensureNoOngoingTasks(Context context) {
        if(ProgressKeeper.hasOngoingTasks()) {
            Toast.makeText(context, R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    public static boolean ensureNoOngoingTasks(Context context, String key) {
        if(ProgressKeeper.hasProgressKey(key)) {
            Toast.makeText(context, R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    public void bindFocusOverlay(@Nullable View scrim, View content) {
        mFocusScrim = scrim;
        mFocusContent = content;
        if (scrim != null) scrim.setOnClickListener(v -> collapseFocusCard());
    }

    public boolean collapseFocusCard() {
        if (mFocusDetails == null || getVisibility() != VISIBLE || !mFocusExpanded) return false;
        mFocusExpanded = false;
        updateFocusCard();
        return true;
    }

    private void updateFocusCard() {
        if (mFocusDetails == null) return;
        mFocusDetails.setVisibility(mFocusExpanded ? VISIBLE : GONE);
        mFocusToggle.setText(mFocusExpanded ? R.string.frost_progress_collapse : R.string.frost_progress_expand);
        boolean active = getVisibility() == VISIBLE;
        if (mFocusScrim != null) mFocusScrim.setVisibility(active && mFocusExpanded ? VISIBLE : GONE);
        if (mFocusContent != null && mFocusContent.getLayoutParams() instanceof ConstraintLayout.LayoutParams) {
            ConstraintLayout.LayoutParams content = (ConstraintLayout.LayoutParams) mFocusContent.getLayoutParams();
            // Leave room for the collapsed footer so short dashboards can scroll down to every action.
            int bottomToTop = active && !mFocusExpanded ? getId() : ConstraintLayout.LayoutParams.UNSET;
            if (content.bottomToTop != bottomToTop) {
                content.bottomToTop = bottomToTop;
                content.bottomToBottom = bottomToTop == ConstraintLayout.LayoutParams.UNSET
                        ? ConstraintLayout.LayoutParams.PARENT_ID : ConstraintLayout.LayoutParams.UNSET;
                mFocusContent.setLayoutParams(content);
            }
        }
        if (getLayoutParams() instanceof ConstraintLayout.LayoutParams) {
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) getLayoutParams();
            float bias = mFocusExpanded ? 0.48f : 1f;
            if (params.verticalBias != bias) {
                params.verticalBias = bias;
                setLayoutParams(params);
            }
        }
    }

    @Override
    public void onClick(View v) {
        if (mFocusDetails != null) {
            mFocusExpanded = !mFocusExpanded;
            updateFocusCard();
        } else {
            mLinearLayout.setVisibility(mLinearLayout.getVisibility() == GONE ? VISIBLE : GONE);
            mFlipArrow.setRotation(mLinearLayout.getVisibility() == GONE ? 0 : 180);
        }
    }

    @Override
    public boolean onUpdateTaskCount(int tc) {
        post(() -> {
            if (tc > 0) {
                mTaskNumberDisplayer.setText(mFocusDetails == null
                        ? getContext().getString(R.string.progresslayout_tasks_in_progress, tc)
                        : getResources().getQuantityString(R.plurals.frost_progress_count, tc, tc));
                setVisibility(VISIBLE);
            } else {
                setVisibility(GONE);
                mFocusExpanded = true;
            }
            updateFocusCard();
        });
        return false;
    }

    @StringRes
    private static int taskLabel(String key) {
        switch (key) {
            case DOWNLOAD_GAME: return R.string.frost_progress_game;
            case DOWNLOAD_VERSION_LIST: return R.string.frost_progress_versions;
            case UNPACK_RUNTIME: return R.string.frost_progress_runtime;
            case AUTHENTICATE: return R.string.frost_progress_auth;
            case INSTALL_MODPACK: return R.string.frost_progress_modpack;
            case EXTRACT_COMPONENTS: return R.string.frost_progress_components;
            case EXTRACT_SINGLE_FILES: return R.string.frost_progress_files;
            case INSTANCE_INSTALL: return R.string.frost_progress_instance;
            case DATA_MIGRATION: return R.string.frost_progress_migration;
            case DRIVER_INSTALL: return R.string.frost_progress_driver;
            default: return R.string.frost_progress_working;
        }
    }

    class LayoutProgressListener implements ProgressListener {
        final String progressKey;
        final View row;
        final TextProgressBar legacyProgress;
        final ProgressBar track;
        final TextView percent;
        final TextView status;
        final LinearLayout.LayoutParams params;
        final NumberFormat percentFormat = NumberFormat.getPercentInstance();
        boolean isAttached = false;

        LayoutProgressListener(String progressKey) {
            this.progressKey = progressKey;
            if (mFocusDetails == null) {
                legacyProgress = new TextProgressBar(getContext());
                legacyProgress.setTextPadding(getResources().getDimensionPixelOffset(R.dimen._6sdp));
                row = legacyProgress;
                track = null;
                percent = status = null;
                params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT,
                        getResources().getDimensionPixelOffset(R.dimen._20sdp));
                params.bottomMargin = getResources().getDimensionPixelOffset(R.dimen._6sdp);
            } else {
                legacyProgress = null;
                row = LayoutInflater.from(getContext()).inflate(R.layout.item_frost_progress, mLinearLayout, false);
                track = row.findViewById(R.id.frost_progress_task_track);
                percent = row.findViewById(R.id.frost_progress_task_percent);
                status = row.findViewById(R.id.frost_progress_task_status);
                ((TextView) row.findViewById(R.id.frost_progress_task_name)).setText(taskLabel(progressKey));
                params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                params.bottomMargin = Math.round(4 * getResources().getDisplayMetrics().density);
            }
            ProgressKeeper.addListener(progressKey, this);
        }

        @Override
        public void onProgressStarted() {
            post(() -> {
                if (!isAttached) mLinearLayout.addView(row, params);
                isAttached = true;
            });
        }

        @Override
        public void onProgressUpdated(int progress, int resid, Object... va) {
            post(() -> {
                String message = "";
                if (resid != -1) message = getContext().getString(resid, va);
                else if (va != null && va.length > 0 && va[0] != null) message = (String) va[0];
                if (legacyProgress != null) {
                    legacyProgress.setProgress(progress);
                    legacyProgress.setText(message);
                } else {
                    track.setIndeterminate(progress < 0);
                    if (progress >= 0) {
                        int displayProgress = Math.min(progress, 100);
                        track.setProgress(displayProgress);
                        percent.setText(percentFormat.format(displayProgress / 100.0));
                    } else {
                        percent.setText(R.string.frost_progress_working);
                    }
                    status.setText(message);
                    status.setVisibility(message.isEmpty() ? GONE : VISIBLE);
                }
            });
        }

        @Override
        public void onProgressEnded() {
            post(() -> {
                mLinearLayout.removeView(row);
                isAttached = false;
            });
        }
    }
}
