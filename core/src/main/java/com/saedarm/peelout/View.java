package com.saedarm.peelout;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.decals.CameraGroupStrategy;
import com.badlogic.gdx.graphics.g3d.decals.Decal;
import com.badlogic.gdx.graphics.g3d.decals.DecalBatch;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntMap;

/** Draws a Race in 3D: baked track chunks, karts with riders, items, particles, blob shadows. */
public final class View implements Disposable {
    public final PerspectiveCamera cam = new PerspectiveCamera(70, 1280, 720);
    private final ModelBatch batch = new ModelBatch();
    private final Environment env = new Environment();
    private final DecalBatch decals;
    private final Texture dotTex;
    private final TextureRegion dot, ring;
    private TextureRegion question;
    public final Art art;

    // world cache per track
    private final IntMap<Array<Art.Chunk>> worlds = new IntMap<>();
    private final IntMap<Model> backdrops = new IntMap<>();
    private Array<ModelInstance> chunkInst = new Array<>();
    private Array<Art.Chunk> chunks;
    private ModelInstance backdrop;
    private Track track; private Art.Theme theme;
    private final Color sky = new Color();

    // per-kart interpolation + instances
    private final float[] px = new float[8], pz = new float[8], ph = new float[8];
    private final ModelInstance[] kartI = new ModelInstance[8], racerI = new ModelInstance[8];
    private final Pool boxes, inner, bananas, bombs, machetes, coconuts, hives, bees, chickens, sporesP, fires, shields;
    private final Pool trapBases, trapJaws, boulders, dinos, logs, ropes, geysers, waves, rockets, dropNuts;
    private final Decal[] dropDecal = new Decal[16];
    private ModelInstance pedestal, previewKart, previewRacer; private int pvK = -1, pvR = -1;

    public float shake; private float time;
    public static final float SCALE = 0.62f;
    static final float[] SEAT = {0.6f, 0.55f, 0.45f, 0.35f, 0.85f, 0.4f};

    // particles (decals)
    static final int MAXP = 700;
    private final float[] pX = new float[MAXP], pY = new float[MAXP], pZ = new float[MAXP], pVX = new float[MAXP], pVY = new float[MAXP], pVZ = new float[MAXP];
    private final float[] pLife = new float[MAXP], pMax = new float[MAXP], pSize = new float[MAXP], pGrav = new float[MAXP];
    private final int[] pCol = new int[MAXP]; private final boolean[] pRing = new boolean[MAXP];
    private int pCount;
    private final Decal[] pDecal = new Decal[MAXP], shadowDecal = new Decal[24];
    private Decal qDecal; private final Array<Decal> qDecals = new Array<>(); private final Color boxCol = new Color();
    private final Vector3 tmp = new Vector3(), tmp2 = new Vector3(), camPos = new Vector3(), camLook = new Vector3();
    private boolean camInit;

    final class Pool {
        final Model m; final Array<ModelInstance> list = new Array<>(); int used;
        Pool(Model m) { this.m = m; }
        ModelInstance get() { if (used >= list.size) list.add(new ModelInstance(m)); return list.get(used++); }
        void reset() { used = 0; }
        void draw() { for (int i = 0; i < used; i++) batch.render(list.get(i), env); }
    }

    public View(Art art) {
        this.art = art;
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.58f, 0.58f, 0.62f, 1f));
        env.add(new DirectionalLight().set(0.85f, 0.82f, 0.75f, -0.45f, -1f, -0.3f));
        decals = new DecalBatch(new CameraGroupStrategy(cam));
        Pixmap pm = new Pixmap(64, 32, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0); pm.fill();
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            float d = (float) Math.hypot(x - 15.5, y - 15.5) / 15.5f;
            if (d < 1) { pm.setColor(1, 1, 1, Math.min(1, (1 - d) * 2.2f)); pm.drawPixel(x, y); }
            if (d < 1 && d > 0.7f) { pm.setColor(1, 1, 1, 1 - Math.abs(d - 0.85f) / 0.15f); pm.drawPixel(x + 32, y); }
        }
        dotTex = new Texture(pm); pm.dispose();
        dotTex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        dot = new TextureRegion(dotTex, 0, 0, 32, 32); ring = new TextureRegion(dotTex, 32, 0, 32, 32);
        for (int i = 0; i < MAXP; i++) pDecal[i] = Decal.newDecal(1, 1, dot, true);
        for (int i = 0; i < shadowDecal.length; i++) { shadowDecal[i] = Decal.newDecal(1, 1, dot, true); shadowDecal[i].setRotationX(-90); }
        boxes = new Pool(art.box); inner = new Pool(art.boxInner); bananas = new Pool(art.banana); bombs = new Pool(art.bomb);
        machetes = new Pool(art.machete); coconuts = new Pool(art.coconut); hives = new Pool(art.beehive); bees = new Pool(art.bee);
        chickens = new Pool(art.chicken); sporesP = new Pool(art.spores); fires = new Pool(art.fire); shields = new Pool(art.shield);
        trapBases = new Pool(art.flytrapBase); trapJaws = new Pool(art.flytrapJaw); boulders = new Pool(art.boulder); dinos = new Pool(art.dino);
        logs = new Pool(art.log); ropes = new Pool(art.rope); geysers = new Pool(art.geyser); waves = new Pool(art.wave); rockets = new Pool(art.rocket); dropNuts = new Pool(art.coconut);
        for (int i = 0; i < dropDecal.length; i++) dropDecal[i] = Decal.newDecal(1, 1, dot, true);
        pedestal = new ModelInstance(art.pedestal);
        cam.near = 0.5f; cam.far = 380f;
    }

    public void setQuestion(TextureRegion r) { question = r; qDecal = Decal.newDecal(1.1f, 1.1f, r, true); }

    public void setRace(Race r) {
        int key = indexOf(r.track.def);
        track = r.track; theme = Art.theme(track.def.theme);
        if (!worlds.containsKey(key)) { worlds.put(key, art.buildWorld(track)); backdrops.put(key, art.buildBackdrop(track)); }
        chunks = worlds.get(key);
        chunkInst = new Array<>();
        for (Art.Chunk c : chunks) chunkInst.add(new ModelInstance(c.model));
        backdrop = new ModelInstance(backdrops.get(key));
        int s = theme.sky; sky.set(((s >> 16) & 255) / 255f, ((s >> 8) & 255) / 255f, (s & 255) / 255f, 1);
        env.set(new ColorAttribute(ColorAttribute.Fog, sky));
        for (int i = 0; i < r.karts.length; i++) {
            Race.Kart k = r.karts[i];
            kartI[i] = new ModelInstance(art.kart(indexOf(k.kart), indexOf(k.racer)));
            racerI[i] = new ModelInstance(art.racers[indexOf(k.racer)]);
            px[i] = k.x; pz[i] = k.z; ph[i] = k.heading;
        }
        pCount = 0; camInit = false; shake = 0;
    }
    static int indexOf(Data.TrackDef d) { for (int i = 0; i < Data.TRACKS.length; i++) if (Data.TRACKS[i] == d) return i; return 0; }
    static int indexOf(Data.Kart d) { for (int i = 0; i < Data.KARTS.length; i++) if (Data.KARTS[i] == d) return i; return 0; }
    static int indexOf(Data.Racer d) { for (int i = 0; i < Data.RACERS.length; i++) if (Data.RACERS[i] == d) return i; return 0; }

    /** Call right before each Race.tick() so drawing can interpolate between ticks. */
    public void beforeTick(Race r) { for (int i = 0; i < r.karts.length; i++) { px[i] = r.karts[i].x; pz[i] = r.karts[i].z; ph[i] = r.karts[i].heading; } }

    public float ix(Race.Kart k, float a) { return px[k.id] + (k.x - px[k.id]) * a; }
    public float iz(Race.Kart k, float a) { return pz[k.id] + (k.z - pz[k.id]) * a; }
    public float ih(Race.Kart k, float a) { return ph[k.id] + Track.wrap(k.heading - ph[k.id]) * a; }

    // ------------------------------------------------------------------ camera modes
    /** Chase camera behind kart `follow`. */
    public void chase(Race r, Race.Kart k, float alpha, float dt, float dist, boolean lookBack) {
        float x = ix(k, alpha), z = iz(k, alpha), h = ih(k, alpha);
        float fx = MathUtils.cos(h), fz = MathUtils.sin(h);
        float back = (lookBack ? -1 : 1);
        float d = 8.5f * dist, up = 3.6f * dist;
        tmp.set(x - fx * d * back, up + k.y * 0.5f, z - fz * d * back);
        if (!camInit) { camPos.set(tmp); camLook.set(x, 1, z); camInit = true; }
        float f = 1 - (float) Math.exp(-dt * (lookBack ? 30 : (k.pounceT > 0 || k.boostT > 0 ? 16 : 10)));
        camPos.lerp(tmp, f);
        tmp2.set(x + fx * 5 * back, 1.3f + k.y * 0.6f, z + fz * 5 * back);
        camLook.lerp(tmp2, 1 - (float) Math.exp(-dt * 14));
        float wantFov = 68 + (k.boostT > 0 ? 10 : 0) + Math.min(6, Math.max(0, k.speed - 30) * 0.4f);
        cam.fieldOfView += (wantFov - cam.fieldOfView) * Math.min(1, dt * 4);
        applyCam(dt);
    }

    /** Slow cinematic orbit/follow for the title screen. */
    public void cinematic(Race r, Race.Kart k, float dt) {
        time += 0;
        float a = Gdx.graphics.getFrameId() * 0.004f;
        float x = k.x, z = k.z;
        tmp.set(x + MathUtils.cos(a) * 14, 5.5f, z + MathUtils.sin(a) * 14);
        if (!camInit) { camPos.set(tmp); camLook.set(x, 1, z); camInit = true; }
        camPos.lerp(tmp, 1 - (float) Math.exp(-dt * 3));
        camLook.lerp(tmp2.set(x, 1.2f, z), 1 - (float) Math.exp(-dt * 6));
        cam.fieldOfView = 60;
        applyCam(dt);
    }

    public void lookFrom(float x, float y, float z, float lx, float ly, float lz) {
        camPos.set(x, y, z); camLook.set(lx, ly, lz); cam.fieldOfView = 62; camInit = true; applyCam(0);
    }

    private void applyCam(float dt) {
        cam.viewportWidth = Gdx.graphics.getWidth(); cam.viewportHeight = Gdx.graphics.getHeight();
        cam.position.set(camPos);
        if (shake > 0) { cam.position.add(MathUtils.random(-1f, 1f) * shake, MathUtils.random(-1f, 1f) * shake * 0.6f, MathUtils.random(-1f, 1f) * shake); shake = Math.max(0, shake - dt * 3); }
        cam.up.set(0, 1, 0);
        cam.lookAt(camLook);
        cam.up.set(0, 1, 0);
        cam.update();
    }

    // ------------------------------------------------------------------ render
    public void render(Race r, float alpha, float dt) {
        time += dt;
        Gdx.gl.glClearColor(sky.r, sky.g, sky.b, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        stepParticles(dt);
        emitFromKarts(r, dt);

        batch.begin(cam);
        batch.render(backdrop, env);
        for (int i = 0; i < chunks.size; i++) {
            Art.Chunk c = chunks.get(i);
            if (cam.frustum.sphereInFrustum(c.center, c.radius) && c.center.dst2(cam.position) < (cam.far + c.radius) * (cam.far + c.radius)) batch.render(chunkInst.get(i), env);
        }
        // karts
        shields.reset(); rockets.reset();
        for (int i = 0; i < r.karts.length; i++) drawKart(r, r.karts[i], alpha);
        drawObstacles(r);
        // item boxes
        boxes.reset(); inner.reset();
        for (Track.Box b : r.track.boxes) {
            if (b.respawn > 0) continue;
            float bob = 1.6f + MathUtils.sin(time * 3 + b.lat) * 0.25f;
            ModelInstance bi = boxes.get();
            bi.transform.setToTranslation(b.x, bob, b.z).rotate(Vector3.Y, time * 70 + b.lat * 20).rotate(Vector3.X, 20).rotate(Vector3.Z, 15);
            boxCol.fromHsv((time * 120 + b.lat * 40) % 360, 0.55f, 1f); boxCol.a = 0.55f;
            ((ColorAttribute) bi.materials.get(0).get(ColorAttribute.Diffuse)).color.set(boxCol);
            ModelInstance ii = inner.get();
            ii.transform.setToTranslation(b.x, bob, b.z).rotate(Vector3.Y, -time * 120);
        }
        // projectiles
        bombs.reset(); machetes.reset(); coconuts.reset(); hives.reset(); bees.reset(); chickens.reset();
        for (Race.Proj p : r.projs) {
            switch (p.type) {
                case Race.P_BOMB: {
                    float pulse = p.landed ? 1 + 0.15f * MathUtils.sin(time * (8 + (1.6f - p.fuse) * 20)) : 1;
                    bombs.get().transform.setToTranslation(p.x, p.y, p.z).rotate(Vector3.Y, p.spin * 20).scl(0.9f * pulse);
                    if (p.landed && MathUtils.random() < 0.3f) spark(p.x + 0.2f, p.y + 1.1f, p.z, 0xFFB300, 0.4f);
                    break;
                }
                case Race.P_MACHETE: machetes.get().transform.setToTranslation(p.x, p.y, p.z).rotate(Vector3.Y, p.spin * 60).scl(1.3f); break;
                case Race.P_COCONUT: coconuts.get().transform.setToTranslation(p.x, 0.75f, p.z).rotate(Vector3.Y, -MathUtils.atan2(p.vz, p.vx) * MathUtils.radDeg).rotate(Vector3.Z, -p.spin * 70).scl(0.8f); break;
                case Race.P_BEEHIVE: {
                    hives.get().transform.setToTranslation(p.x, p.y, p.z).rotate(Vector3.Y, p.spin * 10);
                    for (int b = 0; b < 6; b++) {
                        float a = time * 7 + b * 1.05f;
                        bees.get().transform.setToTranslation(p.x + MathUtils.cos(a) * 1.8f, p.y + MathUtils.sin(a * 1.7f) * 0.6f, p.z + MathUtils.sin(a) * 1.8f).rotate(Vector3.Y, -a * MathUtils.radDeg - 90);
                    }
                    break;
                }
                case Race.P_CHICKEN:
                    chickens.get().transform.setToTranslation(p.x, p.y, p.z).rotate(Vector3.Y, -MathUtils.atan2(p.vz, p.vx) * MathUtils.radDeg).rotate(Vector3.Z, MathUtils.sin(p.age * 18) * 25).scl(1.1f);
                    break;
            }
        }
        // hazards
        bananas.reset(); sporesP.reset(); fires.reset();
        for (Race.Hazard h : r.hazards) {
            switch (h.type) {
                case Race.H_BANANA: bananas.get().transform.setToTranslation(h.x, 0.25f, h.z).rotate(Vector3.Y, h.x * 40).scl(1.1f); break;
                case Race.H_SPORES:
                    for (int s = 0; s < 6; s++) {
                        float a = s * 1.05f + h.age * 0.6f, rr = h.r * (0.3f + 0.4f * ((s * 37) % 10) / 10f);
                        float sc = h.r * 0.45f * (0.8f + 0.2f * MathUtils.sin(time * 2 + s)) * Math.min(1, h.life);
                        sporesP.get().transform.setToTranslation(h.x + MathUtils.cos(a) * rr, 1.5f + (s % 3) * 0.8f, h.z + MathUtils.sin(a) * rr).scl(sc);
                    }
                    break;
                case Race.H_FIRE: fires.get().transform.setToTranslation(h.x, 0, h.z).rotate(Vector3.Y, time * 90).scl(1.4f + 0.2f * MathUtils.sin(time * 20), 1.2f + 0.3f * MathUtils.sin(time * 15 + h.x), 1.4f); break;
            }
        }
        trapBases.draw(); trapJaws.draw(); boulders.draw(); dinos.draw(); logs.draw(); ropes.draw(); rockets.draw(); dropNuts.draw();
        bananas.draw(); bombs.draw(); machetes.draw(); coconuts.draw(); hives.draw(); bees.draw(); chickens.draw(); inner.draw();
        // translucent last
        boxes.draw(); sporesP.draw(); fires.draw(); geysers.draw(); waves.draw(); shields.draw();
        batch.end();

        // decals: shadows, "?" marks, particles
        for (int i = 0; i < r.karts.length && i < shadowDecal.length; i++) {
            Race.Kart k = r.karts[i];
            Decal d = shadowDecal[i];
            float sz = 3.4f / (1 + k.y * 0.15f);
            d.setDimensions(sz, sz * 0.8f);
            d.setPosition(ix(k, alpha), 0.09f, iz(k, alpha));
            d.setRotation(tmp.set(0, 1, 0), tmp2.set(MathUtils.cos(ih(k, alpha)), 0, MathUtils.sin(ih(k, alpha))));
            d.setColor(0, 0, 0, 0.35f);
            decals.add(d);
        }
        for (int i = 0; i < r.drops.size() && i < dropDecal.length; i++) {
            Race.Drop d = r.drops.get(i);
            Decal dd = dropDecal[i];
            float f = 1 - d.t / 1.35f;
            dd.setDimensions(1.5f + f * 3f, 1.5f + f * 3f);
            dd.setPosition(d.x, 0.1f, d.z);
            dd.setRotation(tmp.set(0, 1, 0), tmp2.set(1, 0, 0));
            dd.setColor(0.4f, 0, 0, 0.25f + 0.4f * f);
            decals.add(dd);
        }
        int qi = 0;
        if (qDecal != null) for (Track.Box b : r.track.boxes) {
            if (b.respawn > 0) continue;
            if (qi >= qDecals.size) qDecals.add(Decal.newDecal(1.2f, 1.2f, question, true));
            Decal q = qDecals.get(qi++);
            q.setPosition(b.x, 1.65f + MathUtils.sin(time * 3 + b.lat) * 0.25f, b.z);
            q.lookAt(cam.position, cam.up);
            decals.add(q);
        }
        for (int i = 0; i < pCount; i++) {
            Decal d = pDecal[i];
            float f = pLife[i] / pMax[i];
            int c = pCol[i];
            d.setTextureRegion(pRing[i] ? ring : dot);
            d.setColor(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, Math.min(1, f * 1.5f));
            float s = pSize[i] * (pRing[i] ? (1.6f - f) * 2 : (0.4f + 0.6f * f));
            d.setDimensions(s, s);
            d.setPosition(pX[i], pY[i], pZ[i]);
            d.lookAt(cam.position, cam.up);
            decals.add(d);
        }
        decals.flush();
    }

    private void drawKart(Race r, Race.Kart k, float alpha) {
        float x = ix(k, alpha), z = iz(k, alpha), h = ih(k, alpha);
        float yawDeg = -(h + k.visualDrift) * MathUtils.radDeg - k.spin * MathUtils.radDeg;
        float bob = MathUtils.sin(time * 22 + k.id) * 0.04f * Math.min(1, Math.abs(k.speed) / 20f);
        float roll = -k.in.steer * 4 - k.driftDir * 7;
        float sq = k.napT > 0 ? 0.92f : 1;
        ModelInstance ki = kartI[k.id];
        float pitch = k.onRamp ? 14 : k.y > 0.4f ? MathUtils.clamp(k.vy * 1.6f, -18, 20) : 0;
        float trick = k.trickT > 0 ? (1 - k.trickT / 0.5f) * 360 : 0;
        ki.transform.setToTranslation(x, k.y + bob, z).rotate(Vector3.Y, yawDeg).rotate(Vector3.Z, pitch).rotate(Vector3.X, roll + trick).scale(SCALE, SCALE * sq, SCALE);
        if (k.vy > 0 && k.stunned()) ki.transform.rotate(Vector3.Z, k.spin * 40);
        batch.render(ki, env);
        ModelInstance ri = racerI[k.id];
        int kart = indexOf(k.kart);
        float lean = -k.in.steer * 10;
        ri.transform.set(ki.transform).translate(-0.35f, SEAT[kart] + MathUtils.sin(time * 9 + k.id) * 0.05f, 0).rotate(Vector3.X, lean).scale(1.22f, 1.22f, 1.22f);
        if (k.stunned()) ri.transform.rotate(Vector3.Y, MathUtils.sin(time * 30) * 20);
        batch.render(ri, env);
        if (k.rocketT > 0) {
            ModelInstance rk = rockets.get();
            rk.transform.set(ki.transform).translate(-2.4f, 1.6f, 0).scale(0.9f, 0.9f, 0.9f);
            float fx = MathUtils.cos(h), fz = MathUtils.sin(h);
            for (int s = 0; s < 3; s++) spawn(x - fx * 3.4f + MathUtils.random(-0.3f, 0.3f), k.y + 1.0f, z - fz * 3.4f + MathUtils.random(-0.3f, 0.3f), -fx * 14, MathUtils.random(-1f, 1f), -fz * 14, 0.3f, 1.2f, s == 0 ? 0xFF3D00 : s == 1 ? 0xFFC400 : 0xFFFFFF, 0);
        }
        if (k.stallT > 0 && MathUtils.random() < 0.6f) spawn(x - MathUtils.cos(h) * 1.6f, 0.6f, z - MathUtils.sin(h) * 1.6f, MathUtils.random(-1f, 1f), 3, MathUtils.random(-1f, 1f), 0.8f, 1.4f, 0x757575, -1);
        if (k.shield > 0) {
            ModelInstance si = shields.get();
            si.transform.setToTranslation(x, k.y + 1.6f, z).scl(2.6f + MathUtils.sin(time * 6) * 0.1f);
        }
    }

    private void drawObstacles(Race r) {
        trapBases.reset(); trapJaws.reset(); boulders.reset(); dinos.reset(); logs.reset(); ropes.reset(); geysers.reset(); waves.reset(); dropNuts.reset();
        Track t = r.track; float now = r.time;
        for (Track.Obstacle o : t.obstacles) {
            int i = t.idxAt(o.s);
            float faceDeg = -MathUtils.atan2(t.tz[i], t.tx[i]) * MathUtils.radDeg; // +x along the road
            int st = Race.stage(o, now);
            float ph = Race.phase(o, now);
            switch (o.type) {
                case Track.OB_FLYTRAP: {
                    if (!cullOk(o.x, o.z)) break;
                    trapBases.get().transform.setToTranslation(o.x, 0, o.z).rotate(Vector3.Y, faceDeg + 180).scl(1.5f);
                    float open = st == 0 ? 14 + 6 * MathUtils.sin(time * 3 + o.x) : st == 1 ? 15 + 45 * Math.min(1, (ph - 2.2f) / 0.5f) + MathUtils.random(-3f, 3f) : Math.max(0, 60 - (ph - 3.0f) * 600);
                    trapJaws.get().transform.setToTranslation(o.x, 3.1f, o.z).rotate(Vector3.Y, faceDeg + 180).rotate(Vector3.Z, open).scl(1.9f);
                    trapJaws.get().transform.setToTranslation(o.x, 3.1f, o.z).rotate(Vector3.Y, faceDeg + 180).rotate(Vector3.X, 180).rotate(Vector3.Z, open * 0.3f).scl(1.9f);
                    break;
                }
                case Track.OB_GEYSER:
                    if (!cullOk(o.x, o.z)) break;
                    if (st == 1 && MathUtils.random() < 0.5f) spawn(o.x + MathUtils.random(-1f, 1f), 0.3f, o.z + MathUtils.random(-1f, 1f), 0, MathUtils.random(2f, 5f), 0, 0.4f, 0.7f, 0xFF6D00, 4);
                    if (st == 2) {
                        float f = Math.min(1, (ph - 3.4f) / 0.15f), end = Math.min(1, (o.period - ph) / 0.25f);
                        geysers.get().transform.setToTranslation(o.x, 0, o.z).rotate(Vector3.Y, time * 200).scale(1 + 0.1f * MathUtils.sin(time * 30), 12 * f * end, 1 + 0.1f * MathUtils.sin(time * 27));
                        for (int k = 0; k < 2; k++) spawn(o.x, 10 * f, o.z, MathUtils.random(-5f, 5f), MathUtils.random(4f, 10f), MathUtils.random(-5f, 5f), 0.8f, 1.2f, k == 0 ? 0xFF3D00 : 0xFFD54F, 14);
                    }
                    break;
                case Track.OB_BOULDER: {
                    float lat = r.boulderLat(o, now);
                    float bx = t.x[i] + t.rx(i) * lat, bz = t.z[i] + t.rz(i) * lat;
                    if (!cullOk(bx, bz)) break;
                    boulders.get().transform.setToTranslation(bx, 2.2f, bz).rotate(Vector3.Y, faceDeg).rotate(Vector3.X, lat * 26);
                    if (st == 2 && MathUtils.random() < 0.4f) spawn(bx, 0.3f, bz, MathUtils.random(-2f, 2f), 2, MathUtils.random(-2f, 2f), 0.6f, 1.2f, 0xBCAAA4, 2);
                    break;
                }
                case Track.OB_LOG: {
                    float lat = r.logLat(o, now), L = 9.5f;
                    float ang = MathUtils.asin(MathUtils.clamp(lat / L, -1, 1));
                    float lx = t.x[i] + t.rx(i) * lat, lz = t.z[i] + t.rz(i) * lat, ly = 11 - MathUtils.cos(ang) * L;
                    if (!cullOk(lx, lz)) break;
                    logs.get().transform.setToTranslation(lx, ly, lz).rotate(Vector3.Y, faceDeg).rotate(Vector3.X, -ang * MathUtils.radDeg);
                    for (int sd = -1; sd <= 1; sd += 2) {
                        float ox = t.tx[i] * sd * 1.8f, oz = t.tz[i] * sd * 1.8f;
                        ropes.get().transform.setToTranslation(t.x[i] + ox, 11, t.z[i] + oz).rotate(Vector3.Y, faceDeg).rotate(Vector3.X, 180 - ang * MathUtils.radDeg).scale(1, L - 0.6f, 1);
                    }
                    break;
                }
                case Track.OB_STAMPEDE:
                    for (int d = 0; d < 3; d++) {
                        float dl = r.dinoLat(o, d, now);
                        if (Float.isNaN(dl)) continue;
                        int j = t.wrapIdx(i + Math.round(Race.DINO_DS[d] / t.step()));
                        float dx = t.x[j] + t.rx(j) * dl, dz = t.z[j] + t.rz(j) * dl;
                        float run = MathUtils.sin(time * 14 + d) * 0.25f;
                        dinos.get().transform.setToTranslation(dx, Math.abs(run), dz).rotate(Vector3.Y, faceDeg + (o.side > 0 ? -90 : 90)).rotate(Vector3.Z, run * 12).scl(0.9f);
                        if (MathUtils.random() < 0.5f) spawn(dx, 0.4f, dz, MathUtils.random(-2f, 2f), MathUtils.random(1f, 3f), MathUtils.random(-2f, 2f), 0.9f, 2.2f, 0xBCAAA4, 0);
                    }
                    break;
                case Track.OB_WAVE: {
                    float wl = r.waveLat(o, now);
                    int mid = t.wrapIdx(i + Math.round(o.len / 2 / t.step()));
                    if (Float.isNaN(wl)) {
                        if (st == 1) { // swell building at the ocean edge
                            float f = (ph - 3.5f) / 1.5f, L = t.wallLat + 4;
                            float wx = t.x[mid] + t.rx(mid) * L * o.side, wz = t.z[mid] + t.rz(mid) * L * o.side;
                            waves.get().transform.setToTranslation(wx, 0, wz).rotate(Vector3.Y, faceDeg).scale(o.len, 0.4f + f * 2.6f, 6);
                        }
                        break;
                    }
                    float wx = t.x[mid] + t.rx(mid) * wl, wz = t.z[mid] + t.rz(mid) * wl;
                    waves.get().transform.setToTranslation(wx, 0, wz).rotate(Vector3.Y, faceDeg).scale(o.len, 3f, 6);
                    for (int k = 0; k < 3; k++) spawn(wx + t.tx[mid] * MathUtils.random(-o.len / 2, o.len / 2), 2.8f, wz + t.tz[mid] * MathUtils.random(-o.len / 2, o.len / 2), t.rx(mid) * -o.side * 6, MathUtils.random(2f, 5f), t.rz(mid) * -o.side * 6, 0.6f, 1.0f, 0xFFFFFF, 10);
                    break;
                }
                case Track.OB_RIVER:
                    if (MathUtils.random() < 0.3f) {
                        int j = t.wrapIdx(i + MathUtils.random(0, Math.round(o.len / t.step())));
                        float lat = MathUtils.random(-t.wallLat, t.wallLat);
                        spawn(t.x[j] + t.rx(j) * lat, 0.2f, t.z[j] + t.rz(j) * lat, t.rx(j) * o.side * 6, 0.5f, t.rz(j) * o.side * 6, 0.8f, 0.5f, 0xE1F5FE, 0);
                    }
                    break;
            }
        }
        for (Race.Drop d : r.drops) {
            if (d.t > 0.9f) continue;
            float y = 1 + d.t / 0.9f * 22;
            dropNuts.get().transform.setToTranslation(d.x, y, d.z).rotate(Vector3.X, d.t * 600).scl(1.1f);
        }
    }
    private boolean cullOk(float x, float z) { return cam.frustum.sphereInFrustum(x, 2, z, 8); }

    private void emitFromKarts(Race r, float dt) {
        for (Race.Kart k : r.karts) {
            float fx = k.fx(), fz = k.fz(), rx = k.rx(), rz = k.rz();
            float bx = k.x - fx * 1.5f, bz = k.z - fz * 1.5f;
            if (k.driftDir != 0 && k.y < 0.1f) {
                int col = k.driftTier == 0 ? 0xFFFFFF : k.driftTier == 1 ? 0x40C4FF : k.driftTier == 2 ? 0xFF9100 : 0xE040FB;
                for (int s = -1; s <= 1; s += 2) if (MathUtils.random() < 0.7f)
                    spawn(bx + rx * s * 1.0f, 0.25f, bz + rz * s * 1.0f, MathUtils.random(-2f, 2f) - fx * 3, MathUtils.random(2f, 5f), MathUtils.random(-2f, 2f) - fz * 3, 0.3f, k.driftTier == 0 ? 0.35f : 0.6f, col, 12);
            }
            if (k.boostT > 0) {
                for (int s = 0; s < 2; s++)
                    spawn(bx - fx * 0.5f + MathUtils.random(-0.4f, 0.4f), 0.7f, bz - fz * 0.5f + MathUtils.random(-0.4f, 0.4f), -fx * 8, MathUtils.random(0, 2f), -fz * 8, 0.25f, 0.9f, s == 0 ? 0xFF6D00 : 0xFFD54F, -3);
            }
            if (k.offroad && Math.abs(k.speed) > 8 && MathUtils.random() < 0.5f) {
                int c = theme.grass;
                spawn(bx, 0.3f, bz, MathUtils.random(-2f, 2f), MathUtils.random(2f, 4f), MathUtils.random(-2f, 2f), 0.45f, 0.6f, c, 12);
            }
            if (k.mudT > 0 && MathUtils.random() < 0.6f) spawn(bx, 0.3f, bz, MathUtils.random(-3f, 3f), MathUtils.random(3f, 6f), MathUtils.random(-3f, 3f), 0.5f, 0.6f, 0x5D4037, 16);
            if (k.napT > 0 && MathUtils.random() < 0.05f) spawn(k.x, 3.2f, k.z, 0, 1.5f, 0, 1.2f, 0.7f, 0x90CAF9, 0);
            if (k.sporeT > 0 && MathUtils.random() < 0.2f) spawn(k.x, 2.5f, k.z, MathUtils.random(-1f, 1f), 1, MathUtils.random(-1f, 1f), 0.8f, 0.8f, 0xB57BFF, 0);
            if (k.pounceT > 0) spawn(k.x - fx * 2, 1.0f, k.z - fz * 2, 0, 0, 0, 0.25f, 0.8f, 0xFFB74D, 0);
            if (k.stunned() && MathUtils.random() < 0.25f) {
                float a = time * 8;
                spawn(k.x + MathUtils.cos(a), 3.0f, k.z + MathUtils.sin(a), 0, 0.5f, 0, 0.4f, 0.5f, 0xFFEB3B, 0);
            }
            if (k.tongueT > 0 && k.tongueTarget >= 0) {
                Race.Kart t = r.karts[k.tongueTarget];
                for (int s = 0; s < 6; s++) { float f = s / 6f; spawn(k.x + (t.x - k.x) * f, 1.6f, k.z + (t.z - k.z) * f, 0, 0, 0, 0.05f, 0.5f, 0xFF4F8B, 0); }
            }
        }
        for (Race.Proj p : r.projs) {
            if (p.type == Race.P_BEEHIVE && MathUtils.random() < 0.3f) spawn(p.x, p.y, p.z, 0, 0, 0, 0.3f, 0.3f, 0xFFD000, 0);
            if (p.type == Race.P_MACHETE) spawn(p.x, p.y, p.z, 0, 0, 0, 0.12f, 0.5f, 0xFFFFFF, 0);
            if (p.type == Race.P_BOMB && !p.landed) spawn(p.x, p.y, p.z, 0, 0, 0, 0.25f, 0.4f, 0x9E9E9E, 0);
        }
    }

    // ------------------------------------------------------------------ particles
    public void spawn(float x, float y, float z, float vx, float vy, float vz, float life, float size, int color, float grav) {
        if (pCount >= MAXP) return;
        int i = pCount++;
        pX[i] = x; pY[i] = y; pZ[i] = z; pVX[i] = vx; pVY[i] = vy; pVZ[i] = vz;
        pLife[i] = pMax[i] = life; pSize[i] = size; pCol[i] = color; pGrav[i] = grav; pRing[i] = false;
    }
    public void ringFx(float x, float y, float z, float life, float size, int color) {
        spawn(x, y, z, 0, 0, 0, life, size, color, 0); pRing[pCount - 1] = true;
    }
    public void spark(float x, float y, float z, int color, float size) { spawn(x, y, z, MathUtils.random(-1f, 1f), MathUtils.random(1f, 3f), MathUtils.random(-1f, 1f), 0.3f, size, color, 6); }
    public void burst(float x, float y, float z, int n, float speed, float life, float size, int color, float grav) {
        for (int i = 0; i < n; i++) {
            float a = MathUtils.random(MathUtils.PI2), e = MathUtils.random(0.1f, 1.2f), s = speed * MathUtils.random(0.4f, 1f);
            spawn(x, y, z, MathUtils.cos(a) * s * MathUtils.cos(e), MathUtils.sin(e) * s, MathUtils.sin(a) * s * MathUtils.cos(e), life * MathUtils.random(0.6f, 1f), size * MathUtils.random(0.6f, 1.2f), color, grav);
        }
    }
    public void explosion(float x, float z) {
        burst(x, 1, z, 30, 16, 0.7f, 2.4f, 0xFF9100, 4);
        burst(x, 1, z, 20, 10, 0.9f, 1.8f, 0xFFEB3B, 2);
        burst(x, 1, z, 18, 6, 1.4f, 2.6f, 0x616161, -2);
        ringFx(x, 0.5f, z, 0.5f, 7, 0xFFFFFF);
    }
    private void stepParticles(float dt) {
        for (int i = 0; i < pCount; i++) {
            pLife[i] -= dt;
            if (pLife[i] <= 0) {
                int j = --pCount;
                pX[i] = pX[j]; pY[i] = pY[j]; pZ[i] = pZ[j]; pVX[i] = pVX[j]; pVY[i] = pVY[j]; pVZ[i] = pVZ[j];
                pLife[i] = pLife[j]; pMax[i] = pMax[j]; pSize[i] = pSize[j]; pCol[i] = pCol[j]; pGrav[i] = pGrav[j]; pRing[i] = pRing[j];
                i--; continue;
            }
            pVY[i] -= pGrav[i] * dt;
            pX[i] += pVX[i] * dt; pY[i] += pVY[i] * dt; pZ[i] += pVZ[i] * dt;
            if (pY[i] < 0.1f) { pY[i] = 0.1f; pVY[i] *= -0.3f; }
        }
    }

    // ------------------------------------------------------------------ menu preview
    /** Draws racer + kart spinning on a pedestal. offsetX shifts it across the screen (-1..1). */
    public void preview(int racer, int kart, float dt, float offsetX, int skyRgb) { preview(racer, kart, dt, offsetX, 0, skyRgb); }
    public void preview(int racer, int kart, float dt, float offsetX, float offsetY, int skyRgb) {
        time += dt;
        if (pvK != kart || pvR != racer) {
            previewKart = new ModelInstance(art.kart(kart, racer));
            previewRacer = new ModelInstance(art.racers[racer]);
            pvK = kart; pvR = racer;
        }
        Gdx.gl.glClearColor(((skyRgb >> 16) & 255) / 255f, ((skyRgb >> 8) & 255) / 255f, (skyRgb & 255) / 255f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        cam.viewportWidth = Gdx.graphics.getWidth(); cam.viewportHeight = Gdx.graphics.getHeight();
        cam.fieldOfView = 40;
        float dist = 17;
        cam.position.set(dist * 0.72f, 6.5f, dist * 0.69f);
        cam.up.set(0, 1, 0);
        cam.lookAt(0, 1.5f, 0);
        cam.update();
        // shift so the model sits off-center
        float aspect = cam.viewportWidth / cam.viewportHeight;
        tmp.set(cam.direction).crs(cam.up).nor();
        cam.position.add(tmp.scl(-offsetX * 6.2f * aspect / 1.78f));
        tmp.set(cam.up).nor();
        cam.position.add(tmp.scl(-offsetY * 6.2f));
        cam.update();
        env.remove(ColorAttribute.Fog);
        float spin = time * 40;
        pedestal.transform.setToRotation(Vector3.Y, spin).scale(0.62f, 1, 0.62f);
        previewKart.transform.setToRotation(Vector3.Y, spin).scale(1.05f, 1.05f, 1.05f).translate(0, 0.05f, 0);
        previewRacer.transform.set(previewKart.transform).translate(-0.35f, SEAT[kart] + MathUtils.sin(time * 3) * 0.06f, 0).scale(1.22f, 1.22f, 1.22f);
        batch.begin(cam);
        batch.render(pedestal, env); batch.render(previewKart, env); batch.render(previewRacer, env);
        batch.end();
        env.set(new ColorAttribute(ColorAttribute.Fog, sky));
    }

    @Override public void dispose() {
        batch.dispose(); decals.dispose(); dotTex.dispose();
    }
}
