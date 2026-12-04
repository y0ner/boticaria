package dev.yoner.boticaria.data.prefs;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Pruebas unitarias de {@link ThemePrefs} sobre SharedPreferences y {@link AppCompatDelegate}. */
@RunWith(RobolectricTestRunner.class)
public class ThemePrefsTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().commit();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    @After
    public void tearDown() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    @Test
    public void modoPorDefectoEsSistema() {
        ThemePrefs prefs = new ThemePrefs(context);
        assertEquals(ThemePrefs.MODE_SYSTEM, prefs.mode());

        prefs.apply();
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.getDefaultNightMode());
    }

    @Test
    public void setModeDarkPersisteYAplicaModoNocturno() {
        ThemePrefs prefs = new ThemePrefs(context);
        prefs.setMode(ThemePrefs.MODE_DARK);

        assertEquals(ThemePrefs.MODE_DARK, prefs.mode());
        assertEquals(ThemePrefs.MODE_DARK, new ThemePrefs(context).mode());
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
    }

    @Test
    public void setModeLightYAplicarAlReiniciar() {
        ThemePrefs prefs = new ThemePrefs(context);
        prefs.setMode(ThemePrefs.MODE_LIGHT);
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode());

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        new ThemePrefs(context).apply();
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode());
    }
}
