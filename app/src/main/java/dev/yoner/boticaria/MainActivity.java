package dev.yoner.boticaria;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.color.MaterialColors;

import dev.yoner.boticaria.databinding.ActivityMainBinding;
import dev.yoner.boticaria.ui.MainNavigator;
import dev.yoner.boticaria.ui.auth.AuthActivity;
import dev.yoner.boticaria.ui.cart.CartFragment;
import dev.yoner.boticaria.ui.catalog.CatalogFragment;
import dev.yoner.boticaria.ui.catalog.ProductDetailFragment;
import dev.yoner.boticaria.ui.orders.OrdersFragment;
import dev.yoner.boticaria.ui.prescription.PrescriptionFragment;
import dev.yoner.boticaria.ui.profile.ProfileFragment;

/** Actividad principal con las 5 pestañas inferiores, borde a borde y navegación centralizada. */
public class MainActivity extends AppCompatActivity implements MainNavigator {

    private ActivityMainBinding binding;
    private OnBackPressedCallback backPressedCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        if (!BoticariaApp.from(this).repository().hasSession()) {
            redirectToAuth();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupSystemBars();
        setupWindowInsets();
        setupNavigation(savedInstanceState);
        setupBackNavigation();
        observeCartBadge();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null) {
            updateBackCallback(binding.bottomNavigation.getSelectedItemId());
        }
    }

    @Override
    public void showTab(@IdRes int tabId) {
        if (binding != null) {
            binding.bottomNavigation.setSelectedItemId(tabId);
        }
    }

    @Override
    public void showProductDetail(long productId) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) {
            return;
        }
        fm.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(productId))
                .addToBackStack(null)
                .commit();
    }

    private void setupSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(!isDarkTheme());
        }
    }

    private void setupWindowInsets() {
        int scrimColorAttr = isDarkTheme()
                ? android.R.attr.colorBackground
                : androidx.appcompat.R.attr.colorPrimary;
        int scrimColor = MaterialColors.getColor(binding.statusBarScrim, scrimColorAttr);
        binding.statusBarScrim.setBackgroundColor(scrimColor);

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());

            ViewGroup.LayoutParams scrimParams = binding.statusBarScrim.getLayoutParams();
            if (scrimParams.height != systemBars.top) {
                scrimParams.height = systemBars.top;
                binding.statusBarScrim.setLayoutParams(scrimParams);
            }

            binding.bottomNavigation.setPadding(
                    systemBars.left,
                    0,
                    systemBars.right,
                    navBars.bottom
            );

            int bottomBarHeight = binding.bottomNavigation.getHeight();
            int containerBottom = Math.max(0, ime.bottom - bottomBarHeight);
            binding.fragmentContainer.setPadding(
                    systemBars.left,
                    0,
                    systemBars.right,
                    containerBottom
            );

            if (ime.bottom > 0 && bottomBarHeight == 0) {
                binding.bottomNavigation.post(() -> ViewCompat.requestApplyInsets(binding.main));
            }

            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void setupNavigation(Bundle savedInstanceState) {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment fragment = fragmentForTab(item.getItemId());
            if (fragment == null) {
                return false;
            }
            replaceRootFragment(fragment);
            updateBackCallback(item.getItemId());
            return true;
        });

        binding.bottomNavigation.setOnItemReselectedListener(item -> {
            clearBackStack();
            updateBackCallback(item.getItemId());
        });

        if (savedInstanceState == null) {
            replaceRootFragment(new CatalogFragment());
        }
    }

    private void setupBackNavigation() {
        FragmentManager fm = getSupportFragmentManager();
        backPressedCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (fm.getBackStackEntryCount() > 0) {
                    if (!fm.isStateSaved()) {
                        fm.popBackStack();
                    }
                    return;
                }
                if (binding.bottomNavigation.getSelectedItemId() != R.id.navigation_catalog) {
                    showTab(R.id.navigation_catalog);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backPressedCallback);
        fm.addOnBackStackChangedListener(() -> {
            if (binding != null) {
                updateBackCallback(binding.bottomNavigation.getSelectedItemId());
            }
        });
        updateBackCallback(binding.bottomNavigation.getSelectedItemId());
    }

    private void observeCartBadge() {
        BoticariaApp.from(this).cart().unitCount().observe(this, count -> {
            int units = count == null ? 0 : count;
            if (units <= 0) {
                binding.bottomNavigation.removeBadge(R.id.navigation_cart);
                return;
            }
            BadgeDrawable badge = binding.bottomNavigation.getOrCreateBadge(R.id.navigation_cart);
            badge.setBackgroundColor(MaterialColors.getColor(
                    binding.bottomNavigation, androidx.appcompat.R.attr.colorPrimary));
            badge.setBadgeTextColor(MaterialColors.getColor(
                    binding.bottomNavigation, com.google.android.material.R.attr.colorOnPrimary));
            badge.setContentDescriptionQuantityStringsResource(R.plurals.cart_badge_description);
            badge.setNumber(units);
            badge.setVisible(true);
        });
    }

    private Fragment fragmentForTab(@IdRes int itemId) {
        if (itemId == R.id.navigation_catalog) {
            return new CatalogFragment();
        }
        if (itemId == R.id.navigation_prescriptions) {
            return new PrescriptionFragment();
        }
        if (itemId == R.id.navigation_cart) {
            return new CartFragment();
        }
        if (itemId == R.id.navigation_orders) {
            return new OrdersFragment();
        }
        if (itemId == R.id.navigation_profile) {
            return new ProfileFragment();
        }
        return null;
    }

    private void replaceRootFragment(Fragment fragment) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) {
            return;
        }
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void clearBackStack() {
        FragmentManager fm = getSupportFragmentManager();
        if (!fm.isStateSaved()) {
            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
    }

    private void updateBackCallback(@IdRes int selectedTabId) {
        if (backPressedCallback == null) {
            return;
        }
        boolean hasBackStack = getSupportFragmentManager().getBackStackEntryCount() > 0;
        boolean notOnCatalog = selectedTabId != R.id.navigation_catalog;
        backPressedCallback.setEnabled(hasBackStack || notOnCatalog);
    }

    private boolean isDarkTheme() {
        int nightModeFlags = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private void redirectToAuth() {
        startActivity(new Intent(MainActivity.this, AuthActivity.class));
        finish();
    }
}
