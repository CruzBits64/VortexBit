package git.artdeell.mojo.fragments.dashboard;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.BuildConfig;
import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;

public class AboutVortexFragment extends Fragment {
    public static final String TAG = "AboutVortexFragment";
    private static final String SOURCE = "https://github.com/CruzBits64/VortexBit";
    private static final String CHANGE_HISTORY = SOURCE + "/pull/1";
    private static final String LICENSE = SOURCE + "/blob/a75d89545f2ef9e79f4e410734477ab21565c9fc/LICENSE";
    private static final String MOJO = "https://github.com/MojoLauncher/MojoLauncher";
    private static final String POJAV = "https://github.com/PojavLauncherTeam/PojavLauncher";

    private boolean mCheckingUpdates;

    public AboutVortexFragment() {
        super(R.layout.fragment_frost_about);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView build = view.findViewById(R.id.frost_about_build_badge);
        build.setText(getString(R.string.frost_about_build_badge, BuildConfig.VERSION_CODE));

        LinearLayout cards = view.findViewById(R.id.frost_about_cards);
        int gap = Math.round(6 * getResources().getDisplayMetrics().density);
        LinearLayout first = addRow(cards, 0);
        addCard(first, R.drawable.ic_dashboard_info, R.string.frost_about_overview, R.string.frost_about_overview_hint,
                0, () -> dialog(R.string.frost_about_overview).setMessage(R.string.frost_about_overview_body).show());
        addCard(first, R.drawable.ic_px_console, R.string.frost_about_version, R.string.frost_about_version_hint,
                gap, () -> dialog(R.string.frost_about_version).setMessage(getString(R.string.frost_about_version_body,
                        BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)).show());

        LinearLayout second = addRow(cards, gap);
        addCard(second, R.drawable.ic_px_file, R.string.frost_about_updates, R.string.frost_about_updates_hint,
                0, () -> dialog(R.string.frost_about_updates).setMessage(R.string.frost_about_updates_body)
                        .setNeutralButton(R.string.frost_update_check, (d, which) -> checkForUpdates())
                        .setPositiveButton(R.string.frost_about_change_history, (d, which) -> open(CHANGE_HISTORY)).show());
        addCard(second, R.drawable.ic_px_book, R.string.frost_about_credits, R.string.frost_about_credits_hint,
                gap, this::showCredits);

        LinearLayout third = addRow(cards, gap);
        addCard(third, R.drawable.ic_px_folder, R.string.dashboard_about_source, R.string.frost_about_source_hint,
                0, () -> open(SOURCE));
        addCard(third, R.drawable.ic_px_sharelog, R.string.frost_about_help, R.string.frost_about_help_hint,
                gap, this::showHelp);
    }

    private LinearLayout addRow(LinearLayout cards, int topMargin) {
        LinearLayout row = new LinearLayout(cards.getContext());
        row.setBaselineAligned(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = topMargin;
        cards.addView(row, params);
        return row;
    }

    private void addCard(LinearLayout row, int icon, int title, int hint, int startMargin, Runnable action) {
        View card = LayoutInflater.from(row.getContext()).inflate(R.layout.item_frost_about_card, row, false);
        ((ImageView) card.findViewById(R.id.frost_about_card_icon)).setImageResource(icon);
        ((TextView) card.findViewById(R.id.frost_about_card_title)).setText(title);
        ((TextView) card.findViewById(R.id.frost_about_card_hint)).setText(hint);
        card.setContentDescription(getText(title));
        card.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        params.setMarginStart(startMargin);
        row.addView(card, params);
    }

    private AlertDialog.Builder dialog(int title) {
        return new AlertDialog.Builder(requireContext()).setTitle(title).setNegativeButton(android.R.string.ok, null);
    }

    private void showCredits() {
        dialog(R.string.frost_about_credits).setMessage(R.string.frost_about_credits_body)
                .setNeutralButton(R.string.frost_about_credit_links, (d, which) ->
                        dialog(R.string.frost_about_credit_links).setItems(new CharSequence[]{
                                getText(R.string.dashboard_frost_header), getText(R.string.frost_about_pojav)
                        }, (links, index) -> open(index == 0 ? MOJO : POJAV)).show())
                .setPositiveButton(R.string.frost_about_license, (d, which) -> open(LICENSE)).show();
    }

    private void showHelp() {
        dialog(R.string.frost_about_help).setMessage(R.string.frost_about_help_body)
                .setNeutralButton(R.string.frost_about_upstream_issues, (d, which) -> open(MOJO + "/issues"))
                .setPositiveButton(R.string.frost_about_discussion, (d, which) -> open(CHANGE_HISTORY)).show();
    }

    private void checkForUpdates() {
        if (mCheckingUpdates) return;
        Context app = requireContext().getApplicationContext();
        mCheckingUpdates = true;
        Toast.makeText(app, R.string.frost_update_checking, Toast.LENGTH_SHORT).show();
        MojoApplication.sExecutorService.execute(() -> {
            VortexUpdates.Check check = VortexUpdates.check(app, true);
            Tools.runOnUiThread(() -> {
                mCheckingUpdates = false;
                if (!isResumed()) return;
                if (check.release != null) UpdateDetailsDialog.show(getChildFragmentManager(), check.release);
                else Toast.makeText(app, check.failed ? R.string.frost_update_failed : R.string.frost_update_none,
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    private void open(String url) {
        Tools.openURL(requireActivity(), url);
    }
}
