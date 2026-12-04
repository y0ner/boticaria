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
import dev.yoner.boticaria.testutil.LiveDataTestUtil;
import dev.yoner.boticaria.ui.common.Event;

/** Pruebas unitarias de {@link CatalogViewModel} con base Room en memoria y semilla real. */
@RunWith(RobolectricTestRunner.class)
public class CatalogViewModelTest {

    private static final long NOW = 1_700_000_000_000L;

    @Rule
    public final InstantTaskExecutorRule instantRule = new InstantTaskExecutorRule();

    private BoticariaDatabase db;
    private BoticariaRepository repository;
    private CartStore cart;
    private CatalogViewModel viewModel;

    @Before
    public void setUp() {
        Application app = ApplicationProvider.getApplicationContext();
        app.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        db = BoticariaDatabase.inMemory(app);
        PasswordHasher hasher = new PasswordHasher(1000);
        SeedData.populate(db, hasher, NOW);
        SessionStore session = new SessionStore(app);
        repository = new BoticariaRepository(db, session, hasher, Runnable::run, Runnable::run, () -> NOW);
        repository.loginDemo(null);
        cart = new CartStore();
        viewModel = new CatalogViewModel(app, repository, cart);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void sinFiltrosDevuelveDiecisieteProductos() {
        List<Product> products = LiveDataTestUtil.getOrAwaitValue(viewModel.products());
        assertNotNull(products);
        assertEquals(17, products.size());
    }

    @Test
    public void filtraPorCadaCategoriaDeLaSemilla() {
        viewModel.setCategory(Product.CATEGORY_MEDICINES);
        assertEquals(8, LiveDataTestUtil.getOrAwaitValue(viewModel.products()).size());

        viewModel.setCategory(Product.CATEGORY_PERSONAL_CARE);
        assertEquals(4, LiveDataTestUtil.getOrAwaitValue(viewModel.products()).size());

        viewModel.setCategory(Product.CATEGORY_BABY);
        assertEquals(3, LiveDataTestUtil.getOrAwaitValue(viewModel.products()).size());

        viewModel.setCategory(Product.CATEGORY_WELLNESS);
        assertEquals(2, LiveDataTestUtil.getOrAwaitValue(viewModel.products()).size());

        viewModel.setCategory(CatalogViewModel.CATEGORY_ALL);
        assertEquals(17, LiveDataTestUtil.getOrAwaitValue(viewModel.products()).size());
    }

    @Test
    public void busquedaSinTildeEncuentraAcetaminofen() {
        viewModel.setSearchQuery("acetaminofen");
        List<Product> results = LiveDataTestUtil.getOrAwaitValue(viewModel.products());
        assertEquals(1, results.size());
        assertEquals("Acetaminofén 500 mg", results.get(0).getName());
    }

    @Test
    public void busquedaPorPrincipioActivoToleraValoresNulos() {
        viewModel.setSearchQuery("acido ascorbico");
        List<Product> results = LiveDataTestUtil.getOrAwaitValue(viewModel.products());
        assertEquals(1, results.size());
        assertEquals("Vitamina C 1 g efervescente", results.get(0).getName());
    }

    @Test
    public void busquedaCremaDevuelveDosProductos() {
        viewModel.setSearchQuery("crema");
        List<Product> results = LiveDataTestUtil.getOrAwaitValue(viewModel.products());
        assertEquals(2, results.size());
    }

    @Test
    public void combinaCategoriaBebesYBusquedaCrema() {
        viewModel.setCategory(Product.CATEGORY_BABY);
        viewModel.setSearchQuery("crema");
        List<Product> results = LiveDataTestUtil.getOrAwaitValue(viewModel.products());
        assertEquals(1, results.size());
        assertEquals("Crema antipañalitis", results.get(0).getName());

        viewModel.clearFilters();
        assertEquals(17, LiveDataTestUtil.getOrAwaitValue(viewModel.products()).size());
    }

    @Test
    public void busquedaSinResultadosDevuelveListaVacia() {
        viewModel.setSearchQuery("producto_inexistente_xyz");
        List<Product> results = LiveDataTestUtil.getOrAwaitValue(viewModel.products());
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    public void exponeDireccionDeAna() {
        String address = LiveDataTestUtil.getOrAwaitValue(viewModel.deliveryAddress());
        assertEquals("Cra. 15 # 22-40, apto 302", address);
    }

    @Test
    public void addToCartSumaUnaUnidadYEmiteEvento() {
        Product acetaminophen = LiveDataTestUtil.getOrAwaitValue(viewModel.products()).get(0);
        viewModel.addToCart(acetaminophen);

        assertEquals(Integer.valueOf(1), LiveDataTestUtil.getOrAwaitValue(cart.unitCount()));
        Event<String> event = LiveDataTestUtil.getOrAwaitValue(viewModel.addedToCartEvent());
        assertNotNull(event);
        assertEquals(acetaminophen.getName(), event.consume());
        assertNull(event.consume());
    }
}
