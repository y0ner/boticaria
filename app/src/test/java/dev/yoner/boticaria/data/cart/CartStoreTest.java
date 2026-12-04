package dev.yoner.boticaria.data.cart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

/** Pruebas unitarias de {@link CartStore}. */
public class CartStoreTest {

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private CartStore cart;
    private Product acetaminophen;
    private Product amoxicillin;

    @Before
    public void setUp() {
        cart = new CartStore();
        acetaminophen = product(1L, "Acetaminofén 500 mg", 3200L, false);
        amoxicillin = product(2L, "Amoxicilina 500 mg", 12900L, true);
    }

    @Test
    public void agregarMismoProductoSumaCantidadesYConservaElOrden() {
        cart.add(acetaminophen, 1);
        cart.add(amoxicillin, 2);
        cart.add(acetaminophen, 3);

        List<CartLine> lines = LiveDataTestUtil.getOrAwaitValue(cart.lines());
        assertEquals(2, lines.size());
        assertEquals(1L, lines.get(0).productId());
        assertEquals(4, lines.get(0).quantity());
        assertEquals(2L, lines.get(1).productId());
        assertEquals(2, lines.get(1).quantity());
        assertEquals(Integer.valueOf(6), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));
    }

    @Test
    public void incrementDecrementRemoveYClearActualizanLineasYUnidades() {
        cart.add(acetaminophen, 1);
        cart.add(amoxicillin, 2);

        cart.increment(1L);
        assertEquals(2, cart.snapshot().get(0).quantity());
        assertEquals(Integer.valueOf(4), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));

        cart.decrement(1L);
        assertEquals(1, cart.snapshot().get(0).quantity());
        assertEquals(Integer.valueOf(3), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));

        // Al decrementar desde 1 se retira la línea del producto.
        cart.decrement(1L);
        List<CartLine> afterDecrement = LiveDataTestUtil.getOrAwaitValue(cart.lines());
        assertEquals(1, afterDecrement.size());
        assertEquals(2L, afterDecrement.get(0).productId());
        assertEquals(Integer.valueOf(2), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));

        cart.remove(2L);
        assertTrue(LiveDataTestUtil.getOrAwaitValue(cart.lines()).isEmpty());
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));

        cart.add(acetaminophen, 2);
        cart.add(amoxicillin, 1);
        assertEquals(Integer.valueOf(3), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));

        cart.clear();
        assertTrue(LiveDataTestUtil.getOrAwaitValue(cart.lines()).isEmpty());
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));
    }

    @Test
    public void linesNoSePuedeModificarDesdeAfuera() {
        cart.add(acetaminophen, 1);
        List<CartLine> observed = LiveDataTestUtil.getOrAwaitValue(cart.lines());
        List<CartLine> snap = cart.snapshot();

        assertThrows(UnsupportedOperationException.class, observed::clear);
        assertThrows(UnsupportedOperationException.class, () -> observed.remove(0));
        assertThrows(UnsupportedOperationException.class, snap::clear);
    }

    private static Product product(long id, String name, long price, boolean requiresPrescription) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setPresentation("Caja");
        p.setDescription("Producto de prueba.");
        p.setPrice(price);
        p.setCategory(Product.CATEGORY_MEDICINES);
        p.setImageName("img_prod_acetaminofen");
        p.setRequiresPrescription(requiresPrescription);
        return p;
    }
}
