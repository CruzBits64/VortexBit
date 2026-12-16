package git.artdeell.mojo.fragments.dashboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.ColorUtils;

import git.artdeell.mojo.R;
import git.artdeell.mojo.prefs.LauncherPreferences;

/** Saved palettes for the launcher dashboard and in-game Quick Settings. */
public enum FrostPalette {
    CRAFT_STUDIO(R.string.frost_theme_craft_studio, 0xff83f06c, 0xff080d0a, 0xff101a12),
    POLAR(R.string.frost_theme_polar, 0xffedf7ff, 0xff101521, 0xff223751),
    ICE(R.string.frost_theme_ice, 0xffc6e7fa, 0xff101521, 0xff181f30),
    EMERALD(R.string.frost_theme_emerald, 0xffaaf1ce, 0xff101d1a, 0xff172f2b),
    AMETHYST(R.string.frost_theme_amethyst, 0xffdfc4ff, 0xff191425, 0xff2a2240),
    EMBER(R.string.frost_theme_ember, 0xffffc28f, 0xff241814, 0xff37241d),
    ROSE(R.string.frost_theme_rose, 0xffffc3db, 0xff211520, 0xff352335);

    public static final String PREFERENCE = "dashboard_frost_theme";
    private final int label;
    public final int accent;
    private final int base;
    private final int surface;

    FrostPalette(int label, int accent, int base, int surface) {
        this.label = label;
        this.accent = accent;
        this.base = base;
        this.surface = surface;
    }

    public static FrostPalette forDashboard() {
        return savedOr(CRAFT_STUDIO);
    }

    public static FrostPalette forQuickSettings() {
        return savedOr(ICE);
    }

    private static FrostPalette savedOr(FrostPalette fallback) {
        String name = LauncherPreferences.DEFAULT_PREF.getString(PREFERENCE, fallback.name());
        for (FrostPalette option : values()) if (option.name().equals(name)) return option;
        return fallback;
    }

    public static void showPicker(Context context) {
        FrostPalette[] options = values();
        AlertDialog.Builder builder = new AlertDialog.Builder(context).setTitle(R.string.frost_themes);
        ArrayAdapter<FrostPalette> adapter = new ArrayAdapter<FrostPalette>(builder.getContext(),
                android.R.layout.select_dialog_singlechoice, options) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                TextView row = (TextView) super.getView(position, convertView, parent);
                FrostPalette option = options[position];
                row.setText(option.label);
                Context rowContext = row.getContext();
                GradientDrawable swatch = shape(rowContext, option.accent, 5, 0);
                int size = dp(rowContext, 20);
                swatch.setBounds(0, 0, size, size);
                row.setCompoundDrawablesRelative(swatch, null, null, null);
                row.setCompoundDrawablePadding(dp(rowContext, 10));
                return row;
            }
        };
        int[] selection = {forDashboard().ordinal()};
        builder.setSingleChoiceItems(adapter, selection[0], (dialog, index) -> selection[0] = index)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.generic_apply, (dialog, which) -> LauncherPreferences.DEFAULT_PREF.edit()
                        .putString(PREFERENCE, options[selection[0]].name()).apply())
                .show();
    }

    public void applyDashboard(View dashboard) {
        ViewGroup rail = dashboard.findViewById(R.id.dashboard_rail_groups);
        if (rail == null) return;
        Context context = dashboard.getContext();
        boolean craft = this == CRAFT_STUDIO;
        boolean polar = this == POLAR;
        dashboard.setBackgroundColor(polar || craft ? Color.TRANSPARENT : base);
        PolarGlass.applyDashboard(dashboard, this);

        View railFrame = dashboard.findViewById(R.id.dashboard_rail);
        ViewGroup.LayoutParams railParams = railFrame.getLayoutParams();
        int railWidth = dp(context, craft ? 78 : 54);
        if (railParams.width != railWidth) {
            railParams.width = railWidth;
            railFrame.setLayoutParams(railParams);
        }
        if (railParams instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) railParams;
            int top = dp(context, craft ? 10 : 4);
            if (margins.topMargin != top) {
                margins.topMargin = top;
                railFrame.setLayoutParams(margins);
            }
        }
        if (craft) railFrame.setBackgroundResource(R.drawable.dashboard_craft_rail);
        else if (this == ICE) railFrame.setBackgroundResource(R.drawable.dashboard_rail_outline);
        else railFrame.setBackground(shape(context, ColorUtils.setAlphaComponent(surface, 30), 15,
                ColorUtils.setAlphaComponent(accent, 83)));

        View content = dashboard.findViewById(R.id.dashboard_content);
        if (content != null) {
            int top = dp(context, craft ? 20 : 14);
            if (content.getPaddingTop() != top) {
                content.setPadding(content.getPaddingLeft(), top, content.getPaddingRight(), content.getPaddingBottom());
            }
        }

        for (int i = 0; i < rail.getChildCount(); i++) {
            ViewGroup group = (ViewGroup) rail.getChildAt(i);
            if (craft) group.setBackgroundResource(R.drawable.dashboard_craft_rail_group);
            else if (this == ICE) group.setBackgroundResource(R.drawable.dashboard_rail_group);
            else group.setBackground(shape(context, ColorUtils.setAlphaComponent(accent, 18), 12, 0));
            for (int j = 0; j < group.getChildCount(); j++) {
                View child = group.getChildAt(j);
                if (child instanceof TextView) {
                    child.setVisibility(craft ? View.VISIBLE : View.GONE);
                    ((TextView) child).setTextColor(craft ? 0xffa7c9aa : 0xffb9cbe0);
                    continue;
                }
                if (!(child instanceof ImageView)) continue;
                ImageView button = (ImageView) child;
                boolean home = button.getId() == R.id.dashboard_home;
                if (this == ICE) {
                    button.setImageTintList(ColorStateList.valueOf(home ? accent : 0xffb9cbe0));
                    button.setBackgroundResource(home ? R.drawable.dashboard_rail_current : R.drawable.dashboard_rail_button);
                } else if (craft) {
                    int fill = home ? 0x4a4edc55 : 0x160c1710;
                    int outline = home ? 0xb883f06c : 0x3656935d;
                    button.setImageTintList(ColorStateList.valueOf(home ? accent : 0xffc0d3c2));
                    button.setBackground(new RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 75)),
                            shape(context, fill, 10, outline), null));
                } else {
                    button.setImageTintList(ColorStateList.valueOf(polar && home ? 0xff18334e : accent));
                    button.setBackground(new RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 66)),
                            shape(context, ColorUtils.setAlphaComponent(accent, home ? (polar ? 218 : 56) : 11), 12,
                                    ColorUtils.setAlphaComponent(accent, home ? 187 : 68)), null));
                }
            }
        }
        applyPrimary(dashboard.findViewById(R.id.play_button));
    }

    public void applyDrawer(View drawer) {
        if (this == ICE) return;
        drawer.setBackground(shape(drawer.getContext(), surface, 10, line()));
        applyPrimary(drawer.findViewById(R.id.side_dialog_end_button));
    }

    private void applyPrimary(View button) {
        if (this == POLAR) {
            button.setBackgroundResource(R.drawable.frost_polar_play);
            return;
        }
        if (this == ICE) {
            button.setBackgroundResource(R.drawable.dashboard_frost_play);
            return;
        }
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{
                ColorUtils.blendARGB(accent, Color.WHITE, 0.34f), accent});
        gradient.setCornerRadius(dp(button.getContext(), 10));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(accent, 64)), gradient, null));
        if (this == CRAFT_STUDIO) ((TextView) button).setTextColor(0xff07140a);
    }

    private int line() {
        return ColorUtils.blendARGB(surface, accent, 0.43f);
    }

    private static GradientDrawable shape(Context context, int fill, int radius, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(context, radius));
        if (stroke != 0) shape.setStroke(dp(context, 1), stroke);
        return shape;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
