package dev.yoner.boticaria;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.ActivityMainBinding;
import dev.yoner.boticaria.ui.auth.AuthActivity;
import dev.yoner.boticaria.ui.cart.CartFragment;
import dev.yoner.boticaria.ui.catalog.CatalogFragment;
import dev.yoner.boticaria.ui.orders.OrdersFragment;
import dev.yoner.boticaria.ui.prescription.PrescriptionFragment;
import dev.yoner.boticaria.ui.profile.ProfileFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private BoticariaViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 1. Verificar sesión persistente en el repositorio local
        if (!BoticariaApp.from(this).repository().hasSession()) {
            redirectToAuth();
            return;
        }

        viewModel = new ViewModelProvider(this).get(BoticariaViewModel.class);

        // 2. Configurar navegación por pestañas
        setupNavigation();
    }

    private void setupNavigation() {
        // Cargar por defecto el fragmento de Catálogo
        loadFragment(new CatalogFragment());

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment fragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.navigation_catalog) {
                fragment = new CatalogFragment();
            } else if (itemId == R.id.navigation_prescription) {
                fragment = new PrescriptionFragment();
            } else if (itemId == R.id.navigation_cart) {
                fragment = new CartFragment();
            } else if (itemId == R.id.navigation_orders) {
                fragment = new OrdersFragment();
            } else if (itemId == R.id.navigation_profile) {
                fragment = new ProfileFragment();
            }

            return loadFragment(fragment);
        });
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            FragmentManager fm = getSupportFragmentManager();
            FragmentTransaction ft = fm.beginTransaction();
            ft.replace(R.id.fragmentContainer, fragment);
            ft.commit();
            return true;
        }
        return false;
    }

    private void redirectToAuth() {
        Intent intent = new Intent(MainActivity.this, AuthActivity.class);
        startActivity(intent);
        finish();
    }
}