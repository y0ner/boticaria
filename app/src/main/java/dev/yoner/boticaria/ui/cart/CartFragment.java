package dev.yoner.boticaria.ui.cart;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.FragmentCartBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CartFragment extends Fragment {

    private FragmentCartBinding binding;
    private BoticariaViewModel viewModel;
    private CartItemAdapter cartAdapter;
    private DriverAdapter driverAdapter;

    // Método de pago seleccionado: "Tarjeta" o "Contraentrega"
    private String selectedPaymentMethod = "Tarjeta";

    // Cupón y descuento aplicado
    private double appliedDiscountFraction = 0.0;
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
        setupPaymentAutoFormat();
        setupCouponSection();
        setupCheckoutButton();
        setupQuickPrescriptionButtons();
        observeViewModel();
    }

    private void setupRecyclerViews() {
        cartAdapter = new CartItemAdapter(new CartItemAdapter.OnCartItemClickListener() {
            @Override
            public void onIncrease(Product product) {
                viewModel.addToCart(product);
            }

            @Override
            public void onDecrease(Product product) {
                viewModel.removeFromCart(product);
            }
        });
        binding.rvCartItems.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvCartItems.setAdapter(cartAdapter);

        driverAdapter = new DriverAdapter(driver -> viewModel.selectDriver(driver));
        binding.rvDrivers.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvDrivers.setAdapter(driverAdapter);
    }

    private void setupPaymentMethodSelector() {
        // Estado inicial: Tarjeta activa
        setPaymentMethod("Tarjeta");

        binding.btnPayCard.setOnClickListener(v -> setPaymentMethod("Tarjeta"));
        binding.btnPayCash.setOnClickListener(v -> setPaymentMethod("Contraentrega"));
    }

    private void setPaymentMethod(String method) {
        selectedPaymentMethod = method;
        boolean isCard = "Tarjeta".equals(method);

        // Actualizar botones
        binding.btnPayCard.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(isCard
                ? Color.parseColor("#E51A24")
                : Color.parseColor("#F8F9FA")));
        binding.btnPayCard.setTextColor(isCard ? Color.WHITE : Color.parseColor("#212529"));
        binding.btnPayCard.setStrokeWidth(isCard ? 0 : 2);

        binding.btnPayCash.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(!isCard
                ? Color.parseColor("#E51A24")
                : Color.parseColor("#F8F9FA")));
        binding.btnPayCash.setTextColor(!isCard ? Color.WHITE : Color.parseColor("#212529"));
        binding.btnPayCash.setStrokeWidth(!isCard ? 0 : 2);

        // Mostrar/ocultar secciones
        binding.cardFieldsContainer.setVisibility(isCard ? View.VISIBLE : View.GONE);
        binding.cashInfoContainer.setVisibility(isCard ? View.GONE : View.VISIBLE);
    }

    private void setupPaymentAutoFormat() {
        binding.paymentExpiry.addTextChangedListener(new TextWatcher() {
            private boolean isDeleting = false;
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                isDeleting = after < count;
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() == 2 && !isDeleting) {
                    binding.paymentExpiry.setText(s + "/");
                    binding.paymentExpiry.setSelection(3);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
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

            double discount = viewModel.validateCoupon(code);
            if (discount > 0) {
                appliedDiscountFraction = discount;
                appliedCouponCode = code;
                int pct = (int)(discount * 100);

                binding.txtCouponStatus.setVisibility(View.VISIBLE);
                binding.txtCouponStatus.setText("✅ ¡Cupón aplicado! Descuento del " + pct + "%");
                binding.txtCouponStatus.setTextColor(Color.parseColor("#2E7D32"));

                // Deshabilitar el campo para evitar re-aplicación
                binding.couponCodeInput.setEnabled(false);
                binding.btnApplyCoupon.setEnabled(false);
                binding.btnApplyCoupon.setText("Aplicado ✓");

                // Actualizar el resumen de precios
                updateSummaryUI();
            } else {
                appliedDiscountFraction = 0.0;
                appliedCouponCode = null;
                binding.txtCouponStatus.setVisibility(View.VISIBLE);
                binding.txtCouponStatus.setText("❌ Cupón inválido o vencido.");
                binding.txtCouponStatus.setTextColor(Color.parseColor("#C62828"));
            }
        });
    }

    private void setupCheckoutButton() {
        binding.btnCheckout.setOnClickListener(v -> {
            if (viewModel.getCart().getValue() == null || viewModel.getCart().getValue().isEmpty()) {
                Toast.makeText(getContext(), "Tu carrito está vacío", Toast.LENGTH_SHORT).show();
                return;
            }

            // Validar fórmula médica si se requiere
            if (viewModel.cartRequiresPrescription()) {
                if (viewModel.getSelectedPrescription().getValue() == null) {
                    Toast.makeText(getContext(), "Tu compra requiere receta médica. Selecciónala o sube una.", Toast.LENGTH_LONG).show();
                    binding.prescriptionWarningCard.requestFocus();
                    return;
                }
            }

            // Validar domiciliario seleccionado
            DeliveryDriver selectedDriver = viewModel.getSelectedDriver().getValue();
            if (selectedDriver == null) {
                Toast.makeText(getContext(), "Por favor, selecciona un domiciliario de la lista.", Toast.LENGTH_LONG).show();
                binding.sectionDriver.requestFocus();
                return;
            }

            // Validar datos de tarjeta solo si el método es Tarjeta
            if ("Tarjeta".equals(selectedPaymentMethod)) {
                String holder = binding.paymentCardholder.getText().toString().trim();
                String cardNumber = binding.paymentCardNumber.getText().toString().trim();
                String expiry = binding.paymentExpiry.getText().toString().trim();
                String cvv = binding.paymentCvv.getText().toString().trim();

                if (TextUtils.isEmpty(holder)) {
                    binding.paymentCardholder.setError("Ingresa el nombre del titular");
                    return;
                }
                if (cardNumber.length() < 16) {
                    binding.paymentCardNumber.setError("Número de tarjeta inválido (16 dígitos)");
                    return;
                }
                if (expiry.length() < 5) {
                    binding.paymentExpiry.setError("Formato MM/AA requerido");
                    return;
                }
                if (cvv.length() < 3) {
                    binding.paymentCvv.setError("CVV inválido (3 dígitos)");
                    return;
                }
            }

            binding.btnCheckout.setEnabled(false);

            String address = "Mi dirección predeterminada";
            if (viewModel.getCurrentUser().getValue() != null) {
                address = viewModel.getCurrentUser().getValue().getAddress();
            }

            viewModel.checkout(address, selectedPaymentMethod, appliedCouponCode, appliedDiscountFraction, order -> {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        String msg = "Contraentrega".equals(selectedPaymentMethod)
                            ? "¡Pedido confirmado! Paga al recibir tu pedido."
                            : "¡Pago exitoso y pedido confirmado!";
                        Toast.makeText(getContext(), msg, Toast.LENGTH_LONG).show();
                        binding.btnCheckout.setEnabled(true);

                        // Limpiar campos de pago
                        binding.paymentCardholder.setText("");
                        binding.paymentCardNumber.setText("");
                        binding.paymentExpiry.setText("");
                        binding.paymentCvv.setText("");

                        // Resetear cupón
                        binding.couponCodeInput.setText("");
                        binding.couponCodeInput.setEnabled(true);
                        binding.btnApplyCoupon.setEnabled(true);
                        binding.btnApplyCoupon.setText("Aplicar");
                        binding.txtCouponStatus.setVisibility(View.GONE);
                        appliedDiscountFraction = 0.0;
                        appliedCouponCode = null;

                        // Resetear método de pago
                        setPaymentMethod("Tarjeta");

                        // Navegar a la pestaña de seguimiento de pedidos
                        BottomNavigationView nav = getActivity().findViewById(R.id.bottomNavigation);
                        if (nav != null) {
                            nav.setSelectedItemId(R.id.navigation_orders);
                        }
                    });
                }
            });
        });
    }

    private void setupQuickPrescriptionButtons() {
        binding.btnQuickPrescriptionCamera.setOnClickListener(v -> {
            if (viewModel.getCurrentUser().getValue() == null) {
                Toast.makeText(getContext(), "Inicia sesión para subir recetas", Toast.LENGTH_SHORT).show();
                return;
            }
            // Navegar a la pestaña Recetas
            BottomNavigationView nav = getActivity() != null ? getActivity().findViewById(R.id.bottomNavigation) : null;
            if (nav != null) {
                nav.setSelectedItemId(R.id.navigation_prescription);
            }
            Toast.makeText(getContext(), "Por favor, carga tu fórmula médica desde la sección de Recetas aceptando los términos de ley.", Toast.LENGTH_LONG).show();
        });

        binding.btnQuickPrescriptionGallery.setOnClickListener(v -> {
            if (viewModel.getCurrentUser().getValue() == null) {
                Toast.makeText(getContext(), "Inicia sesión para subir recetas", Toast.LENGTH_SHORT).show();
                return;
            }
            // Navegar a la pestaña Recetas
            BottomNavigationView nav = getActivity() != null ? getActivity().findViewById(R.id.bottomNavigation) : null;
            if (nav != null) {
                nav.setSelectedItemId(R.id.navigation_prescription);
            }
            Toast.makeText(getContext(), "Por favor, selecciona o sube tu fórmula médica desde la sección de Recetas.", Toast.LENGTH_LONG).show();
        });
    }

    private void observeViewModel() {
        viewModel.getCart().observe(getViewLifecycleOwner(), cartMap -> {
            if (cartMap == null || cartMap.isEmpty()) {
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
                cartAdapter.setCartData(cartMap);

                if (viewModel.cartRequiresPrescription()) {
                    binding.prescriptionWarningCard.setVisibility(View.VISIBLE);
                    updatePrescriptionWarningUI();
                } else {
                    binding.prescriptionWarningCard.setVisibility(View.GONE);
                }
            }

            updateSummaryUI();
        });

        viewModel.getSelectedPrescription().observe(getViewLifecycleOwner(), prescription -> {
            updatePrescriptionWarningUI();
        });

        viewModel.getDrivers().observe(getViewLifecycleOwner(), drivers -> {
            if (drivers != null) {
                driverAdapter.setDrivers(drivers);
            }
        });

        viewModel.getSelectedDriver().observe(getViewLifecycleOwner(), driver -> {
            driverAdapter.setSelectedDriver(driver);
        });
    }

    /**
     * Actualiza el resumen de precios (subtotal, envío, descuento, total).
     */
    private void updateSummaryUI() {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
        format.setMaximumFractionDigits(0);

        double subtotal = viewModel.getCartTotal();
        double shipping = viewModel.getShippingCost();
        double discount = subtotal * appliedDiscountFraction;
        double total = subtotal + shipping - discount;

        binding.txtCartSubtotal.setText(format.format(subtotal));
        binding.txtCartTotal.setText(format.format(total));

        // Envío
        if (shipping == 0) {
            binding.txtShippingCost.setText("$ 0");
            binding.txtShippingBadge.setVisibility(View.VISIBLE);
        } else {
            binding.txtShippingCost.setText(format.format(shipping));
            binding.txtShippingBadge.setVisibility(View.GONE);
        }

        // Descuento
        if (appliedDiscountFraction > 0) {
            binding.discountRow.setVisibility(View.VISIBLE);
            binding.txtDiscountAmount.setText("- " + format.format(discount));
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
