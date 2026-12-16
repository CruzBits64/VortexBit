package git.artdeell.mojo.fragments.dashboard;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import com.kdt.mcgui.AccountSpinner;

import git.artdeell.mojo.R;

/** Palette-specific dashboard layout, hierarchy, and glass surfaces. */
public final class PolarGlass {
    private static final int TITLE = 0xfff2f6ff;
    private static final int CAPTION = 0xffadc0d7;
    private static final int CRAFT_TITLE = 0xfff2f8f1;
    private static final int CRAFT_CAPTION = 0xffa8c4ad;

    private PolarGlass() {}

    public static void applyHeader(Activity activity, FrostPalette palette) {
        View header = activity.findViewById(R.id.dashboard_frost_header);
        if (header == null) return;
        boolean polar = palette == FrostPalette.POLAR;
        boolean craft = palette == FrostPalette.CRAFT_STUDIO;
        boolean immersive = polar || craft;

        View backdrop = activity.findViewById(R.id.dashboard_polar_backdrop);
        View backdropScrim = activity.findViewById(R.id.dashboard_polar_backdrop_scrim);
        backdrop.setVisibility(immersive ? View.VISIBLE : View.GONE);
        backdropScrim.setVisibility(immersive ? View.VISIBLE : View.GONE);
        backdropScrim.setBackgroundResource(craft
                ? R.drawable.dashboard_craft_backdrop_scrim : R.drawable.frost_polar_backdrop_scrim);
        header.setBackgroundResource(polar ? R.drawable.frost_polar_surface
                : craft ? R.drawable.dashboard_craft_surface : R.color.dashboard_frost_base);

        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) header.getLayoutParams();
        int margin = immersive ? dp(header, 8) : 0;
        if (params.topMargin != margin) {
            params.topMargin = margin;
            params.setMarginStart(margin);
            params.setMarginEnd(margin);
            header.setLayoutParams(params);
        }

        int ink = ContextCompat.getColor(activity, R.color.frost_polar_ink);
        int title = polar ? ink : craft ? CRAFT_TITLE : TITLE;
        int caption = polar ? ink : craft ? CRAFT_CAPTION : CAPTION;
        setColor(header, R.id.dashboard_brand_title, title);
        setColor(header, R.id.dashboard_brand_subtitle, caption);

        int button = polar ? R.drawable.frost_polar_button
                : craft ? R.drawable.dashboard_craft_button : R.drawable.dashboard_frost_button;
        AccountSpinner account = header.findViewById(R.id.account_spinner);
        account.setBackgroundResource(button);
        account.setPolarHeader(polar);
        ImageView settings = header.findViewById(R.id.setting_button);
        settings.setBackgroundResource(button);
        int accent = polar ? ink : craft ? palette.accent
                : ContextCompat.getColor(activity, R.color.dashboard_frost_accent);
        settings.setImageTintList(ColorStateList.valueOf(accent));
    }

    static void applyDashboard(View view, FrostPalette palette) {
        boolean polar = palette == FrostPalette.POLAR;
        boolean craft = palette == FrostPalette.CRAFT_STUDIO;
        int ink = ContextCompat.getColor(view.getContext(), R.color.frost_polar_ink);
        int accent = palette.accent;

        view.findViewById(R.id.dashboard_polar_title).setVisibility(polar ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.dashboard_craft_title).setVisibility(craft ? View.VISIBLE : View.GONE);
        int skinVisibility = polar || craft ? View.VISIBLE : View.GONE;
        view.findViewById(R.id.dashboard_polar_skin).setVisibility(skinVisibility);
        view.findViewById(R.id.dashboard_craft_skin_glow).setVisibility(craft ? View.VISIBLE : View.GONE);
        int classicVisibility = polar ? View.GONE : View.VISIBLE;
        view.findViewById(R.id.dashboard_classic_title).setVisibility(craft ? View.GONE : classicVisibility);
        view.findViewById(R.id.dashboard_wallpaper).setVisibility(classicVisibility);
        View heroScrim = view.findViewById(R.id.dashboard_hero_scrim);
        heroScrim.setBackgroundResource(craft ? R.drawable.dashboard_craft_hero_scrim : R.drawable.dashboard_frost_scrim);
        heroScrim.setVisibility(classicVisibility);

        View hero = view.findViewById(R.id.dashboard_hero);
        if (polar) hero.setBackgroundColor(Color.TRANSPARENT);
        else hero.setBackgroundResource(craft ? R.drawable.dashboard_craft_surface : R.drawable.dashboard_frost_surface);
        hero.setClipToOutline(!polar);
        ViewGroup.LayoutParams heroParams = hero.getLayoutParams();
        int height = view.getResources().getDimensionPixelSize(R.dimen.dashboard_frost_hero_height);
        if (polar) height += dp(view, 24);
        else if (craft) height += view.getResources().getDimensionPixelSize(R.dimen.dashboard_craft_hero_extra);
        if (heroParams.height != height) {
            heroParams.height = height;
            hero.setLayoutParams(heroParams);
        }

        ConstraintLayout.LayoutParams skinParams = (ConstraintLayout.LayoutParams)
                view.findViewById(R.id.dashboard_polar_skin).getLayoutParams();
        skinParams.width = view.getResources().getDimensionPixelSize(craft
                ? R.dimen.dashboard_craft_skin_width : R.dimen.dashboard_polar_skin_width);
        skinParams.topMargin = view.getResources().getDimensionPixelSize(craft
                ? R.dimen.dashboard_craft_skin_top_margin : R.dimen.dashboard_polar_skin_top_margin);
        skinParams.bottomMargin = view.getResources().getDimensionPixelSize(craft
                ? R.dimen.dashboard_craft_skin_bottom_margin : R.dimen.dashboard_polar_skin_bottom_margin);
        view.findViewById(R.id.dashboard_polar_skin).setLayoutParams(skinParams);

        int button = polar ? R.drawable.frost_polar_button
                : craft ? R.drawable.dashboard_craft_button : R.drawable.dashboard_frost_button;
        View dock = view.findViewById(R.id.dashboard_launch_dock);
        if (polar) dock.setBackgroundResource(R.drawable.frost_polar_surface);
        else if (craft) dock.setBackgroundResource(R.drawable.dashboard_craft_surface);
        else dock.setBackground(null);
        int dockPadding = polar || craft ? dp(view, 4) : 0;
        dock.setPadding(dockPadding, dockPadding, dockPadding, dockPadding);
        ViewGroup.MarginLayoutParams dockParams = (ViewGroup.MarginLayoutParams) dock.getLayoutParams();
        int dockTop = dp(view, craft ? 12 : 8);
        if (dockParams.topMargin != dockTop) {
            dockParams.topMargin = dockTop;
            dock.setLayoutParams(dockParams);
        }

        View slot = view.findViewById(R.id.dashboard_profile_slot);
        if (polar) slot.setBackground(null);
        else slot.setBackgroundResource(craft ? R.drawable.dashboard_craft_inset : R.drawable.dashboard_frost_surface);
        setColor(view, R.id.dashboard_profile_caption, polar ? ink : craft ? CRAFT_CAPTION : CAPTION);
        TextView version = view.findViewById(R.id.mc_version_spinner);
        version.setTextColor(polar ? ink : Color.WHITE);
        version.setShadowLayer(polar ? 0 : 5, 0, 2, 0xcc000000);

        ImageView edit = view.findViewById(R.id.edit_profile_button);
        edit.setImageTintList(ColorStateList.valueOf(polar ? ink : accent));
        edit.setBackgroundResource(button);
        View toggle = view.findViewById(R.id.dashboard_skin_toggle);
        toggle.setBackgroundResource(button);
        setColor(view, R.id.dashboard_skin_toggle, polar ? ink : craft ? CRAFT_TITLE : Color.WHITE);
        styleTile(view.findViewById(R.id.dashboard_browse), button, polar, craft, ink, accent);
        styleTile(view.findViewById(R.id.dashboard_manager), button, polar, craft, ink, accent);
        View skinStudio = view.findViewById(R.id.dashboard_skin_studio);
        skinStudio.setVisibility(craft ? View.VISIBLE : View.GONE);
        styleTile(skinStudio, button, polar, craft, ink, accent);
    }

    private static void styleTile(View tile, int background, boolean polar, boolean craft, int ink, int accent) {
        tile.setBackgroundResource(background);
        ViewGroup contents = (ViewGroup) tile;
        ((ImageView) contents.getChildAt(0)).setImageTintList(ColorStateList.valueOf(polar ? ink : accent));
        ViewGroup copy = (ViewGroup) contents.getChildAt(1);
        ((TextView) copy.getChildAt(0)).setTextColor(polar ? ink : craft ? CRAFT_TITLE : TITLE);
        ((TextView) copy.getChildAt(1)).setTextColor(polar ? ink : craft ? CRAFT_CAPTION : CAPTION);
    }

    private static void setColor(View view, int id, int color) {
        ((TextView) view.findViewById(id)).setTextColor(color);
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
