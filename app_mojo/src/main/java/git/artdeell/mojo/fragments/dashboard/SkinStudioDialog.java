package git.artdeell.mojo.fragments.dashboard;

import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import java.io.IOException;
import java.util.Objects;

import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.prefs.LauncherPreferences;

public class SkinStudioDialog extends DialogFragment {
    public static final String TAG = "frost_skin_studio";
    public static final String RESULT = "frost_skin_changed";
    public static final String PREF_SLIM_SKIN = "dashboard_slim_skin";
    private static final String CATALOG = "https://mskins.net/en";

    private View mContent;
    private WebView mCatalog;
    private DashboardSkinView mModel;
    private CheckBox mSlim;
    private Bitmap mTexture;
    private boolean mDefault;
    private boolean mChanged;
    private boolean mReplace;
    private boolean mLoading;
    private boolean mSaving;
    private int mRequest;

    private final ActivityResultLauncher<String> mPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && mContent != null && !mSaving) loadPng(uri, false);
            });

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        mContent = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_frost_skin_studio, null);
        mModel = mContent.findViewById(R.id.frost_skin_model);
        mSlim = mContent.findViewById(R.id.frost_skin_slim);
        boolean slim = LauncherPreferences.DEFAULT_PREF.getBoolean(PREF_SLIM_SKIN, false);
        mSlim.setChecked(state == null ? slim : state.getBoolean("slim", slim));
        mContent.findViewById(R.id.frost_skin_close).setOnClickListener(v -> dismiss());
        mContent.findViewById(R.id.frost_skin_left).setOnClickListener(v -> mModel.rotate(-30));
        mContent.findViewById(R.id.frost_skin_right).setOnClickListener(v -> mModel.rotate(30));
        mContent.findViewById(R.id.frost_skin_import).setOnClickListener(v -> mPicker.launch("image/png"));
        mContent.findViewById(R.id.frost_skin_apply).setOnClickListener(v -> apply());
        mContent.findViewById(R.id.frost_skin_reset).setOnClickListener(v -> {
            mRequest++;
            mLoading = false;
            mTexture = null;
            mDefault = mChanged = mReplace = true;
            mSlim.setChecked(false);
            updatePreview(R.string.frost_skin_default_ready);
        });
        mSlim.setOnCheckedChangeListener((button, checked) -> {
            mChanged = true;
            updatePreview(mDefault ? R.string.frost_skin_default_ready : R.string.frost_skin_ready);
        });
        if (getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE) {
            LinearLayout panels = mContent.findViewById(R.id.frost_skin_panels);
            panels.setOrientation(LinearLayout.VERTICAL);
            mContent.findViewById(R.id.frost_skin_catalog).setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1.15f));
            LinearLayout.LayoutParams preview = new LinearLayout.LayoutParams(-1, 0, 1);
            preview.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
            mContent.findViewById(R.id.frost_skin_preview).setLayoutParams(preview);
        }
        String page = state == null ? null : state.getString("page");
        attachCatalog(trusted(page) ? page : CATALOG);
        mDefault = state != null && state.getBoolean("default");
        mChanged = state != null && state.getBoolean("changed");
        mReplace = state != null && state.getBoolean("replace");
        mTexture = state == null ? null : DashboardImages.decodeStoredSkin(state.getString("texture"));
        if (mDefault || mTexture != null) {
            updatePreview(mDefault ? R.string.frost_skin_default_ready : R.string.frost_skin_ready);
        } else {
            loadCurrent();
        }
        return builder.setView(mContent).create();
    }

    private void attachCatalog(String page) {
        mContent.findViewById(R.id.frost_skin_browser).setOnClickListener(v -> {
            String current = mCatalog == null ? null : mCatalog.getUrl();
            Tools.openURL(requireActivity(), trusted(current) ? current : page);
        });
        try {
            mCatalog = new WebView(requireContext());
        } catch (RuntimeException e) {
            setCatalogStatus(R.string.frost_skin_catalog_error);
            mContent.findViewById(R.id.frost_skin_home).setEnabled(false);
            mContent.findViewById(R.id.frost_skin_back).setEnabled(false);
            return;
        }
        WebSettings settings = mCatalog.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setGeolocationEnabled(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(mCatalog, false);
        mCatalog.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !trusted(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return request.isForMainFrame() && !trusted(request.getUrl().toString());
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                setCatalogStatus(R.string.frost_skin_loading);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                TextView status = mContent == null ? null : mContent.findViewById(R.id.frost_skin_catalog_status);
                if (status != null && status.getText().toString().contentEquals(getText(R.string.frost_skin_loading))) {
                    status.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) setCatalogStatus(R.string.frost_skin_catalog_error);
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (request.isForMainFrame()) setCatalogStatus(R.string.frost_skin_catalog_error);
            }

            @Override
            public void onReceivedError(WebView view, int code, String description, String url) {
                setCatalogStatus(R.string.frost_skin_catalog_error);
            }
        });
        mCatalog.setDownloadListener((url, agent, disposition, mime, length) -> {
            if (mContent == null || mSaving) return;
            if (!trusted(url) || length > DashboardImages.MAX_SKIN_BYTES) {
                updatePreview(R.string.frost_skin_download_failed);
                return;
            }
            new AlertDialog.Builder(requireContext()).setTitle(R.string.frost_skin_download_title)
                    .setMessage(R.string.frost_skin_download_message)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> loadPng(Uri.parse(url), true))
                    .setNegativeButton(android.R.string.cancel, null).show();
        });
        FrameLayout frame = mContent.findViewById(R.id.frost_skin_catalog_content);
        frame.addView(mCatalog, 0, new FrameLayout.LayoutParams(-1, -1));
        mContent.findViewById(R.id.frost_skin_back).setOnClickListener(v -> {
            if (mCatalog.canGoBack()) mCatalog.goBack();
        });
        mContent.findViewById(R.id.frost_skin_home).setOnClickListener(v -> mCatalog.loadUrl(CATALOG));
        mCatalog.loadUrl(page);
    }

    private void setCatalogStatus(int message) {
        if (mContent == null) return;
        TextView status = mContent.findViewById(R.id.frost_skin_catalog_status);
        status.setBackgroundResource(R.drawable.frost_polar_surface);
        status.setText(message);
        status.setVisibility(View.VISIBLE);
    }

    static boolean trusted(@Nullable String url) {
        if (url == null) return false;
        Uri uri = Uri.parse(url);
        return "https".equals(uri.getScheme()) && "mskins.net".equalsIgnoreCase(uri.getEncodedAuthority());
    }

    private void loadCurrent() {
        Context app = requireContext().getApplicationContext();
        Account account = Accounts.getCurrent();
        int request = ++mRequest;
        mLoading = true;
        updatePreview(R.string.frost_skin_help);
        MojoApplication.sExecutorService.execute(() -> {
            Bitmap current = DashboardImages.loadLauncherSkin(app, account);
            Tools.runOnUiThread(() -> {
                if (request != mRequest || mContent == null) return;
                mTexture = current;
                mLoading = false;
                updatePreview(R.string.frost_skin_help);
            });
        });
    }

    private void loadPng(Uri uri, boolean fromCatalog) {
        if (mContent == null || mSaving) return;
        Context app = requireContext().getApplicationContext();
        int request = ++mRequest;
        mLoading = true;
        updatePreview(R.string.frost_skin_loading);
        MojoApplication.sExecutorService.execute(() -> {
            Bitmap loaded = null;
            try {
                loaded = fromCatalog ? DashboardImages.downloadCatalogSkin(uri) : DashboardImages.readSkin(app, uri);
            } catch (IOException | SecurityException ignored) {
            }
            Bitmap texture = loaded;
            Tools.runOnUiThread(() -> {
                if (request != mRequest || mContent == null) return;
                mLoading = false;
                if (texture != null) {
                    mTexture = texture;
                    mDefault = false;
                    mChanged = mReplace = true;
                }
                updatePreview(texture != null ? R.string.frost_skin_ready : fromCatalog
                        ? R.string.frost_skin_download_failed : R.string.dashboard_invalid_skin);
            });
        });
    }

    private void updatePreview(int message) {
        mModel.setSkin(mTexture, mSlim.isChecked());
        ((TextView) mContent.findViewById(R.id.frost_skin_status)).setText(message);
        mContent.findViewById(R.id.frost_skin_apply).setEnabled(mChanged && !mLoading && !mSaving);
        mContent.findViewById(R.id.frost_skin_reset).setEnabled(!mSaving);
        mContent.findViewById(R.id.frost_skin_import).setEnabled(!mSaving);
        mContent.findViewById(R.id.frost_skin_close).setEnabled(!mSaving);
        mSlim.setEnabled(!mSaving);
    }

    private void apply() {
        if (mLoading || mSaving || !mChanged) return;
        Bitmap texture = mTexture;
        boolean replace = mReplace && (mDefault || texture != null);
        boolean slim = mSlim.isChecked();
        Context app = requireContext().getApplicationContext();
        Account account = Accounts.getCurrent();
        mSaving = true;
        setCancelable(false);
        updatePreview(R.string.frost_skin_saving);
        MojoApplication.sExecutorService.execute(() -> {
            boolean success;
            try {
                if (replace) DashboardImages.saveLauncherSkin(app, account, texture);
                LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_SLIM_SKIN, slim).apply();
                success = true;
            } catch (IOException | RuntimeException e) {
                success = false;
            }
            boolean saved = success;
            Tools.runOnUiThread(() -> {
                if (mContent == null) return;
                mSaving = false;
                setCancelable(true);
                if (saved) {
                    getParentFragmentManager().setFragmentResult(RESULT, Bundle.EMPTY);
                    dismissAllowingStateLoss();
                } else {
                    updatePreview(R.string.frost_skin_save_failed);
                }
            });
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = Objects.requireNonNull(requireDialog().getWindow());
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setLayout((int) (getResources().getDisplayMetrics().widthPixels * .96f),
                (int) (getResources().getDisplayMetrics().heightPixels * .93f));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (mCatalog != null) mCatalog.onResume();
    }

    @Override
    public void onStop() {
        if (mCatalog != null) mCatalog.onPause();
        super.onStop();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        if (mContent == null) return;
        state.putBoolean("default", mDefault);
        state.putBoolean("changed", mChanged);
        state.putBoolean("replace", mReplace);
        state.putBoolean("slim", mSlim.isChecked());
        if (mCatalog != null) state.putString("page", mCatalog.getUrl());
        if (mTexture != null) {
            try {
                state.putString("texture", DashboardImages.encodeSkin(mTexture));
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public void onDestroyView() {
        mRequest++;
        if (mCatalog != null) {
            ((FrameLayout) mContent.findViewById(R.id.frost_skin_catalog_content)).removeView(mCatalog);
            mCatalog.stopLoading();
            mCatalog.destroy();
            mCatalog = null;
        }
        mContent = null;
        mModel = null;
        mSlim = null;
        mTexture = null;
        super.onDestroyView();
    }
}
