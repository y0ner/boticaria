package dev.yoner.boticaria.ui.catalog;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.FragmentCatalogBinding;

public class CatalogFragment extends Fragment {

    private FragmentCatalogBinding binding;
    private BoticariaViewModel viewModel;
    private ProductAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCatalogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Instanciar el ViewModel compartido
        viewModel = new ViewModelProvider(requireActivity()).get(BoticariaViewModel.class);

        setupRecyclerView();
        setupSearch();
        setupCategoryChips();
        observeViewModel();
    }

    private void setupRecyclerView() {
        adapter = new ProductAdapter(product -> {
            viewModel.addToCart(product);
            Toast.makeText(getContext(), product.getName() + " agregado al carrito", Toast.LENGTH_SHORT).show();
        });

        binding.rvProducts.setLayoutManager(new GridLayoutManager(getContext(), 2));
        binding.rvProducts.setAdapter(adapter);
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setSearchQuery(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategoryChips() {
        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                viewModel.setCategoryFilter(BoticariaViewModel.CATEGORY_ALL);
                return;
            }

            int id = checkedIds.get(0);
            if (id == R.id.chipAll) {
                viewModel.setCategoryFilter(BoticariaViewModel.CATEGORY_ALL);
            } else if (id == R.id.chipMedicamentos) {
                viewModel.setCategoryFilter(Product.CATEGORY_MEDICINES);
            } else if (id == R.id.chipPersonal) {
                viewModel.setCategoryFilter(Product.CATEGORY_PERSONAL_CARE);
            } else if (id == R.id.chipBaby) {
                viewModel.setCategoryFilter(Product.CATEGORY_BABY);
            } else if (id == R.id.chipBienestar) {
                viewModel.setCategoryFilter(Product.CATEGORY_WELLNESS);
            }
        });
    }

    private void observeViewModel() {
        viewModel.getProducts().observe(getViewLifecycleOwner(), products -> {
            if (products != null) {
                adapter.setProducts(products);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
