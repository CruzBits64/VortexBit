package git.artdeell.mojo.prefs.screens;

import android.os.Bundle;

import androidx.preference.ListPreference;

import git.artdeell.mojo.R;
import git.artdeell.mojo.prefs.LauncherSounds;

public class LauncherPreferenceSoundsFragment extends LauncherPreferenceFragment {
    @Override
    public void onCreatePreferences(Bundle state, String rootKey) {
        addPreferencesFromResource(R.xml.pref_sounds);
        ListPreference picker = requirePreference(LauncherSounds.EFFECT, ListPreference.class);
        LauncherSounds.Effect[] effects = LauncherSounds.Effect.values();
        CharSequence[] names = new CharSequence[effects.length];
        CharSequence[] values = new CharSequence[effects.length];
        for (int i = 0; i < effects.length; i++) {
            names[i] = getText(effects[i].title);
            values[i] = effects[i].name();
        }
        picker.setEntries(names);
        picker.setEntryValues(values);
        picker.setOnPreferenceChangeListener((preference, value) -> {
            getLauncherActivity().previewLauncherSound(LauncherSounds.fromName((String) value));
            return true;
        });
        requirePreference("launcher_sounds_preview").setOnPreferenceClickListener(preference -> {
            getLauncherActivity().previewLauncherSound(LauncherSounds.selected());
            return true;
        });
    }
}
