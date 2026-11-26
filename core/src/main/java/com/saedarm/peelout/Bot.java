package com.saedarm.peelout;

import java.util.Random;

/** Fills a kart's Input from the race state. Same Input struct the player uses. */
public final class Bot {
    public final float skill;       // 0..1: steering accuracy, drift use, dodging
    public final float aggression;  // 0..1: how quickly and how often it fires things at you
    private final Random r;
    private float lane, laneT, itemWait = -1, powerWait = -1, wobble;
    private boolean drifting;
    private float rsPlan = Float.NaN;
    private final int difficulty;

    public Bot(float skill, float aggression, int difficulty, long seed) {
        this.skill = clamp01(skill); this.aggression = clamp01(aggression); this.difficulty = difficulty;
        this.r = new Random(seed);
        wobble = r.nextFloat() * 10;
    }

    /** Bot top-speed multiplier. Grows with difficulty AND with how upgraded the player is. */
    public static float speedMul(int difficulty, int playerUpgradeTotal) {
        return 0.885f + 0.045f * difficulty + 0.0078f * playerUpgradeTotal;
    }
    public static Bot make(int difficulty, int upgradeTotal, Random rng) {
        float sk = 0.35f + 0.17f * difficulty + 0.016f * upgradeTotal + rng.nextFloat() * 0.15f;
        float ag = 0.30f + 0.20f * difficulty + 0.014f * upgradeTotal + rng.nextFloat() * 0.1f;
        return new Bot(sk, ag, difficulty, rng.nextLong());
    }

    public void drive(Race race, Race.Kart k, Race.Kart ref, float dt) {
        Track t = race.track;
        Race.Input in = k.in;
        wobble += dt;
        float w = t.width;

        // --- countdown: try for a rocket start
        if (!race.started) {
            if (Float.isNaN(rsPlan)) {
                if (r.nextFloat() < 0.25f + skill * 0.65f) {
                    float centre = (Race.RS_PERFECT_LO + Race.RS_PERFECT_HI) / 2;
                    rsPlan = centre + (r.nextFloat() * 2 - 1) * (0.25f + (1 - skill) * 1.3f);
                } else rsPlan = -99;
            }
            in.steer = 0; in.gas = true; in.brake = false;
            in.drift = race.countdown <= rsPlan;
            return;
        }

        // --- lane choice: wander, chase item boxes, dodge hazards
        laneT -= dt;
        if (laneT <= 0) { lane = (r.nextFloat() * 2 - 1) * w * 0.45f; laneT = 2 + r.nextFloat() * 3; }
        float targetLane = lane;
        // like ramps: aim for one if it's coming up
        for (Track.Pad p : t.ramps) {
            float ds = p.s - k.s; if (ds < 0) ds += t.length;
            if (ds > 3 && ds < 45 && skill > 0.35f) { targetLane = p.lat; break; }
        }
        if (k.item == Data.ITEM_NONE && k.rouletteT <= 0) {
            float bestD = 45;
            for (Track.Box b : t.boxes) {
                if (b.respawn > 0) continue;
                float ds = b.s - k.s; if (ds < 0) ds += t.length;
                if (ds > 4 && ds < bestD) { bestD = ds; targetLane = b.lat; }
            }
        }
        // prefer to cut the inside of the next corner
        float ca = t.curveAhead(k.idx, 30);
        targetLane += Math.max(-1, Math.min(1, ca * 1.5f)) * w * 0.35f * skill;
        // dodge
        if (r.nextFloat() < 0.4f + 0.6f * skill) {
            for (Race.Hazard h : race.hazards) {
                if (h.type == Race.H_SPORES && h.owner == k.id) continue;
                int hi = t.nearest(h.x, h.z, k.idx);
                float ds = t.along(hi, h.x, h.z) - k.s; if (ds < -t.length / 2) ds += t.length;
                if (ds < 2 || ds > 26) continue;
                float hl = t.lateral(hi, h.x, h.z);
                if (Math.abs(hl - targetLane) < h.r + 2.2f) targetLane = hl + (hl > 0 ? -1 : 1) * (h.r + 3f);
            }
            // obstacles: predict where the danger will be when we get there
            for (Track.Obstacle o : t.obstacles) {
                float ds = o.s - k.s; if (ds < -t.length / 2) ds += t.length; if (ds > t.length / 2) ds -= t.length;
                if (ds < -2 || ds > 40) continue;
                float eta = race.time + Math.max(0, ds) / Math.max(8, k.speed);
                float dl = Float.NaN, wide = 4.5f;
                switch (o.type) {
                    case Track.OB_FLYTRAP: case Track.OB_GEYSER: if (skill > 0.5f || Race.stage(o, eta) >= 1) dl = o.lat; break;
                    case Track.OB_BOULDER: if (Race.stage(o, eta) == 2) dl = race.boulderLat(o, eta); wide = 5.5f; break;
                    case Track.OB_LOG: dl = race.logLat(o, eta); wide = 4f; break;
                    case Track.OB_STAMPEDE: dl = race.dinoLat(o, 1, eta); wide = 6f; break;
                    case Track.OB_WAVE: break;
                }
                if (!Float.isNaN(dl) && Math.abs(dl - targetLane) < wide) targetLane = dl + (dl > targetLane ? -1 : 1) * (wide + 1.5f);
            }
            for (Race.Drop d : race.drops) {
                int hi = t.nearest(d.x, d.z, k.idx);
                float ds = t.along(hi, d.x, d.z) - k.s; if (ds < -t.length / 2) ds += t.length;
                if (ds < 0 || ds > 25) continue;
                float hl = t.lateral(hi, d.x, d.z);
                if (Math.abs(hl - targetLane) < 3.5f) targetLane = hl + (hl > 0 ? -1 : 1) * 4.5f;
            }
            for (Race.Proj p : race.projs) {
                if (p.type != Race.P_BOMB || !p.landed) continue;
                int hi = t.nearest(p.x, p.z, k.idx);
                float ds = t.along(hi, p.x, p.z) - k.s; if (ds < -t.length / 2) ds += t.length;
                if (ds < 0 || ds > 30) continue;
                float hl = t.lateral(hi, p.x, p.z);
                if (Math.abs(hl - targetLane) < 7) targetLane = hl + (hl > 0 ? -1 : 1) * 8;
            }
        }
        targetLane = Math.max(-w * 0.8f, Math.min(w * 0.8f, targetLane));

        // --- steer at a point ahead
        float look = 7 + Math.max(0, k.speed) * 0.32f;
        int ai = t.wrapIdx(k.idx + (int) (look / t.step()));
        float px = t.x[ai] + t.rx(ai) * targetLane, pz = t.z[ai] + t.rz(ai) * targetLane;
        float want = (float) Math.atan2(pz - k.z, px - k.x);
        float diff = Track.wrap(want - k.heading);
        float noise = (1 - skill) * 0.35f * (float) Math.sin(wobble * 1.7f) + (k.sporeT > 0 ? 0.5f * (float) Math.sin(wobble * 5) : 0);
        in.steer = Math.max(-1, Math.min(1, diff * 2.6f + noise));
        in.gas = true;
        in.brake = Math.abs(diff) > 1.1f && k.speed > 16;
        if (k.speed < 2 && Math.abs(diff) > 1.6f) { in.brake = true; in.gas = false; } // stuck facing a wall: back out

        // --- drift on corners
        float ca2 = t.curveAhead(k.idx, 22);
        if (!drifting) {
            if (Math.abs(ca2) > 0.45f && k.speed > Race.DRIFT_MIN_SPEED + 2 && r.nextFloat() < 0.02f + skill * 0.12f) {
                drifting = true; in.steer = Math.signum(ca2);
            }
        } else {
            int goal = skill > 0.8f ? 3 : skill > 0.55f ? 2 : 1;
            boolean straightNow = Math.abs(ca2) < 0.18f;
            if (k.driftDir == 0 && Math.abs(in.steer) < 0.3f) in.steer = Math.signum(ca2) * 0.6f;
            if ((straightNow && k.driftTier >= 1) || k.driftTier >= goal && Math.abs(ca2) < 0.3f || k.stunned()) drifting = false;
            if (k.driftDir != 0 && Math.signum(ca2) != k.driftDir && Math.abs(ca2) > 0.3f) drifting = false;
        }
        in.drift = drifting;
        if (k.rampAir && !k.trickDone && r.nextFloat() < 0.03f + skill * 0.12f) in.trick = true;

        // --- items
        if (k.item != Data.ITEM_NONE && k.rouletteT <= 0) {
            if (itemWait < 0) itemWait = (0.4f + r.nextFloat() * 2.2f) * (1.4f - aggression);
            itemWait -= dt;
            if (itemWait <= 0 && wantItem(race, k)) { in.item = true; itemWait = -1; }
        } else itemWait = -1;

        // --- powers
        if (k.power >= 1) {
            if (powerWait < 0) powerWait = (0.5f + r.nextFloat() * 3) * (1.5f - aggression);
            powerWait -= dt;
            if (powerWait <= 0 && wantPower(race, k)) { in.power = true; powerWait = -1; }
        } else powerWait = -1;

        // --- rubber band, a bit, so the pack stays a pack
        if (ref != null && ref != k) {
            float gap = ref.progress - k.progress; // + = player ahead of me
            float rb;
            if (gap > 0) rb = 1 + Math.min(0.10f + 0.03f * difficulty, gap / 900f);
            else rb = 1 - Math.min(0.06f - 0.015f * difficulty, -gap / 1600f);
            k.rubber = rb;
        }
    }

    private boolean wantItem(Race race, Race.Kart k) {
        Race.Input in = k.in;
        in.back = false;
        Race.Kart ahead = nearestInFront(race, k, 45, 0.85f);
        Race.Kart behind = nearestBehind(race, k, 18);
        switch (k.item) {
            case Data.ITEM_BOMB: case Data.ITEM_MACHETE:
                if (ahead != null) return true;
                if (behind != null && r.nextFloat() < aggression) { in.back = true; return true; }
                return r.nextFloat() < 0.003f;
            case Data.ITEM_BANANA:
                return behind != null || r.nextFloat() < 0.004f;
            case Data.ITEM_CHILI: case Data.ITEM_TRIPLE_CHILI:
                return Math.abs(race.track.curveAhead(k.idx, 30)) < 0.35f;
            case Data.ITEM_COCONUT: case Data.ITEM_CHICKEN:
                return race.kartAhead(k) >= 0 || behind != null;
            case Data.ITEM_BEEHIVE:
                return k.place > 1;
            case Data.ITEM_ROCKET:
                return k.place > 1 || r.nextFloat() < 0.01f;
        }
        return true;
    }

    private boolean wantPower(Race race, Race.Kart k) {
        switch (k.racer.power) {
            case Data.POWER_POUNCE: return nearestInFront(race, k, 14, 0.8f) != null || r.nextFloat() < 0.004f;
            case Data.POWER_ROAR: return countNear(race, k, 14) >= 1;
            case Data.POWER_BANANA_STORM: return nearestBehind(race, k, 30) != null;
            case Data.POWER_FEATHER_SHIELD: return incoming(race, k) || r.nextFloat() < 0.003f;
            case Data.POWER_TONGUE: { int a = race.kartAhead(k); return a >= 0 && race.karts[a].progress - k.progress < 60; }
            case Data.POWER_NAP: return k.place > 1;
            case Data.POWER_FIRE: return nearestInFront(race, k, 22, 0.8f) != null;
            case Data.POWER_SPORES: return nearestBehind(race, k, 25) != null;
        }
        return true;
    }

    private static Race.Kart nearestInFront(Race race, Race.Kart k, float range, float cone) {
        Race.Kart best = null; float bd = range;
        float fx = k.fx(), fz = k.fz();
        for (Race.Kart o : race.karts) {
            if (o == k) continue;
            float dx = o.x - k.x, dz = o.z - k.z, d = (float) Math.hypot(dx, dz);
            if (d < bd && d > 0.1f && (dx * fx + dz * fz) / d > cone) { bd = d; best = o; }
        }
        return best;
    }
    private static Race.Kart nearestBehind(Race race, Race.Kart k, float range) {
        Race.Kart best = null; float bd = range;
        float fx = k.fx(), fz = k.fz();
        for (Race.Kart o : race.karts) {
            if (o == k) continue;
            float dx = o.x - k.x, dz = o.z - k.z, d = (float) Math.hypot(dx, dz);
            if (d < bd && d > 0.1f && (dx * fx + dz * fz) / d < -0.6f) { bd = d; best = o; }
        }
        return best;
    }
    private static int countNear(Race race, Race.Kart k, float range) {
        int c = 0;
        for (Race.Kart o : race.karts) if (o != k && Race.dist2(o.x, o.z, k.x, k.z) < range * range) c++;
        return c;
    }
    private static boolean incoming(Race race, Race.Kart k) {
        for (Race.Proj p : race.projs) if (p.owner != k.id && Race.dist2(p.x, p.z, k.x, k.z) < 20 * 20) return true;
        return false;
    }
    private static float clamp01(float v) { return Math.max(0, Math.min(1, v)); }
}
