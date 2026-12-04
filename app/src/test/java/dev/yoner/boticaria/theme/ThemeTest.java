package dev.yoner.boticaria.theme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;

import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.content.ContextCompat;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Locale;

import dev.yoner.boticaria.R;

/** Comprueba la resolución de colores del tema claro/oscuro y su contraste WCAG. */
@RunWith(RobolectricTestRunner.class)
public class ThemeTest {

    private static final double MIN_CONTRAST_AA = 4.5;

    private static final int[][] WCAG_PAIRS = new int[][] {
            {R.color.bt_on_primary, R.color.bt_primary},
            {R.color.bt_primary, R.color.bt_surface},
            {R.color.bt_on_primary_container, R.color.bt_primary_container},
            {R.color.bt_on_secondary_container, R.color.bt_secondary_container},
            {R.color.bt_on_surface_variant, R.color.bt_background},
            {R.color.bt_on_surface_variant, R.color.bt_surface_variant},
            {R.color.bt_success, R.color.bt_success_container},
            {R.color.bt_on_catalog_header, R.color.bt_catalog_header},
            {R.color.bt_on_surface_inverse, R.color.bt_surface_inverse},
            {R.color.bt_primary_inverse, R.color.bt_surface_inverse}
    };

    @Test
    @Config(qualifiers = "notnight")
    public void temaClaroResuelveColoresDeMarcaYPropios() {
        Context themed = themedContext();
        assertEquals(0xFFD32F3A, resolveThemeColor(themed, androidx.appcompat.R.attr.colorPrimary));
        assertEquals(0xFF166B42, resolveThemeColor(themed, R.attr.colorSuccess));
        assertEquals(0xFFD32F3A, resolveThemeColor(themed, R.attr.colorCatalogHeader));
        assertEquals(0xFFE3F4EA, resolveThemeColor(themed, R.attr.colorSuccessContainer));
        assertEquals(0xFFE39A2B, resolveThemeColor(themed, R.attr.colorRating));
        assertEquals(0xFFFFFFFF, resolveThemeColor(themed, R.attr.colorOnCatalogHeader));
        assertEquals(0xFF3D434D, resolveThemeColor(themed, R.attr.textColorSecondaryStrong));
        assertTrue(themed.getResources().getDimension(R.dimen.card_elevation) > 0f);
    }

    @Test
    @Config(qualifiers = "night")
    public void temaOscuroResuelveColoresDeMarcaYPropios() {
        Context themed = themedContext();
        assertEquals(0xFFFF6B70, resolveThemeColor(themed, androidx.appcompat.R.attr.colorPrimary));
        assertEquals(0xFF6FD39C, resolveThemeColor(themed, R.attr.colorSuccess));
        assertEquals(0xFF3A1A1D, resolveThemeColor(themed, R.attr.colorCatalogHeader));
        assertEquals(0xFF16302A, resolveThemeColor(themed, R.attr.colorSuccessContainer));
        assertEquals(0xFFE39A2B, resolveThemeColor(themed, R.attr.colorRating));
        assertEquals(0xFFECEEF2, resolveThemeColor(themed, R.attr.colorOnCatalogHeader));
        assertEquals(0xFFC9CDD4, resolveThemeColor(themed, R.attr.textColorSecondaryStrong));
        assertEquals(0f, themed.getResources().getDimension(R.dimen.card_elevation), 0.001f);
    }

    @Test
    @Config(qualifiers = "notnight")
    public void contrasteWcagTemaClaroCumpleMinimoAA() {
        assertAllPairsMeetContrast(ApplicationProvider.getApplicationContext(), "claro");
    }

    @Test
    @Config(qualifiers = "night")
    public void contrasteWcagTemaOscuroCumpleMinimoAA() {
        assertAllPairsMeetContrast(ApplicationProvider.getApplicationContext(), "oscuro");
    }

    @Test
    @Config(qualifiers = "notnight")
    public void temaClaroDesactivaSuperposicionYResuelveColoresInversos() {
        Context themed = themedContext();
        assertFalse(resolveThemeBoolean(themed, com.google.android.material.R.attr.elevationOverlayEnabled));
        assertEquals(0xFFFFFFFF, resolveThemeColor(themed, com.google.android.material.R.attr.colorSurfaceContainerLow));
        assertEquals(0xFFFF6B70, resolveThemeColor(themed, com.google.android.material.R.attr.colorPrimaryInverse));
        assertEquals(0xFF2B2F36, resolveThemeColor(themed, com.google.android.material.R.attr.colorSurfaceInverse));
        assertEquals(0xFFECEEF2, resolveThemeColor(themed, com.google.android.material.R.attr.colorOnSurfaceInverse));
    }

    @Test
    @Config(qualifiers = "night")
    public void temaOscuroDesactivaSuperposicionYResuelveColoresInversos() {
        Context themed = themedContext();
        assertFalse(resolveThemeBoolean(themed, com.google.android.material.R.attr.elevationOverlayEnabled));
        assertEquals(0xFFBF2631, resolveThemeColor(themed, com.google.android.material.R.attr.colorPrimaryInverse));
        assertEquals(0xFFECEEF2, resolveThemeColor(themed, com.google.android.material.R.attr.colorSurfaceInverse));
        assertEquals(0xFF1C2026, resolveThemeColor(themed, com.google.android.material.R.attr.colorOnSurfaceInverse));
    }

    private static Context themedContext() {
        Context appContext = ApplicationProvider.getApplicationContext();
        return new ContextThemeWrapper(appContext, R.style.Theme_Boticaria);
    }

    private static boolean resolveThemeBoolean(Context context, int attrRes) {
        TypedValue typedValue = new TypedValue();
        boolean resolved = context.getTheme().resolveAttribute(attrRes, typedValue, true);
        assertTrue("No se resolvió el atributo booleano del tema: " + attrRes, resolved);
        assertEquals("El atributo no es booleano: " + attrRes, TypedValue.TYPE_INT_BOOLEAN, typedValue.type);
        return typedValue.data != 0;
    }

    private static int resolveThemeColor(Context context, int attrRes) {
        TypedValue typedValue = new TypedValue();
        boolean resolved = context.getTheme().resolveAttribute(attrRes, typedValue, true);
        assertTrue("No se resolvió el atributo del tema: " + attrRes, resolved);
        if (typedValue.resourceId != 0) {
            return ContextCompat.getColor(context, typedValue.resourceId);
        }
        return typedValue.data;
    }

    private static void assertAllPairsMeetContrast(Context context, String modeLabel) {
        for (int[] pair : WCAG_PAIRS) {
            int fg = ContextCompat.getColor(context, pair[0]);
            int bg = ContextCompat.getColor(context, pair[1]);
            double ratio = contrastRatio(fg, bg);
            String fgName = context.getResources().getResourceEntryName(pair[0]);
            String bgName = context.getResources().getResourceEntryName(pair[1]);
            String message = String.format(
                    Locale.US,
                    "Contraste insuficiente en %s para %s/%s: %.2f:1",
                    modeLabel,
                    fgName,
                    bgName,
                    ratio
            );
            assertTrue(message, ratio >= MIN_CONTRAST_AA);
        }
    }

    private static double contrastRatio(int foreground, int background) {
        double l1 = relativeLuminance(foreground);
        double l2 = relativeLuminance(background);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double relativeLuminance(int color) {
        double r = linearizeChannel(Color.red(color) / 255.0);
        double g = linearizeChannel(Color.green(color) / 255.0);
        double b = linearizeChannel(Color.blue(color) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double channel) {
        if (channel <= 0.04045) {
            return channel / 12.92;
        }
        return Math.pow((channel + 0.055) / 1.055, 2.4);
    }
}
