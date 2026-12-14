package git.artdeell.mojo.fragments.dashboard;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.InputFilter;
import android.text.InputType;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatEditText;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import git.artdeell.mojo.R;
import git.artdeell.mojo.prefs.LauncherPreferences;

/** Launcher-local address bookmarks; does not connect to servers or change Minecraft's server list. */
public final class ServerBookmarks {
    private static final String PREF_ADDRESSES = "dashboard_server_addresses";
    private static final int MAX_ADDRESS_LENGTH = 255;
    private static final Pattern HOST_AND_PORT = Pattern.compile(
            "(?:[a-zA-Z0-9._-]+|\\[[a-fA-F0-9.]*:[a-fA-F0-9.]*:[a-fA-F0-9:.]*\\])(?::([0-9]{1,5}))?");
    private static final Pattern BARE_IPV6 = Pattern.compile("[a-fA-F0-9.]*:[a-fA-F0-9.]*:[a-fA-F0-9:.]*");

    private ServerBookmarks() {}

    public static void show(Context context) {
        List<String> addresses = load();
        AlertDialog.Builder builder = new AlertDialog.Builder(context).setTitle(R.string.dashboard_servers)
                .setPositiveButton(R.string.dashboard_server_add, (dialog, which) -> showAdd(context))
                .setNegativeButton(android.R.string.cancel, null);
        if (addresses.isEmpty()) builder.setMessage(R.string.dashboard_servers_empty);
        else builder.setItems(addresses.toArray(new String[0]),
                (dialog, which) -> showActions(context, addresses.get(which)));
        builder.show();
    }

    private static void showAdd(Context context) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        FrameLayout container = new FrameLayout(builder.getContext());
        int padding = Math.round(20 * container.getResources().getDisplayMetrics().density);
        container.setPadding(padding, 0, padding, 0);
        EditText input = new AppCompatEditText(builder.getContext());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_ADDRESS_LENGTH)});
        input.setHint(R.string.dashboard_server_address);
        container.addView(input, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = builder.setTitle(R.string.dashboard_server_add).setView(container)
                .setPositiveButton(R.string.global_save, null)
                .setNegativeButton(android.R.string.cancel, (d, which) -> show(context)).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        dialog.show();
        input.requestFocus();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = input.getText().toString().trim();
            if (!isAddress(address)) {
                input.setError(context.getString(R.string.dashboard_server_invalid));
                return;
            }
            List<String> addresses = load();
            for (String saved : addresses) {
                if (saved.equalsIgnoreCase(address)) {
                    input.setError(context.getString(R.string.dashboard_server_duplicate));
                    return;
                }
            }
            addresses.add(address);
            save(addresses);
            dialog.dismiss();
            show(context);
        });
    }

    private static void showActions(Context context, String address) {
        new AlertDialog.Builder(context).setTitle(address)
                .setPositiveButton(R.string.dashboard_server_copy, (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText(context.getText(R.string.dashboard_servers), address));
                        if (Build.VERSION.SDK_INT < 33) {
                            Toast.makeText(context, R.string.dashboard_server_copied, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton(R.string.dashboard_server_remove, (dialog, which) -> {
                    List<String> addresses = load();
                    addresses.remove(address);
                    save(addresses);
                    show(context);
                })
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> show(context)).show();
    }

    private static boolean isAddress(String address) {
        Matcher host = HOST_AND_PORT.matcher(address);
        if (!host.matches()) return BARE_IPV6.matcher(address).matches();
        String port = host.group(1);
        if (port == null) return true;
        int number = Integer.parseInt(port);
        return number > 0 && number <= 65535;
    }

    private static SharedPreferences prefs() {
        return LauncherPreferences.DEFAULT_PREF;
    }

    private static List<String> load() {
        List<String> result = new ArrayList<>();
        try {
            JSONArray addresses = new JSONArray(prefs().getString(PREF_ADDRESSES, "[]"));
            for (int i = 0; i < addresses.length(); i++) {
                String address = addresses.optString(i, "");
                if (!address.isEmpty()) result.add(address);
            }
        } catch (JSONException ignored) {
            // An unreadable list starts empty.
        }
        return result;
    }

    private static void save(List<String> addresses) {
        prefs().edit().putString(PREF_ADDRESSES, new JSONArray(addresses).toString()).apply();
    }
}
