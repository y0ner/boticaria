package dev.yoner.boticaria.ui.cart;

import android.content.Context;
import android.content.res.ColorStateList;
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
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.databinding.FragmentCartBinding;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.CartSummary;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.ui.MainNavigator;
import dev.yoner.boticaria.ui.common.Dates;

import java.util.Collections;
import java.util.List;

/** Pantalla de carrito y confirmación de pedido local con pago al recibir. */
public class CartFragment extends Fragment {

    private FragmentCartBinding binding;
    private CartViewModel viewModel;
    private CartLineAdapter cartLineAdapter;
    private DriverAdapter driverAdapter;

    private List<DeliveryDriver> cachedDrivers = Collections.emptyList();
    private DeliveryDriver cachedSelectedDriver;
    private List<Prescription> cachedAvailablePrescriptions = Collections.emptyList();
    private Prescription cachedSelectedPrescription;

    private boolean couponApplied = false;
    private boolean updatingCouponText = false;
    private boolean updatingPaymentToggle = false;
    private boolean updatingAddressText = false;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentCartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(CartViewModel.class);

        setupAccessibilityHeadings();
        setupLists();
        setupPrescriptionSelector();
        setupPaymentToggle();
        setupCouponInput();
        setupAddressInput();
        setupActions();
        observeViewModel();
    }

    private void setupAccessibilityHeadings() {
        ViewCompat.setAccessibilityHeading(binding.txtCartTitle, true);
        ViewCompat.setAccessibilityHeading(binding.txtDriversTitle, true);
        ViewCompat.setAccessibilityHeading(binding.txtPaymentTitle, true);
        ViewCompat.setAccessibilityHeading(binding.txtCouponTitle, true);
    }

    private void setupLists() {
        cartLineAdapter = new CartLineAdapter(new CartLineAdapter.OnCartLineActionListener() {
            @Override
            public void onIncrease(CartLine line) {
                viewModel.increment(line.productId());
            }

            @Override
            public void onDecrease(CartLine line) {
                viewModel.decrement(line.productId());
            }
        });
        binding.rvCartLines.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCartLines.setAdapter(cartLineAdapter);

        driverAdapter = new DriverAdapter(driver -> viewModel.selectDriver(driver.getId()));
        binding.rvDrivers.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvDrivers.setAdapter(driverAdapter);
    }

    private void setupPrescriptionSelector() {
        binding.rxDropdownInput.setOnItemClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < cachedAvailablePrescriptions.size()) {
                viewModel.selectPrescription(cachedAvailablePrescriptions.get(position).getId());
            }
        });

        binding.btnUploadPrescription.setOnClickListener(
                v -> navigateToTab(R.id.navigation_prescriptions));
    }

    private void setupPaymentToggle() {
        binding.paymentToggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || updatingPaymentToggle) {
                return;
            }
            if (checkedId == R.id.btnPayCash) {
                viewModel.selectPaymentMethod(Order.PAYMENT_CASH);
            } else if (checkedId == R.id.btnPayTerminal) {
                viewModel.selectPaymentMethod(Order.PAYMENT_CARD_TERMINAL);
            }
        });
    }

    private void setupCouponInput() {
        binding.btnCouponAction.setOnClickListener(v -> {
            if (couponApplied) {
                viewModel.removeCoupon();
            } else {
                submitCoupon();
            }
        });

        binding.couponCodeInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                if (!couponApplied) {
                    submitCoupon();
                }
                hideKeyboard(v);
                return true;
            }
            return false;
        });

        binding.couponCodeInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!updatingCouponText) {
                    viewModel.clearCouponError();
                }
            }
        });
    }

    private void submitCoupon() {
        CharSequence raw = binding.couponCodeInput.getText();
        viewModel.applyCoupon(raw != null ? raw.toString() : "");
    }

    private void setupAddressInput() {
        binding.addressInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!updatingAddressText) {
                    viewModel.setAddress(s != null ? s.toString() : "");
                }
            }
        });
    }

    private void setupActions() {
        binding.btnViewCatalog.setOnClickListener(v -> navigateToTab(R.id.navigation_catalog));
        binding.btnPlaceOrder.setOnClickListener(v -> {
            hideKeyboard(binding.btnPlaceOrder);
            viewModel.placeOrder();
        });
    }

    private void observeViewModel() {
        viewModel.lines().observe(getViewLifecycleOwner(), lines ->
                cartLineAdapter.submitList(lines != null ? lines : Collections.emptyList()));

        viewModel.summary().observe(getViewLifecycleOwner(), this::renderSummary);

        viewModel.drivers().observe(getViewLifecycleOwner(), drivers -> {
            cachedDrivers = drivers != null ? drivers : Collections.emptyList();
            driverAdapter.submitDrivers(cachedDrivers, cachedSelectedDriver);
        });

        viewModel.selectedDriver().observe(getViewLifecycleOwner(), driver -> {
            cachedSelectedDriver = driver;
            driverAdapter.submitDrivers(cachedDrivers, cachedSelectedDriver);
        });

        viewModel.availablePrescriptions().observe(getViewLifecycleOwner(), this::renderAvailablePrescriptions);

        viewModel.selectedPrescription().observe(getViewLifecycleOwner(), prescription -> {
            cachedSelectedPrescription = prescription;
            syncSelectedPrescriptionText();
        });

        viewModel.paymentMethod().observe(getViewLifecycleOwner(), method -> {
            int targetId = Order.PAYMENT_CARD_TERMINAL.equals(method)
                    ? R.id.btnPayTerminal
                    : R.id.btnPayCash;
            if (binding.paymentToggleGroup.getCheckedButtonId() != targetId) {
                updatingPaymentToggle = true;
                binding.paymentToggleGroup.check(targetId);
                updatingPaymentToggle = false;
            }
        });

        viewModel.couponError().observe(getViewLifecycleOwner(), errorRes ->
                binding.couponInputLayout.setError(errorRes != null ? getString(errorRes) : null));

        viewModel.address().observe(getViewLifecycleOwner(), address -> {
            String value = address != null ? address : "";
            CharSequence current = binding.addressInput.getText();
            if (current == null || !value.equals(current.toString())) {
                updatingAddressText = true;
                binding.addressInput.setText(value);
                binding.addressInput.setSelection(value.length());
                updatingAddressText = false;
            }
        });

        viewModel.placingOrder().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.btnPlaceOrder.setEnabled(!loading);
            binding.btnPlaceOrder.setText(loading ? null : getString(R.string.cart_place_order));
            binding.btnPlaceOrder.setContentDescription(
                    loading ? getString(R.string.cart_placing_order) : null);
            binding.placeOrderProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        });

        viewModel.orderPlacedEvent().observe(getViewLifecycleOwner(), event -> {
            Long orderId = event != null ? event.consume() : null;
            if (orderId == null) {
                return;
            }
            View host = requireActivity().findViewById(R.id.fragmentContainer);
            if (host != null) {
                showAnchoredSnackbar(host, getResources().getQuantityString(
                        R.plurals.cart_order_placed, orderId.intValue(), orderId));
            }
            navigateToTab(R.id.navigation_orders);
        });

        viewModel.errorEvent().observe(getViewLifecycleOwner(), event -> {
            Integer messageRes = event != null ? event.consume() : null;
            if (messageRes == null) {
                return;
            }
            showAnchoredSnackbar(binding.getRoot(), getString(messageRes));
        });
    }

    private void renderSummary(@Nullable CartSummary summary) {
        if (summary == null || summary.isEmpty()) {
            binding.emptyStateContainer.setVisibility(View.VISIBLE);
            binding.cartScrollView.setVisibility(View.GONE);
            binding.bottomCheckoutBar.setVisibility(View.GONE);
            return;
        }

        binding.emptyStateContainer.setVisibility(View.GONE);
        binding.cartScrollView.setVisibility(View.VISIBLE);
        binding.bottomCheckoutBar.setVisibility(View.VISIBLE);

        binding.txtProductCount.setText(getResources().getQuantityString(
                R.plurals.cart_product_count, summary.units(), summary.units()));
        binding.txtSubtotal.setText(Money.format(summary.subtotal()));

        if (summary.shipping() == 0L) {
            binding.txtShippingFreeBadge.setVisibility(View.VISIBLE);
            binding.txtShippingValue.setVisibility(View.GONE);
            binding.txtFreeShippingHint.setVisibility(View.GONE);
        } else {
            binding.txtShippingFreeBadge.setVisibility(View.GONE);
            binding.txtShippingValue.setVisibility(View.VISIBLE);
            binding.txtShippingValue.setText(Money.format(summary.shipping()));
            binding.txtFreeShippingHint.setVisibility(View.VISIBLE);
        }

        if (summary.discount() > 0L && summary.couponCode() != null) {
            binding.discountRow.setVisibility(View.VISIBLE);
            binding.txtDiscountLabel.setText(
                    getString(R.string.cart_discount_label, summary.couponCode()));
            binding.txtDiscountValue.setText(Money.format(-summary.discount()));
        } else {
            binding.discountRow.setVisibility(View.GONE);
        }

        binding.txtTotal.setText(Money.format(summary.total()));
        binding.rxNoticeCard.setVisibility(
                summary.requiresPrescription() ? View.VISIBLE : View.GONE);

        renderCouponSummary(summary);
    }

    private void renderCouponSummary(@NonNull CartSummary summary) {
        String code = summary.couponCode();
        if (code != null && summary.discountPercent() > 0) {
            couponApplied = true;
            binding.couponInputLayout.setError(null);
            binding.couponInputLayout.setHelperText(
                    getString(R.string.cart_coupon_applied, summary.discountPercent()));
            int successColor = MaterialColors.getColor(
                    binding.couponInputLayout, R.attr.colorSuccess);
            binding.couponInputLayout.setHelperTextColor(ColorStateList.valueOf(successColor));

            CharSequence current = binding.couponCodeInput.getText();
            if (current == null || !code.equals(current.toString())) {
                updatingCouponText = true;
                binding.couponCodeInput.setText(code);
                updatingCouponText = false;
            }
            binding.couponCodeInput.setEnabled(false);
            binding.btnCouponAction.setText(R.string.cart_coupon_remove);
        } else {
            boolean wasApplied = couponApplied;
            couponApplied = false;
            binding.couponInputLayout.setHelperText(null);
            binding.couponCodeInput.setEnabled(true);
            binding.btnCouponAction.setText(R.string.cart_coupon_apply);
            if (wasApplied) {
                updatingCouponText = true;
                binding.couponCodeInput.setText("");
                updatingCouponText = false;
            }
        }
    }

    private void renderAvailablePrescriptions(@Nullable List<Prescription> prescriptions) {
        cachedAvailablePrescriptions = prescriptions != null ? prescriptions : Collections.emptyList();
        if (cachedAvailablePrescriptions.isEmpty()) {
            binding.rxDropdownLayout.setVisibility(View.GONE);
            binding.rxEmptyContainer.setVisibility(View.VISIBLE);
            binding.rxDropdownInput.setAdapter(null);
            binding.rxDropdownInput.setText("", false);
            return;
        }

        binding.rxDropdownLayout.setVisibility(View.VISIBLE);
        binding.rxEmptyContainer.setVisibility(View.GONE);

        String[] labels = new String[cachedAvailablePrescriptions.size()];
        for (int i = 0; i < cachedAvailablePrescriptions.size(); i++) {
            labels[i] = formatPrescriptionLabel(cachedAvailablePrescriptions.get(i));
        }
        binding.rxDropdownInput.setSimpleItems(labels);
        syncSelectedPrescriptionText();
    }

    private void syncSelectedPrescriptionText() {
        if (binding == null) {
            return;
        }
        if (cachedAvailablePrescriptions.isEmpty()) {
            binding.rxDropdownInput.setText("", false);
            return;
        }
        Prescription target = cachedSelectedPrescription != null
                ? cachedSelectedPrescription
                : cachedAvailablePrescriptions.get(0);
        binding.rxDropdownInput.setText(formatPrescriptionLabel(target), false);
    }

    private String formatPrescriptionLabel(@NonNull Prescription prescription) {
        return getString(
                R.string.cart_rx_item_format,
                prescription.getTitle(),
                Dates.shortDate(requireContext(), prescription.getCreatedAt())
        );
    }

    private void showAnchoredSnackbar(@NonNull View anchorParent, @NonNull String message) {
        Snackbar snackbar = Snackbar.make(anchorParent, message, Snackbar.LENGTH_LONG);
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNav != null) {
            snackbar.setAnchorView(bottomNav);
        }
        snackbar.show();
    }

    private void navigateToTab(@IdRes int tabId) {
        if (getActivity() instanceof MainNavigator) {
            ((MainNavigator) getActivity()).showTab(tabId);
        }
    }

    private void hideKeyboard(@NonNull View view) {
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        cachedDrivers = Collections.emptyList();
        cachedSelectedDriver = null;
        cachedAvailablePrescriptions = Collections.emptyList();
        cachedSelectedPrescription = null;
        couponApplied = false;
    }
}
