package git.artdeell.mojo.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;

import java.io.IOException;

public class ProfileTypeSelectFragment extends Fragment {
    public static final String TAG = "ProfileTypeSelectFragment";
    private static final String STATE_FILTER = "instance_type_filter";
    private static final int ALL = 0;
    private static final int VANILLA_LIKE = 1;
    private static final int MODDED = 2;
    private int mFilter = ALL;

    public ProfileTypeSelectFragment() {
        super(R.layout.fragment_profile_type);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) mFilter = savedInstanceState.getInt(STATE_FILTER, ALL);
        LinearLayout container = view.findViewById(R.id.frost_instances_cards);
        FrostTabs tabs = container == null ? null : new FrostTabs(view, container);
        if (tabs != null) tabs.show(ALL);
        view.findViewById(R.id.vanilla_profile).setOnClickListener(v -> {
            try {
                Instance instance = Instances.createDefaultInstance();
                Instances.setSelectedInstance(instance);
                Tools.swapFragment(requireActivity(), InstanceEditorFragment.class,
                        InstanceEditorFragment.TAG, new Bundle(1));
            }catch (IOException e) {
                Tools.showError(view.getContext(), e);
            }
        });

        // NOTE: Special care needed! If you wll decide to add these to the back stack, please read
        // the comment in FabricInstallFragment.onDownloadFinished() and amend the code
        // in FabricInstallFragment.onDownloadFinished() and ModVersionListFragment.onDownloadFinished()
        view.findViewById(R.id.optifine_profile).setOnClickListener(v -> Tools.swapFragment(requireActivity(), OptiFineInstallFragment.class,
                OptiFineInstallFragment.TAG, null));
        view.findViewById(R.id.modded_profile_fabric).setOnClickListener((v)->
                Tools.swapFragment(requireActivity(), FabricInstallFragment.class, FabricInstallFragment.TAG, null));
        view.findViewById(R.id.modded_profile_forge).setOnClickListener((v)->
                Tools.swapFragment(requireActivity(), ForgeInstallFragment.class, ForgeInstallFragment.TAG, null));
        view.findViewById(R.id.modded_profile_modpack).setOnClickListener((v)->
                Tools.swapFragment(requireActivity(), SearchModFragment.class, SearchModFragment.TAG, null));
        view.findViewById(R.id.modded_profile_quilt).setOnClickListener((v)->
                Tools.swapFragment(requireActivity(), QuiltInstallFragment.class, QuiltInstallFragment.TAG, null));
        view.findViewById(R.id.modded_profile_bta).setOnClickListener((v)->
                Tools.swapFragment(requireActivity(), BTAInstallFragment.class, BTAInstallFragment.TAG, null));
        view.findViewById(R.id.modded_profile_neoforge).setOnClickListener((v)->
                Tools.swapFragment(requireActivity(), NeoforgeInstallFragment.class, NeoforgeInstallFragment.TAG, null));
        view.findViewById(R.id.modded_profile_legacy_fabric).setOnClickListener((v) ->
                Tools.swapFragment(requireActivity(), LegacyFabricInstallFragment.class, LegacyFabricInstallFragment.TAG, null));
        if (tabs != null) tabs.show(mFilter);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FILTER, mFilter);
    }

    private final class FrostTabs {
        private final LinearLayout mContainer;
        private final ScrollView mScroll;
        private final View[] mTabs;
        private final View[] mCards;
        private final int mColumns;
        private final int mGap;

        FrostTabs(View root, LinearLayout container) {
            mContainer = container;
            mScroll = root.findViewById(R.id.frost_instances_scroll);
            TextView all = root.findViewById(R.id.frost_instances_all);
            all.setText(getString(R.string.frost_instances_all, InstanceType.values().length));
            mTabs = new View[]{all, root.findViewById(R.id.frost_instances_vanilla),
                    root.findViewById(R.id.frost_instances_modded)};
            for (int i = 0; i < mTabs.length; i++) {
                int filter = i;
                mTabs[i].setOnClickListener(v -> {
                    if (mFilter == filter) return;
                    mFilter = filter;
                    show(filter);
                    mScroll.scrollTo(0, 0);
                });
            }

            int width = getResources().getConfiguration().screenWidthDp;
            mColumns = width >= 520 ? 3 : width >= 320 ? 2 : 1;
            mGap = Math.round(6 * getResources().getDisplayMetrics().density);
            LayoutInflater inflater = LayoutInflater.from(root.getContext());
            InstanceType[] types = InstanceType.values();
            mCards = new View[types.length];
            for (int i = 0; i < types.length; i++) {
                InstanceType type = types[i];
                View card = inflater.inflate(R.layout.item_frost_instance_type, mContainer, false);
                card.setId(type.id);
                card.setContentDescription(getText(type.action));
                ((ImageView) card.findViewById(R.id.frost_instance_icon)).setImageResource(type.icon);
                ((TextView) card.findViewById(R.id.frost_instance_title)).setText(type.title);
                ((TextView) card.findViewById(R.id.frost_instance_summary)).setText(type.summary);
                mCards[i] = card;
            }
        }

        void show(int filter) {
            for (int i = 0; i < mTabs.length; i++) mTabs[i].setSelected(i == filter);
            for (View card : mCards) {
                if (card.getParent() instanceof ViewGroup) ((ViewGroup) card.getParent()).removeView(card);
            }
            mContainer.removeAllViews();
            InstanceType[] types = InstanceType.values();
            LinearLayout row = null;
            int count = 0;
            for (int i = 0; i < types.length; i++) {
                if (filter != ALL && filter != types[i].group) continue;
                if (count % mColumns == 0) {
                    row = new LinearLayout(mContainer.getContext());
                    row.setBaselineAligned(false);
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    params.bottomMargin = mGap;
                    mContainer.addView(row, params);
                }
                addCell(row, mCards[i], count++ % mColumns);
            }
            int remainder = count % mColumns;
            if (row != null && remainder != 0) {
                for (int i = remainder; i < mColumns; i++) addCell(row, new Space(row.getContext()), i);
            }
        }

        private void addCell(LinearLayout row, View card, int column) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (column > 0) params.setMarginStart(mGap);
            row.addView(card, params);
        }
    }

    private enum InstanceType {
        VANILLA(R.id.vanilla_profile, VANILLA_LIKE, R.string.frost_instance_vanilla,
                R.string.frost_instance_vanilla_summary, R.string.create_instance_vanilla, R.drawable.ic_px_java_run),
        OPTIFINE(R.id.optifine_profile, VANILLA_LIKE, R.string.frost_instance_optifine,
                R.string.frost_instance_optifine_summary, R.string.mod_dl_install_optifine, R.drawable.ic_px_image_renderer),
        FABRIC(R.id.modded_profile_fabric, MODDED, R.string.frost_instance_fabric,
                R.string.frost_instance_fabric_summary, R.string.modloader_dl_install_fabric_instance, R.drawable.ic_px_file),
        QUILT(R.id.modded_profile_quilt, MODDED, R.string.frost_instance_quilt,
                R.string.frost_instance_quilt_summary, R.string.modloader_dl_install_quilt_instance, R.drawable.ic_px_resolution),
        LEGACY_FABRIC(R.id.modded_profile_legacy_fabric, MODDED, R.string.frost_instance_legacy_fabric,
                R.string.frost_instance_legacy_fabric_summary, R.string.modloader_dl_install_legacy_fabric_instance, R.drawable.ic_px_book),
        FORGE(R.id.modded_profile_forge, MODDED, R.string.frost_instance_forge,
                R.string.frost_instance_forge_summary, R.string.modloader_dl_install_forge_instance, R.drawable.ic_px_volcano),
        NEOFORGE(R.id.modded_profile_neoforge, MODDED, R.string.frost_instance_neoforge,
                R.string.frost_instance_neoforge_summary, R.string.modloader_dl_install_neoforge_instance, R.drawable.ic_px_zap),
        MODPACKS(R.id.modded_profile_modpack, MODDED, R.string.dashboard_frost_modpacks,
                R.string.frost_instance_modpacks_summary, R.string.dashboard_frost_modpacks, R.drawable.ic_px_folder),
        BTA(R.id.modded_profile_bta, MODDED, R.string.frost_instance_bta,
                R.string.frost_instance_bta_summary, R.string.create_bta_instance, R.drawable.ic_px_gamepad);

        final int id;
        final int group;
        final int title;
        final int summary;
        final int action;
        final int icon;

        InstanceType(int id, int group, int title, int summary, int action, int icon) {
            this.id = id;
            this.group = group;
            this.title = title;
            this.summary = summary;
            this.action = action;
            this.icon = icon;
        }
    }
}
