package com.kdt;


import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.CallSuper;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.res.ResourcesCompat;

import git.artdeell.mojo.R;

/**
 * The base class for side dialog views
 * A side dialog is a dialog appearing from one side of the screen
 */
public abstract class SideDialogView {

    private final ViewGroup mParent;
    private final @LayoutRes int mLayoutId;
    private final @LayoutRes int mChromeLayoutId;
    private ViewGroup mDialogLayout;
    private DefocusableScrollView mScrollView;
    protected View mDialogContent;

    protected final int mMargin;
    private ObjectAnimator mSideDialogAnimator;
    protected boolean mDisplaying = false;
    private boolean mFromRight;
    private boolean mClosing;

    /* UI elements */
    private Button mStartButton, mEndButton;
    private TextView mTitleTextview;
    private View mTitleDivider;

    /* Data to store when the UI element has yet to be inflated */
    private @StringRes int mStartButtonStringId, mEndButtonStringId, mTitleStringId;
    private View.OnClickListener mStartButtonListener, mEndButtonListener;


    public SideDialogView(Context context, ViewGroup parent, @LayoutRes int layoutId) {
        this(context, parent, layoutId, R.layout.dialog_side_dialog);
    }

    protected SideDialogView(Context context, ViewGroup parent, @LayoutRes int layoutId, @LayoutRes int chromeLayoutId) {
        mMargin = chromeLayoutId == R.layout.dialog_side_dialog
                ? context.getResources().getDimensionPixelOffset(R.dimen._20sdp)
                : Math.round(6 * context.getResources().getDisplayMetrics().density);
        mParent = parent;
        mLayoutId = layoutId;
        mChromeLayoutId = chromeLayoutId;
    }

    public void setTitle(@StringRes int textId) {
        mTitleStringId = textId;
        if (mDialogLayout != null) {
            mTitleTextview.setText(textId);
            mTitleTextview.setVisibility(View.VISIBLE);
            mTitleDivider.setVisibility(View.VISIBLE);
        }
    }

    public final void setStartButtonListener(@StringRes int textId, @Nullable View.OnClickListener listener) {
        mStartButtonStringId = textId;
        mStartButtonListener = listener;
        if (mDialogLayout != null) setButton(mStartButton, textId, listener);
    }

    public final void setEndButtonListener(@StringRes int textId, @Nullable View.OnClickListener listener) {
        mEndButtonStringId = textId;
        mEndButtonListener = listener;
        if (mDialogLayout != null) setButton(mEndButton, textId, listener);
    }

    private void setButton(@NonNull Button button, @StringRes int textId, @Nullable View.OnClickListener listener) {
        button.setText(textId);
        button.setOnClickListener(listener);
        button.setVisibility(View.VISIBLE);
    }


    private void inflateLayout() {
        if(mDialogLayout != null) {
            Log.w("SideDialogView", "Layout already inflated");
            return;
        }

        // Inflate layouts
        mDialogLayout = (ViewGroup) LayoutInflater.from(mParent.getContext()).inflate(mChromeLayoutId, mParent, false);
        mScrollView = mDialogLayout.findViewById(R.id.side_dialog_scrollview);
        mStartButton = mDialogLayout.findViewById(R.id.side_dialog_start_button);
        mEndButton = mDialogLayout.findViewById(R.id.side_dialog_end_button);
        mTitleTextview = mDialogLayout.findViewById(R.id.side_dialog_title_textview);
        mTitleDivider = mDialogLayout.findViewById(R.id.side_dialog_title_divider);

        LayoutInflater.from(mParent.getContext()).inflate(mLayoutId, mScrollView, true);
        mDialogContent = mScrollView.getChildAt(0);

        if (mChromeLayoutId != R.layout.dialog_side_dialog) {
            int availableWidth = mParent.getWidth();
            if (availableWidth == 0) availableWidth = mParent.getResources().getDisplayMetrics().widthPixels;
            ViewGroup.LayoutParams params = mDialogLayout.getLayoutParams();
            params.width = Math.min(params.width, Math.round(availableWidth * 0.64f));
        }

        // Attach layouts
        mParent.addView(mDialogLayout);

        mSideDialogAnimator = ObjectAnimator.ofFloat(mDialogLayout, "x", 0).setDuration(600);
        mSideDialogAnimator.setInterpolator(new AccelerateDecelerateInterpolator());

        mDialogLayout.setElevation(10);
        mDialogLayout.setTranslationZ(10);

        mDialogLayout.setVisibility(View.VISIBLE);
        if (mChromeLayoutId == R.layout.dialog_side_dialog) {
            mDialogLayout.setBackground(ResourcesCompat.getDrawable(mDialogLayout.getResources(), R.drawable.background_control_editor, null));
        }


        // Set up UI elements
        if (mTitleStringId != 0) setTitle(mTitleStringId);
        if (mStartButtonStringId != 0) setStartButtonListener(mStartButtonStringId, mStartButtonListener);
        if (mEndButtonStringId != 0) setEndButtonListener(mEndButtonStringId, mEndButtonListener);
    }

    /** Destroy the layout, cleanup variables */
    private void deflateLayout() {
        if(mDialogLayout == null) {
            Log.w("SideDialogView", "Layout not inflated");
            return;
        }

        mSideDialogAnimator.removeAllUpdateListeners();
        mSideDialogAnimator.removeAllListeners();

        mParent.removeView(mDialogLayout);

        mDialogLayout = null;
        mClosing = false;
        mScrollView = null;
        mSideDialogAnimator = null;
        mDialogContent = null;
        mTitleTextview = null;
        mTitleDivider = null;
        mStartButton = null;
        mEndButton = null;
    }


    /**
     * Slide the layout into the visible screen area
     */
    @CallSuper
    public final void appear(boolean fromRight) {
        if (mClosing) return;
        if (mDialogLayout == null) {
            inflateLayout();
            mFromRight = fromRight;
            mDialogLayout.setX(fromRight ? mParent.getWidth() : -mDialogLayout.getLayoutParams().width);
            onInflate();
        }

        // To avoid UI sizing issue when the dialog is not fully inflated
        onAppear();
        ViewGroup parent = getParent();
        mScrollView.post(()->{
            if(mDialogLayout == null) return;
            if(mSideDialogAnimator == null) throw new RuntimeException("Unexpected side animator state when dialog is inflated");
            if (!mDisplaying || mFromRight != fromRight) {
                float target = fromRight ? parent.getWidth() - mDialogLayout.getWidth() - mMargin : mMargin;
                mFromRight = fromRight;
                mSideDialogAnimator.setFloatValues(mDialogLayout.getX(), target);
                mSideDialogAnimator.start();
                mDisplaying = true;
            }
        });
    }

    protected final boolean isAtRight() {
        if(mDialogLayout == null) throw new RuntimeException("attempted to check dialog position when deflated");
        return mFromRight;
    }

    /**
     * Slide out the layout
     * @param destroy Whether the layout should be destroyed after disappearing.
     *                Recommended to be true if the layout is not going to be used anymore
     */
    @CallSuper
    public final void disappear(boolean destroy) {
        if (mClosing) return;
        if(mDialogLayout == null) {
            Log.w("SideDialogView", "Layout not inflated");
            return;
        }

        if (!mDisplaying) {
            if(destroy) {
                onDisappear();
                onDestroy();
                deflateLayout();
            }
            return;
        }

        mDisplaying = false;
        float target = isAtRight() ? getParent().getWidth() : -mDialogLayout.getWidth();
        mSideDialogAnimator.cancel();
        mSideDialogAnimator.setFloatValues(mDialogLayout.getX(), target);

        if(destroy) {
            mClosing = true;
            onDisappear();
            onDestroy();
            mSideDialogAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    deflateLayout();
                }
            });
        }

        mSideDialogAnimator.start();
    }

    protected final ViewGroup getDialogLayout() {
        return mDialogLayout;
    }

    private ViewGroup getParent() {
        return (ViewGroup) mDialogLayout.getParent();
    }

    /** @return Whether the dialog is currently displaying */
    public final boolean isDisplaying(){
        return mDisplaying;
    }

    /**
     * Called when the dialog is inflated, ideal for setting up UI elements bindings
     */
    protected void onInflate() {}

    /**
     * Called after the dialog has appeared
     */
    protected void onAppear() {}

    /**
     * Called after the dialog has disappeared
     */
    protected void onDisappear() {}

    /**
     * Called before the dialog gets destroyed (removing views from parent)
     * Ideal for cleaning up resources
     */
    protected void onDestroy() {}


}
