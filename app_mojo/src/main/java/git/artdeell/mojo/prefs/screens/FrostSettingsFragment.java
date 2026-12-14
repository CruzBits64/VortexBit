package git.artdeell.mojo.prefs.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import git.artdeell.mojo.R;

public class FrostSettingsFragment extends Fragment {
    private static final String SELECTED_SECTION = "selected_section";
    private int mSelectedSection;

    public FrostSettingsFragment() {
        super(R.layout.fragment_frost_settings);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            int section = savedInstanceState.getInt(SELECTED_SECTION);
            if (section >= 0 && section < Section.values().length) mSelectedSection = section;
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(SELECTED_SECTION, mSelectedSection);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.frost_settings_back).setOnClickListener(v -> requireActivity().onBackPressed());
        ViewGroup categories = view.findViewById(R.id.frost_settings_categories);
        LayoutInflater inflater = LayoutInflater.from(view.getContext());
        Section[] sections = Section.values();
        for (int i = 0; i < sections.length; i++) {
            int index = i;
            Section section = sections[i];
            View row = inflater.inflate(R.layout.item_frost_settings_category, categories, false);
            ((ImageView) row.findViewById(R.id.frost_settings_category_icon)).setImageResource(section.icon);
            ((TextView) row.findViewById(R.id.frost_settings_category_title)).setText(section.title);
            ((TextView) row.findViewById(R.id.frost_settings_category_index))
                    .setText(getString(R.string.frost_settings_category_index, i + 1));
            row.setOnClickListener(v -> selectSection(view, index));
            categories.addView(row);
        }
        selectSection(view, mSelectedSection);
    }

    private void selectSection(View view, int index) {
        FragmentManager manager = getChildFragmentManager();
        if (manager.isStateSaved()) return;
        mSelectedSection = index;
        Section section = Section.values()[index];
        ViewGroup categories = view.findViewById(R.id.frost_settings_categories);
        for (int i = 0; i < categories.getChildCount(); i++) categories.getChildAt(i).setSelected(i == index);
        ((TextView) view.findViewById(R.id.frost_settings_detail_title)).setText(section.title);
        ((TextView) view.findViewById(R.id.frost_settings_detail_subtitle)).setText(section.summary);

        Fragment current = manager.findFragmentById(R.id.frost_settings_detail);
        if (current == null || current.getClass() != section.fragmentClass) {
            manager.beginTransaction().setReorderingAllowed(true)
                    .replace(R.id.frost_settings_detail, section.fragmentClass, null, section.name())
                    .commitNow();
        }
    }

    private enum Section {
        VIDEO(R.string.preference_video_title, R.string.preference_video_description,
                R.drawable.ic_frost_rail_background, LauncherPreferenceVideoFragment.class),
        CONTROLS(R.string.preference_control_title, R.string.preference_control_description,
                R.drawable.ic_frost_rail_clients, LauncherPreferenceControlFragment.class),
        SOUNDS(R.string.frost_sounds_title, R.string.frost_sounds_description,
                R.drawable.ic_frost_sound, LauncherPreferenceSoundsFragment.class),
        JAVA(R.string.preference_java_title, R.string.preference_java_description,
                R.drawable.ic_frost_rail_instance, LauncherPreferenceJavaFragment.class),
        MISC(R.string.preference_misc_title, R.string.preference_misc_description,
                R.drawable.ic_frost_rail_packs, LauncherPreferenceMiscellaneousFragment.class),
        EXPERIMENTAL(R.string.preference_experimental_title, R.string.preference_experimental_description,
                R.drawable.ic_frost_rail_mods, LauncherPreferenceExperimentalFragment.class),
        GENERAL(R.string.frost_settings_general, R.string.frost_settings_general_desc,
                R.drawable.ic_frost_rail_settings, LauncherPreferenceFragment.class);

        final int title;
        final int summary;
        final int icon;
        final Class<? extends LauncherPreferenceFragment> fragmentClass;

        Section(int title, int summary, int icon, Class<? extends LauncherPreferenceFragment> fragmentClass) {
            this.title = title;
            this.summary = summary;
            this.icon = icon;
            this.fragmentClass = fragmentClass;
        }
    }
}
