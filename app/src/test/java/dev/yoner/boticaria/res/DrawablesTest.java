package dev.yoner.boticaria.res;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.view.ContextThemeWrapper;

import androidx.core.content.ContextCompat;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

import dev.yoner.boticaria.R;

/** Comprueba que todos los vectores y recursos gráficos existen, inflan y miden lo esperado. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers = "mdpi")
public class DrawablesTest {

    private static final List<String> PRODUCT_DRAWABLES = Arrays.asList(
            "img_prod_acetaminofen",
            "img_prod_amoxicilina",
            "img_prod_protector_solar",
            "img_prod_vitamina_c",
            "img_prod_ibuprofeno",
            "img_prod_loratadina",
            "img_prod_losartan",
            "img_prod_omeprazol",
            "img_prod_suero_oral",
            "img_prod_jarabe_tos",
            "img_prod_crema_dental",
            "img_prod_champu",
            "img_prod_gel_antibacterial",
            "img_prod_panales",
            "img_prod_crema_antipanalitis",
            "img_prod_formula_infantil",
            "img_prod_multivitaminico"
    );

    private static final List<String> AVATAR_DRAWABLES = Arrays.asList(
            "img_avatar_1",
            "img_avatar_2",
            "img_avatar_3",
            "img_avatar_4"
    );

    private static final List<String> PRESCRIPTION_DEMO_DRAWABLES = Arrays.asList(
            "img_rx_demo_1",
            "img_rx_demo_2"
    );

    private static final List<String> LAUNCHER_DRAWABLES = Arrays.asList(
            "ic_launcher_background",
            "ic_launcher_foreground",
            "ic_launcher_monochrome"
    );

    private static final List<String> UI_ICON_DRAWABLES = Arrays.asList(
            "ic_nav_catalog",
            "ic_nav_prescriptions",
            "ic_nav_cart",
            "ic_nav_orders",
            "ic_nav_profile",
            "ic_search",
            "ic_location",
            "ic_add",
            "ic_remove",
            "ic_arrow_back",
            "ic_chevron_right",
            "ic_expand_more",
            "ic_camera",
            "ic_image",
            "ic_check",
            "ic_shield",
            "ic_phone",
            "ic_star",
            "ic_info",
            "ic_coupon",
            "ic_cash",
            "ic_card_terminal",
            "ic_clock",
            "ic_motorcycle",
            "ic_bicycle",
            "ic_logout",
            "ic_dark_mode",
            "ic_delete",
            "ic_close",
            "ic_file",
            "ic_bag"
    );

    private Context themedContext;
    private Resources resources;
    private String packageName;

    @Before
    public void setUp() {
        Context appContext = ApplicationProvider.getApplicationContext();
        themedContext = new ContextThemeWrapper(appContext, R.style.Theme_Boticaria);
        resources = themedContext.getResources();
        packageName = themedContext.getPackageName();
    }

    @Test
    public void productIllustrationsExistAndMeasure96Dp() {
        assertEquals(17, PRODUCT_DRAWABLES.size());
        for (String name : PRODUCT_DRAWABLES) {
            assertDrawableSize(name, 96, 96);
        }
    }

    @Test
    public void driverAvatarsExistAndMeasure48Dp() {
        assertEquals(4, AVATAR_DRAWABLES.size());
        for (String name : AVATAR_DRAWABLES) {
            assertDrawableSize(name, 48, 48);
        }
    }

    @Test
    public void prescriptionDemosExistAndMeasure120By160Dp() {
        assertEquals(2, PRESCRIPTION_DEMO_DRAWABLES.size());
        for (String name : PRESCRIPTION_DEMO_DRAWABLES) {
            assertDrawableSize(name, 120, 160);
        }
    }

    @Test
    public void brandLogoAndLauncherLayersExistAndInflate() {
        assertDrawableSize("ic_logo", 48, 48);
        for (String name : LAUNCHER_DRAWABLES) {
            assertDrawableSize(name, 108, 108);
        }
        assertResourceInflates("ic_launcher", "mipmap");
        assertResourceInflates("ic_launcher_round", "mipmap");
    }

    @Test
    public void uiIconsExistInflateAndMeasure24Dp() {
        assertEquals(31, UI_ICON_DRAWABLES.size());
        for (String name : UI_ICON_DRAWABLES) {
            assertDrawableSize(name, 24, 24);
        }
        assertTrue(loadDrawable("ic_arrow_back", "drawable").isAutoMirrored());
        assertTrue(loadDrawable("ic_chevron_right", "drawable").isAutoMirrored());
    }

    private void assertDrawableSize(String name, int expectedWidthDp, int expectedHeightDp) {
        Drawable drawable = loadDrawable(name, "drawable");
        assertEquals("Ancho inesperado para " + name, expectedWidthDp, drawable.getIntrinsicWidth());
        assertEquals("Alto inesperado para " + name, expectedHeightDp, drawable.getIntrinsicHeight());
    }

    private void assertResourceInflates(String name, String defType) {
        loadDrawable(name, defType);
    }

    private Drawable loadDrawable(String name, String defType) {
        int id = resources.getIdentifier(name, defType, packageName);
        assertNotEquals("No se encontró el recurso " + defType + "/" + name, 0, id);
        Drawable drawable = ContextCompat.getDrawable(themedContext, id);
        assertNotNull("No se pudo inflar el recurso " + defType + "/" + name, drawable);
        return drawable;
    }
}
