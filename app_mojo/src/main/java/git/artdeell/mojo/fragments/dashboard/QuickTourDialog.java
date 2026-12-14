package git.artdeell.mojo.fragments.dashboard;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import git.artdeell.mojo.R;
import git.artdeell.mojo.prefs.LauncherPreferences;

public class QuickTourDialog extends DialogFragment {
    public static final String TAG = "frost_quick_tour";
    public static final String FINISHED = "frost_quick_tour_finished";
    public static final String PREF_SEEN = "vortex_quick_tour_seen";
    private static final String FIRST_RUN = "first_run";
    private static final String STEP = "step";
    private static final int[][] PAGES = {
            {R.drawable.ic_frost_account_local, R.string.frost_tour_account, R.string.frost_tour_account_location, R.string.frost_tour_account_text},
            {R.drawable.ic_frost_rail_instance, R.string.frost_tour_instances, R.string.frost_tour_instances_location, R.string.frost_tour_instances_text},
            {R.drawable.ic_dashboard_play, R.string.frost_tour_play, R.string.frost_tour_play_location, R.string.frost_tour_play_text},
            {R.drawable.ic_frost_rail_themes, R.string.frost_tour_personalize, R.string.frost_tour_personalize_location, R.string.frost_tour_personalize_text},
            {R.drawable.ic_frost_rail_settings, R.string.frost_tour_settings, R.string.frost_tour_settings_location, R.string.frost_tour_settings_text}
    };

    private int mStep;

    public static boolean show(FragmentManager manager, boolean firstRun) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return false;
        Bundle args = new Bundle();
        args.putBoolean(FIRST_RUN, firstRun);
        QuickTourDialog tour = new QuickTourDialog();
        tour.setArguments(args);
        tour.showNow(manager, TAG);
        return true;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        mStep = state == null ? 0 : Math.max(0, Math.min(PAGES.length - 1, state.getInt(STEP)));
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View content = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_frost_tour, null);
        content.findViewById(R.id.frost_tour_skip).setOnClickListener(v -> close());
        content.findViewById(R.id.frost_tour_back).setOnClickListener(v -> {
            if (mStep > 0) mStep--;
            render(content);
        });
        content.findViewById(R.id.frost_tour_next).setOnClickListener(v -> {
            if (mStep == PAGES.length - 1) close();
            else {
                mStep++;
                render(content);
            }
        });
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT) {
            content.findViewById(R.id.frost_tour_hint).setVisibility(View.VISIBLE);
        }
        render(content);
        return builder.setView(content).create();
    }

    private void render(View view) {
        int[] page = PAGES[mStep];
        ((ImageView) view.findViewById(R.id.frost_tour_icon)).setImageResource(page[0]);
        ((TextView) view.findViewById(R.id.frost_tour_heading)).setText(page[1]);
        ((TextView) view.findViewById(R.id.frost_tour_location)).setText(page[2]);
        ((TextView) view.findViewById(R.id.frost_tour_text)).setText(page[3]);
        ((TextView) view.findViewById(R.id.frost_tour_progress)).setText(getString(R.string.frost_tour_progress, mStep + 1, PAGES.length));
        view.findViewById(R.id.frost_tour_back).setEnabled(mStep > 0);
        ((Button) view.findViewById(R.id.frost_tour_next)).setText(mStep == PAGES.length - 1 ? R.string.frost_tour_done : R.string.frost_tour_next);
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window == null) return;
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        int width = Math.min((int) (getResources().getDisplayMetrics().widthPixels * .92f),
                (int) (540 * getResources().getDisplayMetrics().density));
        int height = Math.min((int) (getResources().getDisplayMetrics().heightPixels * .87f),
                (int) (288 * getResources().getDisplayMetrics().density));
        window.setLayout(width, height);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt(STEP, mStep);
    }

    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        recordDone();
    }

    private void close() {
        recordDone();
        dismissAllowingStateLoss();
    }

    private void recordDone() {
        if (getArguments() != null && getArguments().getBoolean(FIRST_RUN)) {
            LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_SEEN, true).apply();
            getParentFragmentManager().setFragmentResult(FINISHED, Bundle.EMPTY);
        }
    }
}
