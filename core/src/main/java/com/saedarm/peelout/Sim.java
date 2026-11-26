package com.saedarm.peelout;

import java.util.Random;

/** Headless balance run: 8 bots per race on every track. ./gradlew core:sim -Pruns=20 */
public final class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        System.out.println("Track check (clearance must beat 2x wall distance):");
        for (Data.TrackDef d : Data.TRACKS) {
            Track t = new Track(d);
            System.out.printf("  %-22s length %4.0f  clearance %5.1f / %4.1f  %s%n", d.name, t.length, t.selfClearance(60), 2 * t.wallLat,
                    t.selfClearance(60) > 2 * t.wallLat ? "ok" : "TOO CLOSE");
        }
        for (int diff = 0; diff < 4; diff += 1) for (int upg : new int[]{0, 25}) run(runs, diff, upg);
    }

    static void run(int runs, int diff, int upg) {
        Random rng = new Random(7 + diff * 31 + upg);
        int[] wins = new int[Data.RACERS.length], winsKart = new int[Data.KARTS.length];
        float[] placeSum = new float[Data.RACERS.length]; int[] placeCnt = new int[Data.RACERS.length];
        long hits = 0, items = 0, powers = 0, unfinished = 0, raceCount = 0;
        float lapSum = 0; int lapN = 0;
        float playerPlace = 0;
        int[] rsc = new int[3]; long jumps = 0, tricks = 0; long[] obHits = new long[Data.TRACKS.length];
        int[] up = new int[5];
        for (int i = 0; i < 5; i++) up[i] = Math.min(5, upg / 5);
        for (int run = 0; run < runs; run++) for (int ti = 0; ti < Data.TRACKS.length; ti++) {
            int[] rs = new int[8], vs = new int[8];
            int[] perm = shuffle(rng, 8);
            for (int i = 0; i < 8; i++) { rs[i] = perm[i]; vs[i] = rng.nextInt(Data.KARTS.length); }
            Race race = new Race(Data.TRACKS[ti], rs, vs, up, Bot.speedMul(diff, upg), diff, rng.nextLong());
            Bot[] bots = new Bot[8];
            for (int i = 0; i < 8; i++) bots[i] = Bot.make(diff, upg, rng);
            // kart 0 = "player", driven by a medium bot that has the upgrades
            bots[0] = new Bot(0.6f, 0.5f, 1, rng.nextLong());
            int ticks = 0;
            while (ticks < 60 * 60 * 5) {
                for (int i = 0; i < 8; i++) bots[i].drive(race, race.karts[i], race.karts[0], Race.DT);
                race.tick();
                for (Race.Event e : race.events) {
                    if (e.type == Race.EV_ROCKET_START) rsc[e.b]++;
                    else if (e.type == Race.EV_JUMP) jumps++;
                    else if (e.type == Race.EV_TRICK) tricks++;
                    else if (e.type == Race.EV_OBSTACLE || e.type == Race.EV_SPLASH) obHits[ti]++;
                }
                race.events.clear();
                ticks++;
                if (race.finishedCount >= 8) break;
            }
            raceCount++;
            Race.Kart[] st = race.standings();
            for (int p = 0; p < 8; p++) {
                Race.Kart k = st[p];
                int ri = rs[k.id];
                placeSum[ri] += p + 1; placeCnt[ri]++;
                if (p == 0) { wins[ri]++; winsKart[vs[k.id]]++; }
                if (!k.finished) unfinished++;
                if (k.bestLap > 0) { lapSum += k.bestLap; lapN++; }
                hits += k.timesHit; items += k.itemsUsed; powers += k.powersUsed;
                if (k.id == 0) playerPlace += p + 1;
            }
        }
        System.out.printf("%nDifficulty %s, player upgrades %d/25 (%d races)%n", Data.DIFFICULTY[diff], upg, raceCount);
        System.out.printf("  avg best lap %.1fs, hits/race %.1f, items/race %.1f, powers/race %.1f, unfinished karts %d%n",
                lapSum / lapN, hits / (float) raceCount, items / (float) raceCount, powers / (float) raceCount, unfinished);
        System.out.printf("  'player' (medium bot%s) avg place %.2f%n", upg > 0 ? " + upgrades" : "", playerPlace / raceCount);
        System.out.printf("  rocket starts per race: perfect %.1f, good %.1f, burnout %.1f;  jumps/race %.1f, tricks/race %.1f%n",
                rsc[1] / (float) raceCount, rsc[2] / (float) raceCount, rsc[0] / (float) raceCount, jumps / (float) raceCount, tricks / (float) raceCount);
        StringBuilder ob = new StringBuilder("  obstacle hits/splashes per race:");
        for (int i = 0; i < obHits.length; i++) ob.append(String.format(" %s %.1f", Data.TRACKS[i].name.split(" ")[0], obHits[i] / (float) runs));
        System.out.println(ob);
        StringBuilder sb = new StringBuilder("  racer avg place: ");
        for (int i = 0; i < Data.RACERS.length; i++) sb.append(String.format("%s %.1f  ", Data.RACERS[i].name.split(" ")[0], placeSum[i] / Math.max(1, placeCnt[i])));
        System.out.println(sb);
    }

    static int[] shuffle(Random r, int n) {
        int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = i;
        for (int i = n - 1; i > 0; i--) { int j = r.nextInt(i + 1); int t = a[i]; a[i] = a[j]; a[j] = t; }
        return a;
    }
}
