package dev.yoner.boticaria;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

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
    private final android.os.Handler bannerHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean isFirstTime = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(BoticariaViewModel.class);

        // 1. Verificar Sesión de Usuario
        if (viewModel.getCurrentUser().getValue() == null) {
            redirectToAuth();
            return;
        }

        // 2. Configurar Navegación por Pestañas
        setupNavigation();

        // 3. Monitorear e Integrar Banner de Conexión
        setupConnectionBanner();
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

    private void setupConnectionBanner() {
        // Observar estado de conexión real/simulado
        viewModel.getNetworkStatus().observe(this, isOnline -> {
            bannerHandler.removeCallbacksAndMessages(null); // Cancelar cualquier ocultamiento programado previo
            binding.connectionBannerCard.animate().cancel(); // Detener animaciones en curso para evitar conflictos de visibilidad

            if (isOnline != null && isOnline) {
                // ─── MODO EN LÍNEA ───
                // Configurar banner de reconexión (verde)
                binding.connectionBannerCard.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
                binding.connectionIndicatorDot.setBackgroundResource(R.drawable.bg_badge_online);
                binding.connectionIndicatorDot.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50")));
                binding.connectionIndicatorDot.clearAnimation();
                binding.connectionStatusText.setText("Conexión Restaurada • Sincronización Activa");
                binding.connectionStatusText.setTextColor(Color.parseColor("#2E7D32"));
                binding.syncProgressBar.setVisibility(View.GONE);

                if (isFirstTime) {
                    // Primera vez en línea: ocultar sin mostrar
                    isFirstTime = false;
                    binding.connectionBannerCard.setVisibility(View.GONE);
                } else {
                    // Venía de offline: mostrar banner verde 3 segundos y desvanecer
                    binding.connectionBannerCard.setVisibility(View.VISIBLE);
                    binding.connectionBannerCard.setAlpha(1.0f);
                    bannerHandler.postDelayed(() -> {
                        binding.connectionBannerCard.animate()
                            .alpha(0f)
                            .setDuration(500)
                            .withEndAction(() -> binding.connectionBannerCard.setVisibility(View.GONE))
                            .start();
                    }, 3000);
                }
            } else {
                // ─── MODO SIN CONEXIÓN ───
                isFirstTime = false;

                // Mostrar banner de desconexión (rojo) y auto-ocultar en 4 segundos
                binding.connectionBannerCard.setVisibility(View.VISIBLE);
                binding.connectionBannerCard.setAlpha(1.0f);
                binding.connectionBannerCard.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
                binding.connectionIndicatorDot.setBackgroundResource(R.drawable.bg_badge_offline);
                binding.connectionIndicatorDot.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#F44336")));
                binding.connectionStatusText.setText("Sin Conexión • Guardando Localmente");
                binding.connectionStatusText.setTextColor(Color.parseColor("#C62828"));
                binding.syncProgressBar.setVisibility(View.VISIBLE);
                binding.syncProgressBar.setIndeterminateTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#C62828")));

                // Pulso animado en el indicador rojo
                android.view.animation.AlphaAnimation pulse = new android.view.animation.AlphaAnimation(0.3f, 1.0f);
                pulse.setDuration(900);
                pulse.setRepeatMode(android.view.animation.Animation.REVERSE);
                pulse.setRepeatCount(android.view.animation.Animation.INFINITE);
                binding.connectionIndicatorDot.startAnimation(pulse);

                // Auto-ocultar el banner offline en 4 segundos (igual que el online)
                bannerHandler.postDelayed(() -> {
                    binding.connectionBannerCard.animate()
                        .alpha(0f)
                        .setDuration(500)
                        .withEndAction(() -> binding.connectionBannerCard.setVisibility(View.GONE))
                        .start();
                }, 4000);
            }
        });
    }

    private void redirectToAuth() {
        Intent intent = new Intent(MainActivity.this, AuthActivity.class);
        startActivity(intent);
        finish();
    }
}