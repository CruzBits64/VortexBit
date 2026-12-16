package com.kdt.mcgui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.FragmentActivity;

import git.artdeell.mojo.R;
import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.extra.ExtraListener;
import git.artdeell.mojo.fragments.InstanceEditorFragment;
import git.artdeell.mojo.fragments.ProfileTypeSelectFragment;
import git.artdeell.mojo.instances.DisplayInstance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.instances.InstanceAdapter;
import git.artdeell.mojo.instances.InstanceAdapterExtra;

import java.io.IOException;

import fr.spse.extended_view.ExtendedTextView;

/** Dashboard version control with a branded, accessible profile picker. */
public class mcVersionSpinner extends ExtendedTextView {
    private static final int VERSION_SPINNER_PROFILE_CREATE = 0;

    public mcVersionSpinner(@NonNull Context context) {
        super(context);
        init();
    }

    public mcVersionSpinner(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public mcVersionSpinner(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private ListView mListView;
    private TextView mProfileCount;
    private AlertDialog mProfileDialog;
    private int mSelectedIndex;

    private final InstanceAdapter mProfileAdapter = new InstanceAdapter(new InstanceAdapterExtra[]{
            new InstanceAdapterExtra(VERSION_SPINNER_PROFILE_CREATE,
                    R.string.create_instance,
                    ResourcesCompat.getDrawable(getResources(), R.drawable.ic_add, null)),
    });

    /** Set the selection AND save it as a shared preference. */
    public void setProfileSelection(int position) {
        setSelection(position);
        Instances.setSelectedInstance((DisplayInstance) mProfileAdapter.getItem(position));
    }

    public void setSelection(int position) {
        if (mListView != null) mListView.setSelection(position);
        mProfileAdapter.setView(this, position, false);
        mSelectedIndex = position;
        mProfileAdapter.applySelectionIndex(mSelectedIndex);
        updateProfileCount();
    }

    public void openProfileEditor(FragmentActivity fragmentActivity) {
        Object currentSelection = mProfileAdapter.getItem(mSelectedIndex);
        if (currentSelection instanceof InstanceAdapterExtra) {
            performExtraAction((InstanceAdapterExtra) currentSelection);
        } else {
            Tools.swapFragment(fragmentActivity, InstanceEditorFragment.class, InstanceEditorFragment.TAG, null);
        }
    }

    private void applyInstances(Instances instances) {
        mProfileAdapter.applyInstances(instances);
        setSelection(instances.selectedIndex);
    }

    /** Reload profiles from disk, forcing the spinner to consider the current data. */
    public void reloadProfiles() {
        MojoApplication.sExecutorService.execute(() -> {
            try {
                final Instances instances = Instances.loadDisplay();
                Tools.runOnUiThread(() -> applyInstances(instances));
            } catch (final IOException e) {
                Tools.runOnUiThread(() -> Tools.showError(getContext(), e));
            }
        });
    }

    private void init() {
        setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimensionPixelSize(R.dimen._12ssp));
        setGravity(Gravity.CENTER_VERTICAL);
        int startPadding = getContext().getResources().getDimensionPixelOffset(R.dimen._17sdp);
        int endPadding = getContext().getResources().getDimensionPixelOffset(R.dimen._5sdp);
        setPaddingRelative(startPadding, 0, endPadding, 0);
        setCompoundDrawablePadding(startPadding);
        addOnAttachStateChangeListener(new ExtraAttachListener());
        setSelection(0);
        setOnClickListener(v -> {
            if (mProfileDialog != null && mProfileDialog.isShowing()) {
                mProfileDialog.dismiss();
            } else {
                showProfilePicker();
            }
        });
    }

    private void showProfilePicker() {
        View content = LayoutInflater.from(getContext()).inflate(R.layout.dialog_frost_profile_picker, null, false);
        mListView = content.findViewById(R.id.frost_profile_picker_list);
        mProfileCount = content.findViewById(R.id.frost_profile_picker_count);
        mListView.setAdapter(mProfileAdapter);
        updateProfileCount();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(content, 0, 0, 0, 0)
                .create();
        mProfileDialog = dialog;
        content.findViewById(R.id.frost_profile_picker_close).setOnClickListener(v -> dialog.dismiss());
        mListView.setOnItemClickListener((parent, row, position, id) -> {
            Object item = mProfileAdapter.getItem(position);
            dialog.dismiss();
            if (item instanceof DisplayInstance) {
                setProfileSelection(position);
            } else if (item instanceof InstanceAdapterExtra) {
                performExtraAction((InstanceAdapterExtra) item);
            }
        });
        dialog.setOnDismissListener(ignored -> {
            if (mProfileDialog == dialog) mProfileDialog = null;
            mListView = null;
            mProfileCount = null;
        });
        dialog.setOnShowListener(ignored -> {
            Window window = dialog.getWindow();
            if (window == null) return;
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int density = Math.round(getResources().getDisplayMetrics().density);
            int maxWidth = 560 * density;
            int width = Math.min(getResources().getDisplayMetrics().widthPixels - 32 * density, maxWidth);
            int height = Math.min(getResources().getDisplayMetrics().heightPixels - 36 * density, 620 * density);
            window.setLayout(Math.max(1, width), Math.max(1, height));
            ListView list = mListView;
            int selectedIndex = mSelectedIndex;
            list.post(() -> {
                if (dialog.isShowing() && selectedIndex < mProfileAdapter.getCount()) {
                    list.setSelection(selectedIndex);
                }
            });
        });
        dialog.show();
    }

    private void updateProfileCount() {
        if (mProfileCount == null) return;
        int count = Math.max(0, mProfileAdapter.getCount() - 1);
        mProfileCount.setText(getResources().getQuantityString(R.plurals.frost_profile_picker_count, count, count));
    }

    private void performExtraAction(InstanceAdapterExtra extra) {
        if (extra.id == VERSION_SPINNER_PROFILE_CREATE) {
            Tools.swapFragment((FragmentActivity) getContext(), ProfileTypeSelectFragment.class,
                    ProfileTypeSelectFragment.TAG, null);
        }
    }

    class ExtraAttachListener implements OnAttachStateChangeListener, ExtraListener<Void> {
        @Override
        public void onViewAttachedToWindow(@NonNull View view) {
            reloadProfiles();
            ExtraCore.addExtraListener(ExtraConstants.REFRESH_VERSION_SPINNER, this);
        }

        @Override
        public void onViewDetachedFromWindow(@NonNull View view) {
            ExtraCore.removeExtraListenerFromValue(ExtraConstants.REFRESH_VERSION_SPINNER, this);
            if (mProfileDialog != null) mProfileDialog.dismiss();
        }

        @Override
        public boolean onValueSet(String key, @NonNull Void value) {
            post(mcVersionSpinner.this::reloadProfiles);
            ExtraCore.consumeValue(key);
            return false;
        }
    }
}
