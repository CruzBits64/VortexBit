package git.artdeell.mojo.fragments;

import static git.artdeell.mojo.Tools.openPath;
import static git.artdeell.mojo.Tools.shareLog;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Toast;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.kdt.mcgui.AccountSpinner;
import com.kdt.mcgui.ProgressLayout;
import com.kdt.mcgui.mcVersionSpinner;

import git.artdeell.mojo.BuildConfig;
import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.LauncherActivity;
import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.contracts.OpenDocumentWithExtension;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.fragments.dashboard.AboutVortexFragment;
import git.artdeell.mojo.fragments.dashboard.DashboardImages;
import git.artdeell.mojo.fragments.dashboard.DashboardSkinView;
import git.artdeell.mojo.fragments.dashboard.FrostPalette;
import git.artdeell.mojo.fragments.dashboard.PolarGlass;
import git.artdeell.mojo.fragments.dashboard.ResourceGridDialog;
import git.artdeell.mojo.fragments.dashboard.ServerBookmarks;
import git.artdeell.mojo.fragments.dashboard.SkinStudioDialog;
import git.artdeell.mojo.fragments.dashboard.UpdateDetailsDialog;
import git.artdeell.mojo.fragments.dashboard.VortexUpdates;
import git.artdeell.mojo.fragments.dashboard.WallpaperPickerDialog;
import git.artdeell.mojo.instances.DisplayInstance;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.InstanceIconProvider;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.utils.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    private static final String PREF_SLIM_SKIN = SkinStudioDialog.PREF_SLIM_SKIN;

    private mcVersionSpinner mVersionSpinner;
    private int mSkinRequest;
    private int mWallpaperRequest;
    private final SharedPreferences.OnSharedPreferenceChangeListener mDashboardPreferences = (prefs, key) -> {
        if (Accounts.PROFILE_PREF_FILE.equals(key) || PREF_SLIM_SKIN.equals(key)) loadSkin();
        if (FrostPalette.PREFERENCE.equals(key) && getView() != null) {
            FrostPalette palette = FrostPalette.forDashboard();
            palette.applyDashboard(getView());
            PolarGlass.applyHeader(requireActivity(), palette);
            loadWallpaper();
        }
    };

    private final ActivityResultLauncher<Object> mModInstallerLauncher =
            registerForActivityResult(new OpenDocumentWithExtension("jar"), (data)->{
                if(data != null) Tools.launchModInstaller(requireContext(), data);
            });

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ImageButton editProfile = view.findViewById(R.id.edit_profile_button);
        Button play = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);
        editProfile.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));
        play.setOnClickListener(v -> ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true));

        DashboardSkinView skin = view.findViewById(R.id.dashboard_skin);
        if (skin != null) {
            bindLandscape(view, skin);
            return;
        }

        View news = view.findViewById(R.id.news_button);
        news.setOnClickListener(v -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        news.setOnLongClickListener(v -> {
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });
        view.findViewById(R.id.social_media_button).setOnClickListener(v -> openSocialMedia());
        view.findViewById(R.id.custom_control_button).setOnClickListener(v -> openControls());
        view.findViewById(R.id.install_jar_button).setOnClickListener(v -> runInstallerWithConfirmation());
        view.findViewById(R.id.share_logs_button).setOnClickListener(v -> shareLog(requireContext()));
        view.findViewById(R.id.open_files_button).setOnClickListener(v -> openGameDirectory(v.getContext(), null));
    }

    private void bindLandscape(View view, DashboardSkinView skin) {
        FrostPalette.forDashboard().applyDashboard(view);
        view.findViewById(R.id.dashboard_skin_rail).setOnClickListener(v -> showSkinOptions());
        view.findViewById(R.id.dashboard_themes).setOnClickListener(v -> FrostPalette.showPicker(requireContext()));
        View home = view.findViewById(R.id.dashboard_home);
        home.setOnClickListener(v -> showDashboardActions());
        home.setOnLongClickListener(v -> {
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });
        view.findViewById(R.id.dashboard_new).setOnClickListener(v -> Tools.swapFragment(requireActivity(),
                ProfileTypeSelectFragment.class, ProfileTypeSelectFragment.TAG, null));
        view.findViewById(R.id.dashboard_mods).setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dashboard_mods)
                .setItems(new CharSequence[]{getText(R.string.mcl_button_open_directory), getText(R.string.main_install_jar_file)},
                        (dialog, position) -> {
                            if (position == 0) openGameDirectory(requireContext(), "mods");
                            else runInstallerWithConfirmation();
                        }).show());
        view.findViewById(R.id.dashboard_clients).setOnClickListener(v -> showInstalledClients(view));
        view.findViewById(R.id.dashboard_servers).setOnClickListener(v -> ServerBookmarks.show(requireContext()));
        view.findViewById(R.id.dashboard_about).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), AboutVortexFragment.class, AboutVortexFragment.TAG, null));
        view.findViewById(R.id.dashboard_packs).setOnClickListener(v -> openGameDirectory(v.getContext(), "resourcepacks"));
        FragmentManager dialogs = getChildFragmentManager();
        dialogs.setFragmentResultListener(SkinStudioDialog.RESULT, getViewLifecycleOwner(), (key, result) -> {
            loadSkin();
            Toast.makeText(requireContext(), R.string.dashboard_skin_local_only, Toast.LENGTH_SHORT).show();
        });
        dialogs.setFragmentResultListener(ResourceGridDialog.RESULT, getViewLifecycleOwner(),
                (key, result) -> openResourceCategory(result.getString(ResourceGridDialog.CATEGORY)));
        view.findViewById(R.id.dashboard_browse).setOnClickListener(v -> {
            if (!dialogs.isStateSaved() && dialogs.findFragmentByTag(ResourceGridDialog.TAG) == null) {
                new ResourceGridDialog().showNow(dialogs, ResourceGridDialog.TAG);
            }
        });
        view.findViewById(R.id.dashboard_manager).setOnClickListener(v -> showInstanceManager());
        view.findViewById(R.id.dashboard_skin_studio).setOnClickListener(v -> showSkinOptions());
        dialogs.setFragmentResultListener(WallpaperPickerDialog.RESULT, getViewLifecycleOwner(),
                (key, result) -> loadWallpaper());
        view.findViewById(R.id.dashboard_background).setOnClickListener(v -> {
            if (!dialogs.isStateSaved() && dialogs.findFragmentByTag(WallpaperPickerDialog.TAG) == null) {
                new WallpaperPickerDialog().showNow(dialogs, WallpaperPickerDialog.TAG);
            }
        });
        view.findViewById(R.id.dashboard_settings).setOnClickListener(v ->
                ((LauncherActivity) requireActivity()).openLauncherSettings());
        view.findViewById(R.id.dashboard_rotate_left).setOnClickListener(v -> skin.rotate(-30));
        view.findViewById(R.id.dashboard_rotate_right).setOnClickListener(v -> skin.rotate(30));
        view.findViewById(R.id.dashboard_change_skin).setOnClickListener(v -> showSkinOptions());
        View skinControls = view.findViewById(R.id.dashboard_skin_controls);
        Button skinToggle = view.findViewById(R.id.dashboard_skin_toggle);
        skinToggle.setOnClickListener(v -> {
            boolean show = skinControls.getVisibility() != View.VISIBLE;
            skinControls.setVisibility(show ? View.VISIBLE : View.GONE);
            skinToggle.setText(show ? R.string.dashboard_frost_hide_skin : R.string.dashboard_change_skin);
            if (show) skinControls.post(() -> skinControls.requestRectangleOnScreen(
                    new Rect(0, 0, skinControls.getWidth(), skinControls.getHeight())));
        });
        loadWallpaper();
    }

    private void showInstalledClients(View dashboard) {
        View shortcut = dashboard.findViewById(R.id.dashboard_clients);
        shortcut.setEnabled(false);
        MojoApplication.sExecutorService.execute(() -> {
            try {
                Instances clients = Instances.loadDisplay();
                Tools.runOnUiThread(() -> {
                    shortcut.setEnabled(true);
                    if (dashboard != getView() || !isResumed()) return;
                    showInstalledClientsDialog(clients);
                });
            } catch (IOException e) {
                Tools.runOnUiThread(() -> {
                    shortcut.setEnabled(true);
                    if (dashboard == getView() && isResumed()) Tools.showError(requireContext(), e);
                });
            }
        });
    }

    private void showInstalledClientsDialog(Instances clients) {
        Context context = requireContext();
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_frost_clients, null, false);
        TextView count = content.findViewById(R.id.frost_clients_count);
        count.setText(getResources().getQuantityString(R.plurals.dashboard_clients_count,
                clients.list.size(), clients.list.size()));
        ListView list = content.findViewById(R.id.frost_clients_list);
        list.setAdapter(new InstalledClientAdapter(clients.list, clients.selectedIndex));
        TextView empty = content.findViewById(R.id.frost_clients_empty);
        if (clients.list.isEmpty()) {
            list.setVisibility(View.GONE);
            empty.setVisibility(View.VISIBLE);
        } else {
            list.setVisibility(View.VISIBLE);
            empty.setVisibility(View.GONE);
        }

        AlertDialog dialog = new AlertDialog.Builder(context).setView(content).create();
        content.findViewById(R.id.frost_clients_close).setOnClickListener(v -> dialog.dismiss());
        content.findViewById(R.id.frost_clients_create).setOnClickListener(v -> {
            dialog.dismiss();
            Tools.swapFragment(requireActivity(), ProfileTypeSelectFragment.class,
                    ProfileTypeSelectFragment.TAG, null);
        });
        list.setOnItemClickListener((parent, row, position, id) -> {
            Instances.setSelectedInstance(clients.list.get(position));
            mVersionSpinner.reloadProfiles();
            dialog.dismiss();
        });
        dialog.setOnShowListener(ignored -> {
            Window window = dialog.getWindow();
            if (window == null) return;
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            float density = getResources().getDisplayMetrics().density;
            int width = Math.min(Math.round(620 * density),
                    getResources().getDisplayMetrics().widthPixels - Math.round(28 * density));
            int height = Math.min(Math.round(560 * density),
                    getResources().getDisplayMetrics().heightPixels - Math.round(32 * density));
            window.setLayout(Math.max(1, width), Math.max(1, height));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.dimAmount = 0.62f;
            window.setAttributes(attributes);
        });
        dialog.show();
    }

    private final class InstalledClientAdapter extends BaseAdapter {
        private final List<DisplayInstance> clients;
        private final int selectedIndex;

        InstalledClientAdapter(List<DisplayInstance> clients, int selectedIndex) {
            this.clients = clients;
            this.selectedIndex = selectedIndex;
        }

        @Override
        public int getCount() {
            return clients.size();
        }

        @Override
        public DisplayInstance getItem(int position) {
            return clients.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View row = convertView;
            if (row == null) row = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_frost_client, parent, false);
            DisplayInstance client = getItem(position);
            String name = Tools.validOrNullString(client.name);
            TextView nameView = row.findViewById(R.id.frost_client_name);
            if (name == null) nameView.setText(R.string.unnamed);
            else nameView.setText(name);
            String version = Tools.validOrNullString(client.versionId);
            if (Instance.VERSION_LATEST_RELEASE.equalsIgnoreCase(version == null ? "" : version)) {
                version = getString(R.string.profiles_latest_release);
            } else if (Instance.VERSION_LATEST_SNAPSHOT.equalsIgnoreCase(version == null ? "" : version)) {
                version = getString(R.string.profiles_latest_snapshot);
            }
            TextView versionView = row.findViewById(R.id.frost_client_version);
            if (version == null) versionView.setText(R.string.frost_profile_picker_instance);
            else versionView.setText(getString(R.string.dashboard_clients_version, version));
            ((ImageView) row.findViewById(R.id.frost_client_icon)).setImageDrawable(
                    InstanceIconProvider.fetchIcon(parent.getResources(), client));
            boolean selected = position == selectedIndex;
            row.setBackgroundResource(selected ? R.drawable.frost_profile_picker_selected_row
                    : R.drawable.frost_profile_picker_row);
            row.setSelected(selected);
            row.findViewById(R.id.frost_client_selected).setVisibility(selected ? View.VISIBLE : View.GONE);
            return row;
        }
    }

    private void openResourceCategory(@Nullable String category) {
        if (category == null) return;
        switch (category) {
            case "modpacks":
                Tools.swapFragment(requireActivity(), SearchModFragment.class, SearchModFragment.TAG, null);
                break;
            case "mods":
            case "resourcepacks":
            case "shaderpacks":
                openGameDirectory(requireContext(), category);
                break;
        }
    }

    private void showInstanceManager() {
        CharSequence[] choices = {
                getText(R.string.dashboard_frost_worlds), getText(R.string.dashboard_mods),
                getText(R.string.dashboard_packs), getText(R.string.dashboard_frost_shaders)
        };
        new AlertDialog.Builder(requireContext()).setTitle(R.string.dashboard_frost_manager)
                .setItems(choices, (dialog, position) -> {
                    String[] folders = {"saves", "mods", "resourcepacks", "shaderpacks"};
                    openGameDirectory(requireContext(), folders[position]);
                }).show();
    }

    private void showDashboardActions() {
        new AlertDialog.Builder(requireContext()).setTitle(R.string.dashboard_more).setItems(new CharSequence[]{
                getText(R.string.mcl_tab_wiki), getText(R.string.mcl_button_social_media),
                getText(R.string.mcl_option_customcontrol), getText(R.string.main_share_logs),
                getText(R.string.mcl_button_open_directory)
        }, (dialog, position) -> {
            switch (position) {
                case 0: Tools.openURL(requireActivity(), Tools.URL_HOME); break;
                case 1: openSocialMedia(); break;
                case 2: openControls(); break;
                case 3: shareLog(requireContext()); break;
                case 4: openGameDirectory(requireContext(), null); break;
            }
        }).show();
    }

    private void openSocialMedia() {
        Tools.openURL(requireActivity(), getString(R.string.social_media_invite));
    }

    private void openControls() {
        startActivity(new Intent(requireContext(), CustomControlsActivity.class));
    }

    private void showSkinOptions() {
        FragmentManager dialogs = getChildFragmentManager();
        if (!dialogs.isStateSaved() && dialogs.findFragmentByTag(SkinStudioDialog.TAG) == null) {
            new SkinStudioDialog().showNow(dialogs, SkinStudioDialog.TAG);
        }
    }

    private void refreshUpdateBanner() {
        View dashboard = getView();
        View banner = dashboard == null ? null : dashboard.findViewById(R.id.dashboard_update_banner);
        if (banner == null) return;
        Context app = banner.getContext().getApplicationContext();
        bindUpdateBanner(banner, app, VortexUpdates.cached(app));
        MojoApplication.sExecutorService.execute(() -> {
            VortexUpdates.Check check = VortexUpdates.check(app, false);
            Tools.runOnUiThread(() -> {
                if (dashboard == getView()) bindUpdateBanner(banner, app, check.release);
            });
        });
    }

    private void bindUpdateBanner(View banner, Context app, @Nullable VortexUpdates.Release release) {
        if (release == null || VortexUpdates.isDismissed(app, release)) {
            banner.setVisibility(View.GONE);
            return;
        }
        ((TextView) banner.findViewById(R.id.frost_update_builds)).setText(
                getString(R.string.frost_update_builds, BuildConfig.VERSION_CODE, release.build));
        banner.findViewById(R.id.frost_update_later).setOnClickListener(v -> {
            VortexUpdates.dismiss(app, release);
            banner.setVisibility(View.GONE);
        });
        banner.findViewById(R.id.frost_update_details).setOnClickListener(v ->
                UpdateDetailsDialog.show(getChildFragmentManager(), release));
        banner.setVisibility(View.VISIBLE);
    }

    private void loadWallpaper() {
        View view = getView();
        if (view == null) return;
        ImageView wallpaper = view.findViewById(R.id.dashboard_wallpaper);
        if (wallpaper == null) return;
        Context app = view.getContext().getApplicationContext();
        int fallback = FrostPalette.forDashboard() == FrostPalette.CRAFT_STUDIO
                ? R.drawable.dashboard_craft_studio : R.drawable.dashboard_frostline;
        wallpaper.setImageResource(fallback);
        ImageView backdrop = requireActivity().findViewById(R.id.dashboard_polar_backdrop);
        if (backdrop != null) backdrop.setImageResource(fallback);
        int request = ++mWallpaperRequest;
        MojoApplication.sExecutorService.execute(() -> {
            Bitmap image = DashboardImages.load(app, false);
            Tools.runOnUiThread(() -> {
                if (request != mWallpaperRequest || view != getView()) return;
                if (image == null) {
                    wallpaper.setImageResource(fallback);
                    if (backdrop != null) backdrop.setImageResource(fallback);
                } else {
                    wallpaper.setImageBitmap(image);
                    if (backdrop != null) backdrop.setImageBitmap(image);
                }
            });
        });
    }

    private void loadSkin() {
        View view = getView();
        if (view == null) return;
        DashboardSkinView skin = view.findViewById(R.id.dashboard_skin);
        if (skin == null) return;
        Context app = view.getContext().getApplicationContext();
        int request = ++mSkinRequest;
        boolean slim = LauncherPreferences.DEFAULT_PREF.getBoolean(PREF_SLIM_SKIN, false);
        MojoApplication.sExecutorService.execute(() -> {
            Account account = Accounts.getCurrent();
            boolean hasLocalSkinSetting = account != null && account.isLocal() && account.launcherSkinPng != null;
            Bitmap local = hasLocalSkinSetting ? null : DashboardImages.load(app, true);
            if (local == null) Tools.runOnUiThread(() -> {
                applySkinPreview(view, skin, request, account, null, false);
            });
            Bitmap texture = local != null ? local : DashboardImages.loadAccountSkin(account);
            Tools.runOnUiThread(() -> {
                applySkinPreview(view, skin, request, account, texture, slim);
            });
        });
    }

    private void applySkinPreview(View view, DashboardSkinView skin, int request, @Nullable Account account,
                                  @Nullable Bitmap texture, boolean slim) {
        if (request != mSkinRequest || view != getView()) return;
        skin.setSkin(texture, slim);
        DashboardSkinView polar = view.findViewById(R.id.dashboard_polar_skin);
        if (polar != null) polar.setSkin(texture, slim);
        AccountSpinner spinner = requireActivity().findViewById(R.id.account_spinner);
        if (spinner != null) spinner.setLauncherPreviewSkin(account, texture, slim);
    }

    private void openGameDirectory(Context context, @Nullable String subdirectory) {
        Instance instance = Instances.loadSelectedInstance();
        if(instance == null) {
            Toast.makeText(context, R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }
        File gameDirectory = instance.getGameDirectory();
        if (subdirectory != null) gameDirectory = new File(gameDirectory, subdirectory);
        if(FileUtils.ensureDirectorySilently(gameDirectory)) {
            openPath(context, gameDirectory, false);
        }else {
            Toast.makeText(context, R.string.gamedir_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        ExtraCore.setValue(ExtraConstants.REFRESH_ACCOUNT_SPINNER, true);
        loadSkin();
        refreshUpdateBanner();
    }

    @Override
    public void onStart() {
        super.onStart();
        LauncherPreferences.DEFAULT_PREF.registerOnSharedPreferenceChangeListener(mDashboardPreferences);
    }

    @Override
    public void onStop() {
        LauncherPreferences.DEFAULT_PREF.unregisterOnSharedPreferenceChangeListener(mDashboardPreferences);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        mVersionSpinner = null;
        super.onDestroyView();
    }

    private void runInstallerWithConfirmation() {
        if(!ProgressLayout.ensureNoOngoingTasks(requireContext())) return;
        mModInstallerLauncher.launch(null);
    }
}
