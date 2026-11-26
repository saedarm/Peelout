package com.saedarm.peelout.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.saedarm.peelout.PeelOut;

/** Desktop build: handy for testing with arrow keys. Flags: --solo --autoplay --shot file.png secs --track N --screen NAME */
public class Launcher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Peel Out!");
        c.setWindowedMode(1280, 720);
        c.useVsync(true);
        c.setForegroundFPS(60);
        c.setBackBufferConfig(8, 8, 8, 8, 16, 0, 4);
        new Lwjgl3Application(new PeelOut(args, false), c);
    }
}
