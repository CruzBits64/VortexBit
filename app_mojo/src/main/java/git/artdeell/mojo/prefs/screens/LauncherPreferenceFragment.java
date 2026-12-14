package git.artdeell.mojo.prefs.screens;


import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

import git.artdeell.mojo.LauncherActivity;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.fragments.GamepadMapperFragment;
import git.artdeell.mojo.prefs.BackButtonPreference;
import git.artdeell.mojo.prefs.LauncherPreferences;

/**
 * Preference for the main screen, any sub-screen should inherit this class for consistent behavior,
 * overriding only onCreatePreferences
 */
public class LauncherPreferenceFragment extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {
    protected Runnable mVisibilityUpdater = () -> {};

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        boolean embedded = getParentFragment() instanceof FrostSettingsFragment;
        view.setBackgroundColor(embedded ? Color.TRANSPARENT : getResources().getColor(R.color.background_app));
        if (embedded) applyFrostRows(getPreferenceScreen());
        super.onViewCreated(view, savedInstanceState);
        if (embedded) {
            setDivider(null);
            setDividerHeight(0);
        }
    }

    private static void applyFrostRows(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference preference = group.getPreference(i);
            if (preference instanceof BackButtonPreference) {
                preference.setVisible(false);
                continue;
            }
            if (preference instanceof PreferenceCategory) {
                preference.setLayoutResource(R.layout.item_frost_setting_heading);
            } else if (preference instanceof SeekBarPreference) {
                preference.setLayoutResource(R.layout.item_frost_setting_seek);
            } else {
                preference.setLayoutResource(R.layout.item_frost_setting);
                if (preference instanceof SwitchPreferenceCompat) {
                    preference.setWidgetLayoutResource(R.layout.widget_frost_setting_switch);
                }
            }
            if (preference instanceof PreferenceGroup) applyFrostRows((PreferenceGroup) preference);
        }
    }

    @Override
    public void onCreatePreferences(Bundle b, String str) {
        mVisibilityUpdater = this::updateVisibility;
        addPreferencesFromResource(R.xml.pref_main);
        if (getParentFragment() instanceof FrostSettingsFragment) {
            requirePreference("launcher_category_links").setVisible(false);
        }
        requirePreference("launcher_quick_tour").setOnPreferenceClickListener(preference -> {
            getLauncherActivity().openQuickTour();
            return true;
        });
        setupNotificationRequestPreference();
    }

    @Override
    public boolean onPreferenceTreeClick(@NonNull Preference preference) {
        if (getParentFragment() instanceof FrostSettingsFragment
                && GamepadMapperFragment.class.getName().equals(preference.getFragment())) {
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }

    private void updateVisibility(){
        requirePreference("notification_permission_request").setVisible(!getLauncherActivity().checkForPermission(33, Manifest.permission.POST_NOTIFICATIONS));
    }

    private void setupNotificationRequestPreference() {
        Preference mRequestNotificationPermissionPreference = requirePreference("notification_permission_request");
        Activity activity = getActivity();
        if(activity instanceof LauncherActivity) {
            mRequestNotificationPermissionPreference.setOnPreferenceClickListener(preference -> {
                ((LauncherActivity) activity).askForPermission(33, Manifest.permission.POST_NOTIFICATIONS);
                return true;
            });
        }else{
            mRequestNotificationPermissionPreference.setVisible(false);
        }
        updateVisibility();
    }

    @Override
    public void onResume() {
        super.onResume();
        SharedPreferences sharedPreferences = getPreferenceManager().getSharedPreferences();
        if(sharedPreferences != null) sharedPreferences.registerOnSharedPreferenceChangeListener(this);
        mVisibilityUpdater.run();
    }

    @Override
    public void onPause() {
        SharedPreferences sharedPreferences = getPreferenceManager().getSharedPreferences();
        if(sharedPreferences != null) sharedPreferences.unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String s) {
        LauncherPreferences.loadPreferences(getContext());
    }

    protected Preference requirePreference(CharSequence key) {
        Preference preference = findPreference(key);
        if(preference != null) return preference;
        throw new IllegalStateException("Preference "+key+" is null");
    }
    @SuppressWarnings("unchecked")
    protected <T extends Preference> T requirePreference(CharSequence key, Class<T> preferenceClass) {
        Preference preference = requirePreference(key);
        if(preferenceClass.isInstance(preference)) return (T)preference;
        throw new IllegalStateException("Preference "+key+" is not an instance of "+preferenceClass.getSimpleName());
    }
    protected LauncherActivity getLauncherActivity(){
        return ((LauncherActivity) getActivity());
    }
}
