package com.saedarm.peelout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/**
 * Headless race rules. Fixed 60 Hz tick, no drawing, no sound.
 * Things that happen get appended to `events`; the screen turns them into sound and particles.
 */
public final class Race {
    // ------------------------------------------------------------------ feel
    public static final float DT = 1f / 60f;
    public static final float BASE_SPEED = 34f;     // units/s top speed for an average kart
    public static final float BASE_ACCEL = 20f;
    public static final float BASE_TURN = 2.1f;     // rad/s at full lock
    public static final float BOOST_MUL = 1.45f;
    public static final float DRIFT_MIN_SPEED = 13f;
    public static final float[] DRIFT_TIER_AT = {0.9f, 1.9f, 3.0f};
    public static final float[] DRIFT_BOOST_TIME = {0.7f, 1.15f, 1.7f};
    public static final float KART_RADIUS = 1.25f;
    public static final float STUN_TIME = 1.5f;
    public static final float COUNTDOWN = 3.2f;
    public static final float POWER_CHARGE_TIME = 28f; // seconds of racing to fill the meter from zero
    public static final float GRAVITY = 40f;

    // ------------------------------------------------------------------ events
    public static final int EV_COUNT = 0, EV_GO = 1, EV_ITEM_BOX = 2, EV_ITEM_GOT = 3, EV_USE_ITEM = 4, EV_EXPLODE = 5,
            EV_HIT = 6, EV_SLIP = 7, EV_BOOST = 8, EV_DRIFT_START = 9, EV_DRIFT_TIER = 10, EV_BUMP = 11, EV_WALL = 12,
            EV_LAP = 13, EV_FINAL_LAP = 14, EV_FINISH = 15, EV_POWER_READY = 16, EV_POWER = 17, EV_SHIELD_POP = 18,
            EV_BOUNCE = 19, EV_BEES = 20, EV_STEAL = 21, EV_PAD = 22, EV_MUD = 23, EV_PLACE_UP = 24,
            EV_JUMP = 25, EV_TRICK = 26, EV_ROCKET_START = 27, EV_OBSTACLE = 28, EV_OB_STAGE = 29, EV_DROP = 30, EV_SPLASH = 31;
    public static final int OB_DROP = 7; // falling coconut, used in EV_OBSTACLE

    public static final class Event {
        public final int type, a, b; public final float x, z;
        Event(int type, int a, int b, float x, float z) { this.type = type; this.a = a; this.b = b; this.x = x; this.z = z; }
    }
    public final ArrayList<Event> events = new ArrayList<>();
    private void ev(int type, int a, int b, float x, float z) { events.add(new Event(type, a, b, x, z)); }

    // ------------------------------------------------------------------ input
    public static final class Input {
        public float steer;                 // -1 left .. +1 right
        public boolean gas = true, brake, drift;
        public boolean item, power, trick;  // presses, cleared each tick
        public boolean back;                // aim items backward (held)
        public void clearPresses() { item = false; power = false; trick = false; }
    }

    // ------------------------------------------------------------------ kart
    public final class Kart {
        public final int id; public final Data.Racer racer; public final Data.Kart kart;
        public final Input in = new Input();
        public boolean bot;
        public float x, z, y, vy, heading, speed, kx, kz;
        public float topSpeed, accel, turn, weight, driftBoost, stunMul, chargeRate, speedMul = 1, rubber = 1;
        public int driftDir; public float driftCharge; public int driftTier;
        public float boostT, stunT, spin, invulnT, mudT, napT, sporeT, pounceT, tongueT, bumpCd, wallCd, padCd;
        public int shield; public int tongueTarget = -1;
        public int item = Data.ITEM_NONE, itemCount; public float rouletteT; public int rouletteShow;
        public float power; public boolean powerReadySent;
        public int idx, lap, place = 1, lastPlace = 8; public float s, lat, progress, lapStart, bestLap = -1, finishTime = -1;
        public boolean finished, offroad;
        public int hitsDealt, timesHit, itemsUsed, powersUsed;
        public float visualDrift; // eased body yaw for drawing
        public boolean onRamp, rampAir, trickDone; public float trickT, rampF, airT;
        public float rocketT, stallT, splashCd;
        public boolean rsHeld; public float rsPressAt;

        Kart(int id, Data.Racer r, Data.Kart k) { this.id = id; this.racer = r; this.kart = k; }

        public float fx() { return (float) Math.cos(heading); }
        public float fz() { return (float) Math.sin(heading); }
        public float rx() { return (float) -Math.sin(heading); }
        public float rz() { return (float) Math.cos(heading); }
        public boolean stunned() { return stunT > 0; }
        public float totalProgress() { return lap * track.length + s; }
    }

    // ------------------------------------------------------------------ projectiles / hazards
    public static final int P_BOMB = 0, P_MACHETE = 1, P_COCONUT = 2, P_BEEHIVE = 3, P_CHICKEN = 4;
    public final class Proj {
        public int type, owner, target = -1, idx, bounces; public float x, z, y, vx, vz, vy, life, age, fuse = -1, spin;
        public boolean landed, dead;
    }
    public static final int H_BANANA = 0, H_SPORES = 1, H_FIRE = 2;
    public final class Hazard {
        public int type, owner; public float x, z, r, life, age; public boolean dead;
    }

    public final ArrayList<Proj> projs = new ArrayList<>();
    public final ArrayList<Hazard> hazards = new ArrayList<>();

    // ------------------------------------------------------------------ state
    public final Track track;
    public final Kart[] karts;
    public final Random rng;
    public final int difficulty;
    public float time, countdown = COUNTDOWN; public int lastCount = 4;
    public boolean started;
    public int finishedCount;
    public float playerFinishedAt = -1;
    private final Kart[] order;

    /**
     * @param racers racer index for each kart, kart 0 is the player
     * @param vehicles vehicle index for each kart
     * @param upgrades player's upgrade levels (Data.UPGRADE_NAMES order), applied to kart 0 only
     * @param botMul top-speed multiplier for bots (difficulty + player's upgrade total)
     */
    public Race(Data.TrackDef def, int[] racers, int[] vehicles, int[] upgrades, float botMul, int difficulty, long seed) {
        this.track = new Track(def);
        this.rng = new Random(seed);
        this.difficulty = difficulty;
        karts = new Kart[racers.length];
        order = new Kart[racers.length];
        for (int i = 0; i < racers.length; i++) {
            Kart k = new Kart(i, Data.RACERS[racers[i]], Data.KARTS[vehicles[i]]);
            k.bot = i != 0;
            int[] up = i == 0 ? upgrades : new int[5];
            int sp = k.racer.speed + k.kart.speed, ac = k.racer.accel + k.kart.accel;
            int hd = k.racer.handling + k.kart.handling, wt = k.racer.weight + k.kart.weight;
            k.topSpeed = BASE_SPEED * (1 + 0.035f * sp) * (1 + 0.03f * up[0]) * (i == 0 ? 1 : botMul);
            k.accel = BASE_ACCEL * (1 + 0.12f * ac) * (1 + 0.05f * up[2]);
            k.turn = BASE_TURN * (1 + 0.09f * hd) * (1 + 0.07f * up[1]);
            k.weight = Math.max(0.35f, 1 + 0.22f * wt);
            k.driftBoost = 1 + 0.15f * k.kart.drift + 0.1f * up[2];
            k.stunMul = 1 - 0.12f * up[3];
            k.chargeRate = (1f / POWER_CHARGE_TIME) * (1 + 0.14f * up[4]);
            // grid: two columns, staggered behind the line, player at the back like the classics
            int slot = racers.length - 1 - i;
            float back = 6 + slot * 4.2f;
            float side = (slot % 2 == 0 ? -1 : 1) * track.width * 0.35f;
            float s0 = track.length - back;
            k.idx = track.idxAt(s0);
            k.x = track.posX(s0, side); k.z = track.posZ(s0, side);
            k.heading = (float) Math.atan2(track.tz[k.idx], track.tx[k.idx]);
            k.s = s0; k.lap = -1; // crosses the line at the start -> lap 0
            k.power = 0.25f;
            karts[i] = k; order[i] = k;
        }
        for (Track.Box b : track.boxes) b.respawn = 0;
        updatePlaces();
    }

    public Kart player() { return karts[0]; }
    public boolean over() {
        if (finishedCount >= karts.length) return true;
        return playerFinishedAt >= 0 && time - playerFinishedAt > 6f;
    }

    // ------------------------------------------------------------------ tick
    public void tick() {
        float dt = DT;
        if (!started) {
            countdown -= dt;
            int c = (int) Math.ceil(countdown);
            if (c < lastCount && c > 0) { lastCount = c; ev(EV_COUNT, c, 0, 0, 0); }
            // rocket start: remember when each kart started holding DRIFT
            for (Kart k : karts) {
                if (k.in.drift) { if (!k.rsHeld) { k.rsHeld = true; k.rsPressAt = countdown; } }
                else k.rsHeld = false;
            }
            if (countdown <= 0) {
                started = true; ev(EV_GO, 0, 0, 0, 0);
                for (Kart k : karts) { k.lapStart = 0; rocketStart(k); }
            }
            for (Kart k : karts) k.in.clearPresses();
            return;
        }
        time += dt;
        for (Kart k : karts) stepKart(k, dt);
        collideKarts();
        stepProjs(dt);
        stepHazards(dt);
        stepObstacles(dt);
        for (Track.Box b : track.boxes) if (b.respawn > 0) b.respawn -= dt;
        updatePlaces();
        for (Kart k : karts) k.in.clearPresses();
    }

    /** Pressed DRIFT just as the "2" showed: perfect. A bit off: good. Held from the start: burnout. */
    public static final float RS_PERFECT_LO = 0.55f, RS_PERFECT_HI = 1.6f, RS_GOOD_LO = 0.15f, RS_GOOD_HI = 2.25f;
    private void rocketStart(Kart k) {
        if (!k.rsHeld) return;
        float p = k.rsPressAt;
        if (p > RS_PERFECT_LO && p <= RS_PERFECT_HI) { k.boostT = 1.6f; k.speed = k.topSpeed * 0.9f; ev(EV_ROCKET_START, k.id, 1, k.x, k.z); }
        else if (p > RS_GOOD_LO && p <= RS_GOOD_HI) { k.boostT = 0.7f; k.speed = k.topSpeed * 0.5f; ev(EV_ROCKET_START, k.id, 2, k.x, k.z); }
        else if (p > RS_GOOD_HI) { k.stallT = 1.1f; ev(EV_ROCKET_START, k.id, 0, k.x, k.z); }
    }

    private void stepKart(Kart k, float dt) {
        Input in = k.in;
        if (k.finished) { in.item = false; in.power = false; }
        // timers
        k.invulnT -= dt; k.bumpCd -= dt; k.wallCd -= dt; k.padCd -= dt;
        if (k.boostT > 0) k.boostT -= dt;
        if (k.mudT > 0) k.mudT -= dt;
        if (k.napT > 0) k.napT -= dt;
        if (k.sporeT > 0) k.sporeT -= dt;
        if (k.pounceT > 0) k.pounceT -= dt;
        if (k.trickT > 0) k.trickT -= dt;
        if (k.splashCd > 0) k.splashCd -= dt;

        // item roulette
        if (k.rouletteT > 0) {
            k.rouletteT -= dt;
            k.rouletteShow = (int) (time * 14) % Data.ITEM_COUNT;
            if (k.rouletteT <= 0) {
                k.item = rollItem(k);
                k.itemCount = k.item == Data.ITEM_TRIPLE_CHILI ? 3 : 1;
                ev(EV_ITEM_GOT, k.id, k.item, k.x, k.z);
            }
        }
        // power meter
        if (!k.finished && k.power < 1) {
            k.power = Math.min(1, k.power + k.chargeRate * dt * (k.place > 4 ? 1.35f : 1f));
        }
        if (k.power >= 1 && !k.powerReadySent) { k.powerReadySent = true; ev(EV_POWER_READY, k.id, 0, k.x, k.z); }

        float steer = Math.max(-1, Math.min(1, in.steer));
        if (k.napT > 0) steer *= 0.6f;

        // vertical (hops, blasts)
        if (!k.onRamp && (k.y > 0 || k.vy != 0)) {
            k.vy -= GRAVITY * dt; k.y += k.vy * dt; k.airT += dt;
            if (k.y <= 0) {
                k.y = 0; k.vy = 0;
                if (k.rampAir && k.trickDone && !k.stunned()) {
                    k.boostT = Math.max(k.boostT, 0.9f * k.driftBoost);
                    ev(EV_BOOST, k.id, 4, k.x, k.z);
                }
                k.rampAir = false; k.trickDone = false; k.airT = 0;
            }
        }
        if (in.trick && k.rampAir && !k.trickDone && !k.stunned()) { k.trickDone = true; k.trickT = 0.5f; ev(EV_TRICK, k.id, 0, k.x, k.z); }

        if (k.stunT > 0) {
            k.stunT -= dt;
            k.spin += dt * 14;
            k.speed *= (float) Math.pow(0.25, dt);
            k.driftDir = 0; k.driftCharge = 0; k.driftTier = 0;
            if (k.stunT <= 0) k.spin = 0;
        } else if (k.tongueT > 0) {
            k.tongueT -= dt;
            Kart t = k.tongueTarget >= 0 ? karts[k.tongueTarget] : null;
            if (t != null) {
                float dx = t.x - k.x, dz = t.z - k.z, d = (float) Math.hypot(dx, dz);
                if (d > 3) { float pull = Math.min(d - 2.5f, 90 * dt); k.x += dx / d * pull; k.z += dz / d * pull; }
                k.heading = lerpAngle(k.heading, (float) Math.atan2(dz, dx), 0.2f);
                if (k.tongueT <= 0 || d <= 3.2f) {
                    k.tongueT = 0;
                    if (t.item != Data.ITEM_NONE && k.item == Data.ITEM_NONE) {
                        k.item = t.item; k.itemCount = t.itemCount; t.item = Data.ITEM_NONE; t.itemCount = 0;
                        ev(EV_STEAL, k.id, t.id, k.x, k.z);
                    }
                    k.boostT = Math.max(k.boostT, 0.8f); k.speed = Math.max(k.speed, k.topSpeed);
                }
            }
        } else if (k.rocketT > 0) {
            // ---- rocket: drives itself down the middle of the road
            k.rocketT -= dt;
            int ahead = track.wrapIdx(k.idx + 9);
            float lat = k.lat * 0.6f;
            float tx = track.x[ahead] + track.rx(ahead) * lat, tz = track.z[ahead] + track.rz(ahead) * lat;
            k.heading = lerpAngle(k.heading, (float) Math.atan2(tz - k.z, tx - k.x), Math.min(1, dt * 7));
            k.speed = k.topSpeed * 1.85f;
            k.driftDir = 0; k.driftCharge = 0; k.driftTier = 0;
            if (k.rocketT <= 0) k.boostT = Math.max(k.boostT, 0.6f);
        } else if (k.stallT > 0) {
            k.stallT -= dt; k.speed = 0;
        } else {
            // ---- driving
            float target = k.topSpeed * k.speedMul * k.rubber;
            if (k.boostT > 0) target *= BOOST_MUL;
            if (k.offroad && k.boostT <= 0) target *= track.offroadMul;
            if (k.mudT > 0 && k.boostT <= 0) target *= 0.55f;
            if (k.napT > 0) target *= 0.62f;
            if (k.sporeT > 0) target *= 0.7f;
            if (k.pounceT > 0) target = k.topSpeed * 1.9f;
            if (in.brake && !in.gas) {
                k.speed -= (k.speed > 0 ? 45 : 14) * dt;
                if (k.speed < -10) k.speed = -10;
            } else if (in.gas || k.boostT > 0 || k.pounceT > 0) {
                if (in.brake) target *= 0.5f;
                if (k.speed < target) {
                    float a = k.accel * (k.boostT > 0 || k.pounceT > 0 ? 3f : 1f) * (1.2f - 0.6f * Math.max(0, k.speed) / Math.max(1, target));
                    k.speed = Math.min(target, k.speed + a * dt);
                } else k.speed = Math.max(target, k.speed - 30 * dt);
            } else {
                k.speed -= Math.signum(k.speed) * Math.min(Math.abs(k.speed), 9 * dt);
            }

            // ---- drift
            if (k.driftDir == 0) {
                if (in.drift && Math.abs(steer) > 0.25f && k.speed > DRIFT_MIN_SPEED && k.y <= 0.05f) {
                    k.driftDir = steer > 0 ? 1 : -1; k.driftCharge = 0; k.driftTier = 0;
                    k.vy = 6; k.y = 0.01f;
                    ev(EV_DRIFT_START, k.id, k.driftDir, k.x, k.z);
                }
            } else {
                boolean release = !in.drift || k.speed < DRIFT_MIN_SPEED * 0.7f;
                if (release) {
                    if (k.driftTier > 0) {
                        k.boostT = Math.max(k.boostT, DRIFT_BOOST_TIME[k.driftTier - 1] * k.driftBoost);
                        ev(EV_BOOST, k.id, k.driftTier, k.x, k.z);
                    }
                    k.driftDir = 0; k.driftCharge = 0; k.driftTier = 0;
                } else {
                    float into = steer * k.driftDir; // +1 tight, -1 wide
                    k.driftCharge += dt * (0.75f + 0.55f * Math.max(0, into)) * (k.offroad ? 0.4f : 1f);
                    int tier = k.driftCharge >= DRIFT_TIER_AT[2] ? 3 : k.driftCharge >= DRIFT_TIER_AT[1] ? 2 : k.driftCharge >= DRIFT_TIER_AT[0] ? 1 : 0;
                    if (tier > k.driftTier) { k.driftTier = tier; ev(EV_DRIFT_TIER, k.id, tier, k.x, k.z); }
                    steer = k.driftDir * 0.62f + steer * 0.45f;
                }
            }

            // ---- turn
            float sp = Math.abs(k.speed);
            float grip = Math.min(1, sp / 7f) * (1 - 0.22f * Math.min(1, sp / BASE_SPEED)) * (k.y > 0.6f ? 0.5f : 1f);
            float turnRate = k.turn * steer * grip * (k.driftDir != 0 ? 1.3f : 1f);
            if (k.speed < 0) turnRate = -turnRate;
            k.heading += turnRate * dt;
        }
        k.visualDrift += ((k.driftDir * 0.42f) - k.visualDrift) * Math.min(1, dt * 8);

        // ---- move
        float slip = k.driftDir * 0.22f; // drifting slides you outward a touch
        float mvx = (float) Math.cos(k.heading - slip), mvz = (float) Math.sin(k.heading - slip);
        k.x += (mvx * k.speed + k.kx) * dt;
        k.z += (mvz * k.speed + k.kz) * dt;
        float kd = (float) Math.pow(0.02, dt);
        k.kx *= kd; k.kz *= kd;

        // ---- track position, walls
        int prevIdx = k.idx;
        float prevS = k.s;
        k.idx = track.nearest(k.x, k.z, k.idx);
        k.lat = track.lateral(k.idx, k.x, k.z);
        k.s = track.along(k.idx, k.x, k.z);
        float lim = track.wallLat - KART_RADIUS;
        if (Math.abs(k.lat) > lim) {
            float over = Math.abs(k.lat) - lim, sg = Math.signum(k.lat);
            k.x -= track.rx(k.idx) * sg * over; k.z -= track.rz(k.idx) * sg * over;
            k.lat = sg * lim;
            // steer the kart back along the wall
            float th = (float) Math.atan2(track.tz[k.idx], track.tx[k.idx]);
            float diff = Track.wrap(k.heading - th);
            if (diff * sg > 0) k.heading -= diff * 0.35f;
            if (k.wallCd <= 0 && Math.abs(k.speed) > 12) { ev(EV_WALL, k.id, 0, k.x, k.z); k.wallCd = 0.5f; }
            k.speed *= 0.985f;
            k.kx *= 0.3f; k.kz *= 0.3f;
        }
        k.offroad = Math.abs(k.lat) > track.width + 0.4f && k.pounceT <= 0 && k.rocketT <= 0 && k.y < 0.3f;

        // ---- laps
        float L = track.length;
        if (prevS > L * 0.8f && k.s < L * 0.2f) crossLine(k, +1);
        else if (prevS < L * 0.2f && k.s > L * 0.8f) k.lap--;
        k.progress = k.totalProgress();

        // ---- pads, mud, boxes
        for (Track.Pad p : track.boostPads) {
            if (inPad(k, p) && k.padCd <= 0) { k.boostT = Math.max(k.boostT, 1.1f); k.padCd = 0.6f; ev(EV_PAD, k.id, 0, k.x, k.z); }
        }
        for (Track.Pad p : track.mudPits) {
            if (inPad(k, p)) { if (k.mudT <= 0) ev(EV_MUD, k.id, 0, k.x, k.z); k.mudT = 0.25f; }
        }
        // ---- ramps: ride up the wedge, launch off the lip
        boolean wasOn = k.onRamp; float lastF = k.rampF;
        k.onRamp = false;
        if (k.vy <= 0.5f) for (Track.Pad p : track.ramps) {
            float ds = k.s - p.s; if (ds < -track.length / 2) ds += track.length; if (ds > track.length / 2) ds -= track.length;
            if (ds < 0 || ds >= p.len || Math.abs(k.lat - p.lat) > p.halfW) continue;
            float f = ds / p.len, surf = f * Track.RAMP_H;
            if (k.y <= surf + 0.45f) { k.onRamp = true; k.y = surf; k.vy = 0; k.rampF = f; }
        }
        if (wasOn && !k.onRamp && lastF > 0.75f && k.speed > 8) {
            k.vy = 5 + k.speed * 0.27f; k.rampAir = true; k.trickDone = false; k.airT = 0;
            ev(EV_JUMP, k.id, 0, k.x, k.z);
        }
        if (!k.finished) for (Track.Box b : track.boxes) {
            if (b.respawn > 0) continue;
            float dx = b.x - k.x, dz = b.z - k.z;
            if (dx * dx + dz * dz < 2.2f * 2.2f) {
                b.respawn = 2.5f;
                ev(EV_ITEM_BOX, k.id, 0, b.x, b.z);
                if (k.item == Data.ITEM_NONE && k.rouletteT <= 0) k.rouletteT = 1.1f;
            }
        }

        // ---- actions
        if (!k.stunned() && k.tongueT <= 0) {
            if (in.item && k.item != Data.ITEM_NONE && k.rouletteT <= 0) useItem(k);
            if (in.power && k.power >= 1) usePower(k);
        }
    }

    private boolean inPad(Kart k, Track.Pad p) {
        float ds = k.s - p.s; if (ds < -track.length / 2) ds += track.length; if (ds > track.length / 2) ds -= track.length;
        return ds > -1 && ds < p.len && Math.abs(k.lat - p.lat) < p.halfW;
    }

    private void crossLine(Kart k, int dir) {
        k.lap += dir;
        if (k.lap <= 0) { k.lapStart = time; return; }
        float lt = time - k.lapStart; k.lapStart = time;
        if (k.bestLap < 0 || lt < k.bestLap) k.bestLap = lt;
        if (k.lap >= track.def.laps && !k.finished) {
            k.finished = true; k.finishTime = time; finishedCount++;
            k.place = finishedCount;
            if (k.id == 0) playerFinishedAt = time;
            ev(EV_FINISH, k.id, k.place, k.x, k.z);
        } else if (k.lap == track.def.laps - 1) ev(EV_FINAL_LAP, k.id, k.lap, k.x, k.z);
        else ev(EV_LAP, k.id, k.lap, k.x, k.z);
    }

    // ------------------------------------------------------------------ items
    private int rollItem(Kart k) {
        int bucket = k.place <= 2 ? 0 : k.place <= 5 ? 1 : 2;
        int[] w = Data.ITEM_ODDS[bucket];
        int total = 0; for (int v : w) total += v;
        int r = rng.nextInt(total);
        for (int i = 0; i < w.length; i++) { r -= w[i]; if (r < 0) return i; }
        return Data.ITEM_BANANA;
    }

    private void useItem(Kart k) {
        int it = k.item;
        boolean back = k.in.back;
        k.itemsUsed++;
        float fx = k.fx(), fz = k.fz();
        switch (it) {
            case Data.ITEM_BOMB: {
                Proj p = newProj(P_BOMB, k);
                float dir = back ? -1 : 1;
                p.x = k.x + fx * 2.5f * dir; p.z = k.z + fz * 2.5f * dir; p.y = 1.5f;
                float v = back ? 12 : Math.max(0, k.speed) + 22;
                p.vx = fx * v * dir; p.vz = fz * v * dir; p.vy = back ? 8 : 13;
                p.life = 8;
                break;
            }
            case Data.ITEM_MACHETE: {
                Proj p = newProj(P_MACHETE, k);
                float dir = back ? -1 : 1;
                p.x = k.x + fx * 2.5f * dir; p.z = k.z + fz * 2.5f * dir; p.y = 1.2f;
                p.vx = fx * 78 * dir; p.vz = fz * 78 * dir; p.life = 2.2f;
                break;
            }
            case Data.ITEM_BANANA: dropBanana(k, k.x - fx * 2.8f, k.z - fz * 2.8f); break;
            case Data.ITEM_ROCKET:
                k.rocketT = 2.7f; k.invulnT = Math.max(k.invulnT, 2.9f); k.stunT = 0; k.spin = 0;
                break;
            case Data.ITEM_CHILI: case Data.ITEM_TRIPLE_CHILI:
                k.boostT = Math.max(k.boostT, 1.5f); k.speed = Math.max(k.speed, k.topSpeed);
                ev(EV_BOOST, k.id, 9, k.x, k.z);
                break;
            case Data.ITEM_COCONUT: {
                Proj p = newProj(P_COCONUT, k);
                p.x = k.x + fx * 2.5f; p.z = k.z + fz * 2.5f; p.y = 1;
                p.vx = fx * 62; p.vz = fz * 62; p.life = 6;
                p.target = back ? -1 : kartAhead(k);
                break;
            }
            case Data.ITEM_BEEHIVE: {
                Proj p = newProj(P_BEEHIVE, k);
                p.x = k.x; p.z = k.z; p.y = 4; p.life = 14;
                p.target = leaderExcept(k.id);
                ev(EV_BEES, k.id, p.target, k.x, k.z);
                break;
            }
            case Data.ITEM_CHICKEN: {
                Proj p = newProj(P_CHICKEN, k);
                float dir = back ? -1 : 1;
                p.x = k.x + fx * 2.5f * dir; p.z = k.z + fz * 2.5f * dir; p.y = 0.8f;
                float a = k.heading + (rng.nextFloat() - 0.5f) * 0.25f;
                p.vx = (float) Math.cos(a) * 56 * dir; p.vz = (float) Math.sin(a) * 56 * dir; p.life = 7;
                break;
            }
        }
        ev(EV_USE_ITEM, k.id, it, k.x, k.z);
        k.itemCount--;
        if (k.itemCount <= 0) k.item = Data.ITEM_NONE;
    }

    private Proj newProj(int type, Kart k) {
        Proj p = new Proj(); p.type = type; p.owner = k.id; p.idx = k.idx; projs.add(p); return p;
    }

    private void dropBanana(Kart k, float x, float z) {
        Hazard h = new Hazard(); h.type = H_BANANA; h.owner = k.id; h.x = x; h.z = z; h.r = 1.3f; h.life = 80;
        hazards.add(h);
    }

    /** Nearest kart ahead of k by race progress (not finished). */
    public int kartAhead(Kart k) {
        int best = -1; float bd = Float.MAX_VALUE;
        for (Kart o : karts) {
            if (o == k) continue;
            float d = o.progress - k.progress;
            if (d > 0 && d < bd) { bd = d; best = o.id; }
        }
        return best;
    }
    private int leaderExcept(int id) {
        for (Kart o : order) if (o.id != id && !o.finished) return o.id;
        for (Kart o : order) if (o.id != id) return o.id;
        return -1;
    }

    private void stepProjs(float dt) {
        for (int pi = 0; pi < projs.size(); pi++) {
            Proj p = projs.get(pi);
            if (p.dead) continue;
            p.age += dt; p.life -= dt; p.spin += dt * 12;
            if (p.life <= 0) { if (p.type == P_BOMB) explode(p); p.dead = true; continue; }
            switch (p.type) {
                case P_BOMB:
                    if (!p.landed) {
                        p.vy -= GRAVITY * dt; p.y += p.vy * dt; p.x += p.vx * dt; p.z += p.vz * dt;
                        if (p.y <= 0.6f) { p.y = 0.6f; p.landed = true; p.fuse = 1.6f; ev(EV_BOUNCE, p.owner, 0, p.x, p.z); }
                    } else {
                        p.fuse -= dt;
                        if (p.fuse <= 0) { explode(p); p.dead = true; continue; }
                        for (Kart k : karts) if (dist2(k.x, k.z, p.x, p.z) < 2.6f * 2.6f && (k.id != p.owner || p.age > 0.8f)) { explode(p); p.dead = true; break; }
                    }
                    break;
                case P_MACHETE: {
                    p.idx = track.nearest(p.x, p.z, p.idx);
                    followTrack(p, 78, 3.0f, dt);
                    p.x += p.vx * dt; p.z += p.vz * dt;
                    if (Math.abs(track.lateral(p.idx, p.x, p.z)) > track.wallLat) { p.dead = true; ev(EV_BOUNCE, p.owner, 1, p.x, p.z); }
                    break;
                }
                case P_COCONUT: {
                    p.idx = track.nearest(p.x, p.z, p.idx);
                    Kart t = p.target >= 0 ? karts[p.target] : null;
                    if (t != null && dist2(t.x, t.z, p.x, p.z) < 35 * 35) homeOn(p, t.x, t.z, 64, 5f, dt);
                    else followTrack(p, 64, 3.5f, dt);
                    p.x += p.vx * dt; p.z += p.vz * dt;
                    bounceWall(p, false);
                    break;
                }
                case P_BEEHIVE: {
                    Kart t = p.target >= 0 ? karts[p.target] : null;
                    if (t == null) { p.dead = true; break; }
                    p.idx = track.nearest(p.x, p.z, p.idx);
                    if (dist2(t.x, t.z, p.x, p.z) < 28 * 28) {
                        homeOn(p, t.x, t.z, 85, 9f, dt);
                        p.y += (1.2f - p.y) * dt * 3;
                    } else {
                        // race down the centerline toward the target
                        int ahead = track.wrapIdx(p.idx + 6);
                        homeOn(p, track.x[ahead], track.z[ahead], 95, 8f, dt);
                        p.y += (5 - p.y) * dt * 2;
                    }
                    p.x += p.vx * dt; p.z += p.vz * dt;
                    break;
                }
                case P_CHICKEN: {
                    p.idx = track.nearest(p.x, p.z, p.idx);
                    p.x += p.vx * dt; p.z += p.vz * dt;
                    p.y = 0.8f + Math.abs((float) Math.sin(p.age * 9)) * 1.6f;
                    bounceWall(p, true);
                    if (p.bounces > 7) p.dead = true;
                    break;
                }
            }
            if (p.dead || p.type == P_BOMB) continue;
            // hits
            float hr = p.type == P_BEEHIVE ? 2.2f : 1.9f;
            for (Kart k : karts) {
                if (k.id == p.owner && p.age < (p.type == P_CHICKEN ? 0.7f : 9e9f)) continue;
                if (p.type == P_BEEHIVE && k.id != p.target) continue;
                if (dist2(k.x, k.z, p.x, p.z) < hr * hr && Math.abs(k.y - p.y) < 3.5f) {
                    if (p.type == P_BEEHIVE) {
                        ev(EV_EXPLODE, p.owner, 2, p.x, p.z);
                        for (Kart o : karts) if (dist2(o.x, o.z, p.x, p.z) < 5 * 5) hit(o, p.owner, 2.2f, 7, P_BEEHIVE);
                    } else hit(k, p.owner, 1f, 3, p.type);
                    p.dead = true; break;
                }
            }
            // projectiles knock out bananas
            if (!p.dead && p.type != P_BEEHIVE) for (Hazard h : hazards) {
                if (h.type == H_BANANA && !h.dead && dist2(h.x, h.z, p.x, p.z) < 2.2f * 2.2f) { h.dead = true; p.dead = true; ev(EV_BOUNCE, p.owner, 1, p.x, p.z); break; }
            }
        }
        projs.removeIf(q -> q.dead);
    }

    private void followTrack(Proj p, float speed, float turn, float dt) {
        int ahead = track.wrapIdx(p.idx + (p.vx * track.tx[p.idx] + p.vz * track.tz[p.idx] >= 0 ? 5 : -5));
        float lat = track.lateral(p.idx, p.x, p.z);
        float tx = track.x[ahead] + track.rx(ahead) * lat * 0.9f, tz = track.z[ahead] + track.rz(ahead) * lat * 0.9f;
        homeOn(p, tx, tz, speed, turn, dt);
    }

    private void homeOn(Proj p, float tx, float tz, float speed, float turn, float dt) {
        float cur = (float) Math.atan2(p.vz, p.vx);
        float want = (float) Math.atan2(tz - p.z, tx - p.x);
        float d = Track.wrap(want - cur);
        float maxT = turn * dt;
        cur += Math.max(-maxT, Math.min(maxT, d));
        p.vx = (float) Math.cos(cur) * speed; p.vz = (float) Math.sin(cur) * speed;
    }

    private void bounceWall(Proj p, boolean count) {
        float lat = track.lateral(p.idx, p.x, p.z);
        float lim = track.wallLat - 0.6f;
        if (Math.abs(lat) > lim) {
            float sg = Math.signum(lat), rx = track.rx(p.idx), rz = track.rz(p.idx);
            p.x -= rx * sg * (Math.abs(lat) - lim); p.z -= rz * sg * (Math.abs(lat) - lim);
            float vn = p.vx * rx + p.vz * rz;
            if (vn * sg > 0) { p.vx -= 2 * vn * rx; p.vz -= 2 * vn * rz; }
            if (count) { p.bounces++; ev(EV_BOUNCE, p.owner, 2, p.x, p.z); }
        }
    }

    private void explode(Proj p) {
        ev(EV_EXPLODE, p.owner, 0, p.x, p.z);
        for (Kart k : karts) if (dist2(k.x, k.z, p.x, p.z) < 6.5f * 6.5f) hit(k, p.owner, 1.6f, 10, P_BOMB);
    }

    private void stepHazards(float dt) {
        for (Hazard h : hazards) {
            if (h.dead) continue;
            h.age += dt; h.life -= dt;
            if (h.life <= 0) { h.dead = true; continue; }
            for (Kart k : karts) {
                float d2 = dist2(k.x, k.z, h.x, h.z);
                if (d2 > (h.r + KART_RADIUS) * (h.r + KART_RADIUS)) continue;
                if (h.type == H_BANANA) {
                    if (k.id == h.owner && h.age < 1f) continue;
                    if (k.y > 1.2f) continue;
                    h.dead = true;
                    ev(EV_SLIP, k.id, h.owner, h.x, h.z);
                    hit(k, h.owner, 0.9f, 0, -1);
                } else if (h.type == H_SPORES) {
                    if (k.id == h.owner) continue;
                    if (k.sporeT <= 0) ev(EV_SLIP, k.id, -2, k.x, k.z);
                    k.sporeT = 2.2f;
                } else if (h.type == H_FIRE) {
                    if (k.id == h.owner) continue;
                    hit(k, h.owner, 1.2f, 3, -3);
                }
            }
        }
        hazards.removeIf(h -> h.dead);
    }

    /** Spin a kart out. strength scales stun time, launch = upward pop. */
    public void hit(Kart k, int by, float strength, float launch, int cause) {
        if (k.invulnT > 0 || k.pounceT > 0 || k.rocketT > 0) return;
        if (k.shield > 0) { k.shield--; k.invulnT = 0.6f; ev(EV_SHIELD_POP, k.id, by, k.x, k.z); return; }
        k.stunT = STUN_TIME * strength * k.stunMul;
        k.invulnT = k.stunT + 0.9f;
        k.speed *= 0.25f;
        if (launch > 0) { k.vy = launch; k.y = Math.max(k.y, 0.01f); }
        k.driftDir = 0; k.driftCharge = 0; k.driftTier = 0; k.boostT = 0;
        k.timesHit++;
        if (by >= 0 && by != k.id) { karts[by].hitsDealt++; karts[by].power = Math.min(1, karts[by].power + 0.12f); }
        ev(EV_HIT, k.id, by, k.x, k.z);
    }

    // ------------------------------------------------------------------ powers
    private void usePower(Kart k) {
        k.power = 0; k.powerReadySent = false; k.powersUsed++;
        float fx = k.fx(), fz = k.fz();
        switch (k.racer.power) {
            case Data.POWER_POUNCE:
                k.pounceT = 0.75f; k.vy = 9; k.y = 0.01f; k.invulnT = 0.9f; k.speed = k.topSpeed * 1.6f;
                break;
            case Data.POWER_ROAR:
                for (Kart o : karts) if (o != k && dist2(o.x, o.z, k.x, k.z) < 16 * 16) {
                    hit(o, k.id, 1.0f, 4, -4);
                    float dx = o.x - k.x, dz = o.z - k.z, d = Math.max(0.5f, (float) Math.hypot(dx, dz));
                    o.kx += dx / d * 18; o.kz += dz / d * 18;
                }
                break;
            case Data.POWER_BANANA_STORM: {
                float s = k.s - 6;
                for (int i = 0; i < 5; i++) {
                    float lat = (i - 2) * track.width * 0.4f;
                    float ss = s - (i % 2) * 4;
                    dropBanana(k, track.posX(ss, lat), track.posZ(ss, lat));
                }
                break;
            }
            case Data.POWER_FEATHER_SHIELD:
                k.shield = 2; k.boostT = Math.max(k.boostT, 1.0f);
                break;
            case Data.POWER_TONGUE: {
                int t = kartAhead(k);
                if (t >= 0 && karts[t].progress - k.progress < 70) { k.tongueTarget = t; k.tongueT = 0.7f; }
                else { k.boostT = Math.max(k.boostT, 1.2f); k.tongueTarget = -1; }
                break;
            }
            case Data.POWER_NAP:
                for (Kart o : karts) if (o != k) o.napT = 4f;
                break;
            case Data.POWER_FIRE: {
                for (Kart o : karts) {
                    if (o == k) continue;
                    float dx = o.x - k.x, dz = o.z - k.z, d = (float) Math.hypot(dx, dz);
                    if (d < 24 && d > 0.1f && (dx * fx + dz * fz) / d > 0.8f) hit(o, k.id, 1.2f, 5, -3);
                }
                for (int i = 1; i <= 3; i++) {
                    Hazard h = new Hazard(); h.type = H_FIRE; h.owner = k.id; h.r = 2.6f; h.life = 4f;
                    h.x = k.x + fx * (7 * i); h.z = k.z + fz * (7 * i); hazards.add(h);
                }
                break;
            }
            case Data.POWER_SPORES: {
                Hazard h = new Hazard(); h.type = H_SPORES; h.owner = k.id; h.r = 8f; h.life = 7f;
                h.x = k.x - fx * 7; h.z = k.z - fz * 7; hazards.add(h);
                break;
            }
        }
        ev(EV_POWER, k.id, k.racer.power, k.x, k.z);
    }

    // ------------------------------------------------------------------ obstacles
    public static final class Drop { public float x, z, t; public boolean dead; }
    public final ArrayList<Drop> drops = new ArrayList<>();
    private float dropTimer = 2;

    public float phase(Track.Obstacle o) { return phase(o, time); }
    public static float phase(Track.Obstacle o, float t) { float p = (t + o.offset) % o.period; return p < 0 ? p + o.period : p; }
    /** 0 idle, 1 warning, 2 active (dangerous), 3 after. */
    public static int stage(Track.Obstacle o, float t) {
        float p = phase(o, t);
        switch (o.type) {
            case Track.OB_FLYTRAP: return p < 2.2f ? 0 : p < 3.0f ? 1 : 2;
            case Track.OB_GEYSER: return p < 2.4f ? 0 : p < 3.4f ? 1 : 2;
            case Track.OB_BOULDER: return p < 3.2f ? 2 : 0;
            case Track.OB_LOG: return p < o.period / 2 ? 2 : 3;
            case Track.OB_STAMPEDE: return p < 4f ? 0 : p < 5.5f ? 1 : 2;
            case Track.OB_WAVE: return p < 3.5f ? 0 : p < 5f ? 1 : p < 6.4f ? 2 : 3;
            default: return 2;
        }
    }
    public float boulderLat(Track.Obstacle o, float t) {
        float L = track.wallLat - 1.5f;
        int n = (int) Math.floor((t + o.offset) / o.period);
        float p = phase(o, t), f = Math.min(1, p / 3.2f);
        float dir = (n % 2 == 0) ? 1 : -1;
        if (p >= 3.2f) return dir * (L + 2); // parked on the side it rolled to
        return dir * (-L - 2 + f * (2 * L + 4));
    }
    public float logLat(Track.Obstacle o, float t) {
        return (float) Math.sin(phase(o, t) / o.period * Math.PI * 2) * (track.width + 1.5f);
    }
    /** Lateral position of dino i (0..2) in a stampede, or NaN if they're off the road. */
    public float dinoLat(Track.Obstacle o, int i, float t) {
        float p = phase(o, t);
        if (p < 5.5f) return Float.NaN;
        float f = (p - 5.5f) / 2.5f - i * 0.08f;
        if (f < 0 || f > 1) return Float.NaN;
        float L = track.wallLat + 8;
        return o.side * (-L + f * 2 * L);
    }
    public static final float[] DINO_DS = {-3.5f, 0.5f, 3.5f};
    /** Wave front lateral position (wave sweeps from the ocean side), NaN when calm. */
    public float waveLat(Track.Obstacle o, float t) {
        float p = phase(o, t);
        if (p < 5f || p >= 6.4f) return Float.NaN;
        float f = (p - 5f) / 1.4f, L = track.wallLat + 2;
        return o.side * (L - f * 2 * L);
    }
    float dsTo(float s, float from) { float d = s - from; if (d < -track.length / 2) d += track.length; if (d > track.length / 2) d -= track.length; return d; }

    private void stepObstacles(float dt) {
        for (Track.Obstacle o : track.obstacles) {
            int st = stage(o, time);
            if (st != o.lastStage) { o.lastStage = st; ev(EV_OB_STAGE, -1, o.type * 10 + st, o.x, o.z); }
            for (Kart k : karts) {
                float ds = dsTo(k.s, o.s);
                switch (o.type) {
                    case Track.OB_FLYTRAP: case Track.OB_GEYSER:
                        if (st == 2 && dist2(k.x, k.z, o.x, o.z) < 3.0f * 3.0f && k.y < 2.5f) {
                            if (k.invulnT <= 0 && k.rocketT <= 0) ev(EV_OBSTACLE, k.id, o.type, k.x, k.z);
                            hit(k, -1, o.type == Track.OB_GEYSER ? 1.2f : 1.0f, o.type == Track.OB_GEYSER ? 16 : 4, -6);
                        }
                        break;
                    case Track.OB_BOULDER:
                        if (Math.abs(ds) < 3.0f && Math.abs(k.lat - boulderLat(o, time)) < 3.2f && k.y < 3f) {
                            if (k.invulnT <= 0 && k.rocketT <= 0) ev(EV_OBSTACLE, k.id, o.type, k.x, k.z);
                            hit(k, -1, 1.4f, 8, -6);
                        }
                        break;
                    case Track.OB_LOG:
                        if (Math.abs(ds) < 1.8f && Math.abs(k.lat - logLat(o, time)) < 2.6f && k.y < 3f) {
                            if (k.invulnT <= 0 && k.rocketT <= 0) {
                                ev(EV_OBSTACLE, k.id, o.type, k.x, k.z);
                                float vlat = (float) Math.cos(phase(o, time) / o.period * Math.PI * 2);
                                k.kx += track.rx(k.idx) * Math.signum(vlat) * 26; k.kz += track.rz(k.idx) * Math.signum(vlat) * 26;
                            }
                            hit(k, -1, 0.9f, 4, -6);
                        }
                        break;
                    case Track.OB_STAMPEDE:
                        for (int i = 0; i < 3; i++) {
                            float dl = dinoLat(o, i, time);
                            if (Float.isNaN(dl)) continue;
                            if (Math.abs(ds - DINO_DS[i]) < 2.6f && Math.abs(k.lat - dl) < 2.8f && k.y < 3.5f) {
                                if (k.invulnT <= 0 && k.rocketT <= 0) ev(EV_OBSTACLE, k.id, o.type, k.x, k.z);
                                hit(k, -1, 1.4f, 10, -6);
                            }
                        }
                        break;
                    case Track.OB_WAVE: {
                        float wl = waveLat(o, time);
                        if (!Float.isNaN(wl) && ds > 0 && ds < o.len && Math.abs(k.lat - wl) < 3.5f && k.y < 1.5f) {
                            float push = -o.side * 22;
                            k.kx = track.rx(k.idx) * push; k.kz = track.rz(k.idx) * push;
                            k.mudT = 0.5f;
                            if (k.splashCd <= 0) { k.splashCd = 1.5f; ev(EV_SPLASH, k.id, o.type, k.x, k.z); }
                        }
                        break;
                    }
                    case Track.OB_RIVER:
                        if (ds > 0 && ds < o.len && k.y < 0.4f) {
                            k.kx += track.rx(k.idx) * o.side * 40 * dt; k.kz += track.rz(k.idx) * o.side * 40 * dt;
                            k.mudT = 0.25f;
                            if (k.splashCd <= 0) { k.splashCd = 1.2f; ev(EV_SPLASH, k.id, o.type, k.x, k.z); }
                        }
                        break;
                }
            }
        }
        // monkeys dropping coconuts from the canopy
        if (track.coconutDrops) {
            dropTimer -= dt;
            if (dropTimer <= 0) {
                dropTimer = 1.9f + rng.nextFloat() * 1.2f;
                Kart k = karts[rng.nextInt(karts.length)];
                if (!k.finished && k.speed > 6) {
                    Drop d = new Drop();
                    float lead = k.speed * (0.9f + rng.nextFloat() * 0.8f) * 1.35f, side = (rng.nextFloat() - 0.5f) * 10;
                    d.x = k.x + k.fx() * lead + k.rx() * side; d.z = k.z + k.fz() * lead + k.rz() * side; d.t = 1.35f;
                    drops.add(d);
                    ev(EV_DROP, k.id, 0, d.x, d.z);
                }
            }
            for (Drop d : drops) {
                d.t -= dt;
                if (d.t <= 0) {
                    d.dead = true;
                    ev(EV_OBSTACLE, -1, OB_DROP, d.x, d.z);
                    for (Kart k : karts) if (dist2(k.x, k.z, d.x, d.z) < 2.3f * 2.3f && k.y < 2.5f) hit(k, -1, 0.9f, 3, -6);
                }
            }
            drops.removeIf(d -> d.dead);
        }
    }

    // ------------------------------------------------------------------ collisions
    private void collideKarts() {
        for (int i = 0; i < karts.length; i++) for (int j = i + 1; j < karts.length; j++) {
            Kart a = karts[i], b = karts[j];
            float dx = b.x - a.x, dz = b.z - a.z, d2 = dx * dx + dz * dz, min = KART_RADIUS * 2;
            if (d2 >= min * min || d2 < 1e-6f || Math.abs(a.y - b.y) > 2) continue;
            float d = (float) Math.sqrt(d2), nx = dx / d, nz = dz / d, over = min - d;
            float wa = a.weight, wb = b.weight, tot = wa + wb;
            a.x -= nx * over * (wb / tot); a.z -= nz * over * (wb / tot);
            b.x += nx * over * (wa / tot); b.z += nz * over * (wa / tot);
            float push = 9;
            a.kx -= nx * push * wb / tot * 2; a.kz -= nz * push * wb / tot * 2;
            b.kx += nx * push * wa / tot * 2; b.kz += nz * push * wa / tot * 2;
            if (a.pounceT > 0 || a.rocketT > 0) hit(b, a.id, 1.1f, 6, -5);
            if (b.pounceT > 0 || b.rocketT > 0) hit(a, b.id, 1.1f, 6, -5);
            if (a.bumpCd <= 0 || b.bumpCd <= 0) { ev(EV_BUMP, a.id, b.id, (a.x + b.x) / 2, (a.z + b.z) / 2); a.bumpCd = b.bumpCd = 0.4f; }
        }
    }

    // ------------------------------------------------------------------ places
    private void updatePlaces() {
        Arrays.sort(order, (p, q) -> {
            if (p.finished && q.finished) return Float.compare(p.finishTime, q.finishTime);
            if (p.finished) return -1; if (q.finished) return 1;
            return Float.compare(q.progress, p.progress);
        });
        for (int i = 0; i < order.length; i++) {
            Kart k = order[i];
            if (!k.finished) {
                if (i + 1 < k.place && k.id == 0 && started) ev(EV_PLACE_UP, k.id, i + 1, k.x, k.z);
                k.place = i + 1;
            }
        }
    }
    public Kart[] standings() { return order; }

    // ------------------------------------------------------------------ util
    static float dist2(float ax, float az, float bx, float bz) { float dx = ax - bx, dz = az - bz; return dx * dx + dz * dz; }
    static float lerpAngle(float a, float b, float t) { return a + Track.wrap(b - a) * t; }
}
