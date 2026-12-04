package dev.yoner.boticaria.ui.cart;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.FragmentCartBinding;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.CartSummary;
import dev.yoner.boticaria.domain.Coupons;
import dev.yoner.boticaria.domain.Money;

public class CartFragment extends Fragment {

    private FragmentCartBinding binding;
    private BoticariaViewModel viewModel;
    private CartItemAdapter cartAdapter;
    private DriverAdapter driverAdapter;
    private User cachedUser = null;

    // Método de pago seleccionado: Order.PAYMENT_CARD_TERMINAL o Order.PAYMENT_CASH
    private String selectedPaymentMethod = Order.PAYMENT_CARD_TERMINAL;

    // Cupón aplicado (normalizado)
    private String appliedCouponCode = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(BoticariaViewModel.class);

        setupRecyclerViews();
        setupPaymentMethodSelector();
        setupCouponSection();
        setupCheckoutButton();
        setupQuickPrescriptionButtons();
        observeViewModel();
    }

    private void setupRecyclerViews() {
        cartAdapter = new CartItemAdapter(new CartItemAdapter.OnCartItemClickListener() {
            @Override
            public void onIncrease(CartLine line) {
                viewModel.incrementCartItem(line.productId());
            }

            @Override
            public void onDecrease(CartLine line) {
                viewModel.decrementCartItem(line.productId());
            }
        });
        binding.rvCartItems.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvCartItems.setAdapter(cartAdapter);

        driverAdapter = new DriverAdapter(driver -> viewModel.selectDriver(driver));
        binding.rvDrivers.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvDrivers.setAdapter(driverAdapter);
    }

    private void setupPaymentMethodSelector() {
        binding.btnPayCard.setText("Datáfono");
        binding.btnPayCash.setText("Efectivo");
        setPaymentMethod(Order.PAYMENT_CARD_TERMINAL);

        binding.btnPayCard.setOnClickListener(v -> setPaymentMethod(Order.PAYMENT_CARD_TERMINAL));
        binding.btnPayCash.setOnClickListener(v -> setPaymentMethod(Order.PAYMENT_CASH));
    }

    private void setPaymentMethod(String method) {
        selectedPaymentMethod = method;
        boolean isCardTerminal = Order.PAYMENT_CARD_TERMINAL.equals(method);

        binding.btnPayCard.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(isCardTerminal
                        ? Color.parseColor("#E51A24")
                        : Color.parseColor("#F8F9FA")));
        binding.btnPayCard.setTextColor(isCardTerminal ? Color.WHITE : Color.parseColor("#212529"));
        binding.btnPayCard.setStrokeWidth(isCardTerminal ? 0 : 2);

        binding.btnPayCash.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(!isCardTerminal
                        ? Color.parseColor("#E51A24")
                        : Color.parseColor("#F8F9FA")));
        binding.btnPayCash.setTextColor(!isCardTerminal ? Color.WHITE : Color.parseColor("#212529"));
        binding.btnPayCash.setStrokeWidth(!isCardTerminal ? 0 : 2);

        // No se piden datos de tarjeta: se paga al recibir (datáfono o efectivo).
        binding.cardFieldsContainer.setVisibility(View.GONE);
        binding.cashInfoContainer.setVisibility(isCardTerminal ? View.GONE : View.VISIBLE);
    }

    private void setupCouponSection() {
        binding.btnApplyCoupon.setOnClickListener(v -> {
            String code = binding.couponCodeInput.getText() != null
                    ? binding.couponCodeInput.getText().toString().trim()
                    : "";

            if (code.isEmpty()) {
                binding.txtCouponStatus.setVisibility(View.VISIBLE);
                binding.txtCouponStatus.setText("Ingresa un código de cupón.");
                binding.txtCouponStatus.setTextColor(Color.parseColor("#C62828"));
                return;
            }

            String normalized = Coupons.normalize(code);
            int pct = Coupons.percentFor(code);
            if (normalized != null && pct > 0) {
                appliedCouponCode = normalized;

                binding.txtCouponStatus.setVisibility(View.VISIBLE);
                binding.txtCouponStatus.setText("Cupón aplicado: descuento del " + pct + "%");
                binding.txtCouponStatus.setTextColor(Color.parseColor("#2E7D32"));

                binding.couponCodeInput.setEnabled(false);
                binding.btnApplyCoupon.setEnabled(false);
                binding.btnApplyCoupon.setText("Aplicado");

                updateSummaryUI();
            } else {
                appliedCouponCode = null;
                binding.txtCouponStatus.setVisibility(View.VISIBLE);
                binding.txtCouponStatus.setText("Cupón inválido o vencido.");
                binding.txtCouponStatus.setTextColor(Color.parseColor("#C62828"));
            }
        });
    }

    private void setupCheckoutButton() {
        binding.btnCheckout.setOnClickListener(v -> {
            if (viewModel.getCartLines().getValue() == null || viewModel.getCartLines().getValue().isEmpty()) {
                Toast.makeText(getContext(), "Tu carrito está vacío", Toast.LENGTH_SHORT).show();
                return;
            }

            if (viewModel.cartRequiresPrescription() && viewModel.getSelectedPrescription().getValue() == null) {
                Toast.makeText(getContext(), "Tu compra requiere receta médica. Selecciónala o sube una.", Toast.LENGTH_LONG).show();
                binding.prescriptionWarningCard.requestFocus();
                return;
            }

            DeliveryDriver selectedDriver = viewModel.getSelectedDriver().getValue();
            if (selectedDriver == null) {
                Toast.makeText(getContext(), "Por favor, selecciona un domiciliario de la lista.", Toast.LENGTH_LONG).show();
                binding.sectionDriver.requestFocus();
                return;
            }

            binding.btnCheckout.setEnabled(false);

            String address = cachedUser != null && cachedUser.getAddress() != null
                    ? cachedUser.getAddress()
                    : "";

            viewModel.checkout(address, selectedPaymentMethod, appliedCouponCode, new Callback<Order>() {
                @Override
                public void onSuccess(Order order) {
                    if (getActivity() == null) return;
                    String msg = Order.PAYMENT_CASH.equals(selectedPaymentMethod)
                            ? "Pedido confirmado. Paga en efectivo al recibir."
                            : "Pedido confirmado. Paga con datáfono al recibir.";
                    Toast.makeText(getContext(), msg, Toast.LENGTH_LONG).show();
                    binding.btnCheckout.setEnabled(true);

                    binding.couponCodeInput.setText("");
                    binding.couponCodeInput.setEnabled(true);
                    binding.btnApplyCoupon.setEnabled(true);
                    binding.btnApplyCoupon.setText("Aplicar");
                    binding.txtCouponStatus.setVisibility(View.GONE);
                    appliedCouponCode = null;

                    setPaymentMethod(Order.PAYMENT_CARD_TERMINAL);

                    BottomNavigationView nav = getActivity().findViewById(R.id.bottomNavigation);
                    if (nav != null) {
                        nav.setSelectedItemId(R.id.navigation_orders);
                    }
                }

                @Override
                public void onError(int message) {
                    if (getActivity() == null) return;
                    binding.btnCheckout.setEnabled(true);
                    Toast.makeText(getContext(), getString(message), Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void setupQuickPrescriptionButtons() {
        binding.btnQuickPrescriptionCamera.setOnClickListener(v -> {
            if (!viewModel.hasSession()) {
                Toast.makeText(getContext(), "Inicia sesión para subir recetas", Toast.LENGTH_SHORT).show();
                return;
            }
            BottomNavigationView nav = getActivity() != null ? getActivity().findViewById(R.id.bottomNavigation) : null;
            if (nav != null) {
                nav.setSelectedItemId(R.id.navigation_prescription);
            }
            Toast.makeText(getContext(), "Por favor, carga tu fórmula médica desde la sección de Recetas aceptando los términos de ley.", Toast.LENGTH_LONG).show();
        });

        binding.btnQuickPrescriptionGallery.setOnClickListener(v -> {
            if (!viewModel.hasSession()) {
                Toast.makeText(getContext(), "Inicia sesión para subir recetas", Toast.LENGTH_SHORT).show();
                return;
            }
            BottomNavigationView nav = getActivity() != null ? getActivity().findViewById(R.id.bottomNavigation) : null;
            if (nav != null) {
                nav.setSelectedItemId(R.id.navigation_prescription);
            }
            Toast.makeText(getContext(), "Por favor, selecciona o sube tu fórmula médica desde la sección de Recetas.", Toast.LENGTH_LONG).show();
        });
    }

    private void observeViewModel() {
        viewModel.getCurrentUser().observe(getViewLifecycleOwner(), user -> cachedUser = user);

        viewModel.getCartLines().observe(getViewLifecycleOwner(), lines -> {
            if (lines == null || lines.isEmpty()) {
                binding.rvCartItems.setVisibility(View.GONE);
                binding.txtEmptyCart.setVisibility(View.VISIBLE);
                binding.paymentCard.setVisibility(View.GONE);
                binding.couponCard.setVisibility(View.GONE);
                binding.summaryCard.setVisibility(View.GONE);
                binding.sectionDriver.setVisibility(View.GONE);
                binding.prescriptionWarningCard.setVisibility(View.GONE);
            } else {
                binding.rvCartItems.setVisibility(View.VISIBLE);
                binding.txtEmptyCart.setVisibility(View.GONE);
                binding.paymentCard.setVisibility(View.VISIBLE);
                binding.couponCard.setVisibility(View.VISIBLE);
                binding.summaryCard.setVisibility(View.VISIBLE);
                binding.sectionDriver.setVisibility(View.VISIBLE);
                cartAdapter.setCartLines(lines);

                if (viewModel.cartRequiresPrescription()) {
                    binding.prescriptionWarningCard.setVisibility(View.VISIBLE);
                    updatePrescriptionWarningUI();
                } else {
                    binding.prescriptionWarningCard.setVisibility(View.GONE);
                }
            }

            updateSummaryUI();
        });

        viewModel.getSelectedPrescription().observe(getViewLifecycleOwner(), prescription -> updatePrescriptionWarningUI());

        viewModel.getDrivers().observe(getViewLifecycleOwner(), drivers -> {
            if (drivers != null) {
                driverAdapter.setDrivers(drivers);
            }
        });

        viewModel.getSelectedDriver().observe(getViewLifecycleOwner(), driver -> driverAdapter.setSelectedDriver(driver));
    }

    private void updateSummaryUI() {
        CartSummary summary = viewModel.summarizeCart(appliedCouponCode);

        binding.txtCartSubtotal.setText(Money.format(summary.subtotal()));
        binding.txtCartTotal.setText(Money.format(summary.total()));
        binding.txtShippingCost.setText(Money.format(summary.shipping()));

        if (!summary.isEmpty() && summary.shipping() == 0) {
            binding.txtShippingBadge.setVisibility(View.VISIBLE);
        } else {
            binding.txtShippingBadge.setVisibility(View.GONE);
        }

        if (summary.discount() > 0) {
            binding.discountRow.setVisibility(View.VISIBLE);
            binding.txtDiscountAmount.setText("- " + Money.format(summary.discount()));
        } else {
            binding.discountRow.setVisibility(View.GONE);
        }
    }

    private void updatePrescriptionWarningUI() {
        if (!viewModel.cartRequiresPrescription()) return;

        if (viewModel.getSelectedPrescription().getValue() == null) {
            binding.prescriptionWarningContainer.setBackgroundColor(Color.parseColor("#FFEBEE"));
            binding.txtPrescriptionWarningTitle.setText("Fórmula Médica Requerida");
            binding.txtPrescriptionWarningTitle.setTextColor(Color.parseColor("#C62828"));
            binding.txtPrescriptionWarningMessage.setText("Tu carrito contiene productos que requieren fórmula médica. Puedes cargarla rápidamente aquí abajo usando tu cámara o galería, o ve a la pestaña 'Recetas' para administrar tu historial.");
            binding.txtSelectedPrescriptionStatus.setVisibility(View.GONE);
            binding.quickPrescriptionButtonsContainer.setVisibility(View.VISIBLE);
        } else {
            binding.prescriptionWarningContainer.setBackgroundColor(Color.parseColor("#E8F5E9"));
            binding.txtPrescriptionWarningTitle.setText("Receta Asociada con Éxito");
            binding.txtPrescriptionWarningTitle.setTextColor(Color.parseColor("#2E7D32"));
            binding.txtPrescriptionWarningMessage.setText("La receta médica seleccionada se enviará con tu pedido.");
            binding.txtSelectedPrescriptionStatus.setVisibility(View.VISIBLE);
            binding.txtSelectedPrescriptionStatus.setText("Receta #" + viewModel.getSelectedPrescription().getValue().getId() + " vinculada");
            binding.quickPrescriptionButtonsContainer.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
