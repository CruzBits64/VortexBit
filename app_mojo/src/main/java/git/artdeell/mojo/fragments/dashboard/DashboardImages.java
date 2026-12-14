package git.artdeell.mojo.fragments.dashboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Base64;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;

import git.artdeell.mojo.authenticator.accounts.Account;

public final class DashboardImages {
    static final int MAX_SKIN_BYTES = 256 * 1024;
    private static final int MAX_WALLPAPER_EDGE = 2048;

    private DashboardImages() {}

    private static AtomicFile file(Context context, boolean skin) {
        return new AtomicFile(new File(context.getFilesDir(), skin ? "dashboard_skin.png" : "dashboard_wallpaper.jpg"));
    }

    public static synchronized Bitmap load(Context context, boolean skin) {
        try (InputStream input = file(context, skin).openRead()) {
            return BitmapFactory.decodeStream(input);
        } catch (IOException ignored) {
            return null;
        }
    }

    public static synchronized void reset(Context context, boolean skin) {
        file(context, skin).delete();
    }

    public static Bitmap loadAccountSkin(Account account) {
        if (account != null && account.isLocal()) return decodeStoredSkin(account.launcherSkinPng);
        if (account == null || account.authType.skinUrl == null || !account.username.matches("[a-zA-Z0-9_]{1,32}")) {
            return null;
        }
        try {
            URLConnection connection = new URL(String.format(account.authType.skinUrl, account.username)).openConnection();
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            try (InputStream input = connection.getInputStream()) {
                return decodeSkin(input);
            }
        } catch (IOException ignored) {
            return null;
        }
    }

    public static Bitmap readSkin(Context context, Uri uri) throws IOException {
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            return decodeSkin(input);
        }
    }

    public static String encodeSkin(Bitmap bitmap) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes)) throw new IOException("Skin encoding failed");
        return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
    }

    public static Bitmap decodeStoredSkin(String value) {
        if (value == null || value.isEmpty() || value.length() > 4 * ((MAX_SKIN_BYTES + 2) / 3)) return null;
        try {
            return decodeSkin(new ByteArrayInputStream(Base64.decode(value, Base64.DEFAULT)));
        } catch (IOException | IllegalArgumentException ignored) {
            return null;
        }
    }

    public static Bitmap readWallpaper(Context context, Uri uri) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) throw new IOException("Invalid image");
        options.inSampleSize = 1;
        int edge = Math.max(options.outWidth, options.outHeight);
        while (edge / options.inSampleSize > MAX_WALLPAPER_EDGE) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null) throw new IOException("Invalid image");
            return bitmap;
        }
    }

    public static void saveWallpaper(Context context, Bitmap bitmap) throws IOException {
        save(context, false, bitmap);
    }

    static Bitmap loadLauncherSkin(Context context, Account account) {
        if (account != null && account.isLocal() && account.launcherSkinPng != null) {
            return loadAccountSkin(account);
        }
        Bitmap override = load(context, true);
        return override != null ? override : loadAccountSkin(account);
    }

    static void saveLauncherSkin(Context context, Account account, Bitmap bitmap) throws IOException {
        if (account != null && account.isLocal()) {
            String previous = account.launcherSkinPng;
            account.launcherSkinPng = bitmap == null ? "" : encodeSkin(bitmap);
            try {
                account.save();
            } catch (IOException | RuntimeException e) {
                account.launcherSkinPng = previous;
                throw e;
            }
        } else if (bitmap == null) {
            reset(context, true);
        } else {
            save(context, true, bitmap);
        }
    }

    static Bitmap downloadCatalogSkin(Uri uri) throws IOException {
        URL url = new URL(uri.toString());
        for (int redirects = 0; redirects <= 2; redirects++) {
            if (!SkinStudioDialog.trusted(url.toExternalForm())) return null;
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            try {
                int status = connection.getResponseCode();
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) return null;
                    url = new URL(url, location);
                    continue;
                }
                if (status != HttpURLConnection.HTTP_OK || connection.getContentLength() > MAX_SKIN_BYTES) return null;
                try (InputStream input = connection.getInputStream()) {
                    return decodeSkin(input);
                }
            } finally {
                connection.disconnect();
            }
        }
        return null;
    }

    private static synchronized void save(Context context, boolean skin, Bitmap bitmap) throws IOException {
        AtomicFile file = file(context, skin);
        FileOutputStream output = file.startWrite();
        try {
            if (!bitmap.compress(skin ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 90, output)) {
                throw new IOException("Could not save image");
            }
            file.finishWrite(output);
        } catch (IOException | RuntimeException e) {
            file.failWrite(output);
            throw e;
        }
    }

    private static Bitmap decodeSkin(InputStream input) throws IOException {
        if (input == null) return null;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = input.read(buffer)) != -1) {
            if (output.size() + read > MAX_SKIN_BYTES) return null;
            output.write(buffer, 0, read);
        }
        byte[] bytes = output.toByteArray();
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (!"image/png".equals(bounds.outMimeType) || bounds.outWidth != 64 || (bounds.outHeight != 64 && bounds.outHeight != 32)) {
            return null;
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
    }
}
