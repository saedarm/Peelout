package com.saedarm.peelout;

/** All the static tables: racers, karts, items, tracks, upgrades. Plain Java so Sim can use it. */
public final class Data {
    private Data() {}

    // ---------------------------------------------------------------- racers
    /** Stats are -2..+2 offsets. speed=top speed, accel, handling=turning, weight=bump power + bump resistance. */
    public static final class Racer {
        public final String name, blurb, powerName, powerText;
        public final int speed, accel, handling, weight;
        public final int power;        // POWER_* id
        public final int color, color2; // 0xRRGGBB body / accent
        Racer(String name, String blurb, int speed, int accel, int handling, int weight,
              int power, String powerName, String powerText, int color, int color2) {
            this.name = name; this.blurb = blurb; this.speed = speed; this.accel = accel;
            this.handling = handling; this.weight = weight; this.power = power;
            this.powerName = powerName; this.powerText = powerText; this.color = color; this.color2 = color2;
        }
    }

    public static final int POWER_POUNCE = 0, POWER_ROAR = 1, POWER_BANANA_STORM = 2, POWER_FEATHER_SHIELD = 3,
            POWER_TONGUE = 4, POWER_NAP = 5, POWER_FIRE = 6, POWER_SPORES = 7;

    public static final Racer[] RACERS = {
        new Racer("Mango", "Jaguar. Fast and a little smug.", 1, 1, 0, -1,
                POWER_POUNCE, "Pounce", "Dash forward and flatten anyone you land on.", 0xF5A623, 0x3B2A14),
        new Racer("Rexy Pebbles", "T-rex. Tiny arms, huge attitude.", 1, -1, -1, 2,
                POWER_ROAR, "Big Roar", "Every kart near you spins out.", 0x5DBB4A, 0xF2E3B3),
        new Racer("Coco Nutz", "Monkey. Steals bananas, throws bananas.", 0, 1, 2, -1,
                POWER_BANANA_STORM, "Banana Storm", "Dump five peels across the road behind you.", 0x8B5A2B, 0xF3D3A6),
        new Racer("Sir Beaksworth", "Toucan. A gentleman. A coward.", 0, 2, 1, -2,
                POWER_FEATHER_SHIELD, "Feather Shield", "Blocks the next two hits and gives a short boost.", 0x222233, 0xFF8A00),
        new Racer("Ribbert", "Frog. Tongue first, questions never.", 0, 1, 1, 0,
                POWER_TONGUE, "Tongue Grab", "Yank yourself to the kart ahead and steal its item.", 0x7ED957, 0xFFE066),
        new Racer("Dr. Slothington", "Sloth. Has a doctorate in naps.", -1, -1, 1, 1,
                POWER_NAP, "Nap Time", "Everyone else gets drowsy and slow for 4 seconds.", 0xA08C6E, 0x5A4A3A),
        new Racer("Tiki Tom", "Walking tiki mask. Hot-headed.", 1, 0, -1, 1,
                POWER_FIRE, "Lava Breath", "Blast fire in front of you. Burns everyone in the cone.", 0xB5651D, 0xFF3B1F),
        new Racer("Shroomsby", "Mushroom guy. Nobody invited him.", 0, 2, 1, -1,
                POWER_SPORES, "Spore Cloud", "Leave a cloud that slows and blinds karts behind you.", 0xE84A5F, 0xFFF4E0),
    };

    // ---------------------------------------------------------------- karts
    public static final class Kart {
        public final String name, blurb;
        public final int speed, accel, handling, weight, drift; // drift = drift boost power
        public final int shape; // Art uses this
        Kart(String name, String blurb, int speed, int accel, int handling, int weight, int drift, int shape) {
            this.name = name; this.blurb = blurb; this.speed = speed; this.accel = accel;
            this.handling = handling; this.weight = weight; this.drift = drift; this.shape = shape;
        }
    }

    public static final Kart[] KARTS = {
        new Kart("Log Rider", "A hollow log with wheels. Good at everything, great at nothing.", 0, 0, 0, 0, 0, 0),
        new Kart("Coconut Buggy", "Light and twitchy. Off the line in a blink.", -1, 2, 1, -1, 0, 1),
        new Kart("Bone Rocket", "Dino skeleton dragster. Very fast, turns like a fridge.", 2, -1, -2, 1, 0, 2),
        new Kart("Leaf Glider", "Corners like a dream. Gets shoved around.", -1, 1, 2, -2, 1, 3),
        new Kart("Stone Roller", "A boulder with a seat. Heavy, slow, unbothered.", 0, -2, -1, 2, -1, 4),
        new Kart("Drift Canoe", "A canoe on skates. Built to slide. Weak straight-line speed.", -1, 0, 0, 0, 2, 5),
    };

    // ---------------------------------------------------------------- items
    public static final int ITEM_NONE = -1, ITEM_BOMB = 0, ITEM_MACHETE = 1, ITEM_BANANA = 2, ITEM_CHILI = 3,
            ITEM_COCONUT = 4, ITEM_BEEHIVE = 5, ITEM_CHICKEN = 6, ITEM_TRIPLE_CHILI = 7, ITEM_ROCKET = 8, ITEM_COUNT = 9;

    public static final String[] ITEM_NAMES = {
        "Bomb", "Flying Machete", "Banana Peel", "Hot Chili", "Homing Coconut", "Angry Beehive", "Rubber Chicken", "Triple Chili", "Coconut Rocket"
    };
    public static final String[] ITEM_HELP = {
        "Lob it forward. Big blast where it lands.",
        "Thrown straight ahead. Hits the first kart in line.",
        "Drop it behind you. Whoever hits it spins.",
        "Eat it for a speed boost.",
        "Locks onto the kart in front of you.",
        "Flies to whoever is in 1st place and ruins their day.",
        "Bounces off walls and smacks anyone it touches. Squeaks.",
        "Three boosts in a row.",
        "Strap on a rocket. It drives for you at crazy speed and flattens anyone in the way.",
    };

    /** Item odds by race position bucket (front / middle / back). Weights per item id. */
    public static final int[][] ITEM_ODDS = {
        // bomb mach banana chili coco bee chicken triple rocket
        { 10,  25,  35,   8,  12,   0,  10,   0,    0 },  // front
        { 20,  20,  12,  14,  18,   3,  13,   0,    3 },  // middle
        { 16,   9,   2,  14,  18,  12,  10,  10,   12 },  // back
    };

    // ---------------------------------------------------------------- upgrades
    public static final String[] UPGRADE_NAMES = { "Engine", "Tires", "Turbo", "Armor", "Power Charger" };
    public static final String[] UPGRADE_HELP = {
        "+3% top speed per level",
        "+7% turning per level",
        "+10% drift boost and +5% acceleration per level",
        "-12% spin-out time per level",
        "+14% character power charge speed per level",
    };
    public static final int UPGRADE_MAX = 5;
    public static int upgradeCost(int level) { return 60 + level * 70; }

    /** Coins for finishing place 1..8. */
    public static final int[] PRIZE = { 120, 90, 70, 55, 40, 30, 22, 15 };
    /** Grand Prix points for place 1..8. */
    public static final int[] GP_POINTS = { 15, 12, 10, 8, 6, 4, 2, 1 };

    // ---------------------------------------------------------------- tracks
    public static final class TrackDef {
        public final String name, blurb;
        public final float[] pts;     // control points x,z pairs, closed loop
        public final float width;
        public final int theme;       // THEME_*
        public final int laps;
        TrackDef(String name, String blurb, int theme, float width, int laps, float... pts) {
            this.name = name; this.blurb = blurb; this.theme = theme; this.width = width; this.laps = laps; this.pts = pts;
        }
    }

    public static final int THEME_JUNGLE = 0, THEME_MARSH = 1, THEME_TEMPLE = 2, THEME_VOLCANO = 3,
            THEME_WATERFALL = 4, THEME_CANOPY = 5, THEME_BONES = 6, THEME_BEACH = 7;

    public static final TrackDef[] TRACKS = {
        new TrackDef("Vine Valley", "A friendly loop through the trees. Learn the drift here.", THEME_JUNGLE, 11, 3,
                0,0, 60,-10, 120,0, 150,40, 140,90, 90,110, 40,95, 0,120, -50,100, -60,50, -40,15),
        new TrackDef("Mudslide Marsh", "Wide, swampy, and full of mud pits. Stay on the planks.", THEME_MARSH, 13, 3,
                0,0, 70,-20, 130,-5, 160,50, 120,80, 150,130, 100,170, 30,150, -20,170, -70,130, -50,70, -80,30, -40,-5),
        new TrackDef("Temple Twister", "Tight stone corners around an old monkey temple.", THEME_TEMPLE, 10, 3,
                0,0, 57,0, 92,35, 69,69, 104,104, 80,150, 23,138, 0,104, -35,138, -80,115, -69,69, -92,23, -46,-12),
        new TrackDef("Volcano Loop", "Lava on both sides. Long straight, then a hairpin.", THEME_VOLCANO, 11, 3,
                0,0, 100,0, 180,10, 210,50, 180,80, 120,70, 90,100, 110,140, 60,170, 0,150, -30,100, -40,40),
        new TrackDef("Waterfall Way", "Sweeping S-bends past the falls. Fast if you're brave.", THEME_WATERFALL, 11, 3,
                0,0, 50,20, 100,0, 150,30, 170,80, 130,110, 150,160, 100,190, 50,160, 0,190, -50,160, -30,110, -60,60, -30,20),
        new TrackDef("Canopy Sprint", "Short and fast up in the treetops. Lots of boost pads.", THEME_CANOPY, 10, 4,
                0,0, 70,0, 110,40, 90,90, 30,80, -10,110, -60,80, -50,30),
        new TrackDef("Dino Bone Canyon", "A big canyon full of old bones. Long, with every kind of corner.", THEME_BONES, 12, 3,
                0,0, 80,-30, 170,-20, 230,30, 220,100, 160,120, 170,180, 110,230, 40,200, 60,150, 10,120, -50,160, -100,120, -90,50, -50,10),
        new TrackDef("Monkey Beach Raceway", "Sand, palm trees, and a figure-eight-ish mess.", THEME_BEACH, 12, 3,
                0,0, 60,-15, 110,10, 120,60, 80,90, 110,130, 160,140, 180,190, 120,220, 60,200, 30,150, -20,130, -70,150, -110,110, -90,50, -50,15),
    };

    /** Cups for Grand Prix: indexes into TRACKS. */
    public static final String[] CUP_NAMES = { "Banana Cup", "Coconut Cup", "Lava Cup", "Everything Cup" };
    public static final int[][] CUPS = { {0, 2, 5, 1}, {4, 7, 3, 6}, {3, 6, 2, 4}, {0, 1, 2, 3, 4, 5, 6, 7} };

    public static final String[] DIFFICULTY = { "Chill", "Normal", "Mean", "Unhinged" };
}
