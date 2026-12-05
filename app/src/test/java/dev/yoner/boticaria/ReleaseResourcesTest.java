package dev.yoner.boticaria;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Arrays;
import java.util.List;

import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.ui.common.Images;

/**
 * Verifica que las ilustraciones resueltas por nombre para la semilla existan en recursos
 * y no queden omitidas al activar la reducción de recursos en release.
 */
@RunWith(RobolectricTestRunner.class)
public class ReleaseResourcesTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    @Test
    public void seedProductsResolveDrawableIds() {
        List<Product> products = SeedData.products();
        assertFalse(products.isEmpty());
        for (Product product : products) {
            assertNotEquals(
                    "Falta el recurso drawable del producto " + product.getImageName(),
                    0,
                    Images.drawableId(context, product.getImageName())
            );
        }
    }

    @Test
    public void seedDriversResolveAvatarIds() {
        List<DeliveryDriver> drivers = SeedData.drivers();
        assertFalse(drivers.isEmpty());
        for (DeliveryDriver driver : drivers) {
            assertNotEquals(
                    "Falta el recurso drawable del domiciliario " + driver.getAvatarName(),
                    0,
                    Images.drawableId(context, driver.getAvatarName())
            );
        }
    }

    @Test
    public void demoPrescriptionsResolveDrawableIds() {
        for (String name : Arrays.asList(
                "img_rx_demo_1",
                "img_rx_demo_2",
                "drawable:img_rx_demo_1",
                "drawable:img_rx_demo_2"
        )) {
            assertNotEquals(
                    "Falta el recurso drawable de fórmula demo " + name,
                    0,
                    Images.drawableId(context, name)
            );
        }
    }
}
