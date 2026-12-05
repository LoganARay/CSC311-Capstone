package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

/** Ready-made shot patterns and enemy waves for the level editor to start from. */
public final class QuickWaves {
    private QuickWaves() {
    }

    /**
     * Ready-made shot patterns to start from: a name, then the shot settings as level text. Picked
     * in the editor, they replace the selected pattern's shot (see {@link ShotPhase#applyPattern}).
     */
    public static final String[][] QUICK_PATTERNS = {
            {"Water droplets: flung up, hang, then fall at you",
                    "shot=RANDOM bullets=14 spread=220 aim=FIXED direction=270 bulletSpeed=260 every=0.70 size=6 color=BLUE accel=-300 steps=0.85/0/0/0/0/no/0;1.25/150/0/0/0/aim/0"},
            {"Splash ring: slows down, then speeds up",
                    "shot=RING bullets=20 aim=PLAYER bulletSpeed=170 every=1.00 size=5 color=WHITE accel=-200 steps=0.70/50/120/0/0/no/0"},
            {"Squiggly stream, sweeping",
                    "shot=AIMED bullets=1 aim=FIXED direction=90 sweep=110 swing=150 bulletSpeed=180 every=0.06 size=4 color=BLUE curve=130 steps=0.15/180/0/-130/0/no/0;0.45/180/0/130/0/no/0;0.75/180/0/-130/0/no/0;1.05/180/0/130/0/no/0;1.35/180/0/-130/0/no/0;1.65/180/0/130/0/no/0;1.95/180/0/-130/0/no/0;2.25/180/0/130/0/no/0"},
            {"Squiggly stream, sweeping the other way",
                    "shot=AIMED bullets=1 aim=FIXED direction=90 sweep=-110 swing=150 bulletSpeed=180 every=0.06 size=4 color=PURPLE curve=-130 steps=0.15/180/0/130/0/no/0;0.45/180/0/-130/0/no/0;0.75/180/0/130/0/no/0;1.05/180/0/-130/0/no/0;1.35/180/0/130/0/no/0;1.65/180/0/-130/0/no/0;1.95/180/0/130/0/no/0;2.25/180/0/-130/0/no/0"},
            {"Wiper stream (straight bullets)",
                    "shot=AIMED bullets=1 aim=FIXED direction=90 sweep=90 swing=140 bulletSpeed=200 every=0.06 size=4 color=WHITE"},
            {"Ring pulse at you",
                    "shot=RING bullets=16 aim=PLAYER bulletSpeed=130 every=1.00 size=4 color=BLUE"},
            {"Spiral",
                    "shot=SPIRAL bullets=4 aim=FIXED direction=90 bulletSpeed=120 every=0.10 spin=11 size=4 color=BLUE"},
            {"Aimed burst (3 in a row)",
                    "shot=AIMED bullets=3 aim=PLAYER bulletSpeed=200 every=0.80 size=4 color=RED"},
            {"Rain from above",
                    "shot=RANDOM bullets=3 spread=150 aim=FIXED direction=90 bulletSpeed=120 every=0.15 size=3 color=BLUE"},
            {"Sweeping wall",
                    "shot=WALL bullets=13 width=260 aim=FIXED direction=90 sweep=50 swing=80 bulletSpeed=90 every=1.20 size=4 color=PURPLE"},
            {"Bouncing ring",
                    "shot=RING bullets=20 aim=FIXED direction=90 bulletSpeed=150 every=1.50 size=4 color=WHITE bounces=1"},
    };

    /**
     * Ready-made groups to start a wave from: a name, then enemy lines in the level text format.
     * Picked in the editor, they're added to the wave being edited and can then be changed.
     */
    public static final String[][] QUICK_WAVES = {
            {"Line from the left",
                    "SQUID start=-28,80 speed=160 count=5 spawn=0 first=0.5 path=200,80 360,200 588,200"},
            {"Line from the right",
                    "SQUID start=588,80 speed=160 count=5 spawn=0 first=0.5 path=360,80 200,200 -28,200"},
            {"Pincer (both sides at once)",
                    "SQUID start=-28,80 speed=160 count=5 spawn=0 first=0.5 path=200,80 360,200 588,200\n"
                    + "SQUID start=588,80 speed=160 count=5 spawn=0 first=0.5 path=360,80 200,200 -28,200"},
            {"Drop in, stop and shoot",
                    "CRAB start=140,-28 speed=140 count=1 spawn=0 first=0.2 fire=stopped path=140,110@3 140,-28\n"
                    + "CRAB start=280,-28 speed=140 count=1 spawn=0.4 first=0.2 fire=stopped path=280,110@3 280,-28\n"
                    + "CRAB start=420,-28 speed=140 count=1 spawn=0.8 first=0.2 fire=stopped path=420,110@3 420,-28"},
            {"Water midboss (example): droplets left and right, squiggly sweeps in the middle",
                    "OCTOPUS start=280,-40 speed=150 boss=yes spawn=0 first=0 lasts=30 cardhp=250 move=PATH movespeed=170 moveloop=bounce movepath=100,100@1.8;280,120@3.6;460,100@1.8 "
                    + QUICK_PATTERNS[0][1] + " atpoint=1,3 volleys=2 path=280,110\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[1][1] + " atpoint=1,3 volleys=2 every=0.70\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[2][1] + " atpoint=2\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[3][1] + " atpoint=2\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[5][1] + " atpoint=2 volleys=3"},
            {"Undulating waves (boss example): wavy walls sweep in from every side while the boss fires rings",
                    "OCTOPUS start=280,-40 speed=150 boss=yes spawn=0 first=0 lasts=30 cardhp=300 move=STAY name=Undulating_Waves "
                    + "shot=RING bullets=14 aim=PLAYER bulletSpeed=110 every=1.60 size=5 color=PINK path=280,100\n"
                    + "  PHASE together=yes shot=WALL bullets=13 width=460 aim=FIXED direction=0 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=0,280\n"
                    + "  PHASE together=yes delay=1.0 shot=WALL bullets=13 width=460 aim=FIXED direction=90 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=280,0\n"
                    + "  PHASE together=yes delay=2.0 shot=WALL bullets=13 width=460 aim=FIXED direction=180 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=560,280\n"
                    + "  PHASE together=yes delay=3.0 shot=WALL bullets=13 width=460 aim=FIXED direction=270 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=280,560"},
            {"V formation",
                    "SQUID start=160,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=160,80@2.5 -28,80\n"
                    + "SQUID start=220,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=220,110@2.5 -28,110\n"
                    + "SQUID start=280,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=280,140@2.5 280,-28\n"
                    + "SQUID start=340,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=340,110@2.5 588,110\n"
                    + "SQUID start=400,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=400,80@2.5 588,80"},
            {"Row moving down the screen",
                    "SQUID start=280,-28 speed=60 count=7 formation=ROW spacing=55 spawn=0 first=1 path=280,588"},
            {"Block sliding across",
                    "CRAB start=-60,120 speed=70 count=9 formation=GRID spacing=36 spawn=0 first=1 path=620,120"},
            {"Big one in the middle",
                    "OCTOPUS start=280,110@8 speed=120 count=1 spawn=0 first=0.5 path=280,-28"},
    };
}
