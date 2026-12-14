package git.artdeell.mojo.fragments.dashboard;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import git.artdeell.mojo.BuildConfig;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;

public class UpdateDetailsDialog extends DialogFragment {
    private static final String TAG = "frost_update_details";

    public static void show(FragmentManager manager, VortexUpdates.Release release) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        Bundle args = new Bundle();
        args.putInt("build", release.build);
        args.putString("notes", release.notes);
        UpdateDetailsDialog dialog = new UpdateDetailsDialog();
        dialog.setArguments(args);
        dialog.showNow(manager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        VortexUpdates.Release release = new VortexUpdates.Release(requireArguments().getInt("build"),
                requireArguments().getString("notes", ""));
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View content = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_frost_update_details, null);
        ((TextView) content.findViewById(R.id.frost_update_builds)).setText(
                getString(R.string.frost_update_builds, BuildConfig.VERSION_CODE, release.build));
        TextView notes = content.findViewById(R.id.frost_update_notes);
        if (release.notes.isEmpty()) notes.setText(R.string.frost_update_notes_missing);
        else notes.setText(release.notes);
        content.findViewById(R.id.frost_update_close).setOnClickListener(v -> dismiss());
        content.findViewById(R.id.frost_update_open).setOnClickListener(v -> Tools.openURL(requireActivity(), release.page()));
        return builder.setView(content).create();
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
                (int) (350 * getResources().getDisplayMetrics().density));
        window.setLayout(width, height);
    }
}
