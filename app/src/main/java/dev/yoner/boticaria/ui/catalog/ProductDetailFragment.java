package dev.yoner.boticaria.ui.catalog;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.databinding.FragmentProductDetailBinding;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.ui.MainNavigator;
import dev.yoner.boticaria.ui.common.Images;

/** Pantalla de detalle de un producto con selector de cantidad y agregado al carrito. */
public final class ProductDetailFragment extends Fragment {

    private static final String ARG_PRODUCT_ID = "product_id";

    private FragmentProductDetailBinding binding;
    private ProductDetailViewModel viewModel;

    /** Crea una instancia del detalle para el identificador de producto indicado. */
    @NonNull
    public static ProductDetailFragment newInstance(long productId) {
        ProductDetailFragment fragment = new ProductDetailFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_PRODUCT_ID, productId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProductDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ViewCompat.setAccessibilityHeading(binding.txtProductName, true);

        viewModel = new ViewModelProvider(this).get(ProductDetailViewModel.class);
        Bundle args = getArguments();
        long productId = args != null ? args.getLong(ARG_PRODUCT_ID, -1L) : -1L;
        viewModel.load(productId);

        setupActions();
        observeViewModel();
    }

    private void setupActions() {
        View.OnClickListener backAction = v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed();
        binding.btnBack.setOnClickListener(backAction);
        binding.btnNotFoundBack.setOnClickListener(backAction);
        binding.btnDecrease.setOnClickListener(v -> viewModel.decrement());
        binding.btnIncrease.setOnClickListener(v -> viewModel.increment());
        binding.btnAdd.setOnClickListener(v -> viewModel.add());
    }

    private void observeViewModel() {
        viewModel.product().observe(getViewLifecycleOwner(), this::renderProduct);
        viewModel.quantity().observe(getViewLifecycleOwner(), this::renderQuantity);
        viewModel.total().observe(getViewLifecycleOwner(), this::renderTotal);
        viewModel.addedToCartEvent().observe(getViewLifecycleOwner(), event -> {
            ProductDetailViewModel.AddedToCart added = event == null ? null : event.consume();
            if (added != null) {
                showAddedSnackbar(added);
            }
        });
    }

    private void renderProduct(@Nullable Product product) {
        if (binding == null) {
            return;
        }
        if (product == null) {
            binding.scrollDetail.setVisibility(View.GONE);
            binding.bottomBar.setVisibility(View.GONE);
            binding.notFoundContainer.setVisibility(View.VISIBLE);
            return;
        }

        binding.notFoundContainer.setVisibility(View.GONE);
        binding.scrollDetail.setVisibility(View.VISIBLE);
        binding.bottomBar.setVisibility(View.VISIBLE);

        Context context = requireContext();
        int imageRes = Images.drawableId(context, product.getImageName());
        binding.imgProduct.setImageResource(imageRes != 0 ? imageRes : R.drawable.ic_medicine);

        int categoryRes = CategoryLabels.labelRes(product.getCategory());
        binding.txtCategory.setText(categoryRes);
        binding.txtCategoryValue.setText(categoryRes);

        binding.txtProductName.setText(product.getName() == null ? "" : product.getName());
        String presentation = product.getPresentation() == null ? "" : product.getPresentation();
        binding.txtPresentation.setText(presentation);
        binding.txtPresentationValue.setText(presentation);

        binding.txtPrice.setText(Money.format(product.getPrice()));
        binding.txtDescription.setText(
                product.getDescription() == null ? "" : product.getDescription()
        );

        String activeIngredient = product.getActiveIngredient();
        boolean hasActive = activeIngredient != null && !activeIngredient.trim().isEmpty();
        binding.rowActiveIngredient.setVisibility(hasActive ? View.VISIBLE : View.GONE);
        binding.dividerActiveIngredient.setVisibility(hasActive ? View.VISIBLE : View.GONE);
        if (hasActive) {
            binding.txtActiveIngredientValue.setText(activeIngredient.trim());
        }

        renderPrescriptionState(product.isRequiresPrescription());
    }

    private void renderPrescriptionState(boolean requiresPrescription) {
        if (requiresPrescription) {
            binding.badgeRxStatus.setBackgroundResource(R.drawable.bg_badge_rx);
            binding.badgeRxStatus.setText(R.string.detail_badge_rx);
            binding.badgeRxStatus.setTextColor(MaterialColors.getColor(
                    binding.badgeRxStatus,
                    com.google.android.material.R.attr.colorOnPrimaryContainer
            ));
            ProductAdapter.applyBadgeIcon(
                    binding.badgeRxStatus,
                    R.drawable.ic_file,
                    com.google.android.material.R.attr.colorOnPrimaryContainer
            );
            binding.noticeRx.setVisibility(View.VISIBLE);
        } else {
            binding.badgeRxStatus.setBackgroundResource(R.drawable.bg_badge_success);
            binding.badgeRxStatus.setText(R.string.detail_badge_otc);
            binding.badgeRxStatus.setTextColor(MaterialColors.getColor(
                    binding.badgeRxStatus,
                    R.attr.colorSuccess
            ));
            ProductAdapter.applyBadgeIcon(
                    binding.badgeRxStatus,
                    R.drawable.ic_check,
                    R.attr.colorSuccess
            );
            binding.noticeRx.setVisibility(View.GONE);
        }
    }

    private void renderQuantity(@Nullable Integer quantity) {
        if (binding == null) {
            return;
        }
        int qty = quantity == null ? ProductDetailViewModel.MIN_QUANTITY : quantity;
        binding.txtQuantity.setText(String.valueOf(qty));
        binding.btnDecrease.setEnabled(qty > ProductDetailViewModel.MIN_QUANTITY);
        binding.btnIncrease.setEnabled(qty < ProductDetailViewModel.MAX_QUANTITY);
    }

    private void renderTotal(@Nullable Long total) {
        if (binding == null) {
            return;
        }
        long amount = total == null ? 0L : total;
        binding.btnAdd.setText(getString(R.string.detail_add_button, Money.format(amount)));
    }

    private void showAddedSnackbar(@NonNull ProductDetailViewModel.AddedToCart added) {
        if (binding == null) {
            return;
        }
        String message = getResources().getQuantityString(
                R.plurals.detail_added_to_cart,
                added.quantity(),
                added.quantity(),
                added.productName()
        );
        Snackbar snackbar = Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT);
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNav != null) {
            snackbar.setAnchorView(bottomNav);
        }
        snackbar.setAction(R.string.catalog_view_cart, v -> {
            if (getActivity() instanceof MainNavigator) {
                ((MainNavigator) requireActivity()).showTab(R.id.navigation_cart);
            }
        });
        snackbar.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
