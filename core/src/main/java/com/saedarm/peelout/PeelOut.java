package com.saedarm.peelout;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;

import java.util.Random;

/** Screens, input, HUD and the glue between Race (rules) and View (3D). */
public final class PeelOut extends ApplicationAdapter {
    enum S { TITLE, CHAR, KART, TRACK, CUP, RACE, RESULTS, STANDINGS, GARAGE, SETTINGS, HOWTO }

    private final String[] args; private final boolean android;
    private Save save; private Sfx sfx; private Art art; private View view; private Ui ui;
    private S screen = S.TITLE, settingsReturn = S.TITLE;
    private final Random rng = new Random();

    // flow
    private boolean gpMode; private int cup, cupRace; private final int[] gpPoints = new int[8];
    private int[] fieldRacers = new int[8], fieldKarts = new int[8];
    private int trackIdx;
    private Race race; private Bot[] bots; private Bot autopilot;
    private float acc, endTimer, bannerT, tickerT, titleT; private String banner = "", ticker = "";
    private Color bannerColor = Color.WHITE;
    private boolean paused;
    private int lastCoins, lastHitsBonus, lastPlace, gpBonus;
    private boolean confirmReset;
    private int[] prevGpPoints = new int[8];

    // title attract race
    private Race attract; private Bot[] attractBots;

    // debug flags
    private int peek = -1;
    private boolean autoplay, solo; private String shotFile; private float shotAt = -1, runT; private S startScreen;

    // input state
    private boolean backPressed; private int slidePtr = -1;

    public PeelOut(String[] args, boolean android) { this.args = args; this.android = android; }

    @Override public void create() {
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--autoplay": autoplay = true; break;
                case "--solo": solo = true; break;
                case "--shot": shotFile = args[++i]; shotAt = Float.parseFloat(args[++i]); break;
                case "--screen": startScreen = S.valueOf(args[++i]); break;
                case "--track": trackIdx = Integer.parseInt(args[++i]); break;
                case "--peek": peek = Integer.parseInt(args[++i]); break;
            }
        }
        save = new Save(); sfx = new Sfx(save); art = new Art(); view = new View(art); ui = new Ui();
        BitmapFont.Glyph g = ui.giant.getData().getGlyph('?');
        view.setQuestion(new TextureRegion(ui.giant.getRegion(g.page).getTexture(), g.srcX, g.srcY, g.width, g.height));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean touchUp(int x, int y, int p, int b) { ui.addTap(x, y); return true; }
            @Override public boolean keyDown(int k) {
                if (k == Input.Keys.BACK || k == Input.Keys.ESCAPE) backPressed = true;
                return true;
            }
        });
        newAttract();
        if (solo) { gpMode = false; setupField(); startRace(trackIdx); }
        else if (startScreen != null) { if (startScreen == S.RACE) { setupField(); startRace(trackIdx); } else go(startScreen); }
        sfx.music(screen == S.RACE);
    }

    @Override public void resize(int w, int h) { ui.resize(w, h); }

    // ================================================================== frame
    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        runT += dt;
        ui.poll();
        sfx.update(dt);
        boolean back = backPressed; backPressed = false;
        switch (screen) {
            case TITLE: title(dt, back); break;
            case CHAR: charSelect(dt, back); break;
            case KART: kartSelect(dt, back); break;
            case TRACK: trackSelect(dt, back); break;
            case CUP: cupSelect(dt, back); break;
            case RACE: raceFrame(dt, back); break;
            case RESULTS: results(dt, back); break;
            case STANDINGS: standings(dt, back); break;
            case GARAGE: garage(dt, back); break;
            case SETTINGS: settings(dt, back); break;
            case HOWTO: howto(dt, back); break;
        }
        if (save.showFps) { ui.text(ui.small, Gdx.graphics.getFramesPerSecond() + " fps", 8, ui.h() - 8, Color.WHITE, Align.left); }
        ui.flush();
        ui.taps.clear();
        if (shotFile != null && shotAt >= 0 && runT >= shotAt) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, -1, true);
            pm.dispose();
            Gdx.app.exit(); shotAt = -1;
        }
    }

    private void go(S s) {
        if (s == S.SETTINGS) settingsReturn = screen;
        screen = s; confirmReset = false;
        sfx.music(s == S.RACE);
        if (s != S.RACE) sfx.engine(0, false);
    }

    // ================================================================== background
    private void newAttract() {
        int t = rng.nextInt(Data.TRACKS.length);
        int[] rs = Sim.shuffle(rng, 8), vs = new int[8];
        for (int i = 0; i < 8; i++) vs[i] = rng.nextInt(Data.KARTS.length);
        attract = new Race(Data.TRACKS[t], rs, vs, new int[5], 1f, 2, rng.nextLong());
        attractBots = new Bot[8];
        for (int i = 0; i < 8; i++) attractBots[i] = Bot.make(2, 0, rng);
        attract.countdown = 0.01f;
        titleT = 0;
    }
    private void drawAttract(float dt) {
        if (race != null && screen == S.RACE) return;
        if (attract == null || attract.over() || titleT > 45) newAttract();
        if (view != null) { /* view bound to whatever race was last set */ }
        bindView(attract);
        acc += dt;
        while (acc >= Race.DT) {
            for (int i = 0; i < 8; i++) attractBots[i].drive(attract, attract.karts[i], null, Race.DT);
            view.beforeTick(attract); attract.tick(); attract.events.clear(); acc -= Race.DT;
        }
        titleT += dt;
        Race.Kart leader = attract.standings()[Math.min(2, (int) (titleT / 15) % 3)];
        view.cinematic(attract, leader, dt);
        view.render(attract, acc / Race.DT, dt);
    }
    private Race bound;
    private void bindView(Race r) { if (bound != r) { view.setRace(r); bound = r; } }

    // ================================================================== title
    private void title(float dt, boolean back) {
        drawAttract(dt);
        float w = ui.w(), h = ui.h();
        float wob = MathUtils.sin(runT * 2) * 3;
        ui.text(ui.giant, "PEEL", w / 2 - 70, h - 60 + wob, Ui.rgb(0xFFE135), Align.center, 0, 1.15f);
        ui.text(ui.giant, "OUT!", w / 2 + 90, h - 195 - wob, Ui.rgb(0xFF6B35), Align.center, 0, 1.15f);
        ui.text(ui.mid, "jungle kart chaos", w / 2, h - 340, Color.WHITE, Align.center);
        float bw = 330, bh = 84, cx = w / 2 - bw / 2, y = 250;
        if (ui.button(cx - bw / 2 - 20, y, bw, bh, "Quick Race", Ui.rgb(0x43A047), ui.big)) { click(); gpMode = false; go(S.CHAR); }
        if (ui.button(cx + bw / 2 + 20, y, bw, bh, "Grand Prix", Ui.rgb(0xE53935), ui.big)) { click(); gpMode = true; go(S.CHAR); }
        y -= 104;
        float sw = 220;
        if (ui.button(w / 2 - sw * 1.5f - 30, y, sw, 74, "Garage", Ui.rgb(0xFB8C00))) { click(); go(S.GARAGE); }
        if (ui.button(w / 2 - sw / 2, y, sw, 74, "Settings", Ui.rgb(0x1E88E5))) { click(); go(S.SETTINGS); }
        if (ui.button(w / 2 + sw / 2 + 30, y, sw, 74, "How To", Ui.rgb(0x8E24AA))) { click(); go(S.HOWTO); }
        coinBadge();
        ui.text(ui.small, "Races: " + save.racesRun + "   Wins: " + save.wins, 20, 34, Color.WHITE, Align.left);
        if (back && !android) Gdx.app.exit();
        if (back && android) Gdx.app.exit();
    }

    private void coinBadge() {
        float w = ui.w(), h = ui.h();
        ui.rrect(w - 250, h - 74, 230, 56, 28, Ui.DARK);
        ui.circle(w - 220, h - 46, 20, Ui.rgb(0xFFC107)); ui.circle(w - 220, h - 46, 13, Ui.rgb(0xFFE082));
        ui.text(ui.mid, String.valueOf(save.coins), w - 190, h - 30, Ui.rgb(0xFFE082), Align.left);
    }

    private void click() { sfx.play("click", 0.8f); }
    private void backSfx() { sfx.play("back", 0.8f); }

    private void header(String t) {
        ui.rrect(20, ui.h() - 96, ui.textWidth(ui.big, t) + 60, 76, 30, Ui.DARK);
        ui.text(ui.big, t, 50, ui.h() - 38, Ui.rgb(0xFFD23F), Align.left);
    }

    // ================================================================== racer select
    private void charSelect(float dt, boolean back) {
        view.preview(save.racer, save.kart, dt, 0.47f, 0.42f, 0x7FD6A8);
        header("Pick your racer");
        float x0 = 24, y0 = ui.h() - 140, cw = 270, chh = 96;
        for (int i = 0; i < Data.RACERS.length; i++) {
            Data.Racer r = Data.RACERS[i];
            float x = x0 + (i % 2) * (cw + 14), y = y0 - (i / 2 + 1) * (chh + 12);
            boolean sel = i == save.racer;
            if (sel) ui.rrect(x - 5, y - 5, cw + 10, chh + 10, 24, Ui.rgb(0xFFD23F));
            ui.rrect(x, y, cw, chh, 20, sel ? Ui.rgb(0x2B1D3A) : Ui.DARK);
            ui.circle(x + 46, y + chh / 2, 32, Ui.rgb(r.color)); ui.circle(x + 46, y + chh / 2, 16, Ui.rgb(r.color2));
            ui.text(ui.mid, r.name, x + 90, y + chh / 2 + 14, Color.WHITE, Align.left, 0, r.name.length() > 11 ? 0.78f : 1);
            if (ui.tapped(x, y, cw, chh)) { save.racer = i; sfx.play("select", 0.7f); }
        }
        Data.Racer r = Data.RACERS[save.racer];
        float px = ui.w() - 620, py = 112;
        ui.panel(px, py, 600, 286);
        ui.text(ui.big, r.name, px + 20, py + 274, Ui.rgb(r.color), Align.left, 0, 0.8f);
        ui.text(ui.small, r.blurb, px + 20, py + 214, Color.WHITE, Align.left, 560, 1);
        ui.text(ui.mid, "Power: " + r.powerName, px + 20, py + 174, Ui.rgb(0xFFD23F), Align.left);
        ui.text(ui.small, r.powerText, px + 20, py + 130, Color.WHITE, Align.left, 560, 1);
        statsMini(px + 20, py + 14, r.speed, r.accel, r.handling, r.weight);
        if (ui.button(24, 20, 200, 76, "Back", Ui.rgb(0x757575)) || back) { backSfx(); go(S.TITLE); }
        if (ui.button(ui.w() - 244, 20, 220, 76, "Next", Ui.rgb(0x43A047))) { click(); save.save(); go(S.KART); }
    }

    private void statsMini(float x, float y, int sp, int ac, int hd, int wt) {
        String[] n = {"SPD", "ACC", "TRN", "WGT"}; int[] v = {sp, ac, hd, wt};
        Color[] c = {Ui.rgb(0xFF7043), Ui.rgb(0x66BB6A), Ui.rgb(0x42A5F5), Ui.rgb(0xAB47BC)};
        for (int i = 0; i < 4; i++) {
            float bx = x + i * 140;
            ui.text(ui.small, n[i], bx, y + 50, Color.WHITE, Align.left);
            for (int p = 0; p < 5; p++) ui.rrect(bx + p * 19, y, 16, 22, 5, p < v[i] + 3 ? c[i] : new Color(0, 0, 0, 0.45f));
        }
    }

    // ================================================================== kart select
    private void kartSelect(float dt, boolean back) {
        view.preview(save.racer, save.kart, dt, 0.47f, 0.42f, 0x8FC9FF);
        header("Pick your ride");
        float x0 = 24, y0 = ui.h() - 140, cw = 270, chh = 96;
        for (int i = 0; i < Data.KARTS.length; i++) {
            Data.Kart k = Data.KARTS[i];
            float x = x0 + (i % 2) * (cw + 14), y = y0 - (i / 2 + 1) * (chh + 12);
            boolean sel = i == save.kart;
            if (sel) ui.rrect(x - 5, y - 5, cw + 10, chh + 10, 24, Ui.rgb(0xFFD23F));
            ui.rrect(x, y, cw, chh, 20, sel ? Ui.rgb(0x1D2B3A) : Ui.DARK);
            ui.text(ui.mid, k.name, x + cw / 2, y + chh / 2 + 14, Color.WHITE, Align.center);
            if (ui.tapped(x, y, cw, chh)) { save.kart = i; sfx.play("select", 0.7f); }
        }
        Data.Kart k = Data.KARTS[save.kart]; Data.Racer r = Data.RACERS[save.racer];
        float px = ui.w() - 620, py = 112;
        ui.panel(px, py, 600, 300);
        ui.text(ui.big, k.name, px + 20, py + 288, Ui.rgb(0x8FC9FF), Align.left, 0, 0.8f);
        ui.text(ui.small, k.blurb, px + 20, py + 232, Color.WHITE, Align.left, 560, 1);
        int[] u = save.upgrades;
        ui.bar(px + 20, py + 150, 560, "Speed", 5 + (r.speed + k.speed) * 1.1f + u[0] * 0.5f, Ui.rgb(0xFF7043));
        ui.bar(px + 20, py + 115, 560, "Accel", 5 + (r.accel + k.accel) * 1.1f + u[2] * 0.3f, Ui.rgb(0x66BB6A));
        ui.bar(px + 20, py + 80, 560, "Turning", 5 + (r.handling + k.handling) * 1.1f + u[1] * 0.5f, Ui.rgb(0x42A5F5));
        ui.bar(px + 20, py + 45, 560, "Weight", 5 + (r.weight + k.weight) * 1.1f, Ui.rgb(0xAB47BC));
        ui.bar(px + 20, py + 10, 560, "Drift", 5 + k.drift * 1.6f + u[2] * 0.4f, Ui.rgb(0xFFCA28));
        if (ui.button(24, 20, 200, 76, "Back", Ui.rgb(0x757575)) || back) { backSfx(); go(S.CHAR); }
        if (ui.button(ui.w() - 244, 20, 220, 76, "Next", Ui.rgb(0x43A047))) { click(); save.save(); go(gpMode ? S.CUP : S.TRACK); }
    }

    // ================================================================== track select
    private final Track[] trackCache = new Track[Data.TRACKS.length];
    private Track trackOf(int i) { if (trackCache[i] == null) trackCache[i] = new Track(Data.TRACKS[i]); return trackCache[i]; }

    private void menuBg(int rgb) {
        Gdx.gl.glClearColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, 1);
        Gdx.gl.glClear(com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT | com.badlogic.gdx.graphics.GL20.GL_DEPTH_BUFFER_BIT);
        // leafy blobs
        for (int i = 0; i < 14; i++) {
            float x = (i * 173) % ui.w(), y = (i * 97) % ui.h();
            ui.ellipse(x, y, 260, 120, i * 37 + MathUtils.sin(runT * 0.5f + i) * 6, new Color(0.15f, 0.55f + (i % 3) * 0.08f, 0.25f, 0.35f));
        }
    }

    private void trackSelect(float dt, boolean back) {
        menuBg(0x2E7D32);
        header("Pick a track");
        float cw = (ui.w() - 24 * 2 - 18 * 3) / 4, chh = 196;
        for (int i = 0; i < Data.TRACKS.length; i++) {
            float x = 24 + (i % 4) * (cw + 18), y = ui.h() - 128 - (i / 4 + 1) * (chh + 16);
            boolean sel = i == save.lastTrack;
            if (sel) ui.rrect(x - 5, y - 5, cw + 10, chh + 10, 24, Ui.rgb(0xFFD23F));
            ui.rrect(x, y, cw, chh, 20, Ui.DARK);
            drawTrackOutline(trackOf(i), x + 10, y + 52, cw - 20, chh - 100, Ui.rgb(Art.theme(Data.TRACKS[i].theme).road));
            ui.text(ui.mid, Data.TRACKS[i].name, x + cw / 2, y + chh - 12, Color.WHITE, Align.center, 0, Data.TRACKS[i].name.length() > 14 ? 0.72f : 0.85f);
            String best = save.bestPlace[i] > 0 ? "Best: " + ordinal(save.bestPlace[i]) + "  " + time(save.bestTime[i]) : "Not raced yet";
            ui.text(ui.small, best, x + cw / 2, y + 36, Ui.rgb(0xFFE082), Align.center);
            if (ui.tapped(x, y, cw, chh)) { if (save.lastTrack == i) { startQuick(); return; } save.lastTrack = i; sfx.play("select", 0.7f); }
        }
        Data.TrackDef d = Data.TRACKS[save.lastTrack];
        ui.text(ui.small, d.blurb + "   " + d.laps + " laps", ui.w() / 2, 164, Color.WHITE, Align.center);
        difficultyRow(ui.w() / 2 - 330, 20);
        if (ui.button(24, 20, 180, 76, "Back", Ui.rgb(0x757575)) || back) { backSfx(); go(S.KART); }
        if (ui.button(ui.w() - 224, 20, 200, 76, "Race!", Ui.rgb(0xE53935), ui.big)) startQuick();
    }

    private void startQuick() { click(); save.save(); gpMode = false; setupField(); startRace(save.lastTrack); }

    private void difficultyRow(float x, float y) {
        ui.text(ui.small, "Bots:", x - 10, y + 52, Color.WHITE, Align.right);
        for (int i = 0; i < 4; i++) {
            Color c = i == save.difficulty ? Ui.rgb(new int[]{0x66BB6A, 0x29B6F6, 0xFFA726, 0xEF5350}[i]) : Ui.rgb(0x455A64);
            if (ui.button(x + i * 168, y, 156, 76, Data.DIFFICULTY[i], c, ui.mid)) { save.difficulty = i; click(); }
        }
        float mul = Bot.speedMul(save.difficulty, save.upgradeTotal());
        ui.text(ui.small, "bot top speed " + Math.round(mul * 100) + "% (rises as you upgrade)", x + 336, y + 112, Ui.rgb(0xFFE082), Align.center);
    }

    private void drawTrackOutline(Track t, float x, float y, float w, float h, Color c) {
        float minx = 1e9f, maxx = -1e9f, minz = 1e9f, maxz = -1e9f;
        for (int i = 0; i < t.n; i++) { minx = Math.min(minx, t.x[i]); maxx = Math.max(maxx, t.x[i]); minz = Math.min(minz, t.z[i]); maxz = Math.max(maxz, t.z[i]); }
        float s = Math.min(w / (maxx - minx), h / (maxz - minz));
        float ox = x + (w - (maxx - minx) * s) / 2, oy = y + (h - (maxz - minz) * s) / 2;
        for (int i = 0; i < t.n; i += 2) {
            int j = (i + 2) % t.n;
            ui.line(ox + (t.x[i] - minx) * s, oy + (maxz - t.z[i]) * s, ox + (t.x[j] - minx) * s, oy + (maxz - t.z[j]) * s, 7, c);
        }
        ui.circle(ox + (t.x[0] - minx) * s, oy + (maxz - t.z[0]) * s, 7, Color.WHITE);
    }

    // ================================================================== cup select
    private void cupSelect(float dt, boolean back) {
        menuBg(0x6A1B9A);
        header("Grand Prix");
        float cw = (ui.w() - 48 - 18 * 3) / 4, chh = 380;
        int[] cols = {0xFFD23F, 0x8D6E63, 0xFF5722, 0x29B6F6};
        for (int i = 0; i < Data.CUPS.length; i++) {
            float x = 24 + i * (cw + 18), y = ui.h() - 140 - chh;
            boolean sel = i == cup;
            if (sel) ui.rrect(x - 5, y - 5, cw + 10, chh + 10, 24, Ui.rgb(0xFFD23F));
            ui.rrect(x, y, cw, chh, 20, Ui.DARK);
            ui.circle(x + cw / 2, y + chh - 70, 44, Ui.rgb(cols[i])); ui.rect(x + cw / 2 - 10, y + chh - 140, 20, 40, Ui.rgb(cols[i])); ui.rrect(x + cw / 2 - 40, y + chh - 150, 80, 18, 6, Ui.rgb(cols[i]));
            ui.text(ui.mid, Data.CUP_NAMES[i], x + cw / 2, y + chh - 160, Color.WHITE, Align.center, 0, 0.85f);
            for (int t = 0; t < Data.CUPS[i].length; t++)
                ui.text(ui.small, Data.TRACKS[Data.CUPS[i][t]].name, x + cw / 2, y + chh - 210 - t * (Data.CUPS[i].length > 4 ? 22 : 34), Ui.rgb(0xE0E0E0), Align.center, 0, Data.CUPS[i].length > 4 ? 0.8f : 1);
            if (save.cupBest[i] > 0) ui.text(ui.small, "Best: " + ordinal(save.cupBest[i]), x + cw / 2, y + 28, Ui.rgb(0xFFE082), Align.center);
            if (ui.tapped(x, y, cw, chh)) { if (cup == i) { startCup(); return; } cup = i; sfx.play("select", 0.7f); }
        }
        difficultyRow(ui.w() / 2 - 330, 20);
        if (ui.button(24, 20, 180, 76, "Back", Ui.rgb(0x757575)) || back) { backSfx(); go(S.KART); }
        if (ui.button(ui.w() - 224, 20, 200, 76, "Start!", Ui.rgb(0xE53935), ui.big)) startCup();
    }
    private void startCup() {
        click(); save.save(); gpMode = true; cupRace = 0;
        java.util.Arrays.fill(gpPoints, 0);
        setupField();
        startRace(Data.CUPS[cup][0]);
    }

    // ================================================================== race setup
    private void setupField() {
        fieldRacers[0] = save.racer; fieldKarts[0] = save.kart;
        int n = 1;
        for (int i = 0; i < Data.RACERS.length && n < 8; i++) if (i != save.racer) { fieldRacers[n] = i; fieldKarts[n] = rng.nextInt(Data.KARTS.length); n++; }
    }

    private void startRace(int ti) {
        trackIdx = ti;
        int upg = save.upgradeTotal();
        race = new Race(Data.TRACKS[ti], fieldRacers, fieldKarts, save.upgrades, Bot.speedMul(save.difficulty, upg), save.difficulty, rng.nextLong());
        bots = new Bot[8];
        for (int i = 1; i < 8; i++) bots[i] = Bot.make(save.difficulty, upg, rng);
        autopilot = new Bot(0.75f, 0.6f, 1, rng.nextLong());
        bindView(race);
        acc = 0; endTimer = -1; paused = false; banner = ""; bannerT = 0; ticker = ""; tickerT = 0;
        go(S.RACE);
    }

    // ================================================================== race frame
    private void raceFrame(float dt, boolean back) {
        bindView(race);
        if (back) { if (paused) { paused = false; sfx.resumeAll(); } else { paused = true; sfx.pauseAll(); } }
        Race.Kart me = race.player();
        if (!paused) {
            acc += dt;
            int steps = 0;
            while (acc >= Race.DT && steps < 6) {
                readPlayer(me);
                for (int i = 1; i < 8; i++) bots[i].drive(race, race.karts[i], me, Race.DT);
                if (me.finished || autoplay) autopilot.drive(race, me, null, Race.DT);
                view.beforeTick(race);
                race.tick();
                handleEvents();
                acc -= Race.DT; steps++;
            }
            if (steps >= 6) acc = 0;
            if (race.over()) {
                if (endTimer < 0) endTimer = 1.2f;
                endTimer -= dt;
                if (endTimer <= 0) { finishRace(); return; }
            }
            sfx.engine(MathUtils.clamp(Math.abs(me.speed) / (me.topSpeed * 1.3f), 0, 1), race.started || race.countdown < 3);
        }
        boolean lookBack = !paused && (Gdx.input.isKeyPressed(Input.Keys.B));
        if (peek >= 0) peekCam(dt); else view.chase(race, me, acc / Race.DT, paused ? 0 : dt, save.camDist, lookBack);
        view.render(race, acc / Race.DT, paused ? 0 : dt);
        hud(dt, me);
        if (!paused) controls(me, false);
        if (paused) pauseMenu();
    }

    /** Debug: park the camera on ramp/obstacle number `peek` (ramps first, then obstacles). */
    private void peekCam(float dt) {
        Track t = race.track;
        float fs, lat = 0;
        if (peek < t.ramps.size()) { fs = t.ramps.get(peek).s; lat = t.ramps.get(peek).lat; }
        else { Track.Obstacle o = t.obstacles.get(Math.min(peek - t.ramps.size(), t.obstacles.size() - 1)); fs = o.s; lat = o.lat; }
        float bs = fs - 15;
        view.lookFrom(t.posX(bs, lat * 0.5f), 5.5f, t.posZ(bs, lat * 0.5f), t.posX(fs + 2, lat), 2f, t.posZ(fs + 2, lat));
    }

    private float tiltRaw() {
        float a = Gdx.input.getAccelerometerY();
        if (Gdx.input.getRotation() == 270) a = -a;
        return a;
    }

    private void readPlayer(Race.Kart me) {
        Race.Input in = me.in;
        float steer = 0; boolean gas = save.autoGas, brake = false, drift = false;
        // keyboard
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) steer -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) steer += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) gas = true;
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) brake = true;
        if (Gdx.input.isKeyPressed(Input.Keys.SPACE) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) drift = true;
        if (Gdx.input.isKeyJustPressed(Input.Keys.X) || Gdx.input.isKeyJustPressed(Input.Keys.J) || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) in.item = true;
        if (Gdx.input.isKeyJustPressed(Input.Keys.C) || Gdx.input.isKeyJustPressed(Input.Keys.K)) in.power = true;
        // touch controls
        Ctl c = layout();
        if (save.steerMode == 0) {
            float t = (tiltRaw() - save.tiltZero) * (save.invertTilt ? -1 : 1);
            float s = t / (4.2f / save.tiltSens);
            if (Math.abs(s) < 0.06f) s = 0;
            steer += MathUtils.clamp(s, -1, 1);
        } else if (save.steerMode == 1) {
            if (ui.held(c.lx, c.ly, c.lw, c.lh)) steer -= 1;
            if (ui.held(c.rx, c.ry, c.lw, c.lh)) steer += 1;
        } else {
            // slide: finger anywhere in the steering zone, offset from where it landed
            if (slidePtr >= 0 && !ui.ptrDown[slidePtr]) slidePtr = -1;
            if (slidePtr < 0) for (int i = 0; i < 10; i++) if (ui.ptrDown[i] && inside(ui.ptrStartX[i], ui.ptrStartY[i], c.zx, c.zy, c.zw, c.zh)) { slidePtr = i; break; }
            if (slidePtr >= 0) steer += MathUtils.clamp((ui.ptrX[slidePtr] - ui.ptrStartX[slidePtr]) / 110f, -1, 1);
        }
        if (!save.autoGas && ui.held(c.gx, c.gy, c.gw, c.gh)) gas = true;
        if (ui.held(c.bx, c.by, c.bw, c.bh)) brake = true;
        if (ui.held(c.dx, c.dy, c.dw, c.dh)) drift = true;
        in.steer = MathUtils.clamp(steer, -1, 1);
        in.gas = gas; in.brake = brake; in.drift = drift; in.back = brake;
        if (drift && !lastDrift) in.trick = true; // tap DRIFT in the air off a ramp = trick
        lastDrift = drift;
        if (pendingItem) { in.item = true; pendingItem = false; }
        if (pendingPower) { in.power = true; pendingPower = false; }
    }
    private boolean pendingItem, pendingPower, lastDrift;
    private static boolean inside(float px, float py, float x, float y, float w, float h) { return px >= x && px <= x + w && py >= y && py <= y + h; }

    /** On-screen control rectangles (UI coords). */
    private static final class Ctl { float lx, ly, lw, lh, rx, ry, zx, zy, zw, zh, gx, gy, gw, gh, bx, by, bw, bh, dx, dy, dw, dh, ix, iy, iw, ih, px, py, pw, ph; }
    private final Ctl ctl = new Ctl();
    private Ctl layout() {
        float s = save.buttonScale, W = ui.w();
        Ctl c = ctl;
        c.lw = 150 * s; c.lh = 150 * s;
        c.lx = 30; c.ly = 30; c.rx = 30 + c.lw + 24 * s; c.ry = 30;
        c.zx = 0; c.zy = 0; c.zw = W * 0.45f; c.zh = ui.h() * 0.6f;
        c.dw = 170 * s; c.dh = 170 * s; c.dx = W - 30 - c.dw; c.dy = 30;
        c.iw = 135 * s; c.ih = 135 * s; c.ix = c.dx - c.iw - 20 * s; c.iy = 40;
        c.pw = 135 * s; c.ph = 110 * s; c.px = W - 30 - c.pw - 18 * s; c.py = c.dy + c.dh + 20 * s;
        c.bw = 135 * s; c.bh = 95 * s; c.bx = c.ix; c.by = c.iy + c.ih + 20 * s;
        c.gw = 135 * s; c.gh = 135 * s; c.gx = c.ix - c.gw - 20 * s; c.gy = 40;
        if (save.steerMode == 0 && save.autoGas) { /* nothing on the left needed */ }
        if (save.leftHanded) {
            c.lx = W - c.lx - c.lw; c.rx = W - c.rx - c.lw; float t = c.lx; c.lx = c.rx; c.rx = t;
            c.zx = W - c.zx - c.zw;
            c.dx = W - c.dx - c.dw; c.ix = W - c.ix - c.iw; c.px = W - c.px - c.pw; c.bx = W - c.bx - c.bw; c.gx = W - c.gx - c.gw;
        }
        return c;
    }

    private void controls(Race.Kart me, boolean drawOnly) {
        Ctl c = layout();
        Color base = new Color(1, 1, 1, 0.22f), on = new Color(1, 1, 1, 0.45f);
        if (save.steerMode == 1) {
            ui.rrect(c.lx, c.ly, c.lw, c.lh, 36, ui.held(c.lx, c.ly, c.lw, c.lh) ? on : base);
            ui.rrect(c.rx, c.ry, c.lw, c.lh, 36, ui.held(c.rx, c.ry, c.lw, c.lh) ? on : base);
            float m = c.lw * 0.28f;
            ui.tri(c.lx + m, c.ly + c.lh / 2, c.lx + c.lw - m, c.ly + c.lh - m, c.lx + c.lw - m, c.ly + m, Color.WHITE);
            ui.tri(c.rx + c.lw - m, c.ry + c.lh / 2, c.rx + m, c.ry + m, c.rx + m, c.ry + c.lh - m, Color.WHITE);
        } else if (save.steerMode == 2) {
            float cx = c.zx + c.zw / 2, cy = 110;
            ui.rrect(cx - 200, cy - 14, 400, 28, 14, base);
            float knob = cx + me.in.steer * 180;
            ui.circle(knob, cy, 34, slidePtr >= 0 ? on : base);
            ui.text(ui.small, "slide to steer", cx, cy + 70, new Color(1, 1, 1, 0.6f), Align.center);
        } else {
            float cx = save.leftHanded ? ui.w() - 150 : 150, cy = 90;
            ui.rrect(cx - 110, cy - 10, 220, 20, 10, base);
            ui.circle(cx + me.in.steer * 100, cy, 22, on);
            ui.text(ui.small, "TILT", cx, cy + 50, new Color(1, 1, 1, 0.6f), Align.center);
        }
        // drift
        boolean dh = ui.held(c.dx, c.dy, c.dw, c.dh);
        Color dcol = me.driftTier == 0 ? (dh ? on : base) : me.driftTier == 1 ? new Color(0.25f, 0.77f, 1, 0.7f) : me.driftTier == 2 ? new Color(1, 0.57f, 0, 0.75f) : new Color(0.88f, 0.25f, 0.98f, 0.8f);
        ui.circle(c.dx + c.dw / 2, c.dy + c.dh / 2, c.dw / 2, dcol);
        ui.text(ui.mid, "DRIFT", c.dx + c.dw / 2, c.dy + c.dh / 2 + 14, Color.WHITE, Align.center);
        // item
        boolean hasItem = me.item != Data.ITEM_NONE && me.rouletteT <= 0;
        ui.circle(c.ix + c.iw / 2, c.iy + c.ih / 2, c.iw / 2, hasItem ? new Color(1, 0.82f, 0.25f, 0.6f) : base);
        if (hasItem) itemIcon(me.item, c.ix + c.iw / 2, c.iy + c.ih / 2, c.iw * 0.32f);
        else ui.text(ui.small, "ITEM", c.ix + c.iw / 2, c.iy + c.ih / 2 + 10, Color.WHITE, Align.center);
        if (ui.held(c.ix, c.iy, c.iw, c.ih) && hasItem && !itemHeldLast) pendingItem = true;
        itemHeldLast = ui.held(c.ix, c.iy, c.iw, c.ih);
        // power
        boolean ready = me.power >= 1;
        Color pc = Ui.rgb(me.racer.color); pc.a = ready ? 0.5f + 0.3f * MathUtils.sin(runT * 10) : 0.25f;
        ui.rrect(c.px, c.py, c.pw, c.ph, 28, ready ? pc : base);
        ui.rrect(c.px + 10, c.py + 10, (c.pw - 20) * me.power, 12, 6, Ui.rgb(me.racer.color));
        ui.text(ui.small, ready ? "POWER!" : "power", c.px + c.pw / 2, c.py + c.ph / 2 + 18, Color.WHITE, Align.center);
        if (ui.held(c.px, c.py, c.pw, c.ph) && !powerHeldLast) pendingPower = true;
        powerHeldLast = ui.held(c.px, c.py, c.pw, c.ph);
        // brake
        ui.rrect(c.bx, c.by, c.bw, c.bh, 26, ui.held(c.bx, c.by, c.bw, c.bh) ? on : base);
        ui.text(ui.small, "BRAKE", c.bx + c.bw / 2, c.by + c.bh / 2 + 10, Color.WHITE, Align.center);
        if (!save.autoGas) {
            ui.rrect(c.gx, c.gy, c.gw, c.gh, 30, ui.held(c.gx, c.gy, c.gw, c.gh) ? new Color(0.3f, 0.9f, 0.3f, 0.6f) : base);
            ui.text(ui.mid, "GAS", c.gx + c.gw / 2, c.gy + c.gh / 2 + 14, Color.WHITE, Align.center);
        }
    }
    private boolean itemHeldLast, powerHeldLast;

    // ================================================================== HUD
    private static final String[] PLACE_COLORS = {"FFD23F", "E0E0E0", "FF9E5E", "FFFFFF"};
    private void hud(float dt, Race.Kart me) {
        float w = ui.w(), h = ui.h();
        // place + lap
        int pl = me.place;
        Color pcol = Ui.rgb(Integer.parseInt(PLACE_COLORS[Math.min(3, pl - 1)], 16));
        ui.text(ui.huge, ordinal(pl), 30, h - 20, pcol, Align.left);
        int lapShown = Math.max(1, Math.min(race.track.def.laps, me.lap + 1));
        ui.text(ui.mid, "LAP " + lapShown + "/" + race.track.def.laps, 34, h - 128, Color.WHITE, Align.left);
        ui.text(ui.small, time(race.time), 34, h - 172, Ui.rgb(0xFFE082), Align.left);
        // item slot
        float sx = w / 2 - 60, sy = h - 136;
        ui.rrect(sx - 6, sy - 6, 132, 132, 30, Ui.rgb(0xFFD23F));
        ui.rrect(sx, sy, 120, 120, 26, Ui.DARK);
        if (me.rouletteT > 0) { itemIcon(me.rouletteShow, sx + 60, sy + 60, 34); if ((int) (race.time * 14) != rouletteLast) { rouletteLast = (int) (race.time * 14); sfx.play("roulette", 0.35f); } }
        else if (me.item != Data.ITEM_NONE) { itemIcon(me.item, sx + 60, sy + 60, 36); if (me.itemCount > 1) ui.text(ui.mid, "x" + me.itemCount, sx + 116, sy + 30, Color.WHITE, Align.right); }
        // power meter
        float bw = 260, bx = w / 2 - bw / 2, by = sy - 40;
        ui.rrect(bx, by, bw, 26, 13, new Color(0, 0, 0, 0.55f));
        Color pc = Ui.rgb(me.racer.color);
        if (me.power >= 1) pc.lerp(Color.WHITE, 0.4f + 0.4f * MathUtils.sin(runT * 12));
        ui.rrect(bx + 3, by + 3, (bw - 6) * me.power, 20, 10, pc);
        ui.text(ui.small, me.racer.powerName + (me.power >= 1 ? " READY" : ""), w / 2, by - 8, Color.WHITE, Align.center);
        // pause button
        if (ui.button(w - 104, h - 100, 80, 80, "II", Ui.rgb(0x546E7A))) { paused = true; sfx.pauseAll(); click(); }
        minimap(w - 250, h - 330, 220, 210);
        // overlays
        if (me.sporeT > 0) for (int i = 0; i < 9; i++) ui.circle((i * 211 + 90) % w, (i * 137 + 120) % h, 150 + 30 * MathUtils.sin(runT * 2 + i), new Color(0.6f, 0.4f, 0.9f, 0.32f * Math.min(1, me.sporeT)));
        if (me.napT > 0) { ui.rect(0, 0, w, h, new Color(0.2f, 0.3f, 0.7f, 0.18f)); ui.text(ui.big, "z z z", w / 2 + 200, h / 2 + 140 + MathUtils.sin(runT * 3) * 10, Ui.rgb(0xBBDEFB), Align.center); }
        // countdown / banners
        if (!race.started) {
            int c = (int) Math.ceil(race.countdown);
            if (c <= 3 && c > 0) ui.text(ui.giant, String.valueOf(c), w / 2, h / 2 + 90, Ui.rgb(0xFFD23F), Align.center, 0, 1 + (race.countdown % 1) * 0.4f);
            ui.text(ui.mid, me.rsHeld ? "...hold it..." : "Hold DRIFT when the 2 shows for a ROCKET START", w / 2, h - 215, Color.WHITE, Align.center);
        }
        if (bannerT > 0) {
            bannerT -= dt;
            float pop = Math.min(1, (1.6f - bannerT) * 6);
            ui.text(ui.huge, banner, w / 2, h / 2 + 120, bannerColor, Align.center, 0, 0.6f + 0.4f * pop);
        }
        if (tickerT > 0) { tickerT -= dt; ui.text(ui.small, ticker, w / 2, h - 236, Ui.rgb(0xFFE082), Align.center); }
        if (me.finished) ui.text(ui.big, "FINISHED " + ordinal(me.place) + "!", w / 2, h / 2 - 20, Ui.rgb(0xFFD23F), Align.center);
        if (me.rampAir && !me.trickDone && me.vy > -4) ui.text(ui.big, "TAP DRIFT: TRICK!", w / 2, h / 2 - 40, Ui.rgb(0x7FDBFF), Align.center, 0, 0.8f + 0.1f * MathUtils.sin(runT * 20));
    }
    private int rouletteLast;

    private void minimap(float x, float y, float w, float h) {
        Track t = race.track;
        ui.rrect(x, y, w, h, 20, new Color(0, 0, 0, 0.35f));
        float minx = 1e9f, maxx = -1e9f, minz = 1e9f, maxz = -1e9f;
        for (int i = 0; i < t.n; i++) { minx = Math.min(minx, t.x[i]); maxx = Math.max(maxx, t.x[i]); minz = Math.min(minz, t.z[i]); maxz = Math.max(maxz, t.z[i]); }
        float s = Math.min((w - 24) / (maxx - minx), (h - 24) / (maxz - minz));
        float ox = x + (w - (maxx - minx) * s) / 2, oy = y + (h - (maxz - minz) * s) / 2;
        for (int i = 0; i < t.n; i += 3) {
            int j = (i + 3) % t.n;
            ui.line(ox + (t.x[i] - minx) * s, oy + (maxz - t.z[i]) * s, ox + (t.x[j] - minx) * s, oy + (maxz - t.z[j]) * s, 6, new Color(1, 1, 1, 0.75f));
        }
        for (int i = race.karts.length - 1; i >= 0; i--) {
            Race.Kart k = race.karts[i];
            float kx = ox + (k.x - minx) * s, ky = oy + (maxz - k.z) * s;
            if (i == 0) ui.circle(kx, ky, 10, Color.WHITE);
            ui.circle(kx, ky, i == 0 ? 7 : 6, Ui.rgb(k.racer.color));
        }
    }

    /** Simple item icons drawn with shapes. */
    private void itemIcon(int item, float cx, float cy, float r) {
        switch (item) {
            case Data.ITEM_BOMB:
                ui.circle(cx, cy - r * 0.1f, r, Ui.rgb(0x222233)); ui.rect(cx - r * 0.2f, cy + r * 0.75f, r * 0.4f, r * 0.35f, Ui.rgb(0x888899));
                ui.circle(cx + r * 0.15f, cy + r * 1.2f, r * 0.22f, Ui.rgb(0xFF9A1F)); ui.circle(cx - r * 0.35f, cy + r * 0.25f, r * 0.22f, new Color(1, 1, 1, 0.7f)); break;
            case Data.ITEM_MACHETE:
                ui.rectRot(cx + r * 0.2f, cy + r * 0.2f, r * 1.8f, r * 0.5f, 40, Ui.rgb(0xD9DDE3)); ui.rectRot(cx - r * 0.75f, cy - r * 0.65f, r * 0.7f, r * 0.3f, 40, Ui.rgb(0x6B3E1E)); break;
            case Data.ITEM_BANANA:
                for (int i = 0; i < 6; i++) { float a = -1.1f + i * 0.44f; ui.circle(cx + MathUtils.sin(a) * r * 0.8f, cy - r * 0.2f + MathUtils.cos(a) * r * 0.5f, r * 0.32f, Ui.rgb(0xFFE135)); }
                ui.circle(cx - r * 0.75f, cy + r * 0.15f, r * 0.12f, Ui.rgb(0x5A3A1A)); break;
            case Data.ITEM_CHILI: chili(cx, cy, r); break;
            case Data.ITEM_TRIPLE_CHILI: chili(cx - r * 0.55f, cy, r * 0.6f); chili(cx, cy + r * 0.2f, r * 0.6f); chili(cx + r * 0.55f, cy, r * 0.6f); break;
            case Data.ITEM_COCONUT:
                ui.circle(cx, cy, r, Ui.rgb(0x6B4423)); ui.circle(cx - r * 0.3f, cy + r * 0.2f, r * 0.13f, Ui.rgb(0x2B1A0D)); ui.circle(cx + r * 0.3f, cy + r * 0.2f, r * 0.13f, Ui.rgb(0x2B1A0D)); ui.circle(cx, cy - r * 0.15f, r * 0.13f, Ui.rgb(0x2B1A0D)); break;
            case Data.ITEM_BEEHIVE:
                for (int i = 0; i < 4; i++) ui.ellipse(cx, cy - r * 0.7f + i * r * 0.45f, r * (1.9f - Math.abs(i - 1.3f) * 0.4f), r * 0.6f, 0, Ui.rgb(i % 2 == 0 ? 0xF2B705 : 0xD99A04));
                ui.circle(cx + r * 0.9f, cy + r * 0.7f, r * 0.2f, Ui.rgb(0x111111)); ui.circle(cx + r * 0.9f, cy + r * 0.7f, r * 0.14f, Ui.rgb(0xFFD000)); break;
            case Data.ITEM_ROCKET:
                ui.rectRot(cx - r * 0.1f, cy, r * 1.6f, r * 0.7f, 35, Ui.rgb(0xFF7043));
                ui.tri(cx + r * 0.6f, cy + r * 0.85f, cx + r * 1.1f, cy + r * 1.2f, cx + r * 0.95f, cy + r * 0.45f, Ui.rgb(0xD32F2F));
                ui.circle(cx - r * 0.85f, cy - r * 0.6f, r * 0.35f, Ui.rgb(0xFFC107)); ui.circle(cx - r * 1.1f, cy - r * 0.85f, r * 0.22f, Ui.rgb(0xFF3D00));
                break;
            case Data.ITEM_CHICKEN:
                ui.ellipse(cx, cy - r * 0.2f, r * 1.8f, r * 0.8f, 20, Ui.rgb(0xFFE24D)); ui.circle(cx + r * 0.6f, cy + r * 0.5f, r * 0.4f, Ui.rgb(0xFFE24D));
                ui.circle(cx + r * 0.6f, cy + r * 0.95f, r * 0.2f, Ui.rgb(0xE8202A)); ui.tri(cx + r * 0.95f, cy + r * 0.6f, cx + r * 1.35f, cy + r * 0.45f, cx + r * 0.95f, cy + r * 0.35f, Ui.rgb(0xFF8C00));
                ui.circle(cx + r * 0.68f, cy + r * 0.58f, r * 0.08f, Ui.rgb(0x111111)); break;
        }
    }
    private void chili(float cx, float cy, float r) {
        ui.ellipse(cx, cy - r * 0.1f, r * 0.7f, r * 1.9f, -20, Ui.rgb(0xE53935));
        ui.rect(cx + r * 0.05f, cy + r * 0.8f, r * 0.2f, r * 0.35f, Ui.rgb(0x43A047));
        ui.ellipse(cx - r * 0.12f, cy + r * 0.2f, r * 0.15f, r * 0.6f, -20, new Color(1, 1, 1, 0.4f));
    }

    // ================================================================== events -> sound / fx
    private static final String[] OUCH = {"OUCH!", "RUDE!", "MY KART!", "HEY!", "NOT AGAIN!"};
    private static final String[] BONK = {"BONK!", "GOT 'EM!", "SIT DOWN!", "JUNGLED!", "BEEP BEEP!"};
    private static final String[] TRICKS = {"Trick! Sick flip.", "Trick! Nailed it.", "Trick! Big air.", "Trick! The crowd goes wild (there's no crowd)."};
    private static final String[] OB_LINES = {"CHOMPED!", "FLATTENED!", "SCORCHED!", "SPLASH!", "WHACKED!", "TRAMPLED!", "SOAKED!", "BONKED!"};
    private static final String[] POWER_SFX = {"pounce", "roar", "banana_storm", "shield", "tongue", "nap", "fire", "spores"};

    private void handleEvents() {
        Race.Kart me = race.player();
        for (Race.Event e : race.events) {
            float d = (float) Math.hypot(e.x - me.x, e.z - me.z);
            float vol = MathUtils.clamp(1 - d / 90f, 0, 1);
            boolean mine = e.a == 0;
            float pan = MathUtils.clamp(((e.x - me.x) * me.rx() + (e.z - me.z) * me.rz()) / 40f, -1, 1);
            switch (e.type) {
                case Race.EV_COUNT: sfx.play("count"); break;
                case Race.EV_GO: sfx.play("go"); banner("GO!", 0x66FF66); break;
                case Race.EV_ITEM_BOX: sfx.play("box", mine ? 0.9f : vol * 0.5f, 1, pan); view.burst(e.x, 1.6f, e.z, 14, 8, 0.5f, 0.6f, 0xFFF59D, 5); break;
                case Race.EV_ITEM_GOT: if (mine) sfx.play("got", 0.8f); break;
                case Race.EV_USE_ITEM: {
                    String s = e.b == Data.ITEM_ROCKET ? "rocket" : e.b == Data.ITEM_MACHETE ? "machete" : e.b == Data.ITEM_CHICKEN ? "chicken" : e.b == Data.ITEM_CHILI || e.b == Data.ITEM_TRIPLE_CHILI ? "chili"
                            : e.b == Data.ITEM_COCONUT ? "coconut" : e.b == Data.ITEM_BEEHIVE ? "bees" : e.b == Data.ITEM_BANANA ? "bounce" : "throw";
                    sfx.play(s, mine ? 1 : vol * 0.8f, 1, pan);
                    if (e.b == Data.ITEM_BEEHIVE && !mine) ticker(Data.RACERS[fieldRacers[e.a]].name + " released the bees!");
                    break;
                }
                case Race.EV_EXPLODE:
                    sfx.play("explode", Math.max(0.25f, vol), 1, pan);
                    if (e.b == 2) view.burst(e.x, 1.5f, e.z, 30, 10, 0.8f, 0.6f, 0xFFD000, 0); else view.explosion(e.x, e.z);
                    view.shake = Math.max(view.shake, 1.2f * vol);
                    break;
                case Race.EV_HIT:
                    sfx.play("hit", mine ? 1 : vol * 0.7f, MathUtils.random(0.9f, 1.15f), pan);
                    view.burst(e.x, 2, e.z, 10, 7, 0.6f, 0.7f, 0xFFEB3B, 8);
                    if (mine) { banner(OUCH[rng.nextInt(OUCH.length)], 0xFF5252); view.shake = Math.max(view.shake, 0.6f); if (save.vibrate && android) Gdx.input.vibrate(90); }
                    else if (e.b == 0) banner(BONK[rng.nextInt(BONK.length)], 0xFFD23F);
                    break;
                case Race.EV_SLIP:
                    sfx.play(e.b == -2 ? "spores" : "slip", mine ? 1 : vol * 0.6f, 1, pan);
                    if (mine && e.b != -2 && save.vibrate && android) Gdx.input.vibrate(50);
                    break;
                case Race.EV_BOOST: if (mine && e.b == 4) ticker("Landed it! Boost!"); if (mine) { sfx.play("boost", 0.8f, e.b == 3 ? 1.2f : 1, 0); view.ringFx(e.x, 0.8f, e.z, 0.35f, 4, e.b == 1 ? 0x40C4FF : e.b == 2 ? 0xFF9100 : e.b == 3 ? 0xE040FB : 0xFF5252); } break;
                case Race.EV_DRIFT_START: if (mine) sfx.play("drift_start", 0.5f); break;
                case Race.EV_DRIFT_TIER: if (mine) { sfx.play("drift" + e.b, 0.7f); view.burst(e.x, 0.6f, e.z, 10, 6, 0.4f, 0.5f, e.b == 1 ? 0x40C4FF : e.b == 2 ? 0xFF9100 : 0xE040FB, 6); } break;
                case Race.EV_BUMP: if (vol > 0.2f) sfx.play("bump", vol * 0.8f, MathUtils.random(0.9f, 1.1f), pan); break;
                case Race.EV_WALL: if (mine) sfx.play("wall", 0.5f); break;
                case Race.EV_LAP: if (mine) { sfx.play("lap"); banner("LAP " + (e.b + 1), 0xFFFFFF); } break;
                case Race.EV_FINAL_LAP: if (mine) { sfx.play("final_lap"); banner("FINAL LAP!", 0xFF6B35); } break;
                case Race.EV_FINISH:
                    if (mine) { sfx.play(e.b <= 3 ? "finish_good" : "finish_bad"); banner(ordinal(e.b) + "!", e.b <= 3 ? 0xFFD23F : 0xFFFFFF); }
                    break;
                case Race.EV_POWER_READY: if (mine) { sfx.play("power_ready", 0.8f); ticker(me.racer.powerName + " is ready!"); } break;
                case Race.EV_POWER: {
                    sfx.play(POWER_SFX[e.b], mine ? 1 : Math.max(vol, e.b == Data.POWER_NAP ? 0.6f : 0), 1, pan);
                    if (!mine) ticker(Data.RACERS[fieldRacers[e.a]].name + " used " + Data.RACERS[fieldRacers[e.a]].powerName + "!");
                    switch (e.b) {
                        case Data.POWER_ROAR: view.ringFx(e.x, 1, e.z, 0.6f, 30, 0xFFFFFF); view.shake = Math.max(view.shake, vol); break;
                        case Data.POWER_FEATHER_SHIELD: view.burst(e.x, 2, e.z, 16, 6, 0.6f, 0.5f, 0xFFFFFF, 2); break;
                        case Data.POWER_NAP: if (!mine) banner("so... sleepy...", 0x90CAF9); break;
                        case Data.POWER_FIRE: view.burst(e.x, 1.5f, e.z, 30, 14, 0.6f, 1.6f, 0xFF5722, -2); break;
                        case Data.POWER_POUNCE: view.ringFx(e.x, 0.5f, e.z, 0.4f, 6, 0xFFB74D); break;
                    }
                    break;
                }
                case Race.EV_SHIELD_POP: sfx.play("shield_pop", mine ? 1 : vol, 1, pan); view.burst(e.x, 2, e.z, 20, 8, 0.6f, 0.45f, 0xFFFFFF, 3); break;
                case Race.EV_BOUNCE: if (vol > 0.1f) sfx.play(e.b == 2 ? "chicken" : "bounce", vol * 0.6f, e.b == 2 ? MathUtils.random(1f, 1.3f) : 1, pan); break;
                case Race.EV_STEAL:
                    sfx.play("steal", mine || e.b == 0 ? 1 : vol, 1, pan);
                    if (mine) banner("YOINK!", 0x7ED957); else if (e.b == 0) banner("HE TOOK MY ITEM", 0xFF5252);
                    break;
                case Race.EV_PAD: if (mine) sfx.play("pad", 0.7f); break;
                case Race.EV_MUD: if (mine) sfx.play("mud", 0.6f); break;
                case Race.EV_PLACE_UP: sfx.play("place_up", 0.5f); break;
                case Race.EV_JUMP: if (mine || vol > 0.5f) sfx.play("jump", mine ? 0.8f : vol * 0.5f, 1, pan); break;
                case Race.EV_TRICK:
                    if (mine) { sfx.play("trick", 0.9f); ticker(TRICKS[rng.nextInt(TRICKS.length)]); }
                    view.burst(e.x, 3, e.z, 12, 6, 0.5f, 0.5f, 0x7FDBFF, 0);
                    break;
                case Race.EV_ROCKET_START:
                    if (mine) {
                        if (e.b == 1) { sfx.play("rocket", 1); banner("ROCKET START!", 0xFF6B35); }
                        else if (e.b == 2) { sfx.play("boost", 0.8f); banner("GOOD START", 0xFFD23F); }
                        else { sfx.play("burnout", 1); banner("BURNOUT!", 0x9E9E9E); }
                    }
                    break;
                case Race.EV_OBSTACLE: {
                    String snd = e.b == Track.OB_FLYTRAP ? "snap" : e.b == Track.OB_GEYSER ? "geyser" : e.b == Track.OB_BOULDER ? "boulder"
                            : e.b == Track.OB_LOG ? "wall" : e.b == Track.OB_STAMPEDE ? "roar" : "hit";
                    if (e.b == Race.OB_DROP) { snd = "bump"; view.burst(e.x, 0.5f, e.z, 10, 6, 0.5f, 0.7f, 0x6B4423, 10); }
                    sfx.play(snd, mine ? 1 : vol * 0.7f, 1, pan);
                    if (mine) banner(OB_LINES[Math.min(OB_LINES.length - 1, e.b)], 0xFF8A65);
                    break;
                }
                case Race.EV_OB_STAGE: {
                    int type = e.b / 10, st = e.b % 10;
                    float ahead = (e.x - me.x) * me.fx() + (e.z - me.z) * me.fz();
                    float ov = MathUtils.clamp(1 - d / 70f, 0, 1);
                    if (ov <= 0.05f) break;
                    if (type == Track.OB_FLYTRAP && st == 2) sfx.play("snap", ov * 0.8f, 1, pan);
                    else if (type == Track.OB_GEYSER && st == 1) sfx.play("bubble", ov * 0.7f, 1, pan);
                    else if (type == Track.OB_GEYSER && st == 2) sfx.play("geyser", ov, 1, pan);
                    else if (type == Track.OB_BOULDER && st == 2) sfx.play("boulder", ov, 1, pan);
                    else if (type == Track.OB_LOG) sfx.play("whoosh", ov * 0.6f, 1, pan);
                    else if (type == Track.OB_STAMPEDE && st == 1) { sfx.play("stampede", Math.max(ov, 0.4f), 1, pan); if (ahead > 0 && d < 90) banner("STAMPEDE!", 0xFFB300); }
                    else if (type == Track.OB_WAVE && st == 1) { sfx.play("wave", ov, 1, pan); if (ahead > 0 && d < 70) banner("WAVE!", 0x4FC3F7); }
                    break;
                }
                case Race.EV_DROP: if (d < 40) sfx.play("whistle", MathUtils.clamp(1 - d / 40f, 0.2f, 0.9f), 1, pan); break;
                case Race.EV_SPLASH: sfx.play("splash", mine ? 0.9f : vol * 0.5f, 1, pan); view.burst(e.x, 0.5f, e.z, 14, 7, 0.6f, 0.7f, 0xB3E5FC, 10); break;
            }
        }
        race.events.clear();
    }
    private void banner(String s, int color) { banner = s; bannerT = 1.6f; bannerColor = Ui.rgb(color); }
    private void ticker(String s) { ticker = s; tickerT = 2.4f; }

    // ================================================================== pause
    private void pauseMenu() {
        float w = ui.w(), h = ui.h();
        ui.flush();
        ui.rect(0, 0, w, h, new Color(0, 0, 0, 0.5f));
        ui.panel(w / 2 - 230, h / 2 - 250, 460, 470);
        ui.text(ui.huge, "PAUSED", w / 2, h / 2 + 200, Ui.rgb(0xFFD23F), Align.center);
        float bx = w / 2 - 180, bw = 360;
        if (ui.button(bx, h / 2 - 10, bw, 80, "Resume", Ui.rgb(0x43A047))) { paused = false; sfx.resumeAll(); click(); }
        if (ui.button(bx, h / 2 - 105, bw, 80, "Restart", Ui.rgb(0xFB8C00))) { click(); startRace(trackIdx); }
        if (ui.button(bx, h / 2 - 200, bw, 80, "Settings", Ui.rgb(0x1E88E5))) { click(); go(S.SETTINGS); }
        if (ui.button(w / 2 - 230 + 40, h / 2 - 240 - 70, 380, 64, "Quit to Menu", Ui.rgb(0xE53935))) { click(); race = null; bound = null; go(S.TITLE); }
    }

    // ================================================================== results
    private void finishRace() {
        Race.Kart me = race.player();
        Race.Kart[] st = race.standings();
        int place = 1;
        for (int i = 0; i < st.length; i++) if (st[i] == me) place = i + 1;
        lastPlace = place;
        lastCoins = Data.PRIZE[place - 1] * (1 + save.difficulty) / 2 + Data.PRIZE[place - 1] / 2;
        lastHitsBonus = me.hitsDealt * 5;
        save.coins += lastCoins + lastHitsBonus;
        save.racesRun++; if (place == 1) save.wins++;
        if (me.finished && (save.bestTime[trackIdx] < 0 || me.finishTime < save.bestTime[trackIdx])) save.bestTime[trackIdx] = me.finishTime;
        if (save.bestPlace[trackIdx] == 0 || place < save.bestPlace[trackIdx]) save.bestPlace[trackIdx] = place;
        if (gpMode) {
            System.arraycopy(gpPoints, 0, prevGpPoints, 0, 8);
            for (int i = 0; i < st.length; i++) gpPoints[st[i].id] += Data.GP_POINTS[i];
        }
        save.save();
        sfx.play("coin");
        go(S.RESULTS);
    }

    private void results(float dt, boolean back) {
        bindView(race);
        // keep the race running in the background (everyone on autopilot)
        acc += dt;
        while (acc >= Race.DT) {
            for (int i = 1; i < 8; i++) bots[i].drive(race, race.karts[i], null, Race.DT);
            autopilot.drive(race, race.player(), null, Race.DT);
            view.beforeTick(race); race.tick(); race.events.clear(); acc -= Race.DT;
        }
        view.cinematic(race, race.player(), dt);
        view.render(race, acc / Race.DT, dt);
        float w = ui.w(), h = ui.h();
        ui.panel(w / 2 - 460, 120, 920, h - 150);
        ui.text(ui.big, Data.TRACKS[trackIdx].name + " - Results", w / 2, h - 50, Ui.rgb(0xFFD23F), Align.center);
        Race.Kart[] st = race.standings();
        for (int i = 0; i < st.length; i++) {
            Race.Kart k = st[i];
            float y = h - 120 - i * 50;
            if (k.id == 0) ui.rrect(w / 2 - 440, y - 40, 880, 46, 16, new Color(1, 0.82f, 0.25f, 0.35f));
            ui.text(ui.mid, ordinal(i + 1), w / 2 - 420, y, Color.WHITE, Align.left);
            ui.circle(w / 2 - 320, y - 16, 15, Ui.rgb(k.racer.color));
            ui.text(ui.mid, k.racer.name + (k.id == 0 ? "  (you)" : ""), w / 2 - 290, y, Color.WHITE, Align.left);
            ui.text(ui.mid, k.finished ? time(k.finishTime) : "--", w / 2 + 230, y, Ui.rgb(0xFFE082), Align.right);
            if (gpMode) ui.text(ui.mid, "+" + Data.GP_POINTS[i], w / 2 + 420, y, Ui.rgb(0x7ED957), Align.right);
            else ui.text(ui.small, "hits " + k.hitsDealt, w / 2 + 420, y - 6, Ui.rgb(0xB0BEC5), Align.right);
        }
        ui.text(ui.mid, "+" + lastCoins + " coins (" + ordinal(lastPlace) + ")   +" + lastHitsBonus + " for hits", w / 2, 175, Ui.rgb(0xFFE082), Align.center);
        float by = 20;
        if (gpMode) {
            if (ui.button(w / 2 - 170, by, 340, 80, "Standings", Ui.rgb(0x43A047), ui.big)) { click(); go(S.STANDINGS); }
        } else {
            if (ui.button(w / 2 - 470, by, 220, 80, "Again", Ui.rgb(0x43A047))) { click(); setupField(); startRace(trackIdx); }
            if (ui.button(w / 2 - 230, by, 220, 80, "Tracks", Ui.rgb(0x1E88E5))) { click(); race = null; bound = null; go(S.TRACK); }
            if (ui.button(w / 2 + 10, by, 220, 80, "Garage", Ui.rgb(0xFB8C00))) { click(); race = null; bound = null; go(S.GARAGE); }
            if (ui.button(w / 2 + 250, by, 220, 80, "Menu", Ui.rgb(0x757575)) || back) { click(); race = null; bound = null; go(S.TITLE); }
        }
    }

    private void standings(float dt, boolean back) {
        menuBg(0x4A148C);
        float w = ui.w(), h = ui.h();
        boolean last = cupRace >= Data.CUPS[cup].length - 1;
        Integer[] idx = new Integer[8]; for (int i = 0; i < 8; i++) idx[i] = i;
        java.util.Arrays.sort(idx, (a, b) -> gpPoints[b] - gpPoints[a]);
        ui.panel(w / 2 - 430, 120, 860, h - 150);
        ui.text(ui.big, Data.CUP_NAMES[cup] + "  " + (cupRace + 1) + "/" + Data.CUPS[cup].length, w / 2, h - 50, Ui.rgb(0xFFD23F), Align.center);
        int myPos = 0;
        for (int p = 0; p < 8; p++) {
            int id = idx[p]; if (id == 0) myPos = p + 1;
            float y = h - 120 - p * 50;
            if (id == 0) ui.rrect(w / 2 - 410, y - 40, 820, 46, 16, new Color(1, 0.82f, 0.25f, 0.35f));
            ui.text(ui.mid, ordinal(p + 1), w / 2 - 390, y, Color.WHITE, Align.left);
            Data.Racer r = Data.RACERS[fieldRacers[id]];
            ui.circle(w / 2 - 290, y - 16, 15, Ui.rgb(r.color));
            ui.text(ui.mid, r.name + (id == 0 ? "  (you)" : ""), w / 2 - 260, y, Color.WHITE, Align.left);
            ui.text(ui.mid, gpPoints[id] + " pts", w / 2 + 390, y, Ui.rgb(0x7ED957), Align.right);
        }
        if (last) {
            String msg = myPos == 1 ? "You won the " + Data.CUP_NAMES[cup] + "!" : myPos <= 3 ? "Podium! " + ordinal(myPos) + " overall" : ordinal(myPos) + " overall. Upgrade and try again!";
            ui.text(ui.mid, msg, w / 2, 175, Ui.rgb(myPos == 1 ? 0xFFD23F : 0xFFFFFF), Align.center);
            if (ui.button(w / 2 - 170, 20, 340, 80, "Finish Cup", Ui.rgb(0xE53935), ui.big) || back) {
                gpBonus = myPos == 1 ? 250 : myPos == 2 ? 150 : myPos == 3 ? 90 : 30;
                save.coins += gpBonus;
                if (save.cupBest[cup] == 0 || myPos < save.cupBest[cup]) save.cupBest[cup] = myPos;
                save.save(); sfx.play("upgrade"); race = null; bound = null;
                banner = ""; go(S.GARAGE);
            }
        } else {
            if (ui.button(w / 2 - 170, 20, 340, 80, "Next Race", Ui.rgb(0x43A047), ui.big)) { click(); cupRace++; startRace(Data.CUPS[cup][cupRace]); }
            if (ui.button(24, 20, 200, 70, "Quit Cup", Ui.rgb(0x757575)) || back) { click(); race = null; bound = null; go(S.TITLE); }
        }
    }

    // ================================================================== garage
    private void garage(float dt, boolean back) {
        menuBg(0x5D4037);
        header("Garage");
        coinBadge();
        float w = ui.w(), h = ui.h();
        float x = 40, rw = w - 80, rh = 80;
        for (int i = 0; i < 5; i++) {
            float y = h - 196 - i * (rh + 10);
            ui.rrect(x, y, rw, rh, 22, Ui.DARK);
            ui.text(ui.mid, Data.UPGRADE_NAMES[i], x + 24, y + rh - 12, Color.WHITE, Align.left);
            ui.text(ui.small, Data.UPGRADE_HELP[i], x + 24, y + 30, Ui.rgb(0xB0BEC5), Align.left);
            int lv = save.upgrades[i];
            for (int p = 0; p < Data.UPGRADE_MAX; p++) ui.rrect(x + rw * 0.52f + p * 52, y + 22, 42, 36, 10, p < lv ? Ui.rgb(0xFFC107) : new Color(1, 1, 1, 0.15f));
            if (lv < Data.UPGRADE_MAX) {
                int cost = Data.upgradeCost(lv);
                boolean can = save.coins >= cost;
                if (ui.button(x + rw - 250, y + 8, 230, 64, "Buy  " + cost, can ? Ui.rgb(0x43A047) : Ui.rgb(0x616161))) {
                    if (can) { save.coins -= cost; save.upgrades[i]++; save.save(); sfx.play("upgrade"); } else sfx.play("denied");
                }
            } else ui.text(ui.mid, "MAXED", x + rw - 135, y + rh / 2 + 14, Ui.rgb(0xFFC107), Align.center);
        }
        int total = save.upgradeTotal();
        float mul = Bot.speedMul(save.difficulty, total), base = Bot.speedMul(save.difficulty, 0);
        ui.text(ui.small, "Upgrades " + total + "/25.  The jungle notices: bots are now +" + Math.round((mul / base - 1) * 100) + "% faster and meaner.",
                w / 2, 128, Ui.rgb(0xFFCC80), Align.center);
        if (ui.button(24, 20, 200, 76, "Back", Ui.rgb(0x757575)) || back) { backSfx(); go(S.TITLE); }
        if (ui.button(w - 260, 20, 236, 76, "Race!", Ui.rgb(0xE53935), ui.big)) { click(); gpMode = false; go(S.CHAR); }
    }

    // ================================================================== settings
    private void settings(float dt, boolean back) {
        menuBg(0x0D47A1);
        header("Settings");
        float w = ui.w(), h = ui.h();
        float colW = (w - 100) / 2, x1 = 40, x2 = 60 + colW, y = h - 120, row = 64;
        // column 1: controls
        ui.text(ui.mid, "Controls", x1, y, Ui.rgb(0xFFD23F), Align.left); y -= 20;
        y -= row; if (cycle(x1, y, colW, "Steering", Save.STEER_MODES[save.steerMode])) save.steerMode = (save.steerMode + 1) % 3;
        y -= row; float[] ts = {save.tiltSens}; if (stepper(x1, y, colW, "Tilt sensitivity", String.format("%.1f", save.tiltSens), ts, 0.4f, 2.5f, 0.1f)) save.tiltSens = ts[0];
        y -= row; if (cycle(x1, y, colW, "Invert tilt", save.invertTilt ? "On" : "Off")) save.invertTilt = !save.invertTilt;
        y -= row; if (cycle(x1, y, colW, "Tilt center", android ? "Set now" : "n/a")) { save.tiltZero = tiltRaw(); sfx.play("select"); }
        y -= row; if (cycle(x1, y, colW, "Auto gas", save.autoGas ? "On" : "Off")) save.autoGas = !save.autoGas;
        y -= row; if (cycle(x1, y, colW, "Buttons on", save.leftHanded ? "Left" : "Right")) save.leftHanded = !save.leftHanded;
        y -= row; float[] bs = {save.buttonScale}; if (stepper(x1, y, colW, "Button size", Math.round(save.buttonScale * 100) + "%", bs, 0.7f, 1.4f, 0.1f)) save.buttonScale = bs[0];
        // column 2: audio / display
        y = h - 120;
        ui.text(ui.mid, "Sound & View", x2, y, Ui.rgb(0xFFD23F), Align.left); y -= 20;
        y -= row; float[] sv = {save.sfxVol}; if (stepper(x2, y, colW, "Sound effects", Math.round(save.sfxVol * 100) + "%", sv, 0, 1, 0.1f)) { save.sfxVol = sv[0]; sfx.play("click"); }
        y -= row; if (cycle(x2, y, colW, "Music", save.musicOn ? "On" : "Off")) { save.musicOn = !save.musicOn; sfx.refreshMusic(); sfx.music(false); }
        y -= row; float[] mv = {save.musicVol}; if (stepper(x2, y, colW, "Music volume", Math.round(save.musicVol * 100) + "%", mv, 0, 1, 0.1f)) save.musicVol = mv[0];
        y -= row; float[] cd = {save.camDist}; if (stepper(x2, y, colW, "Camera distance", Math.round(save.camDist * 100) + "%", cd, 0.7f, 1.5f, 0.1f)) save.camDist = cd[0];
        y -= row; if (cycle(x2, y, colW, "Vibration", save.vibrate ? "On" : "Off")) save.vibrate = !save.vibrate;
        y -= row; if (cycle(x2, y, colW, "Show FPS", save.showFps ? "On" : "Off")) save.showFps = !save.showFps;
        y -= row; if (cycle(x2, y, colW, "Reset progress", confirmReset ? "Tap again!" : "Reset")) { if (confirmReset) { save.resetProgress(); confirmReset = false; sfx.play("back"); } else confirmReset = true; }
        if (ui.button(24, 20, 220, 76, "Done", Ui.rgb(0x43A047)) || back) {
            save.save(); backSfx();
            screen = settingsReturn; sfx.music(screen == S.RACE);
        }
        if (save.steerMode == 0 && android) ui.text(ui.small, "tilt now: " + String.format("%.1f", (tiltRaw() - save.tiltZero) * (save.invertTilt ? -1 : 1)), w - 40, 50, Color.WHITE, Align.right);
    }
    private boolean cycle(float x, float y, float w, String label, String value) {
        ui.rrect(x, y, w, 56, 18, Ui.DARK);
        ui.text(ui.mid, label, x + 20, y + 42, Color.WHITE, Align.left);
        boolean t = ui.button(x + w - 230, y + 5, 220, 46, value, Ui.rgb(0x1E88E5), ui.mid);
        if (t) click();
        return t;
    }
    private boolean stepper(float x, float y, float w, String label, String value, float[] v, float min, float max, float step) {
        ui.rrect(x, y, w, 56, 18, Ui.DARK);
        ui.text(ui.mid, label, x + 20, y + 42, Color.WHITE, Align.left);
        boolean ch = false;
        if (ui.button(x + w - 230, y + 5, 60, 46, "-", Ui.rgb(0xE53935), ui.mid)) { v[0] = Math.max(min, Math.round((v[0] - step) * 100) / 100f); ch = true; click(); }
        ui.text(ui.mid, value, x + w - 120, y + 42, Ui.rgb(0xFFE082), Align.center);
        if (ui.button(x + w - 70, y + 5, 60, 46, "+", Ui.rgb(0x43A047), ui.mid)) { v[0] = Math.min(max, Math.round((v[0] + step) * 100) / 100f); ch = true; click(); }
        return ch;
    }

    // ================================================================== how to
    private void howto(float dt, boolean back) {
        menuBg(0x4A148C);
        header("How to play");
        float w = ui.w(), h = ui.h();
        String controls =
                "PHONE: tilt to steer (or switch to arrows or slide in Settings). Gas is automatic unless you turn it off.\n" +
                "DRIFT: hold it while turning. Sparks go blue, orange, then purple. Let go for a boost. Bigger sparks, bigger boost.\n" +
                "ROCKET START: press and hold DRIFT right when the 2 shows up. Too early = burnout.\n" +
                "RAMPS: tap DRIFT while you're in the air for a trick. Land it for a boost.\n" +
                "ITEM: tap to use. Hold BRAKE while you tap to throw bombs, machetes and chickens backward.\n" +
                "POWER: every racer has their own power. The meter fills as you race and when you hit people.\n" +
                "KEYS: arrows/WASD steer, Space drift, X item, C power, Down brake, B look back, Esc pause.";
        ui.panel(30, 120, w / 2 - 45, h - 240);
        ui.text(ui.small, controls, 50, h - 140, Color.WHITE, Align.left, w / 2 - 85, 1);
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < Data.ITEM_COUNT; i++) items.append(Data.ITEM_NAMES[i]).append(": ").append(Data.ITEM_HELP[i]).append('\n');
        items.append("\nEvery track has its own trouble: falling coconuts, flytraps, rolling boulders, lava geysers, rivers, swinging logs, a dino stampede and waves.");
        items.append("\nBoost pads (yellow arrows) shoot you forward. Mud and off-road slow you down.\nCoins from races buy upgrades in the Garage. The more you upgrade, the harder the bots get.");
        ui.panel(w / 2 + 15, 120, w / 2 - 45, h - 240);
        ui.text(ui.small, items.toString(), w / 2 + 35, h - 140, Color.WHITE, Align.left, w / 2 - 85, 0.92f);
        if (ui.button(24, 20, 200, 76, "Back", Ui.rgb(0x757575)) || back) { backSfx(); go(S.TITLE); }
    }

    // ================================================================== util
    static String ordinal(int n) {
        String s = (n % 100 >= 11 && n % 100 <= 13) ? "th" : n % 10 == 1 ? "st" : n % 10 == 2 ? "nd" : n % 10 == 3 ? "rd" : "th";
        return n + s;
    }
    static String time(float t) {
        if (t < 0) return "--";
        int m = (int) (t / 60); float s = t - m * 60;
        return m + ":" + (s < 10 ? "0" : "") + String.format("%.2f", s);
    }

    @Override public void pause() { if (screen == S.RACE && race != null && race.started && !race.over()) paused = true; sfx.pauseAll(); save.save(); }
    @Override public void resume() { if (!paused) sfx.resumeAll(); }
    @Override public void dispose() { save.save(); sfx.dispose(); art.dispose(); view.dispose(); ui.dispose(); }
}
