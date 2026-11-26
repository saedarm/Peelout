# Peel Out!

A jungle kart racer for Android, made with libGDX. You race 7 bots around jungle tracks, and the bots try to wreck you with bombs, flying machetes, banana peels, homing coconuts, beehives, rubber chickens and strap-on rockets. Every racer has a special power on top of the items. Every track has ramps for trick jumps and its own obstacle: falling coconuts, flytraps, rolling boulders, lava geysers, rivers, swinging logs, a dino stampede or waves. You earn coins, buy upgrades in the Garage, and the bots get faster and meaner as you upgrade. It also runs on PC with the arrow keys.

## How a race works

- 8 karts, 3 laps (4 on Canopy Sprint). You start at the back of the grid.
- Gas is automatic by default. You steer, drift, use items and use your power.
- Drive through a "?" box to get a random item. Karts near the back get better items (beehives, triple chilis). The leader mostly gets bananas and machetes.
- Your power meter fills over time, and faster when you hit people. When it's full, tap POWER.
- **Rocket start:** press and hold DRIFT right when the "2" shows. Perfect timing (between about 1.6 and 0.55 seconds before GO) gives a 1.6 second boost. A little off gives a short boost. Holding from the very start is a burnout: you sit there smoking for a second.
- **Ramps:** 2 per track (3 on Canopy Sprint). Hit one at speed and you get air. Tap DRIFT in the air to do a trick (the kart barrel-rolls). Land it for a boost.
- **Drift:** hold DRIFT while turning. The sparks turn blue, then orange, then purple. Let go for a boost. The bigger the sparks, the longer the boost.
- Yellow arrow pads boost you. Mud pits and off-road slow you down.
- Coins after each race: the prize for your place (higher on harder difficulties) plus 5 coins for every kart you hit.

## Racers

| Racer | What they are | Power |
|---|---|---|
| Mango | Jaguar. Fast and a little smug. | **Pounce**: dash forward and flatten anyone you land on |
| Rexy Pebbles | T-rex, tiny arms | **Big Roar**: every kart near you spins out and gets shoved away |
| Coco Nutz | Monkey | **Banana Storm**: five peels across the road behind you |
| Sir Beaksworth | Toucan in a top hat | **Feather Shield**: blocks the next two hits and gives a short boost |
| Ribbert | Frog | **Tongue Grab**: yank yourself to the kart ahead and steal its item |
| Dr. Slothington | Sloth with a doctorate | **Nap Time**: everyone else gets drowsy and slow for 4 seconds |
| Tiki Tom | Walking tiki mask with flame hair | **Lava Breath**: fire cone ahead plus burning patches on the road |
| Shroomsby | Mushroom guy | **Spore Cloud**: purple cloud behind you that slows and blinds |

Each racer also has speed, acceleration, turning and weight stats that stack with the kart's.

## Karts

| Kart | Good at | Bad at |
|---|---|---|
| Log Rider | Balanced | Nothing special |
| Coconut Buggy | Acceleration, turning | Top speed, gets shoved |
| Bone Rocket | Top speed, heavy | Turning, acceleration |
| Leaf Glider | Turning, small drift bonus | Very light, gets shoved |
| Stone Roller | Heaviest, shoves everyone | Acceleration |
| Drift Canoe | Biggest drift boosts | Straight-line speed |

## Items

| Item | What it does |
|---|---|
| Bomb | Lobbed forward, sits for a second, then blows up everyone nearby |
| Flying Machete | Thrown straight ahead, follows the road, hits the first kart |
| Banana Peel | Dropped behind you |
| Hot Chili / Triple Chili | Speed boost (one or three) |
| Homing Coconut | Locks onto the kart in front of you |
| Angry Beehive | Flies to whoever is in 1st and stings everyone around them |
| Rubber Chicken | Bounces off walls up to 7 times and hits anyone it touches, you included |
| Coconut Rocket | Straps a rocket to your kart for 2.7 seconds. It steers itself at 185% speed and flattens anyone you touch. Mostly for karts near the back |

Hold BRAKE while using a bomb, machete or chicken to throw it backward.

## Tracks and obstacles

Each track has its own colours, scenery, a big set piece in the background, and one kind of obstacle. Obstacles run on a timer and warn you before they go off, so you can learn them.

| Track | Obstacle | How it works |
|---|---|---|
| Vine Valley | Falling coconuts | Monkeys drop coconuts ahead of karts. A red shadow grows where it'll land, and you hear a whistle |
| Mudslide Marsh | Flytraps (8) | Plants on the road. They open wide and shake, then snap shut. Plus extra mud pits |
| Temple Twister | Rolling boulders (3) | A boulder rolls across the road, parks on the side, then rolls back |
| Volcano Loop | Lava geysers (7) | Vents in the road bubble for a second, then blast a column of lava that launches you |
| Waterfall Way | River crossings (2) | A full-width ramp jumps the river. Land short and the current shoves you sideways and slows you |
| Canopy Sprint | Swinging logs (3) | Logs on ropes swing across the road and whack you sideways |
| Dino Bone Canyon | Dino stampede (2) | Warning signs, a rumble and a "STAMPEDE!" banner, then three triceratops charge across the road |
| Monkey Beach Raceway | Waves (2) | A swell builds on the ocean side, then a wave sweeps across the road and pushes you over |

Bots read the same timers and try to steer around obstacles. The better bots time it well, the worse ones get flattened.

Grand Prix cups: Banana Cup, Coconut Cup, Lava Cup (4 races each) and the Everything Cup (all 8). Points per race: 15, 12, 10, 8, 6, 4, 2, 1. Finishing a cup pays a bonus (250 / 150 / 90 / 30).

## Upgrades and difficulty

| Upgrade | Per level (max 5) |
|---|---|
| Engine | +3% top speed |
| Tires | +7% turning |
| Turbo | +10% drift boost, +5% acceleration |
| Armor | -12% spin-out time |
| Power Charger | +14% power charge speed |

Cost per level: 60, 130, 200, 270, 340.

Bot difficulty: Chill, Normal, Mean, Unhinged. Bot top speed = 88.5% + 4.5% per difficulty step + 0.78% per upgrade level you own. Bot steering skill and aggression (how fast they fire at you) also go up with both. There is mild rubber-banding: bots far behind you speed up a bit.

## Controls

| Action | Phone (default) | Keyboard |
|---|---|---|
| Steer | Tilt the phone (or on-screen arrows, or slide your thumb) | Arrows / A D |
| Gas | Automatic (can turn off: GAS button appears) | Up / W |
| Brake / reverse | BRAKE | Down / S |
| Drift | Hold DRIFT | Space or Shift |
| Rocket start | Hold DRIFT when the 2 shows | Same |
| Trick | Tap DRIFT in the air off a ramp | Same |
| Item | ITEM | X, J or Enter |
| Power | POWER | C or K |
| Throw backward | Hold BRAKE + ITEM | Hold Down + X |
| Look back | | B |
| Pause | II button or phone Back | Esc |

### Settings

Steering mode (Tilt / Arrows / Slide), tilt sensitivity, invert tilt, set tilt center (hold the phone how you like and tap), auto gas on/off, buttons on the left or right, button size, sound volume, music on/off and volume, camera distance, vibration, FPS counter, reset progress.

## Installing on your phone

1. Copy `PeelOut.apk` to the phone (or download it there).
2. Tap it. Android will ask to allow installs from that app (Files, Chrome, etc.). Allow it.
3. Open Peel Out!. It runs in landscape either way round.

It's a debug-signed APK, fine for sideloading. For the Play Store you'd need a release build signed with your own key.

## Building

You need JDK 17+ and the Android SDK (Android Studio installs both). Put `sdk.dir=...` in `local.properties` or set `ANDROID_HOME`.

```
./gradlew android:assembleDebug        # APK -> android/build/outputs/apk/debug/android-debug.apk
./gradlew android:installDebug         # build and install on a phone plugged in with USB debugging on
./gradlew lwjgl3:run                   # play on PC
./gradlew lwjgl3:dist                  # PC fat jar -> lwjgl3/build/libs/PeelOut.jar
./gradlew core:sim -Pruns=20           # headless balance run
```

On Windows, `Play Peel Out!.bat` builds the PC jar once and starts it.

Desktop debug flags: `--solo` (straight into a race), `--track N`, `--autoplay` (a bot drives you), `--screen CHAR|KART|TRACK|GARAGE|SETTINGS|HOWTO`, `--peek N` (park the camera on ramp/obstacle N, ramps first), `--shot file.png seconds` (save a screenshot and quit).

## Project layout

```
core/      all game code
android/   AndroidLauncher.java, manifest, icon, build file
lwjgl3/    desktop Launcher.java (for testing with a keyboard)
assets/    sfx/*.wav, music/*.wav, fonts/LilitaOne.ttf
tools/     make_sfx.py (synthesizes every sound and both songs), make_icon.py
```

| File | What's in it |
|---|---|
| `Data.java` | Racers, karts, items, item odds, tracks, cups, upgrades, prizes |
| `Track.java` | Builds the road from control points (Catmull-Rom spline), places item boxes, boost pads, mud, ramps, obstacles, scenery |
| `Race.java` | The rules: driving, drift, rocket start, ramps and tricks, walls, laps, items, projectiles, powers, obstacles, collisions. No graphics. Fixed 60 Hz tick |
| `Bot.java` | Fills the same Input struct a player does: racing line, dodging, drifting, when to fire items and powers |
| `Sim.java` | Runs bot-only races on every track and prints balance numbers |
| `Art.java` | Every model built in code from spheres/boxes/cylinders/cones with vertex colours. Track chunks are baked meshes |
| `View.java` | 3D drawing: chase camera, karts and riders, items, particles, shadows, menu previews |
| `Ui.java` | Immediate-mode buttons, panels and text on a 1280x720 viewport |
| `PeelOut.java` | Screens, touch/tilt/keyboard input, HUD, Grand Prix flow, results |
| `Sfx.java` | Sound effects, engine hum, music crossfade |
| `Save.java` | Settings and progress (libGDX Preferences) |

## How events reach the screen

`Race` never plays sounds or draws. When something happens (item box, hit, explosion, drift tier, lap, power used) it adds an `Event` to `race.events`. `PeelOut.handleEvents()` reads them each tick and turns them into sounds (louder and panned by distance from you), particles, screen shake, vibration, banners ("OUCH!", "BONK!", "FINAL LAP!") and the ticker line ("Rexy Pebbles used Big Roar!").

## Tuning

Ramp size is `Track.RAMP_LEN` / `RAMP_H`. Obstacle timing lives in `Race.stage()` (when each one warns and when it's dangerous) and the periods passed in `Track.placeRampsAndObstacles()`. The rocket start window is `Race.RS_PERFECT_LO/HI` and `RS_GOOD_LO/HI`. The constants at the top of `Race.java` control the feel: `BASE_SPEED`, `BASE_ACCEL`, `BASE_TURN`, `BOOST_MUL`, `DRIFT_TIER_AT`, `DRIFT_BOOST_TIME`, `STUN_TIME`, `POWER_CHARGE_TIME`. Item odds are in `Data.ITEM_ODDS`. Bot scaling is `Bot.speedMul` and `Bot.make`. To add a track, add a `TrackDef` with control points to `Data.TRACKS`, then run `core:sim`. It prints a clearance check that fails if two parts of the road get too close.

Sounds: run `python3 tools/make_sfx.py` to regenerate, or drop your own WAVs into `assets/sfx` / `assets/music` with the same file names.

## Last balance run

`core:sim -Pruns=4`: 32 races per row, all bots. "Player" is a medium-skill bot in kart 0, given the upgrades listed.

| Difficulty | Player upgrades | Player avg place | Best lap avg | Hits per race (items + powers) |
|---|---|---|---|---|
| Chill | 0/25 | 3.3 | 21.4 s | 37 |
| Chill | 25/25 | 2.0 | 17.2 s | 32 |
| Normal | 0/25 | 3.7 | 20.7 s | 35 |
| Normal | 25/25 | 2.8 | 16.7 s | 30 |
| Mean | 0/25 | 4.3 | 20.4 s | 36 |
| Mean | 25/25 | 2.3 | 16.0 s | 31 |
| Unhinged | 0/25 | 5.6 | 18.8 s | 35 |
| Unhinged | 25/25 | 3.3 | 15.5 s | 33 |

Every kart finished every race. On Normal, about 30 ramp jumps and nearly as many tricks per race (8 karts, 3 laps). Bots got 3 to 7 perfect rocket starts per race, more on harder difficulties.

Obstacle hits (or splashes) per race, all karts, Normal: Vine 20, Mudslide 3, Temple 6, Volcano 8, Waterfall 4, Canopy 13, Dino 6, Monkey Beach 2.

## Not in this version

- Online multiplayer or split screen
- Hills and shortcuts (tracks are flat apart from ramps)
- Unlockables (all racers, karts and tracks are open from the start). Planned next
- Time trial with ghosts
- Tested on a real phone: built and checked on desktop, tilt and multi-touch not yet tried on hardware
