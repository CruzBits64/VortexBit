package git.artdeell.mojo.fragments.dashboard;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import java.io.IOException;

import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;

public class WallpaperPickerDialog extends DialogFragment {
    public static final String TAG = "wallpaper_picker";
    public static final String RESULT = "wallpaper_changed";
    private static final String DRAFT_URI = "draft_uri";
    private static final String RESTORE_DEFAULT = "restore_default";

    private View mContent;
    private Bitmap mCurrent;
    private Bitmap mDraft;
    private Uri mDraftUri;
    private boolean mUseDefault;
    private boolean mInitialLoadDone;
    private boolean mBusy;
    private boolean mSaving;
    private int mPreviewRequest;

    private final ActivityResultLauncher<String> mPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && mContent != null && !mSaving) loadPreview(uri);
            });

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        mContent = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_frost_wallpaper, null);
        mContent.findViewById(R.id.frost_wallpaper_close).setOnClickListener(v -> dismiss());
        mContent.findViewById(R.id.frost_wallpaper_cancel).setOnClickListener(v -> dismiss());
        mContent.findViewById(R.id.frost_wallpaper_custom).setOnClickListener(v -> mPicker.launch("image/*"));
        mContent.findViewById(R.id.frost_wallpaper_default).setOnClickListener(v -> selectDefault());
        mContent.findViewById(R.id.frost_wallpaper_reset).setOnClickListener(v -> selectDefault());
        mContent.findViewById(R.id.frost_wallpaper_apply).setOnClickListener(v -> saveSelection());
        mUseDefault = savedInstanceState != null && savedInstanceState.getBoolean(RESTORE_DEFAULT);
        String draft = savedInstanceState == null ? null : savedInstanceState.getString(DRAFT_URI);
        loadPreview(draft == null || mUseDefault ? null : Uri.parse(draft));
        return builder.setView(mContent).create();
    }

    private void loadPreview(@Nullable Uri uri) {
        View content = mContent;
        Context app = requireContext().getApplicationContext();
        boolean initialLoad = !mInitialLoadDone;
        int request = ++mPreviewRequest;
        mBusy = true;
        updateContent(R.string.frost_wallpaper_loading);
        MojoApplication.sExecutorService.execute(() -> {
            Bitmap current = initialLoad ? DashboardImages.load(app, false) : null;
            Bitmap draft = null;
            if (uri != null) {
                try {
                    draft = DashboardImages.readWallpaper(app, uri);
                } catch (IOException | SecurityException ignored) {
                    // Keep the previous selection on failure.
                }
            }
            Bitmap preview = draft;
            Tools.runOnUiThread(() -> {
                if (mContent != content || request != mPreviewRequest) return;
                if (initialLoad) {
                    mCurrent = current;
                    mInitialLoadDone = true;
                }
                if (preview != null) {
                    mDraft = preview;
                    mDraftUri = uri;
                    mUseDefault = false;
                }
                mBusy = false;
                updateContent(uri != null && preview == null ? R.string.dashboard_invalid_background : 0);
            });
        });
    }

    private void selectDefault() {
        mDraft = null;
        mDraftUri = null;
        mUseDefault = true;
        updateContent(0);
    }

    private void updateContent(int message) {
        Bitmap thumbnail = mDraft != null ? mDraft : mCurrent;
        boolean defaultSelected = mUseDefault || thumbnail == null;
        View defaultCard = mContent.findViewById(R.id.frost_wallpaper_default);
        View customCard = mContent.findViewById(R.id.frost_wallpaper_custom);
        defaultCard.setSelected(!mBusy && defaultSelected);
        customCard.setSelected(!mBusy && !defaultSelected);
        defaultCard.setEnabled(!mBusy);
        customCard.setEnabled(!mBusy);
        int customLabel = thumbnail == null ? R.string.frost_wallpaper_custom : R.string.frost_wallpaper_custom_selected;
        ((TextView) mContent.findViewById(R.id.frost_wallpaper_custom_label)).setText(customLabel);
        customCard.setContentDescription(getString(customLabel));
        ((ImageView) mContent.findViewById(R.id.frost_wallpaper_thumbnail)).setImageBitmap(thumbnail);
        mContent.findViewById(R.id.frost_wallpaper_placeholder).setVisibility(thumbnail == null ? View.VISIBLE : View.GONE);
        mContent.findViewById(R.id.frost_wallpaper_reset).setEnabled(!mBusy);
        mContent.findViewById(R.id.frost_wallpaper_apply).setEnabled(!mBusy && (mUseDefault || mDraft != null));
        mContent.findViewById(R.id.frost_wallpaper_cancel).setEnabled(!mSaving);
        mContent.findViewById(R.id.frost_wallpaper_close).setEnabled(!mSaving);
        TextView status = mContent.findViewById(R.id.frost_wallpaper_status);
        status.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
        if (message != 0) status.setText(message);
    }

    private void saveSelection() {
        if (mBusy || (!mUseDefault && mDraft == null)) return;
        Context app = requireContext().getApplicationContext();
        FragmentManager manager = getParentFragmentManager();
        Bitmap draft = mUseDefault ? null : mDraft;
        mSaving = mBusy = true;
        setCancelable(false);
        updateContent(R.string.frost_wallpaper_saving);
        MojoApplication.sExecutorService.execute(() -> {
            boolean success;
            try {
                if (draft == null) DashboardImages.reset(app, false);
                else DashboardImages.saveWallpaper(app, draft);
                success = true;
            } catch (IOException | RuntimeException ignored) {
                success = false;
            }
            boolean saved = success;
            Tools.runOnUiThread(() -> {
                if (saved && !manager.isDestroyed()) manager.setFragmentResult(RESULT, Bundle.EMPTY);
                if (mContent == null || !isAdded()) return;
                mSaving = mBusy = false;
                setCancelable(true);
                if (saved) dismissAllowingStateLoss();
                else updateContent(R.string.frost_wallpaper_save_error);
            });
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(RESTORE_DEFAULT, mUseDefault);
        if (mDraftUri != null) outState.putString(DRAFT_URI, mDraftUri.toString());
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window == null) return;
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int width = Math.min(Math.round(545 * metrics.density), metrics.widthPixels - Math.round(24 * metrics.density));
        window.setBackgroundDrawableResource(R.drawable.dashboard_frost_surface);
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mContent = null;
        mCurrent = mDraft = null;
        mInitialLoadDone = mBusy = false;
    }
}
