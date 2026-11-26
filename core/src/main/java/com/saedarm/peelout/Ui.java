package com.saedarm.peelout;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/**
 * Immediate-mode UI on a 1280x720 extend viewport. Shapes and text are queued and drawn in
 * flush() (all shapes, then all text), so call flush() between layers that overlap.
 */
public final class Ui implements Disposable {
    public final ExtendViewport vp = new ExtendViewport(1280, 720);
    public final SpriteBatch sb = new SpriteBatch();
    public final ShapeRenderer sr = new ShapeRenderer();
    public BitmapFont small, mid, big, huge, giant;
    private final GlyphLayout gl = new GlyphLayout();
    private final Vector2 v = new Vector2();

    // taps this frame (UI coords) and held pointers
    public final Array<Vector2> taps = new Array<>();
    public final float[] ptrX = new float[10], ptrY = new float[10];
    public final boolean[] ptrDown = new boolean[10];
    public final float[] ptrStartX = new float[10], ptrStartY = new float[10];

    private interface Cmd { void run(); }
    private final Array<Cmd> shapes = new Array<>(), texts = new Array<>();

    public Ui() { buildFonts(); }

    public void buildFonts() {
        if (small != null) { small.dispose(); mid.dispose(); big.dispose(); huge.dispose(); giant.dispose(); }
        float scale = Math.max(0.6f, Math.min(3f, Gdx.graphics.getHeight() / 720f));
        FreeTypeFontGenerator gen = new FreeTypeFontGenerator(Gdx.files.internal("fonts/LilitaOne.ttf"));
        small = font(gen, 24, scale, 2, null); mid = font(gen, 34, scale, 2.5f, null); big = font(gen, 52, scale, 3.5f, null); huge = font(gen, 88, scale, 5, null);
        giant = font(gen, 140, scale, 8, "PELOUT0123456789?! ");
        gen.dispose();
    }
    private BitmapFont font(FreeTypeFontGenerator gen, int size, float scale, float border, String chars) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        if (chars != null) p.characters = chars;
        p.size = Math.round(size * scale);
        if (p.size > 120) p.packer = new com.badlogic.gdx.graphics.g2d.PixmapPacker(2048, 2048, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888, 2, false);
        p.borderWidth = border * scale; p.borderColor = new Color(0.1f, 0.06f, 0.15f, 1);
        p.shadowOffsetY = Math.round(3 * scale); p.shadowColor = new Color(0, 0, 0, 0.45f);
        p.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear; p.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
        BitmapFont f = gen.generateFont(p);
        f.getData().setScale(1f / scale);
        f.setUseIntegerPositions(false);
        return f;
    }

    public float w() { return vp.getWorldWidth(); }
    public float h() { return vp.getWorldHeight(); }

    public void resize(int w, int h) { vp.update(w, h, true); }

    public Vector2 toUi(int sx, int sy) { return vp.unproject(v.set(sx, sy)); }

    /** Poll pointer positions; call once per frame. */
    public void poll() {
        for (int i = 0; i < 10; i++) {
            boolean down = Gdx.input.isTouched(i);
            if (down) {
                Vector2 p = toUi(Gdx.input.getX(i), Gdx.input.getY(i));
                if (!ptrDown[i]) { ptrStartX[i] = p.x; ptrStartY[i] = p.y; }
                ptrX[i] = p.x; ptrY[i] = p.y;
            }
            ptrDown[i] = down;
        }
    }
    public void addTap(int sx, int sy) { Vector2 p = toUi(sx, sy); taps.add(new Vector2(p.x, p.y)); }

    public boolean tapped(float x, float y, float w, float h) {
        for (Vector2 t : taps) if (t.x >= x && t.x <= x + w && t.y >= y && t.y <= y + h) { taps.removeValue(t, true); return true; }
        return false;
    }
    public boolean held(float x, float y, float w, float h) {
        for (int i = 0; i < 10; i++) if (ptrDown[i] && ptrX[i] >= x && ptrX[i] <= x + w && ptrY[i] >= y && ptrY[i] <= y + h) return true;
        return false;
    }

    // ------------------------------------------------------------------ drawing
    public void rrect(float x, float y, float w, float h, float r, Color c) {
        final float fx = x, fy = y, fw = w, fh = h, fr = Math.min(r, Math.min(w, h) / 2); final Color cc = new Color(c);
        shapes.add(() -> {
            sr.setColor(cc);
            sr.rect(fx + fr, fy, fw - 2 * fr, fh);
            sr.rect(fx, fy + fr, fr, fh - 2 * fr); sr.rect(fx + fw - fr, fy + fr, fr, fh - 2 * fr);
            int seg = 12;
            sr.arc(fx + fr, fy + fr, fr, 180, 90, seg); sr.arc(fx + fw - fr, fy + fr, fr, 270, 90, seg);
            sr.arc(fx + fw - fr, fy + fh - fr, fr, 0, 90, seg); sr.arc(fx + fr, fy + fh - fr, fr, 90, 90, seg);
        });
    }
    public void rect(float x, float y, float w, float h, Color c) { final Color cc = new Color(c); shapes.add(() -> { sr.setColor(cc); sr.rect(x, y, w, h); }); }
    public void rectRot(float cx, float cy, float w, float h, float deg, Color c) { final Color cc = new Color(c); shapes.add(() -> { sr.setColor(cc); sr.rect(cx - w / 2, cy - h / 2, w / 2, h / 2, w, h, 1, 1, deg); }); }
    public void circle(float x, float y, float r, Color c) { final Color cc = new Color(c); shapes.add(() -> { sr.setColor(cc); sr.circle(x, y, r, 24); }); }
    public void ellipse(float cx, float cy, float w, float h, float deg, Color c) { final Color cc = new Color(c); shapes.add(() -> { sr.setColor(cc); sr.ellipse(cx - w / 2, cy - h / 2, w, h, deg, 20); }); }
    public void tri(float x1, float y1, float x2, float y2, float x3, float y3, Color c) { final Color cc = new Color(c); shapes.add(() -> { sr.setColor(cc); sr.triangle(x1, y1, x2, y2, x3, y3); }); }
    public void line(float x1, float y1, float x2, float y2, float w, Color c) { final Color cc = new Color(c); shapes.add(() -> { sr.setColor(cc); sr.rectLine(x1, y1, x2, y2, w); }); }

    public void text(BitmapFont f, String s, float x, float y, Color c, int align) { text(f, s, x, y, c, align, 0, 1); }
    public void text(BitmapFont f, String s, float x, float y, Color c, int align, float wrapW, float scale) {
        final Color cc = new Color(c);
        texts.add(() -> {
            float old = f.getData().scaleX;
            if (scale != 1) f.getData().setScale(old * scale);
            f.setColor(cc);
            if (wrapW > 0) { gl.setText(f, s, cc, wrapW, align, true); f.draw(sb, gl, align == Align.center ? x - wrapW / 2 : align == Align.right ? x - wrapW : x, y); }
            else { gl.setText(f, s); float dx = align == Align.center ? -gl.width / 2 : align == Align.right ? -gl.width : 0; f.draw(sb, s, x + dx, y); }
            if (scale != 1) f.getData().setScale(old);
        });
    }
    public float textWidth(BitmapFont f, String s) { gl.setText(f, s); return gl.width; }

    public void flush() {
        vp.apply();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        if (shapes.size > 0) {
            sr.setProjectionMatrix(vp.getCamera().combined);
            sr.begin(ShapeRenderer.ShapeType.Filled);
            for (Cmd c : shapes) c.run();
            sr.end();
            shapes.clear();
        }
        if (texts.size > 0) {
            sb.setProjectionMatrix(vp.getCamera().combined);
            sb.begin();
            for (Cmd c : texts) c.run();
            sb.end();
            texts.clear();
        }
    }

    // ------------------------------------------------------------------ widgets
    public static final Color WHITE = new Color(1, 1, 1, 1), SHADOW = new Color(0, 0, 0, 0.35f), DARK = new Color(0.12f, 0.08f, 0.18f, 0.82f);
    public static Color rgb(int rgb) { return new Color(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, 1); }

    /** Chunky cartoon button. Returns true when tapped this frame. */
    public boolean button(float x, float y, float w, float h, String label, Color color, BitmapFont f) {
        boolean down = held(x, y, w, h);
        float off = down ? 3 : 0;
        rrect(x + 4, y - 6, w, h, 22, SHADOW);
        rrect(x, y - off, w, h, 22, color.cpy().mul(0.75f, 0.75f, 0.75f, 1));
        rrect(x, y + 6 - off, w, h - 6, 22, color);
        rrect(x + 12, y + h - 22 - off, w - 24, 10, 5, new Color(1, 1, 1, 0.25f));
        if (label != null) text(f, label, x + w / 2, y + h / 2 + f.getCapHeight() / 2 + 3 - off, WHITE, Align.center);
        return tapped(x, y, w, h);
    }
    public boolean button(float x, float y, float w, float h, String label, Color color) { return button(x, y, w, h, label, color, mid); }

    public void panel(float x, float y, float w, float h) {
        rrect(x + 5, y - 7, w, h, 26, SHADOW);
        rrect(x, y, w, h, 26, DARK);
    }

    /** Stat bar 0..10. */
    public void bar(float x, float y, float w, String label, float value, Color c) {
        text(small, label, x, y + 22, WHITE, Align.left);
        float bx = x + 150, bw = w - 150;
        rrect(bx, y, bw, 22, 11, new Color(0, 0, 0, 0.5f));
        float f = MathUtils.clamp(value / 10f, 0.04f, 1);
        rrect(bx, y, bw * f, 22, 11, c);
    }

    @Override public void dispose() { sb.dispose(); sr.dispose(); small.dispose(); mid.dispose(); big.dispose(); huge.dispose(); giant.dispose(); }
}
