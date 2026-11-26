package com.saedarm.peelout;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and progression, stored with libGDX Preferences. */
public final class Save {
    private final Preferences p = Gdx.app.getPreferences("peel-out");

    // settings
    public float sfxVol, musicVol;
    public boolean musicOn, autoGas, invertTilt, leftHanded, showFps, vibrate;
    public int steerMode;          // 0 tilt, 1 arrows on screen, 2 drag/slide
    public float tiltSens, tiltZero, camDist, buttonScale;
    public int difficulty;
    // choices
    public int racer, kart, lastTrack;
    // progression
    public int coins; public final int[] upgrades = new int[5];
    public int racesRun, wins;
    public final float[] bestTime = new float[Data.TRACKS.length];
    public final int[] bestPlace = new int[Data.TRACKS.length];
    public final int[] cupBest = new int[Data.CUPS.length];

    public static final String[] STEER_MODES = {"Tilt", "Arrows", "Slide"};

    public Save() { load(); }

    public void load() {
        sfxVol = p.getFloat("sfxVol", 0.8f);
        musicVol = p.getFloat("musicVol", 0.5f);
        musicOn = p.getBoolean("musicOn", true);
        autoGas = p.getBoolean("autoGas", true);
        invertTilt = p.getBoolean("invertTilt", false);
        leftHanded = p.getBoolean("leftHanded", false);
        showFps = p.getBoolean("showFps", false);
        vibrate = p.getBoolean("vibrate", true);
        steerMode = p.getInteger("steerMode", Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Android ? 0 : 1);
        tiltSens = p.getFloat("tiltSens", 1f);
        tiltZero = p.getFloat("tiltZero", 0f);
        camDist = p.getFloat("camDist", 1f);
        buttonScale = p.getFloat("buttonScale", 1f);
        difficulty = p.getInteger("difficulty", 1);
        racer = p.getInteger("racer", 0);
        kart = p.getInteger("kart", 0);
        lastTrack = p.getInteger("lastTrack", 0);
        coins = p.getInteger("coins", 100);
        for (int i = 0; i < 5; i++) upgrades[i] = p.getInteger("up" + i, 0);
        racesRun = p.getInteger("racesRun", 0);
        wins = p.getInteger("wins", 0);
        for (int i = 0; i < bestTime.length; i++) { bestTime[i] = p.getFloat("best" + i, -1); bestPlace[i] = p.getInteger("bestPlace" + i, 0); }
        for (int i = 0; i < cupBest.length; i++) cupBest[i] = p.getInteger("cup" + i, 0);
    }

    public void save() {
        p.putFloat("sfxVol", sfxVol); p.putFloat("musicVol", musicVol); p.putBoolean("musicOn", musicOn);
        p.putBoolean("autoGas", autoGas); p.putBoolean("invertTilt", invertTilt); p.putBoolean("leftHanded", leftHanded);
        p.putBoolean("showFps", showFps); p.putBoolean("vibrate", vibrate);
        p.putInteger("steerMode", steerMode); p.putFloat("tiltSens", tiltSens); p.putFloat("tiltZero", tiltZero);
        p.putFloat("camDist", camDist); p.putFloat("buttonScale", buttonScale); p.putInteger("difficulty", difficulty);
        p.putInteger("racer", racer); p.putInteger("kart", kart); p.putInteger("lastTrack", lastTrack);
        p.putInteger("coins", coins);
        for (int i = 0; i < 5; i++) p.putInteger("up" + i, upgrades[i]);
        p.putInteger("racesRun", racesRun); p.putInteger("wins", wins);
        for (int i = 0; i < bestTime.length; i++) { p.putFloat("best" + i, bestTime[i]); p.putInteger("bestPlace" + i, bestPlace[i]); }
        for (int i = 0; i < cupBest.length; i++) p.putInteger("cup" + i, cupBest[i]);
        p.flush();
    }

    public int upgradeTotal() { int t = 0; for (int u : upgrades) t += u; return t; }

    public void resetProgress() {
        coins = 100; for (int i = 0; i < 5; i++) upgrades[i] = 0; racesRun = 0; wins = 0;
        for (int i = 0; i < bestTime.length; i++) { bestTime[i] = -1; bestPlace[i] = 0; }
        for (int i = 0; i < cupBest.length; i++) cupBest[i] = 0;
        save();
    }
}
