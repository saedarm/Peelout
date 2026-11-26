package com.saedarm.peelout;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.TimeUtils;

/** Loads every wav in assets/sfx by name. Never throws if there is no audio device. */
public final class Sfx {
    static final String[] NAMES = {
        "click", "back", "select", "coin", "upgrade", "denied", "count", "go", "lap", "final_lap", "finish_good", "finish_bad",
        "place_up", "box", "roulette", "got", "throw", "bounce", "explode", "machete", "hit", "slip", "chili", "coconut", "bees",
        "chicken", "steal", "boost", "pad", "drift_start", "drift1", "drift2", "drift3", "bump", "wall", "mud", "engine",
        "power_ready", "pounce", "roar", "banana_storm", "shield", "shield_pop", "tongue", "nap", "fire", "spores",
        "jump", "trick", "rocket", "burnout", "snap", "bubble", "geyser", "boulder", "whoosh", "stampede", "wave", "whistle", "splash"
    };
    private final ObjectMap<String, Sound> sounds = new ObjectMap<>();
    private final ObjectMap<String, Long> last = new ObjectMap<>();
    private Music menu, race, current;
    private final Save save;
    private long engineId = -1;
    private float fade = 1;
    private Music fadingOut;

    public Sfx(Save save) {
        this.save = save;
        for (String n : NAMES) {
            try { sounds.put(n, Gdx.audio.newSound(Gdx.files.internal("sfx/" + n + ".wav"))); }
            catch (Throwable e) { Gdx.app.log("sfx", "missing " + n); }
        }
        try { menu = Gdx.audio.newMusic(Gdx.files.internal("music/menu.wav")); menu.setLooping(true); } catch (Throwable e) { menu = null; }
        try { race = Gdx.audio.newMusic(Gdx.files.internal("music/race.wav")); race.setLooping(true); } catch (Throwable e) { race = null; }
    }

    public void play(String name) { play(name, 1, 1, 0); }
    public void play(String name, float vol) { play(name, vol, 1, 0); }
    public void play(String name, float vol, float pitch, float pan) {
        if (save.sfxVol <= 0 || vol <= 0.01f) return;
        Sound s = sounds.get(name); if (s == null) return;
        long now = TimeUtils.millis();
        Long l = last.get(name);
        if (l != null && now - l < 40) return;
        last.put(name, now);
        try { s.play(Math.min(1, vol) * save.sfxVol, pitch, Math.max(-1, Math.min(1, pan))); } catch (Throwable ignored) {}
    }

    // ---- engine hum for the player's kart
    public void engine(float speed01, boolean on) {
        Sound s = sounds.get("engine"); if (s == null) return;
        try {
            if (!on || save.sfxVol <= 0) { if (engineId != -1) { s.stop(engineId); engineId = -1; } return; }
            if (engineId == -1) engineId = s.loop(0.2f * save.sfxVol, 0.6f, 0);
            s.setPitch(engineId, 0.55f + speed01 * 1.1f);
            s.setVolume(engineId, (0.10f + 0.16f * speed01) * save.sfxVol);
        } catch (Throwable ignored) {}
    }

    // ---- music
    public void music(boolean inRace) {
        Music want = !save.musicOn ? null : inRace ? race : menu;
        if (want == current) { if (current != null) current.setVolume(save.musicVol * fade); return; }
        if (current != null) { fadingOut = current; }
        current = want; fade = 0;
        if (current != null) try { current.setVolume(0); current.play(); } catch (Throwable ignored) {}
    }
    public void update(float dt) {
        if (current != null && fade < 1) { fade = Math.min(1, fade + dt * 1.5f); try { current.setVolume(save.musicVol * fade); } catch (Throwable ignored) {} }
        if (fadingOut != null) {
            float v = fadingOut.getVolume() - dt * 1.2f;
            try { if (v <= 0) { fadingOut.stop(); fadingOut = null; } else fadingOut.setVolume(v); } catch (Throwable e) { fadingOut = null; }
        }
    }
    public void refreshMusic() { Music c = current; current = null; if (c != null) try { c.stop(); } catch (Throwable ignored) {} fadingOut = null; }

    public void pauseAll() { try { if (current != null) current.pause(); } catch (Throwable ignored) {} engine(0, false); }
    public void resumeAll() { try { if (current != null) current.play(); } catch (Throwable ignored) {} }

    public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        if (menu != null) menu.dispose(); if (race != null) race.dispose();
    }
}
