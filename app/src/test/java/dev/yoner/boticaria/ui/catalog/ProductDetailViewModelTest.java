package dev.yoner.boticaria.ui.catalog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;

import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.local.BoticariaDatabase;
import dev.yoner.boticaria.data.local.SeedData;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.security.PasswordHasher;
import dev.yoner.boticaria.data.session.SessionStore;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.testutil.LiveDataTestUtil;
import dev.yoner.boticaria.ui.common.Event;

/** Pruebas unitarias de {@link ProductDetailViewModel} con base Room en memoria y semilla real. */
@RunWith(RobolectricTestRunner.class)
public class ProductDetailViewModelTest {

    private static final long NOW = 1_700_000_000_000L;
    private static final long AMOXICILINA_ID = 2L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private BoticariaDatabase db;
    private CartStore cart;
    private ProductDetailViewModel viewModel;

    @Before
    public void setUp() {
        Application app = ApplicationProvider.getApplicationContext();
        app.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(app);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        SessionStore session = new SessionStore(app);
        BoticariaRepository repository = new BoticariaRepository(
                db, session, hasher, Runnable::run, Runnable::run, () -> NOW
        );
        cart = new CartStore();
        viewModel = new ProductDetailViewModel(app, repository, cart);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void cargaAmoxicilinaConRequisitoDeFormula() {
        viewModel.load(AMOXICILINA_ID);

        Product product = LiveDataTestUtil.getOrAwaitValue(viewModel.product());
        assertNotNull(product);
        assertEquals(AMOXICILINA_ID, product.getId());
        assertEquals("Amoxicilina 500 mg", product.getName());
        assertTrue(product.isRequiresPrescription());
    }

    @Test
    public void loadSoloTieneEfectoLaPrimeraVez() {
        viewModel.load(AMOXICILINA_ID);
        viewModel.load(1L);

        Product product = LiveDataTestUtil.getOrAwaitValue(viewModel.product());
        assertNotNull(product);
        assertEquals(AMOXICILINA_ID, product.getId());
    }

    @Test
    public void cantidadSeMantieneEntreUnoYDiez() {
        assertEquals(Integer.valueOf(1), LiveDataTestUtil.getOrAwaitValue(viewModel.quantity()));

        viewModel.decrement();
        assertEquals(Integer.valueOf(1), LiveDataTestUtil.getOrAwaitValue(viewModel.quantity()));

        for (int i = 0; i < 15; i++) {
            viewModel.increment();
        }
        assertEquals(Integer.valueOf(10), LiveDataTestUtil.getOrAwaitValue(viewModel.quantity()));

        viewModel.decrement();
        assertEquals(Integer.valueOf(9), LiveDataTestUtil.getOrAwaitValue(viewModel.quantity()));
    }

    @Test
    public void totalConTresUnidadesDeAmoxicilinaEs38700() {
        viewModel.load(AMOXICILINA_ID);
        assertEquals(Long.valueOf(12_900L), LiveDataTestUtil.getOrAwaitValue(viewModel.total()));

        viewModel.increment();
        viewModel.increment();

        assertEquals(Integer.valueOf(3), LiveDataTestUtil.getOrAwaitValue(viewModel.quantity()));
        assertEquals(Long.valueOf(38_700L), LiveDataTestUtil.getOrAwaitValue(viewModel.total()));
    }

    @Test
    public void addDejaTresUnidadesEnElCarritoYEmiteEvento() {
        viewModel.load(AMOXICILINA_ID);
        assertNotNull(LiveDataTestUtil.getOrAwaitValue(viewModel.product()));

        viewModel.increment();
        viewModel.increment();
        viewModel.add();

        assertEquals(Integer.valueOf(3), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));
        List<CartLine> lines = cart.snapshot();
        assertEquals(1, lines.size());
        assertEquals(AMOXICILINA_ID, lines.get(0).productId());
        assertEquals(3, lines.get(0).quantity());

        Event<ProductDetailViewModel.AddedToCart> event =
                LiveDataTestUtil.getOrAwaitValue(viewModel.addedToCartEvent());
        assertNotNull(event);
        ProductDetailViewModel.AddedToCart payload = event.consume();
        assertNotNull(payload);
        assertEquals("Amoxicilina 500 mg", payload.productName());
        assertEquals(3, payload.quantity());
        assertNull(event.consume());
    }

    @Test
    public void productoInexistenteDevuelveNullYNoAgregaAlCarrito() {
        viewModel.load(999L);

        assertNull(LiveDataTestUtil.getOrAwaitValue(viewModel.product()));
        viewModel.add();
        assertEquals(Integer.valueOf(0), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));
    }
}
