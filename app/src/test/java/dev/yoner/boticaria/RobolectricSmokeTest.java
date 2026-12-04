package dev.yoner.boticaria;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Comprueba que Robolectric arranca la app con sus recursos. */
@RunWith(RobolectricTestRunner.class)
public class RobolectricSmokeTest {

    @Test
    public void contextoUsaElPaqueteDeLaApp() {
        Context context = ApplicationProvider.getApplicationContext();
        assertEquals("dev.yoner.boticaria", context.getPackageName());
    }
}
