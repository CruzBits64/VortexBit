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

/** Dashboard-only layout and surfaces for the Polar Glass palette. */
public final class PolarGlass {
    private static final int TITLE = 0xfff2f6ff;
    private static final int CAPTION = 0xffadc0d7;

    private PolarGlass() {}

    public static void applyHeader(Activity activity, boolean polar) {
        View header = activity.findViewById(R.id.dashboard_frost_header);
        if (header == null) return;
        activity.findViewById(R.id.dashboard_polar_backdrop).setVisibility(polar ? View.VISIBLE : View.GONE);
        activity.findViewById(R.id.dashboard_polar_backdrop_scrim).setVisibility(polar ? View.VISIBLE : View.GONE);
        header.setBackgroundResource(polar ? R.drawable.frost_polar_surface : R.color.dashboard_frost_base);
        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) header.getLayoutParams();
        int margin = polar ? dp(header, 8) : 0;
        if (params.topMargin != margin) {
            params.topMargin = margin;
            params.setMarginStart(margin);
            params.setMarginEnd(margin);
            header.setLayoutParams(params);
        }
        int ink = ContextCompat.getColor(activity, R.color.frost_polar_ink);
        setColor(header, R.id.dashboard_brand_title, polar ? ink : TITLE);
        setColor(header, R.id.dashboard_brand_subtitle, polar ? ink : CAPTION);
        AccountSpinner account = header.findViewById(R.id.account_spinner);
        account.setBackgroundResource(polar ? R.drawable.frost_polar_button : R.drawable.dashboard_frost_button);
        account.setPolarHeader(polar);
    }

    static void applyDashboard(View view, boolean polar) {
        int ink = ContextCompat.getColor(view.getContext(), R.color.frost_polar_ink);
        int accent = ContextCompat.getColor(view.getContext(), R.color.dashboard_frost_accent);
        int visibility = polar ? View.VISIBLE : View.GONE;
        int classicVisibility = polar ? View.GONE : View.VISIBLE;
        view.findViewById(R.id.dashboard_polar_title).setVisibility(visibility);
        view.findViewById(R.id.dashboard_polar_skin).setVisibility(visibility);
        view.findViewById(R.id.dashboard_classic_title).setVisibility(classicVisibility);
        view.findViewById(R.id.dashboard_wallpaper).setVisibility(classicVisibility);
        view.findViewById(R.id.dashboard_hero_scrim).setVisibility(classicVisibility);
        View hero = view.findViewById(R.id.dashboard_hero);
        if (polar) hero.setBackgroundColor(Color.TRANSPARENT);
        else hero.setBackgroundResource(R.drawable.dashboard_frost_surface);
        hero.setClipToOutline(!polar);
        ViewGroup.LayoutParams heroParams = hero.getLayoutParams();
        int height = view.getResources().getDimensionPixelSize(R.dimen.dashboard_frost_hero_height)
                + (polar ? dp(view, 24) : 0);
        if (heroParams.height != height) {
            heroParams.height = height;
            hero.setLayoutParams(heroParams);
        }
        int button = polar ? R.drawable.frost_polar_button : R.drawable.dashboard_frost_button;
        View dock = view.findViewById(R.id.dashboard_launch_dock);
        if (polar) dock.setBackgroundResource(R.drawable.frost_polar_surface);
        else dock.setBackground(null);
        int dockPadding = polar ? dp(view, 4) : 0;
        dock.setPadding(dockPadding, dockPadding, dockPadding, dockPadding);
        View slot = view.findViewById(R.id.dashboard_profile_slot);
        if (polar) slot.setBackground(null);
        else slot.setBackgroundResource(R.drawable.dashboard_frost_surface);
        setColor(view, R.id.dashboard_profile_caption, polar ? ink : CAPTION);
        TextView version = view.findViewById(R.id.mc_version_spinner);
        version.setTextColor(polar ? ink : Color.WHITE);
        version.setShadowLayer(polar ? 0 : 5, 0, 2, 0xcc000000);
        ImageView edit = view.findViewById(R.id.edit_profile_button);
        edit.setImageTintList(ColorStateList.valueOf(polar ? ink : accent));
        edit.setBackgroundResource(button);
        View toggle = view.findViewById(R.id.dashboard_skin_toggle);
        toggle.setBackgroundResource(button);
        setColor(view, R.id.dashboard_skin_toggle, polar ? ink : Color.WHITE);
        styleTile(view.findViewById(R.id.dashboard_browse), button, polar, ink, accent);
        styleTile(view.findViewById(R.id.dashboard_manager), button, polar, ink, accent);
    }

    private static void styleTile(ViewGroup tile, int background, boolean polar, int ink, int accent) {
        tile.setBackgroundResource(background);
        ((ImageView) tile.getChildAt(0)).setImageTintList(ColorStateList.valueOf(polar ? ink : accent));
        ViewGroup copy = (ViewGroup) tile.getChildAt(1);
        ((TextView) copy.getChildAt(0)).setTextColor(polar ? ink : TITLE);
        ((TextView) copy.getChildAt(1)).setTextColor(polar ? ink : CAPTION);
    }

    private static void setColor(View view, int id, int color) {
        ((TextView) view.findViewById(id)).setTextColor(color);
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
