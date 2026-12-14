package git.artdeell.mojo.fragments.dashboard;

import android.app.Dialog;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import git.artdeell.mojo.R;

public class ResourceGridDialog extends DialogFragment {
    public static final String TAG = "resource_grid";
    public static final String RESULT = "resource_grid_result";
    public static final String CATEGORY = "category";

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View content = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_frost_resources, null);
        content.findViewById(R.id.frost_resources_close).setOnClickListener(v -> dismiss());
        bind(content, R.id.frost_resources_modpacks, "modpacks");
        bind(content, R.id.frost_resources_mods, "mods");
        bind(content, R.id.frost_resources_packs, "resourcepacks");
        bind(content, R.id.frost_resources_shaders, "shaderpacks");
        return builder.setView(content).create();
    }

    private void bind(View root, int id, String category) {
        root.findViewById(id).setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putString(CATEGORY, category);
            dismiss();
            getParentFragmentManager().setFragmentResult(RESULT, result);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window == null) return;
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int width = Math.min(Math.round(500 * metrics.density), metrics.widthPixels - Math.round(28 * metrics.density));
        window.setBackgroundDrawableResource(R.drawable.dashboard_frost_surface);
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
    }
}
