package com.saedarm.peelout;

import java.util.ArrayList;
import java.util.Random;

/**
 * A closed loop road built from the control points in Data.TRACKS.
 * Catmull-Rom spline, resampled every STEP units. Forward = (tx,tz), right = (-tz, tx).
 * Plain Java (no gdx) so Sim can use it.
 */
public final class Track {
    public static final float STEP = 2f;
    public static final float OFFROAD = 7f;   // grass/mud band past the road edge before the wall

    public final Data.TrackDef def;
    public final int n;
    public final float[] x, z, tx, tz, curve;
    public final float length, width, wallLat;
    public final float offroadMul;           // top-speed multiplier off the road

    public static final class Box { public float x, z, respawn; public final float s, lat; Box(float s, float lat){this.s=s;this.lat=lat;} }
    public static final class Pad { public final float s, lat, len, halfW; Pad(float s, float lat, float len, float halfW){this.s=s;this.lat=lat;this.len=len;this.halfW=halfW;} }
    public static final class Decor { public final float x, z, rot, scale; public final int kind; Decor(float x,float z,float rot,float scale,int kind){this.x=x;this.z=z;this.rot=rot;this.scale=scale;this.kind=kind;} }

    public final ArrayList<Box> boxes = new ArrayList<>();
    public final ArrayList<Pad> boostPads = new ArrayList<>();
    public final ArrayList<Pad> mudPits = new ArrayList<>();
    public final ArrayList<Decor> decor = new ArrayList<>();
    public final ArrayList<Pad> ramps = new ArrayList<>();
    public final ArrayList<Obstacle> obstacles = new ArrayList<>();
    /** Vine Valley: monkeys in the canopy drop coconuts on the road. */
    public boolean coconutDrops;

    public static final int OB_FLYTRAP = 0, OB_BOULDER = 1, OB_GEYSER = 2, OB_RIVER = 3, OB_LOG = 4, OB_STAMPEDE = 5, OB_WAVE = 6;
    public static final float RAMP_LEN = 7f, RAMP_H = 1.7f;
    /** A fixed obstacle. Its state is a pure function of race time, so every client agrees. */
    public static final class Obstacle {
        public final int type; public final float s, lat, period, offset, len; public final int side;
        public float x, z; public int lastStage = -1;
        Obstacle(int type, float s, float lat, float period, float offset, float len, int side) {
            this.type = type; this.s = s; this.lat = lat; this.period = period; this.offset = offset; this.len = len; this.side = side;
        }
    }

    public Track(Data.TrackDef def) {
        this.def = def;
        this.width = def.width;
        this.wallLat = def.width + OFFROAD;
        int cp = def.pts.length / 2;
        // dense spline
        int per = 40;
        float[] dx = new float[cp * per], dz = new float[cp * per];
        for (int i = 0; i < cp; i++) {
            float x0 = px(def, i - 1), z0 = pz(def, i - 1), x1 = px(def, i), z1 = pz(def, i);
            float x2 = px(def, i + 1), z2 = pz(def, i + 1), x3 = px(def, i + 2), z3 = pz(def, i + 2);
            for (int j = 0; j < per; j++) {
                float t = j / (float) per, t2 = t * t, t3 = t2 * t;
                dx[i * per + j] = 0.5f * (2 * x1 + (-x0 + x2) * t + (2 * x0 - 5 * x1 + 4 * x2 - x3) * t2 + (-x0 + 3 * x1 - 3 * x2 + x3) * t3);
                dz[i * per + j] = 0.5f * (2 * z1 + (-z0 + z2) * t + (2 * z0 - 5 * z1 + 4 * z2 - z3) * t2 + (-z0 + 3 * z1 - 3 * z2 + z3) * t3);
            }
        }
        int m = dx.length;
        float[] cum = new float[m + 1];
        for (int i = 0; i < m; i++) {
            int j = (i + 1) % m;
            cum[i + 1] = cum[i] + (float) Math.hypot(dx[j] - dx[i], dz[j] - dz[i]);
        }
        float total = cum[m];
        n = Math.max(16, Math.round(total / STEP));
        float step = total / n;
        length = total;
        x = new float[n]; z = new float[n]; tx = new float[n]; tz = new float[n]; curve = new float[n];
        int k = 0;
        for (int i = 0; i < n; i++) {
            float s = i * step;
            while (k < m - 1 && cum[k + 1] < s) k++;
            float seg = cum[k + 1] - cum[k];
            float f = seg <= 0 ? 0 : (s - cum[k]) / seg;
            int j = (k + 1) % m;
            x[i] = dx[k] + (dx[j] - dx[k]) * f;
            z[i] = dz[k] + (dz[j] - dz[k]) * f;
        }
        for (int i = 0; i < n; i++) {
            int a = (i + n - 1) % n, b = (i + 1) % n;
            float ddx = x[b] - x[a], ddz = z[b] - z[a];
            float len = (float) Math.hypot(ddx, ddz);
            tx[i] = ddx / len; tz[i] = ddz / len;
        }
        for (int i = 0; i < n; i++) {
            int b = (i + 1) % n;
            float h0 = (float) Math.atan2(tz[i], tx[i]), h1 = (float) Math.atan2(tz[b], tx[b]);
            curve[i] = wrap(h1 - h0);
        }
        switch (def.theme) {
            case Data.THEME_MARSH: offroadMul = 0.40f; break;
            case Data.THEME_VOLCANO: offroadMul = 0.45f; break;
            case Data.THEME_BEACH: offroadMul = 0.55f; break;
            case Data.THEME_CANOPY: offroadMul = 0.5f; break;
            default: offroadMul = 0.5f;
        }
        placeFeatures();
    }

    private static float px(Data.TrackDef d, int i) { int c = d.pts.length / 2; i = ((i % c) + c) % c; return d.pts[i * 2]; }
    private static float pz(Data.TrackDef d, int i) { int c = d.pts.length / 2; i = ((i % c) + c) % c; return d.pts[i * 2 + 1]; }

    public static float wrap(float a) {
        while (a > Math.PI) a -= (float) (Math.PI * 2);
        while (a < -Math.PI) a += (float) (Math.PI * 2);
        return a;
    }

    public float step() { return length / n; }
    public int wrapIdx(int i) { return ((i % n) + n) % n; }
    public float rx(int i) { return -tz[i]; }
    public float rz(int i) { return tx[i]; }
    /** World position at distance s along the loop, lateral offset lat (right positive). */
    public float posX(float s, float lat) { int i = idxAt(s); return x[i] + rx(i) * lat; }
    public float posZ(float s, float lat) { int i = idxAt(s); return z[i] + rz(i) * lat; }
    public int idxAt(float s) { return wrapIdx((int) Math.floor(s / step())); }

    /** Nearest sample index, searching near hint first. */
    public int nearest(float px, float pz, int hint) {
        int best = -1; float bd = Float.MAX_VALUE;
        if (hint >= 0) {
            for (int d = -30; d <= 30; d++) {
                int i = wrapIdx(hint + d);
                float ex = x[i] - px, ez = z[i] - pz, dd = ex * ex + ez * ez;
                if (dd < bd) { bd = dd; best = i; }
            }
            if (bd < (wallLat + 6) * (wallLat + 6)) return best;
        }
        for (int i = 0; i < n; i++) {
            float ex = x[i] - px, ez = z[i] - pz, dd = ex * ex + ez * ez;
            if (dd < bd) { bd = dd; best = i; }
        }
        return best;
    }
    /** Lateral offset (right positive) of a point relative to sample i. */
    public float lateral(int i, float px, float pz) { return (px - x[i]) * rx(i) + (pz - z[i]) * rz(i); }
    /** Distance along loop of a point given its nearest sample. */
    public float along(int i, float px, float pz) {
        float s = i * step() + (px - x[i]) * tx[i] + (pz - z[i]) * tz[i];
        if (s < 0) s += length; if (s >= length) s -= length;
        return s;
    }
    /** Sum of heading change over the next `dist` units after s. */
    public float curveAhead(int i, float dist) {
        int cnt = (int) (dist / step()); float sum = 0;
        for (int k = 0; k < cnt; k++) sum += curve[wrapIdx(i + k)];
        return sum;
    }

    // ------------------------------------------------------------------ features
    private void placeFeatures() {
        Random r = new Random(def.name.hashCode());
        // item box rows: 3 per lap, at straight-ish spots
        float[] rowsAt = {0.18f, 0.5f, 0.78f};
        for (float f : rowsAt) {
            float s = findStraight(f * length, 40);
            for (int b = -2; b <= 2; b++) {
                Box bx = new Box(s, b * width * 0.35f);
                bx.x = posX(s, bx.lat); bx.z = posZ(s, bx.lat);
                boxes.add(bx);
            }
        }
        // boost pads
        int pads = def.theme == Data.THEME_CANOPY ? 5 : 3;
        for (int p = 0; p < pads; p++) {
            float s = findStraight(((p + 0.35f) / pads) * length + 20, 30);
            float lat = (r.nextFloat() * 2 - 1) * width * 0.45f;
            boostPads.add(new Pad(s, lat, 6, 2.4f));
        }
        // mud pits (on-road)
        int muds = def.theme == Data.THEME_MARSH ? 6 : def.theme == Data.THEME_JUNGLE || def.theme == Data.THEME_CANOPY ? 1 : 2;
        for (int p = 0; p < muds; p++) {
            float s = ((p + 0.65f) / muds) * length;
            if (s < 40) s += 40;
            float lat = (r.nextBoolean() ? 1 : -1) * width * (0.25f + r.nextFloat() * 0.4f);
            mudPits.add(new Pad(s, lat, 7 + r.nextFloat() * 5, 3f + r.nextFloat() * 1.5f));
        }
        placeRampsAndObstacles(r);
        // scenery: walk the loop on both sides, keep clear of every part of the road
        float clear = wallLat + 2.5f;
        for (int i = 0; i < n; i += 2) {
            for (int side = -1; side <= 1; side += 2) {
                if (r.nextFloat() > 0.55f) continue;
                float off = clear + r.nextFloat() * 22;
                float ex = x[i] + rx(i) * side * off + (r.nextFloat() - 0.5f) * 3;
                float ez = z[i] + rz(i) * side * off + (r.nextFloat() - 0.5f) * 3;
                if (distToRoad(ex, ez) < clear) continue;
                int kind = pickDecor(r, off < clear + 6);
                decor.add(new Decor(ex, ez, r.nextFloat() * 360, 0.8f + r.nextFloat() * 0.7f, kind));
            }
        }
        // a few big set pieces further out
        for (int t = 0; t < 14; t++) {
            int i = r.nextInt(n);
            int side = r.nextBoolean() ? 1 : -1;
            float off = clear + 30 + r.nextFloat() * 40;
            float ex = x[i] + rx(i) * side * off, ez = z[i] + rz(i) * side * off;
            if (distToRoad(ex, ez) < clear + 10) continue;
            decor.add(new Decor(ex, ez, r.nextFloat() * 360, 1.6f + r.nextFloat(), DECOR_BIG));
        }
    }

    // ------------------------------------------------------------------ ramps + obstacles
    private final ArrayList<float[]> used = new ArrayList<>();
    private boolean free(float s, float len) {
        for (float[] u : used) {
            float d = s - u[0]; if (d < -length / 2) d += length; if (d > length / 2) d -= length;
            if (d > -u[1] - 14 && d < len + 14) return false;
        }
        return true;
    }
    private void use(float s, float len) { used.add(new float[]{s, len}); }
    private float spot(Random r, float from, float len, boolean straight) {
        for (int tries = 0; tries < 60; tries++) {
            float s = (from + r.nextFloat() * length * (tries < 20 ? 0.25f : 1f)) % length;
            if (s < 30 || s > length - 30) continue;
            if (straight && Math.abs(curveAhead(idxAt(s - 10), len + 30)) > 0.35f) continue;
            if (free(s, len)) { use(s, len); return s; }
        }
        return -1;
    }
    private void obstacle(int type, float s, float lat, float period, float offset, float len, int side) {
        Obstacle o = new Obstacle(type, s, lat, period, offset, len, side);
        o.x = posX(s, lat); o.z = posZ(s, lat);
        obstacles.add(o);
    }

    private void placeRampsAndObstacles(Random r) {
        for (Box b : boxes) use(b.s - 4, 8);
        for (Pad p : boostPads) use(p.s, p.len);
        for (Pad p : mudPits) use(p.s, p.len);
        int theme = def.theme;
        // themed obstacles first (rivers bring their own ramp)
        switch (theme) {
            case Data.THEME_JUNGLE: coconutDrops = true; break;
            case Data.THEME_MARSH:
                for (int i = 0; i < 8; i++) { float s = spot(r, i * length / 8f, 4, false); if (s >= 0) obstacle(OB_FLYTRAP, s + 2, (r.nextBoolean() ? 1 : -1) * width * (0.15f + r.nextFloat() * 0.5f), 3.4f, r.nextFloat() * 3.4f, 4, 0); }
                break;
            case Data.THEME_TEMPLE:
                for (int i = 0; i < 3; i++) { float s = spot(r, (0.1f + i * 0.33f) * length, 6, true); if (s >= 0) obstacle(OB_BOULDER, s + 3, 0, 6.5f, i * 2.1f, 6, 0); }
                break;
            case Data.THEME_VOLCANO:
                for (int i = 0; i < 7; i++) { float s = spot(r, i * length / 7f, 4, false); if (s >= 0) obstacle(OB_GEYSER, s + 2, (r.nextFloat() * 2 - 1) * width * 0.6f, 4.5f, r.nextFloat() * 4.5f, 4, 0); }
                break;
            case Data.THEME_WATERFALL:
                for (int i = 0; i < 2; i++) {
                    float s = spot(r, (0.3f + i * 0.45f) * length, RAMP_LEN + 3 + 14, true);
                    if (s < 0) continue;
                    ramps.add(new Pad(s, 0, RAMP_LEN, width));
                    obstacle(OB_RIVER, s + RAMP_LEN + 3, 0, 1, 0, 14, i % 2 == 0 ? 1 : -1);
                }
                break;
            case Data.THEME_CANOPY:
                for (int i = 0; i < 3; i++) { float s = spot(r, (0.15f + i * 0.3f) * length, 4, true); if (s >= 0) obstacle(OB_LOG, s + 2, 0, 3.2f, i * 1.1f, 4, 0); }
                break;
            case Data.THEME_BONES:
                for (int i = 0; i < 2; i++) { float s = spot(r, (0.25f + i * 0.45f) * length, 10, true); if (s >= 0) obstacle(OB_STAMPEDE, s + 5, 0, 8f, i * 4f, 10, r.nextBoolean() ? 1 : -1); }
                break;
            case Data.THEME_BEACH:
                for (int i = 0; i < 2; i++) { float s = spot(r, (0.2f + i * 0.5f) * length, 16, true); if (s >= 0) obstacle(OB_WAVE, s, 0, 7f, i * 3.5f, 16, r.nextBoolean() ? 1 : -1); }
                break;
        }
        // jump ramps: two per track (Canopy gets three), on straights
        int want = theme == Data.THEME_CANOPY ? 3 : 2;
        for (int i = 0; i < want; i++) {
            float s = spot(r, (0.4f + i * 0.31f) * length, RAMP_LEN + 25, true);
            if (s < 0) continue;
            float lat = (r.nextFloat() * 2 - 1) * width * 0.3f;
            ramps.add(new Pad(s, lat, RAMP_LEN, width * 0.55f));
        }
    }

    public static final int DECOR_PALM = 0, DECOR_BUSH = 1, DECOR_ROCK = 2, DECOR_FLOWER = 3, DECOR_PILLAR = 4,
            DECOR_BONE = 5, DECOR_REED = 6, DECOR_LAVAROCK = 7, DECOR_BIG = 8, DECOR_MUSHROOM = 9;

    private int pickDecor(Random r, boolean near) {
        float f = r.nextFloat();
        switch (def.theme) {
            case Data.THEME_MARSH: return f < 0.35 ? DECOR_REED : f < 0.6 ? DECOR_BUSH : f < 0.8 ? DECOR_MUSHROOM : DECOR_PALM;
            case Data.THEME_TEMPLE: return f < 0.3 ? DECOR_PILLAR : f < 0.6 ? DECOR_PALM : f < 0.8 ? DECOR_BUSH : DECOR_ROCK;
            case Data.THEME_VOLCANO: return f < 0.5 ? DECOR_LAVAROCK : f < 0.8 ? DECOR_ROCK : DECOR_BONE;
            case Data.THEME_BONES: return f < 0.35 ? DECOR_BONE : f < 0.7 ? DECOR_ROCK : f < 0.85 ? DECOR_PALM : DECOR_BUSH;
            case Data.THEME_BEACH: return f < 0.5 ? DECOR_PALM : f < 0.7 ? DECOR_ROCK : DECOR_FLOWER;
            case Data.THEME_CANOPY: return f < 0.4 ? DECOR_BUSH : f < 0.65 ? DECOR_FLOWER : f < 0.85 ? DECOR_MUSHROOM : DECOR_PALM;
            default: return near && f < 0.3 ? DECOR_FLOWER : f < 0.55 ? DECOR_PALM : f < 0.8 ? DECOR_BUSH : f < 0.9 ? DECOR_MUSHROOM : DECOR_ROCK;
        }
    }

    public float distToRoad(float px, float pz) {
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float ex = x[i] - px, ez = z[i] - pz, dd = ex * ex + ez * ez;
            if (dd < bd) bd = dd;
        }
        return (float) Math.sqrt(bd);
    }

    private float findStraight(float s, float window) {
        float best = s, bc = Float.MAX_VALUE;
        for (float d = -window; d <= window; d += STEP) {
            float ss = ((s + d) % length + length) % length;
            float c = Math.abs(curveAhead(idxAt(ss), 16)) + Math.abs(curveAhead(idxAt(ss - 10), 10));
            if (c < bc) { bc = c; best = ss; }
        }
        return best;
    }

    /** Smallest distance between two parts of the centerline that are more than `skip` apart along the loop. */
    public float selfClearance(float skip) {
        float best = Float.MAX_VALUE; int sk = (int) (skip / step());
        for (int i = 0; i < n; i += 2) for (int j = i + sk; j < n; j += 2) {
            int d = Math.min(j - i, n - (j - i)); if (d < sk) continue;
            float ex = x[i] - x[j], ez = z[i] - z[j];
            best = Math.min(best, (float) Math.sqrt(ex * ex + ez * ez));
        }
        return best;
    }
}
