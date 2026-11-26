#!/usr/bin/env python3
"""Synthesizes every sound effect and both music loops for Peel Out!.
22050 Hz mono 16-bit WAV into assets/sfx and assets/music. Placeholders: swap any file
for your own with the same name.  python3 tools/make_sfx.py"""
import os
import numpy as np
from scipy.io import wavfile
from scipy.signal import lfilter

SR = 22050
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
rng = np.random.default_rng(42)


def t(d): return np.arange(int(SR * d)) / SR


def env(n, a=0.005, r=0.1, sustain=1.0):
    e = np.ones(n) * sustain
    na, nr = max(1, int(a * SR)), max(1, int(r * SR))
    e[:na] = np.linspace(0, sustain, na)
    if nr < n: e[-nr:] = np.linspace(sustain, 0, nr)
    return e


def expdecay(n, k): return np.exp(-np.arange(n) / SR * k)


def sine(f, d, ph=0):
    f = np.broadcast_to(f, t(d).shape) if np.ndim(f) else np.full(len(t(d)), f)
    return np.sin(2 * np.pi * np.cumsum(f) / SR + ph)


def square(f, d, duty=0.5):
    f = np.full(len(t(d)), f) if not np.ndim(f) else f
    ph = (np.cumsum(f) / SR) % 1
    return np.where(ph < duty, 1.0, -1.0)


def saw(f, d):
    f = np.full(len(t(d)), f) if not np.ndim(f) else f
    return 2 * ((np.cumsum(f) / SR) % 1) - 1


def noise(d): return rng.uniform(-1, 1, int(SR * d))


def lowpass(x, a):  # one-pole, a in (0,1): smaller = darker
    return lfilter([a], [1, a - 1], x)


def sweep(f0, f1, d, curve=1.0):
    k = np.linspace(0, 1, len(t(d))) ** curve
    return f0 + (f1 - f0) * k


def mix(*xs):
    n = max(len(x) for x in xs); out = np.zeros(n)
    for x in xs: out[:len(x)] += x
    return out


def cat(*xs): return np.concatenate(xs)


def silence(d): return np.zeros(int(SR * d))


def save(name, x, folder="sfx", vol=0.8):
    x = np.asarray(x, dtype=float)
    peak = np.max(np.abs(x)) or 1
    x = x / peak * vol
    os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
    wavfile.write(os.path.join(ROOT, folder, name + ".wav"), SR, (x * 32767).astype(np.int16))


def blip(f, d, shape=square, decay=12):
    n = len(t(d)); return shape(f, d) * expdecay(n, decay) * env(n, 0.002, 0.02)


def boing(f0, f1, d):
    n = len(t(d)); return sine(sweep(f0, f1, d, 0.5), d) * expdecay(n, 6) * env(n, 0.002, 0.05)


def boom(d=0.9, dark=0.05):
    n = len(t(d))
    body = lowpass(noise(d), dark) * expdecay(n, 4)
    thump = sine(sweep(120, 30, d, 0.4), d) * expdecay(n, 6)
    return mix(body * 3, thump * 1.5)


# ------------------------------------------------------------------ UI
save("click", blip(880, 0.06) * 0.6 + blip(1320, 0.06, sine) * 0.4)
save("back", cat(blip(660, 0.05), blip(440, 0.07)))
save("select", cat(blip(523, 0.06, sine), blip(659, 0.06, sine), blip(784, 0.12, sine)))
save("coin", cat(blip(988, 0.06, square, 20), blip(1319, 0.25, square, 9)) * 0.7)
save("upgrade", cat(*[blip(f, 0.07, square, 14) for f in (523, 659, 784, 1047, 1319)], blip(1568, 0.3, sine, 5)))
save("denied", cat(blip(200, 0.12, square, 8), blip(150, 0.2, square, 8)))

# ------------------------------------------------------------------ race flow
save("count", blip(440, 0.35, square, 6))
save("go", blip(880, 0.7, square, 3) + blip(1320, 0.7, sine, 3) * 0.5)
save("lap", cat(blip(784, 0.1, square), blip(1047, 0.2, square)))
save("final_lap", cat(*[blip(f, 0.11, square, 10) for f in (659, 784, 988, 1319)], blip(1319, 0.4, square, 4)))
save("finish_good", cat(*[blip(f, 0.12, square, 8) for f in (523, 659, 784, 1047, 784, 1047)], blip(1319, 0.8, square, 2.5)))
save("finish_bad", cat(blip(392, 0.25, square, 5), blip(370, 0.25, square, 5), blip(349, 0.25, square, 5), blip(330, 0.7, square, 2.5)))
save("place_up", cat(blip(1047, 0.05, sine), blip(1568, 0.08, sine)) * 0.6)

# ------------------------------------------------------------------ items
save("box", mix(noise(0.25) * expdecay(len(t(0.25)), 20) * 0.5, cat(blip(1200, 0.05, sine), blip(1600, 0.08, sine))))
save("roulette", blip(1800, 0.03, square, 40) * 0.5)
save("got", cat(blip(784, 0.06, sine), blip(1175, 0.15, sine)))
save("throw", mix(noise(0.25) * np.linspace(0, 1, len(t(0.25))) * expdecay(len(t(0.25)), 8), boing(300, 700, 0.25) * 0.4))
save("bounce", boing(500, 180, 0.18))
save("explode", boom())
save("machete", lowpass(noise(0.35), 0.5) * np.sin(np.linspace(0, 18 * np.pi, len(t(0.35)))) ** 2 * expdecay(len(t(0.35)), 4))
save("hit", mix(boing(900, 120, 0.45), lowpass(noise(0.2), 0.3) * expdecay(len(t(0.2)), 25) * 1.5))
save("slip", cat(boing(300, 1200, 0.18), boing(1200, 300, 0.25)))
save("chili", mix(lowpass(noise(0.8), 0.25) * env(len(t(0.8)), 0.01, 0.4), saw(sweep(150, 600, 0.8), 0.8) * 0.3 * env(len(t(0.8)), 0.01, 0.4)))
save("coconut", cat(blip(220, 0.05, sine, 20), boing(400, 900, 0.2)))
save("bees", sum(saw(220 + i * 13 + 30 * np.sin(np.linspace(0, 40 + i * 7, len(t(1.2)))), 1.2) for i in range(5)) * env(len(t(1.2)), 0.05, 0.3))
# rubber chicken: squeaky downward squeal with a wobble
_d = 0.6; _f = sweep(1500, 700, _d, 0.7) + 120 * np.sin(np.linspace(0, 30, len(t(_d))))
save("chicken", (square(_f, _d, 0.3) * 0.4 + saw(_f * 1.01, _d) * 0.4) * env(len(t(_d)), 0.01, 0.15))
save("steal", cat(boing(1000, 300, 0.15), blip(1400, 0.1, sine)))

# ------------------------------------------------------------------ driving
save("boost", mix(lowpass(noise(0.6), 0.4) * env(len(t(0.6)), 0.005, 0.4), sine(sweep(200, 900, 0.6), 0.6) * 0.5 * env(len(t(0.6)), 0.005, 0.3)))
save("pad", mix(sine(sweep(400, 1600, 0.3), 0.3) * env(len(t(0.3)), 0.005, 0.15), noise(0.3) * 0.15 * expdecay(len(t(0.3)), 10)))
save("drift_start", boing(200, 400, 0.12) * 0.7)
save("drift1", mix(lowpass(noise(0.2), 0.7) * expdecay(len(t(0.2)), 15), blip(1400, 0.15, sine)) )
save("drift2", mix(lowpass(noise(0.25), 0.8) * expdecay(len(t(0.25)), 12), blip(1800, 0.2, sine), blip(2400, 0.2, sine) * 0.5))
save("drift3", mix(lowpass(noise(0.3), 0.9) * expdecay(len(t(0.3)), 10), blip(2200, 0.25, sine), blip(2960, 0.25, sine) * 0.6))
save("bump", mix(lowpass(noise(0.15), 0.15) * expdecay(len(t(0.15)), 30) * 2, sine(sweep(160, 60, 0.15), 0.15) * expdecay(len(t(0.15)), 20)))
save("wall", mix(lowpass(noise(0.25), 0.1) * expdecay(len(t(0.25)), 18) * 2, sine(80, 0.25) * expdecay(len(t(0.25)), 15)))
save("mud", lowpass(noise(0.4), 0.06) * (0.5 + 0.5 * np.sin(np.linspace(0, 25, len(t(0.4))))) * env(len(t(0.4)), 0.02, 0.15))
# engine loop: two detuned buzzy saws, exactly 0.5 s so it loops clean at pitch 1
_d = 0.5; _n = len(t(_d))
_eng = saw(np.full(_n, 60.0), _d) * 0.6 + square(np.full(_n, 120.0), _d, 0.3) * 0.25 + saw(np.full(_n, 90.0), _d) * 0.3
save("engine", lowpass(_eng, 0.25), vol=0.6)

# ------------------------------------------------------------------ powers
save("power_ready", cat(*[blip(f, 0.06, sine, 10) for f in (784, 988, 1175, 1568)]))
save("pounce", mix(cat(silence(0.02), boing(200, 1000, 0.3)), noise(0.3) * expdecay(len(t(0.3)), 10) * 0.5))
_d = 1.1
save("roar", lowpass(mix(saw(sweep(110, 70, _d) + 8 * np.sin(np.linspace(0, 120, len(t(_d)))), _d), noise(_d) * 0.6), 0.2) * env(len(t(_d)), 0.05, 0.5))
save("banana_storm", cat(*[boing(400 + i * 90, 200, 0.09) for i in range(5)]))
save("shield", mix(sine(sweep(600, 1800, 0.5), 0.5), sine(sweep(900, 2700, 0.5), 0.5) * 0.4) * env(len(t(0.5)), 0.01, 0.3))
save("shield_pop", mix(noise(0.2) * expdecay(len(t(0.2)), 20), blip(2000, 0.15, sine, 15)))
save("tongue", cat(boing(150, 900, 0.12), boing(900, 150, 0.15)))
_d = 1.4
save("nap", (sine(sweep(300, 150, _d), _d) * 0.6 + sine(sweep(450, 225, _d), _d) * 0.3) * (0.6 + 0.4 * np.sin(np.linspace(0, 8 * np.pi, len(t(_d))))) * env(len(t(_d)), 0.05, 0.5))
save("fire", lowpass(noise(1.0), 0.3) * env(len(t(1.0)), 0.02, 0.6) * (0.7 + 0.3 * np.sin(np.linspace(0, 60, len(t(1.0))))))
save("spores", lowpass(noise(0.9), 0.08) * env(len(t(0.9)), 0.1, 0.5) + sine(sweep(300, 200, 0.9), 0.9) * 0.2 * env(len(t(0.9)), 0.1, 0.5))


# ------------------------------------------------------------------ music
def note_f(semi): return 220.0 * 2 ** (semi / 12)


def drum_kick(d=0.25):
    n = len(t(d)); return sine(sweep(140, 45, d, 0.3), d) * expdecay(n, 14)


def drum_bongo(f, d=0.14):
    n = len(t(d)); return sine(sweep(f * 1.3, f, d, 0.2), d) * expdecay(n, 28)


def shaker(d=0.06):
    n = len(t(d)); return lowpass(noise(d), 0.9) * expdecay(n, 60) * 0.25


def marimba(f, d):
    n = len(t(d)); return (sine(f, d) + 0.3 * sine(f * 4, d) * expdecay(n, 30)) * expdecay(n, 7) * env(n, 0.002, 0.05)


def place(buf, x, at):
    i = int(at * SR); j = min(len(buf), i + len(x)); buf[i:j] += x[:j - i]


def song(bpm, bars, chords, melody, bass_oct=-12, swing=0.0, busy=True):
    beat = 60 / bpm; total = bars * 4 * beat
    buf = np.zeros(int(total * SR) + SR)
    for b in range(bars):
        ch = chords[b % len(chords)]
        for q in range(4):
            tt = (b * 4 + q) * beat
            if q in (0, 2): place(buf, drum_kick() * 0.9, tt)
            place(buf, drum_bongo(330 if q % 2 else 220) * 0.5, tt + beat * 0.5 + swing * beat)
            if busy: place(buf, drum_bongo(440) * 0.35, tt + beat * 0.75)
            for e in range(4): place(buf, shaker(), tt + e * beat / 4)
            # bass
            place(buf, marimba(note_f(ch[0] + bass_oct), beat * 0.9) * 0.7, tt)
        # chord stabs
        for off in (0.5, 1.5, 2.5, 3.5):
            for nt in ch: place(buf, marimba(note_f(nt), beat * 0.5) * 0.22, (b * 4 + off) * beat)
    # melody: list of (beat, semitone, length_beats) per 4-bar phrase, repeated
    phrase = 16
    for rep in range(bars * 4 // phrase):
        for (bt, sm, ln) in melody:
            place(buf, marimba(note_f(sm + 12), beat * ln) * 0.45, (rep * phrase + bt) * beat)
    buf = buf[:int(total * SR)]
    return buf


menu = song(100, 8, [[0, 4, 7], [5, 9, 12], [7, 11, 14], [5, 9, 12]],
            [(0, 7, 1), (1, 9, 0.5), (1.5, 7, 0.5), (2, 4, 1), (3, 2, 1), (4, 5, 1.5), (5.5, 4, 0.5), (6, 2, 2),
             (8, 7, 1), (9, 9, 0.5), (9.5, 11, 0.5), (10, 12, 1), (11, 11, 1), (12, 9, 1.5), (13.5, 7, 0.5), (14, 7, 2)], busy=False)
save("menu", menu, "music", 0.7)
race = song(140, 16, [[0, 3, 7], [0, 3, 7], [-2, 2, 5], [-4, 0, 3], [-5, -1, 2], [-5, -1, 2], [-4, 0, 3], [-2, 2, 5]],
            [(0, 12, 0.5), (0.5, 10, 0.5), (1, 7, 0.5), (1.5, 10, 0.5), (2, 12, 1), (3, 15, 1),
             (4, 14, 0.5), (4.5, 12, 0.5), (5, 10, 1), (6, 7, 2),
             (8, 12, 0.5), (8.5, 10, 0.5), (9, 7, 0.5), (9.5, 5, 0.5), (10, 3, 1), (11, 5, 1),
             (12, 7, 0.5), (12.5, 10, 0.5), (13, 12, 1), (14, 7, 1), (15, 10, 1)], swing=0.08)
save("race", race, "music", 0.7)
print("wrote", len(os.listdir(os.path.join(ROOT, "sfx"))), "sfx and", len(os.listdir(os.path.join(ROOT, "music"))), "music files")

# ------------------------------------------------------------------ ramps, rockets, obstacles
save("jump", mix(boing(250, 700, 0.3), noise(0.15) * expdecay(len(t(0.15)), 20) * 0.4))
save("trick", cat(blip(1047, 0.05, sine), blip(1319, 0.05, sine), blip(1568, 0.05, sine), blip(2093, 0.18, sine)))
_d = 1.2
save("rocket", mix(lowpass(noise(_d), 0.55) * env(len(t(_d)), 0.01, 0.6), saw(sweep(120, 380, _d), _d) * 0.35 * env(len(t(_d)), 0.01, 0.6)))
save("burnout", mix(lowpass(noise(1.0), 0.15) * env(len(t(1.0)), 0.02, 0.4), saw(np.full(len(t(1.0)), 55.0) + 10 * np.sin(np.linspace(0, 80, len(t(1.0)))), 1.0) * 0.4 * env(len(t(1.0)), 0.02, 0.4)))
save("snap", mix(lowpass(noise(0.12), 0.5) * expdecay(len(t(0.12)), 40) * 2, sine(sweep(400, 90, 0.12), 0.12) * expdecay(len(t(0.12)), 25)))
_d = 0.9
save("bubble", cat(*[boing(180 + (i * 47) % 120, 420, 0.1) * 0.6 for i in range(6)]))
save("geyser", mix(lowpass(noise(1.3), 0.35) * env(len(t(1.3)), 0.02, 0.8), boom(0.6, 0.08) * 0.6))
_d = 2.0
save("boulder", lowpass(noise(_d), 0.04) * (0.6 + 0.4 * np.sin(np.linspace(0, 40, len(t(_d))))) * env(len(t(_d)), 0.2, 0.6) * 3)
save("whoosh", lowpass(noise(0.5), 0.3) * np.sin(np.linspace(0, np.pi, len(t(0.5)))) ** 2)
_d = 2.2
save("stampede", mix(lowpass(noise(_d), 0.05) * env(len(t(_d)), 0.3, 0.6) * 2.5,
                     *[cat(silence(k * 0.11), drum_kick(0.15) * 0.6) for k in range(18)]))
_n = len(t(1.6)); save("wave", lowpass(noise(1.6), 0.2) * np.interp(np.arange(_n), [0, _n * 0.56, _n - 1], [0, 1, 0]))
_d = 1.1
save("whistle", sine(sweep(1800, 500, _d, 1.3), _d) * env(len(t(_d)), 0.02, 0.1) * 0.6)
save("splash", mix(lowpass(noise(0.5), 0.6) * expdecay(len(t(0.5)), 7), boing(600, 200, 0.25) * 0.4))
print("extra sounds written")
