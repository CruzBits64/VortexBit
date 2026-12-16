package git.artdeell.mojo.fragments.dashboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LightingColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import git.artdeell.mojo.R;

public class DashboardSkinView extends View {
    private static final float PITCH_SIN = 0.20f;
    private static final float PITCH_COS = 0.98f;
    private static final int[] SHADE = {0xffffff, 0xd4d4d4, 0xffffff, 0xd4d4d4, 0xffffff, 0xa0a0a0};
    private final List<Face> faces = new ArrayList<>(72);
    private final List<Face> visible = new ArrayList<>(36);
    private final Paint paint = new Paint();
    private final Matrix matrix = new Matrix();
    private final Bitmap defaultSkin;
    private Bitmap renderedSkin;
    private boolean renderedSlim;
    private float angle = 22;
    private float previousX;
    private int pointerId = -1;
    private boolean interactive = true;

    public DashboardSkinView(Context context, AttributeSet attrs) {
        super(context, attrs);
        defaultSkin = BitmapFactory.decodeResource(getResources(), R.drawable.dashboard_default_skin);
        // Keep Minecraft's low-resolution skin texture crisp when the 3D model is scaled.
        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);
        paint.setDither(false);
        setSkin(null, false);
    }

    public void setSkin(Bitmap texture, boolean slim) {
        if (texture == null) texture = defaultSkin;
        if (renderedSkin == texture && renderedSlim == slim) return;
        renderedSkin = texture;
        renderedSlim = slim;
        boolean modern = texture.getHeight() == 64;
        int arm = modern && slim ? 3 : 4;
        faces.clear();
        addBox(texture, -4, -16, -4, 8, 8, 8, 0, 0, 0, false);
        addBox(texture, -4, -8, -2, 8, 12, 4, 16, 16, 0, false);
        addBox(texture, -4 - arm, -8, -2, arm, 12, 4, 40, 16, 0, false);
        addBox(texture, 4, -8, -2, arm, 12, 4, modern ? 32 : 40, modern ? 48 : 16, 0, !modern);
        addBox(texture, -4, 4, -2, 4, 12, 4, 0, 16, 0, false);
        addBox(texture, 0, 4, -2, 4, 12, 4, modern ? 16 : 0, modern ? 48 : 16, 0, !modern);
        addBox(texture, -4, -16, -4, 8, 8, 8, 32, 0, 0.45f, false);
        if (modern) {
            addBox(texture, -4, -8, -2, 8, 12, 4, 16, 32, 0.24f, false);
            addBox(texture, -4 - arm, -8, -2, arm, 12, 4, 40, 32, 0.24f, false);
            addBox(texture, 4, -8, -2, arm, 12, 4, 48, 48, 0.24f, false);
            addBox(texture, -4, 4, -2, 4, 12, 4, 0, 32, 0.24f, false);
            addBox(texture, 0, 4, -2, 4, 12, 4, 0, 48, 0.24f, false);
        }
        invalidate();
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
    }

    public void rotate(float degrees) {
        angle = (angle + degrees) % 360;
        invalidate();
    }

    private void addBox(Bitmap skin, int x, int y, int z, int w, int h, int d,
                        int u, int v, float padding, boolean mirror) {
        float l = x - padding, r = x + w + padding;
        float t = y - padding, b = y + h + padding;
        float n = z - padding, f = z + d + padding;
        addFace(skin, u + d, v + d, w, h, 0, mirror, l,t,f, r,t,f, r,b,f, l,b,f);
        addFace(skin, mirror ? u : u + d + w, v + d, d, h, 1, mirror, r,t,f, r,t,n, r,b,n, r,b,f);
        addFace(skin, u + d + w + d, v + d, w, h, 2, mirror, r,t,n, l,t,n, l,b,n, r,b,n);
        addFace(skin, mirror ? u + d + w : u, v + d, d, h, 3, mirror, l,t,n, l,t,f, l,b,f, l,b,n);
        addFace(skin, u + d, v, w, d, 4, mirror, l,t,n, r,t,n, r,t,f, l,t,f);
        addFace(skin, u + d + w, v, w, d, 5, !mirror, l,b,f, r,b,f, r,b,n, l,b,n);
    }

    private void addFace(Bitmap skin, int u, int v, int w, int h,
                         int side, boolean mirror, float... points) {
        Bitmap tile = Bitmap.createBitmap(skin, u, v, w, h);
        faces.add(new Face(tile, points, mirror, SHADE[side]));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float scale = Math.min(getWidth() / 19f, getHeight() / 36f);
        if (scale <= 0) return;
        float sin = (float) Math.sin(Math.toRadians(angle));
        float cos = (float) Math.cos(Math.toRadians(angle));
        visible.clear();
        for (Face face : faces) {
            float[] xy = face.projected;
            face.depth = 0;
            for (int i = 0; i < 4; i++) {
                float x = face.points[i * 3], y = face.points[i * 3 + 1], z = face.points[i * 3 + 2];
                float zRotated = z * cos - x * sin;
                xy[2 * i] = getWidth() * 0.5f + scale * (x * cos + z * sin);
                xy[2 * i + 1] = getHeight() * 0.5f + scale * (y * PITCH_COS + zRotated * PITCH_SIN);
                face.depth += zRotated * PITCH_COS - y * PITCH_SIN;
            }
            float area = (xy[2] - xy[0]) * (xy[5] - xy[1]) - (xy[3] - xy[1]) * (xy[4] - xy[0]);
            if (area > 0.01f) visible.add(face);
        }
        Collections.sort(visible, (a, b) -> Float.compare(a.depth, b.depth));
        for (Face face : visible) {
            if (matrix.setPolyToPoly(face.source, 0, face.projected, 0, 3)) {
                paint.setColorFilter(face.light);
                canvas.drawBitmap(face.texture, matrix, paint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactive) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointerId = event.getPointerId(0);
                previousX = event.getX();
                return true;
            case MotionEvent.ACTION_MOVE:
                int index = event.findPointerIndex(pointerId);
                if (index >= 0) {
                    float x = event.getX(index);
                    rotate(360 * (x - previousX) / Math.max(1, getWidth()));
                    previousX = x;
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) == pointerId) {
                    int other = event.getActionIndex() == 0 ? 1 : 0;
                    pointerId = event.getPointerId(other);
                    previousX = event.getX(other);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pointerId = -1;
                return true;
            default:
                return true;
        }
    }

    private static class Face {
        final Bitmap texture;
        final float[] points;
        final float[] projected = new float[8];
        final float[] source;
        final LightingColorFilter light;
        float depth;

        Face(Bitmap texture, float[] points, boolean mirror, int shade) {
            this.texture = texture;
            this.points = points;
            float w = texture.getWidth(), h = texture.getHeight();
            source = mirror ? new float[]{w, 0, 0, 0, 0, h} : new float[]{0, 0, w, 0, w, h};
            light = new LightingColorFilter(shade, 0);
        }
    }
}
