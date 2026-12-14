package git.artdeell.mojo.fragments;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.fragments.dashboard.DashboardImages;
import git.artdeell.mojo.fragments.dashboard.DashboardSkinView;

import java.io.IOException;
import java.util.regex.Pattern;

public class LocalLoginFragment extends Fragment {
    public static final String TAG = "LOCAL_LOGIN_FRAGMENT";
    private static final String STATE_SKIN = "local_skin_png";
    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_]{3,16}$");

    private String mSkinPng;
    private int mSkinRequest;
    private boolean mLoadingSkin;
    private final ActivityResultLauncher<String> mSkinPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::readSkin);

    public LocalLoginFragment() {
        super(R.layout.fragment_local_login);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) mSkinPng = savedInstanceState.getString(STATE_SKIN);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SKIN, mSkinPng);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        EditText username = view.findViewById(R.id.login_edit_email);
        View submit = view.findViewById(R.id.login_button);
        DashboardSkinView skin = view.findViewById(R.id.local_skin_preview);
        submit.setEnabled(!mLoadingSkin);
        submit.setOnClickListener(v -> createAccount(username.getText().toString(), skin != null));
        if (skin == null) return;

        username.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            submit.performClick();
            return true;
        });
        view.findViewById(R.id.local_skin_left).setOnClickListener(v -> skin.rotate(-30));
        view.findViewById(R.id.local_skin_right).setOnClickListener(v -> skin.rotate(30));
        view.findViewById(R.id.local_skin_pick).setOnClickListener(v -> mSkinPicker.launch("image/png"));
        view.findViewById(R.id.local_skin_skip).setOnClickListener(v -> {
            mSkinRequest++;
            mLoadingSkin = false;
            mSkinPng = null;
            submit.setEnabled(true);
            updateSkin(view, null);
        });
        updateSkin(view, DashboardImages.decodeStoredSkin(mSkinPng));
    }

    private void createAccount(String username, boolean hasSkinStudio) {
        if (mLoadingSkin) return;
        if (!USERNAME.matcher(username).matches()) {
            Context context = requireContext();
            Tools.dialog(context, getString(R.string.local_login_bad_username_title), getString(R.string.local_login_bad_username_text));
            return;
        }
        String skin = hasSkinStudio && mSkinPng == null ? "" : mSkinPng;
        ExtraCore.setValue(ExtraConstants.MOJANG_LOGIN_TODO, new String[]{username, skin});
        Tools.swapFragment(requireActivity(), MainMenuFragment.class, MainMenuFragment.TAG, null);
    }

    private void readSkin(Uri uri) {
        if (uri == null || !isAdded() || getView() == null) return;
        View view = requireView();
        Context app = requireContext().getApplicationContext();
        int request = ++mSkinRequest;
        mLoadingSkin = true;
        view.findViewById(R.id.login_button).setEnabled(false);
        MojoApplication.sExecutorService.execute(() -> {
            Bitmap texture = null;
            String encoded = null;
            try {
                texture = DashboardImages.readSkin(app, uri);
                if (texture != null) encoded = DashboardImages.encodeSkin(texture);
            } catch (IOException | SecurityException ignored) {
            }
            Bitmap result = texture;
            String value = encoded;
            Tools.runOnUiThread(() -> {
                if (request != mSkinRequest) {
                    if (result != null) result.recycle();
                    return;
                }
                mLoadingSkin = false;
                if (value != null) mSkinPng = value;
                View current = getView();
                if (current != null) {
                    current.findViewById(R.id.login_button).setEnabled(true);
                    if (value != null) updateSkin(current, result);
                    else Toast.makeText(app, R.string.dashboard_invalid_skin, Toast.LENGTH_LONG).show();
                }
                if (result != null && (current == null || value == null)) result.recycle();
            });
        });
    }

    private void updateSkin(View view, @Nullable Bitmap texture) {
        DashboardSkinView skin = view.findViewById(R.id.local_skin_preview);
        if (skin != null) {
            skin.setSkin(texture, false);
            TextView status = view.findViewById(R.id.local_skin_status);
            status.setText(texture != null ? R.string.frost_skin_using_custom : R.string.frost_skin_using_default);
        }
        if (texture != null) texture.recycle();
    }
}
