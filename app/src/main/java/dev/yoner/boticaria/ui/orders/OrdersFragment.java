package dev.yoner.boticaria.ui.orders;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.DialogDriverDetailBinding;
import dev.yoner.boticaria.databinding.DialogOrderDetailBinding;
import dev.yoner.boticaria.databinding.FragmentOrdersBinding;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class OrdersFragment extends Fragment {

    private FragmentOrdersBinding binding;
    private BoticariaViewModel viewModel;
    private OrderAdapter adapter;
    private Order currentlyTrackedOrder = null;
    private List<DeliveryDriver> cachedDrivers = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentOrdersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(BoticariaViewModel.class);

        setupRecyclerView();
        observeViewModel();
    }

    private void setupRecyclerView() {
        adapter = new OrderAdapter(order -> {
            currentlyTrackedOrder = order;
            updateTrackingUI();
            showOrderDetailDialog(order); // Mostrar detalles completos en un bottom sheet
        });
        binding.rvOrdersHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvOrdersHistory.setAdapter(adapter);
    }

    private void observeViewModel() {
        // Cachear lista de domiciliarios para buscar sus nombres rápidamente
        viewModel.getDrivers().observe(getViewLifecycleOwner(), drivers -> {
            cachedDrivers = drivers;
            updateTrackingUI();
        });

        // Observar pedidos
        viewModel.getMyOrders().observe(getViewLifecycleOwner(), orders -> {
            if (orders != null) {
                adapter.setOrders(orders);
                
                // Si no hay orden en seguimiento actualmente, tomar la última realizada
                if (currentlyTrackedOrder == null && !orders.isEmpty()) {
                    currentlyTrackedOrder = orders.get(0);
                } else if (currentlyTrackedOrder != null) {
                    // Si ya hay una en seguimiento, actualizar sus datos (por ejemplo, si cambió el estado de sync)
                    for (Order o : orders) {
                        if (o.getId() == currentlyTrackedOrder.getId()) {
                            currentlyTrackedOrder = o;
                            break;
                        }
                    }
                }
                updateTrackingUI();
            }
        });
    }

    private void updateTrackingUI() {
        if (currentlyTrackedOrder == null) {
            binding.trackingCardContent.setVisibility(View.GONE);
            binding.txtNoTracking.setVisibility(View.VISIBLE);
            return;
        }

        binding.trackingCardContent.setVisibility(View.VISIBLE);
        binding.txtNoTracking.setVisibility(View.GONE);

        // Nro Pedido
        binding.txtTrackingOrderNum.setText("Pedido #" + currentlyTrackedOrder.getId());

        // Badge Sincronización
        if (currentlyTrackedOrder.isSynced()) {
            binding.syncStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
            binding.imgSyncStatusIcon.setImageResource(android.R.drawable.stat_sys_upload);
            binding.imgSyncStatusIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
            binding.txtSyncStatusText.setText("Sincronizado");
            binding.txtSyncStatusText.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            binding.syncStatusBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
            binding.imgSyncStatusIcon.setImageResource(android.R.drawable.ic_menu_recent_history);
            binding.imgSyncStatusIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#FF9800")));
            binding.txtSyncStatusText.setText("Local (Offline)");
            binding.txtSyncStatusText.setTextColor(Color.parseColor("#FF9800"));
        }

        // Obtener domiciliario asignado
        DeliveryDriver driver = getDriverById(currentlyTrackedOrder.getDeliveryDriverId());
        if (driver != null) {
            binding.trackingDriverContainer.setVisibility(View.VISIBLE);
            binding.txtTrackingDriverName.setText(driver.getName());

            // Click para ver detalle del repartidor
            binding.trackingDriverContainer.setOnClickListener(v -> showDriverDetailDialog(driver));

            // Simular llamada al hacer click en botón teléfono
            binding.btnCallDriver.setOnClickListener(v ->
                android.widget.Toast.makeText(getContext(),
                    "Llamando a " + driver.getName() + " (" + driver.getPhone() + ")...",
                    android.widget.Toast.LENGTH_LONG).show());
        } else {
            binding.trackingDriverContainer.setVisibility(View.GONE);
        }

        // --- RENDERIZAR LÍNEA DE TIEMPO DE SEGUIMIENTO ---
        String status = currentlyTrackedOrder.getStatus();
        
        // Valores por defecto (grises - inactivos)
        resetTimelineValues();

        // Aplicar estados en cascada
        if ("Pendiente".equals(status) || "Preparando".equals(status) || "En camino".equals(status) || "Entregado".equals(status)) {
            // Paso 1 activo
            setStepActive(binding.stepCircle1, "✓", "#E51A24");
        }

        if ("Preparando".equals(status) || "En camino".equals(status) || "Entregado".equals(status)) {
            // Línea 1-2 activa
            binding.stepLine1.setBackgroundColor(Color.parseColor("#E51A24"));
            // Paso 2 activo
            setStepActive(binding.stepCircle2, "✓", "#E51A24");
        }

        if ("En camino".equals(status) || "Entregado".equals(status)) {
            // Línea 2-3 activa
            binding.stepLine2.setBackgroundColor(Color.parseColor("#E51A24"));
            // Paso 3 activo
            setStepActive(binding.stepCircle3, "✓", "#E51A24");
        }

        if ("Entregado".equals(status)) {
            // Línea 3-4 activa
            binding.stepLine3.setBackgroundColor(Color.parseColor("#2E7D32")); // verde completado
            // Paso 4 activo
            setStepActive(binding.stepCircle4, "✓", "#2E7D32");
        }
    }

    private void resetTimelineValues() {
        // Círculos grises
        setStepInactive(binding.stepCircle1, "1");
        setStepInactive(binding.stepCircle2, "2");
        setStepInactive(binding.stepCircle3, "3");
        setStepInactive(binding.stepCircle4, "4");

        // Líneas grises
        binding.stepLine1.setBackgroundColor(Color.parseColor("#E0E0E0"));
        binding.stepLine2.setBackgroundColor(Color.parseColor("#E0E0E0"));
        binding.stepLine3.setBackgroundColor(Color.parseColor("#E0E0E0"));
    }

    private void setStepActive(TextView view, String text, String colorHex) {
        view.setText(text);
        view.setTextColor(Color.WHITE);
        view.setBackgroundResource(R.drawable.bg_button_primary);
        view.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(colorHex)));
    }

    private void setStepInactive(TextView view, String text) {
        view.setText(text);
        view.setTextColor(Color.parseColor("#757575"));
        view.setBackgroundResource(R.drawable.bg_rounded_card);
        view.setBackgroundTintList(null);
    }

    private DeliveryDriver getDriverById(int driverId) {
        if (cachedDrivers == null || driverId == 0) return null;
        for (DeliveryDriver d : cachedDrivers) {
            if (d.getId() == driverId) {
                return d;
            }
        }
        return null;
    }

    // ──────────────────────────────────────────
    // BOTTOM SHEET: Detalle completo del pedido
    // ──────────────────────────────────────────
    private void showOrderDetailDialog(Order order) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogOrderDetailBinding db = DialogOrderDetailBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        // Número y fecha
        db.detailOrderNum.setText("Pedido #" + order.getId());
        db.detailOrderDate.setText(order.getCreatedAt());

        // Badge estado
        db.detailOrderStatus.setText(order.getStatus());
        switch (order.getStatus()) {
            case "Entregado":
                db.detailOrderStatus.setTextColor(Color.parseColor("#2E7D32"));
                db.detailOrderStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
                break;
            case "En camino":
            case "Preparando":
                db.detailOrderStatus.setTextColor(Color.parseColor("#E65100"));
                db.detailOrderStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
                break;
            default: // Pendiente
                db.detailOrderStatus.setTextColor(Color.parseColor("#F57C00"));
                db.detailOrderStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFFDE7")));
                break;
        }

        // Dirección
        String address = order.getAddress();
        db.detailOrderAddress.setText(
            (address != null && !address.isEmpty()) ? address : "Dirección no registrada");

        // Domiciliario
        DeliveryDriver driver = getDriverById(order.getDeliveryDriverId());
        if (driver != null) {
            db.detailDriverSection.setVisibility(View.VISIBLE);
            db.detailDriverName.setText(driver.getName());
        } else {
            db.detailDriverSection.setVisibility(View.GONE);
        }

        // Fórmula médica
        if (order.getPrescriptionId() > 0) {
            db.detailPrescriptionSection.setVisibility(View.VISIBLE);
            db.detailPrescriptionInfo.setText("Adjunta (ID #" + order.getPrescriptionId() + ")");
        } else {
            db.detailPrescriptionSection.setVisibility(View.GONE);
        }

        // Total
        NumberFormat fmt = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
        fmt.setMaximumFractionDigits(0);
        db.detailOrderTotal.setText(fmt.format(order.getTotalPrice()));

        // Método de pago
        String paymentMethod = order.getPaymentMethod();
        if (paymentMethod != null && !paymentMethod.isEmpty()) {
            db.detailPaymentMethod.setText("Contraentrega".equals(paymentMethod)
                ? "💵 Pago en efectivo al recibir"
                : "💳 Tarjeta de crédito/débito");
        } else {
            db.detailPaymentMethod.setText("💳 Tarjeta de crédito/débito");
        }

        // Descuento por cupón + Estado de sincronización
        if (order.getDiscount() > 0) {
            String discountStr = fmt.format(order.getDiscount());
            if (order.isSynced()) {
                db.detailSyncStatus.setText("🏷️ Ahorro: " + discountStr + " | Sincronizado ☁");
                db.detailSyncStatus.setTextColor(Color.parseColor("#2E7D32"));
            } else {
                db.detailSyncStatus.setText("🏷️ Ahorro: " + discountStr + " | Local 📱");
                db.detailSyncStatus.setTextColor(Color.parseColor("#F57C00"));
            }
        } else {
            // Sincronización
            if (order.isSynced()) {
                db.detailSyncStatus.setText("Sincronizado \u2601");
                db.detailSyncStatus.setTextColor(Color.parseColor("#2E7D32"));
            } else {
                db.detailSyncStatus.setText("Guardado localmente \uD83D\uDCF1");
                db.detailSyncStatus.setTextColor(Color.parseColor("#F57C00"));
            }
        }

        db.btnCloseDetail.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // ──────────────────────────────────────────
    // BOTTOM SHEET: Detalle completo del repartidor
    // ──────────────────────────────────────────
    private void showDriverDetailDialog(DeliveryDriver driver) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogDriverDetailBinding db = DialogDriverDetailBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        // Nombre y estado
        db.driverDetailName.setText(driver.getName());
        db.driverDetailPhone.setText(driver.getPhone());
        db.driverDetailAge.setText(driver.getAge() > 0 ? driver.getAge() + " años" : "No disponible");
        db.driverDetailVehicleType.setText(driver.getVehicleType() != null && !driver.getVehicleType().isEmpty() ? driver.getVehicleType() : "Motocicleta");
        db.driverDetailPlate.setText(driver.getVehiclePlate() != null && !driver.getVehiclePlate().isEmpty() ? driver.getVehiclePlate() : "Sin placa");

        // Calificación
        db.driverDetailRating.setRating(driver.getRating());
        db.driverDetailRatingText.setText(String.format(java.util.Locale.getDefault(), "%.1f / 5.0", driver.getRating()));

        // Badge de estado con color
        db.driverDetailStatus.setText(driver.getStatus());
        if ("Disponible".equals(driver.getStatus())) {
            db.driverDetailStatus.setTextColor(android.graphics.Color.parseColor("#2E7D32"));
            db.driverDetailStatus.setBackgroundTintList(ColorStateList.valueOf(android.graphics.Color.parseColor("#E8F5E9")));
        } else {
            db.driverDetailStatus.setTextColor(android.graphics.Color.parseColor("#E65100"));
            db.driverDetailStatus.setBackgroundTintList(ColorStateList.valueOf(android.graphics.Color.parseColor("#FFF3E0")));
        }

        // Botón llamar
        db.btnDriverCall.setOnClickListener(v ->
            android.widget.Toast.makeText(getContext(),
                "Llamando a " + driver.getName() + " (" + driver.getPhone() + ")...",
                android.widget.Toast.LENGTH_LONG).show());

        db.btnDriverClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
