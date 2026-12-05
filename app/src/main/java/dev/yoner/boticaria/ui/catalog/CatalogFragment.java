package dev.yoner.boticaria.ui.catalog;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.snackbar.Snackbar;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.databinding.FragmentCatalogBinding;
import dev.yoner.boticaria.ui.MainNavigator;

import java.util.List;

/** Pantalla principal de exploración, búsqueda y filtrado del catálogo de productos. */
public final class CatalogFragment extends Fragment {

    private static final int GRID_SPAN_COUNT = 2;

    private FragmentCatalogBinding binding;
    private CatalogViewModel viewModel;
    private ProductAdapter adapter;
    private boolean syncingSearch;
    private boolean syncingChip;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCatalogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CatalogViewModel.class);

        setupHeader();
        setupSearch();
        setupCategoryChips();
        setupRecyclerView();
        setupEmptyState();
        observeViewModel();
    }

    private void setupHeader() {
        binding.btnDeliveryAddress.setOnClickListener(v -> navigateToTab(R.id.navigation_profile));
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Sin acción previa al cambio.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // La actualización ocurre en afterTextChanged.
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (syncingSearch) {
                    return;
                }
                String query = s == null ? "" : s.toString();
                viewModel.setSearchQuery(query);
            }
        });

        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                binding.etSearch.clearFocus();
                return true;
            }
            return false;
        });

        binding.btnClearSearch.setOnClickListener(v -> {
            binding.etSearch.setText("");
            viewModel.setSearchQuery("");
        });
    }

    private void setupCategoryChips() {
        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (syncingChip || checkedIds.isEmpty()) {
                return;
            }
            viewModel.setCategory(categoryForChipId(checkedIds.get(0)));
        });
    }

    private void setupRecyclerView() {
        adapter = new ProductAdapter(new ProductAdapter.Listener() {
            @Override
            public void onProductClick(@NonNull Product product) {
                if (getActivity() instanceof MainNavigator) {
                    ((MainNavigator) requireActivity()).showProductDetail(product.getId());
                }
            }

            @Override
            public void onAddToCartClick(@NonNull Product product) {
                viewModel.addToCart(product);
            }
        });
        binding.rvProducts.setLayoutManager(new GridLayoutManager(requireContext(), GRID_SPAN_COUNT));
        binding.rvProducts.setAdapter(adapter);
    }

    private void setupEmptyState() {
        binding.btnClearFilters.setOnClickListener(v -> viewModel.clearFilters());
    }

    private void observeViewModel() {
        viewModel.deliveryAddress().observe(getViewLifecycleOwner(), this::renderAddress);
        viewModel.selectedCategory().observe(getViewLifecycleOwner(), this::syncSelectedChip);
        viewModel.searchQuery().observe(getViewLifecycleOwner(), this::syncSearchField);
        viewModel.products().observe(getViewLifecycleOwner(), this::renderProducts);
        viewModel.addedToCartEvent().observe(getViewLifecycleOwner(), event -> {
            String productName = event == null ? null : event.consume();
            if (productName != null) {
                showAddedSnackbar(productName);
            }
        });
    }

    private void renderAddress(@Nullable String address) {
        if (binding == null) {
            return;
        }
        String clean = address == null ? "" : address.trim();
        if (clean.isEmpty()) {
            binding.txtDeliveryAddress.setText(R.string.catalog_address_placeholder);
            binding.btnDeliveryAddress.setContentDescription(
                    getString(R.string.catalog_address_placeholder)
            );
        } else {
            binding.txtDeliveryAddress.setText(clean);
            binding.btnDeliveryAddress.setContentDescription(
                    getString(R.string.catalog_address_cd, clean)
            );
        }
    }

    private void syncSelectedChip(@Nullable String category) {
        if (binding == null) {
            return;
        }
        int targetChipId = chipIdForCategory(category);
        if (binding.chipGroupCategories.getCheckedChipId() != targetChipId) {
            syncingChip = true;
            binding.chipGroupCategories.check(targetChipId);
            syncingChip = false;
        }
    }

    private void syncSearchField(@Nullable String query) {
        if (binding == null) {
            return;
        }
        String target = query == null ? "" : query;
        Editable currentEditable = binding.etSearch.getText();
        String current = currentEditable == null ? "" : currentEditable.toString();
        if (!current.equals(target)) {
            syncingSearch = true;
            binding.etSearch.setText(target);
            binding.etSearch.setSelection(target.length());
            syncingSearch = false;
        }
        binding.btnClearSearch.setVisibility(target.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void renderProducts(@Nullable List<Product> products) {
        if (binding == null || products == null) {
            return;
        }
        adapter.submitList(products);
        boolean empty = products.isEmpty();
        binding.rvProducts.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            String query = viewModel.currentSearchQuery().trim();
            if (query.isEmpty()) {
                binding.txtEmptyMessage.setText(R.string.catalog_empty_category);
            } else {
                binding.txtEmptyMessage.setText(getString(R.string.catalog_empty_search, query));
            }
        }
    }

    private void showAddedSnackbar(@NonNull String productName) {
        if (binding == null) {
            return;
        }
        Snackbar snackbar = Snackbar.make(
                binding.getRoot(),
                getString(R.string.catalog_added_to_cart, productName),
                Snackbar.LENGTH_SHORT
        );
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNav != null) {
            snackbar.setAnchorView(bottomNav);
        }
        snackbar.setAction(R.string.catalog_view_cart, v -> navigateToTab(R.id.navigation_cart));
        snackbar.show();
    }

    private void navigateToTab(@IdRes int tabId) {
        if (getActivity() instanceof MainNavigator) {
            ((MainNavigator) requireActivity()).showTab(tabId);
        }
    }

    private void hideKeyboard() {
        if (binding == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.etSearch.getWindowToken(), 0);
        }
    }

    @IdRes
    private static int chipIdForCategory(@Nullable String category) {
        if (Product.CATEGORY_MEDICINES.equals(category)) {
            return R.id.chipMedicines;
        }
        if (Product.CATEGORY_PERSONAL_CARE.equals(category)) {
            return R.id.chipPersonalCare;
        }
        if (Product.CATEGORY_BABY.equals(category)) {
            return R.id.chipBaby;
        }
        if (Product.CATEGORY_WELLNESS.equals(category)) {
            return R.id.chipWellness;
        }
        return R.id.chipAll;
    }

    @NonNull
    private static String categoryForChipId(@IdRes int chipId) {
        if (chipId == R.id.chipMedicines) {
            return Product.CATEGORY_MEDICINES;
        }
        if (chipId == R.id.chipPersonalCare) {
            return Product.CATEGORY_PERSONAL_CARE;
        }
        if (chipId == R.id.chipBaby) {
            return Product.CATEGORY_BABY;
        }
        if (chipId == R.id.chipWellness) {
            return Product.CATEGORY_WELLNESS;
        }
        return CatalogViewModel.CATEGORY_ALL;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvProducts.setAdapter(null);
        binding = null;
    }
}
