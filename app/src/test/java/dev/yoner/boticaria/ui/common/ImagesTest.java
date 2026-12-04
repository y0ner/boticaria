package dev.yoner.boticaria.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import dev.yoner.boticaria.R;

/** Pruebas unitarias de {@link Images} con recursos reales de Android en Robolectric. */
@RunWith(RobolectricTestRunner.class)
public class ImagesTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    @Test
    public void drawableIdResuelveNombreDirectoYConPrefijo() {
        int productId = Images.drawableId(context, "img_prod_acetaminofen");
        int rxId = Images.drawableId(context, "drawable:img_rx_demo_1");

        assertNotEquals(0, productId);
        assertEquals(R.drawable.img_prod_acetaminofen, productId);

        assertNotEquals(0, rxId);
        assertEquals(R.drawable.img_rx_demo_1, rxId);
    }

    @Test
    public void drawableIdDevuelveCeroParaRutasNulosVaciosEInexistentes() {
        assertEquals(0, Images.drawableId(context, "/data/user/0/x.jpg"));
        assertEquals(0, Images.drawableId(context, null));
        assertEquals(0, Images.drawableId(context, ""));
        assertEquals(0, Images.drawableId(context, "   "));
        assertEquals(0, Images.drawableId(context, "no_existe"));
        assertEquals(0, Images.drawableId(context, "drawable:"));
        assertEquals(0, Images.drawableId(context, "drawable:no_existe"));
        assertEquals(0, Images.drawableId(null, "img_prod_acetaminofen"));
    }
}
