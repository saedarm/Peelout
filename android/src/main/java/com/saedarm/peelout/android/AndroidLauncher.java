package com.saedarm.peelout.android;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.saedarm.peelout.PeelOut;

public class AndroidLauncher extends AndroidApplication {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        AndroidApplicationConfiguration c = new AndroidApplicationConfiguration();
        c.useAccelerometer = true;
        c.useCompass = false;
        c.useGyroscope = false;
        c.useImmersiveMode = true;
        c.useWakelock = true;
        c.numSamples = 2;
        initialize(new PeelOut(new String[0], true), c);
    }
}
