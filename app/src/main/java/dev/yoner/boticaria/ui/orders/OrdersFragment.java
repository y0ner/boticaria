package dev.yoner.boticaria.ui.orders;

import android.content.Context;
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
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.DialogDriverDetailBinding;
import dev.yoner.boticaria.databinding.DialogOrderDetailBinding;
import dev.yoner.boticaria.databinding.FragmentOrdersBinding;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.domain.OrderStatusSimulator;

import java.text.SimpleDateFormat;
import java.util.Date;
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
            showOrderDetailDialog(order);
        });
        binding.rvOrdersHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvOrdersHistory.setAdapter(adapter);
    }

    private void observeViewModel() {
        viewModel.getDrivers().observe(getViewLifecycleOwner(), drivers -> {
            cachedDrivers = drivers;
            updateTrackingUI();
        });

        viewModel.getMyOrders().observe(getViewLifecycleOwner(), orders -> {
            if (orders != null) {
                adapter.setOrders(orders);

                if (currentlyTrackedOrder == null && !orders.isEmpty()) {
                    currentlyTrackedOrder = orders.get(0);
                } else if (currentlyTrackedOrder != null) {
                    boolean found = false;
                    for (Order o : orders) {
                        if (o.getId() == currentlyTrackedOrder.getId()) {
                            currentlyTrackedOrder = o;
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        currentlyTrackedOrder = orders.isEmpty() ? null : orders.get(0);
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
        binding.txtTrackingOrderNum.setText("Pedido #" + currentlyTrackedOrder.getId());
        binding.syncStatusBadge.setVisibility(View.GONE);

        DeliveryDriver driver = getDriverById(currentlyTrackedOrder.getDriverId());
        if (driver != null) {
            binding.trackingDriverContainer.setVisibility(View.VISIBLE);
            binding.txtTrackingDriverName.setText(driver.getName());
            if (getContext() != null) {
                binding.imgTrackingDriverAvatar.setImageResource(
                        getDriverDrawable(requireContext(), driver.getAvatarName()));
            }
            binding.trackingDriverContainer.setOnClickListener(v -> showDriverDetailDialog(driver));
            binding.btnCallDriver.setOnClickListener(v ->
                    Toast.makeText(getContext(),
                            "Llamando a " + driver.getName() + " (" + driver.getPhone() + ")...",
                            Toast.LENGTH_LONG).show());
        } else {
            binding.trackingDriverContainer.setVisibility(View.GONE);
        }

        OrderStage stage = OrderStatusSimulator.stageAt(
                currentlyTrackedOrder.getCreatedAt(), System.currentTimeMillis());
        int step = stage.stepNumber();

        resetTimelineValues();
        if (step >= 1) {
            setStepActive(binding.stepCircle1, "1", "#E51A24");
        }
        if (step >= 2) {
            binding.stepLine1.setBackgroundColor(Color.parseColor("#E51A24"));
            setStepActive(binding.stepCircle2, "2", "#E51A24");
        }
        if (step >= 3) {
            binding.stepLine2.setBackgroundColor(Color.parseColor("#E51A24"));
            setStepActive(binding.stepCircle3, "3", "#E51A24");
        }
        if (step >= 4) {
            binding.stepLine3.setBackgroundColor(Color.parseColor("#2E7D32"));
            setStepActive(binding.stepCircle4, "4", "#2E7D32");
        }
    }

    private void resetTimelineValues() {
        setStepInactive(binding.stepCircle1, "1");
        setStepInactive(binding.stepCircle2, "2");
        setStepInactive(binding.stepCircle3, "3");
        setStepInactive(binding.stepCircle4, "4");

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

    private DeliveryDriver getDriverById(long driverId) {
        if (cachedDrivers == null || driverId <= 0) return null;
        for (DeliveryDriver d : cachedDrivers) {
            if (d.getId() == driverId) {
                return d;
            }
        }
        return null;
    }

    private int getDriverDrawable(Context context, String imageName) {
        if (imageName == null || imageName.isEmpty()) return R.drawable.ic_driver;
        int resId = context.getResources().getIdentifier(imageName, "drawable", context.getPackageName());
        return resId != 0 ? resId : R.drawable.ic_driver;
    }

    private void showOrderDetailDialog(Order order) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogOrderDetailBinding db = DialogOrderDetailBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        db.detailOrderNum.setText("Pedido #" + order.getId());
        String dateText = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(new Date(order.getCreatedAt()));
        db.detailOrderDate.setText(dateText);

        OrderStage stage = OrderStatusSimulator.stageAt(order.getCreatedAt(), System.currentTimeMillis());
        db.detailOrderStatus.setText(stageLabel(stage));
        switch (stage) {
            case DELIVERED:
                db.detailOrderStatus.setTextColor(Color.parseColor("#2E7D32"));
                db.detailOrderStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
                break;
            case ON_THE_WAY:
            case PREPARED:
                db.detailOrderStatus.setTextColor(Color.parseColor("#E65100"));
                db.detailOrderStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
                break;
            default:
                db.detailOrderStatus.setTextColor(Color.parseColor("#F57C00"));
                db.detailOrderStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFFDE7")));
                break;
        }

        String address = order.getAddress();
        db.detailOrderAddress.setText(
                (address != null && !address.isEmpty()) ? address : "Dirección no registrada");

        DeliveryDriver driver = getDriverById(order.getDriverId());
        if (driver != null) {
            db.detailDriverSection.setVisibility(View.VISIBLE);
            db.detailDriverName.setText(driver.getName());
        } else {
            db.detailDriverSection.setVisibility(View.GONE);
        }

        db.detailPrescriptionSection.setVisibility(View.GONE);
        LiveData<Prescription> prescriptionLiveData = viewModel.prescriptionForOrder(order.getId());
        Observer<Prescription> prescriptionObserver = rx -> {
            if (rx != null) {
                db.detailPrescriptionSection.setVisibility(View.VISIBLE);
                String label = rx.getTitle() != null && !rx.getTitle().isEmpty()
                        ? rx.getTitle()
                        : "Receta";
                db.detailPrescriptionInfo.setText(label + " (#" + rx.getId() + ")");
            } else {
                db.detailPrescriptionSection.setVisibility(View.GONE);
            }
        };
        prescriptionLiveData.observe(getViewLifecycleOwner(), prescriptionObserver);
        dialog.setOnDismissListener(d -> prescriptionLiveData.removeObserver(prescriptionObserver));

        db.detailOrderTotal.setText(Money.format(order.getTotal()));

        if (Order.PAYMENT_CASH.equals(order.getPaymentMethod())) {
            db.detailPaymentMethod.setText("Efectivo al recibir");
        } else {
            db.detailPaymentMethod.setText("Datáfono al recibir");
        }

        if (order.getDiscount() > 0) {
            db.detailSyncStatus.setVisibility(View.VISIBLE);
            db.detailSyncStatus.setText("Ahorro: " + Money.format(order.getDiscount()));
            db.detailSyncStatus.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            db.detailSyncStatus.setVisibility(View.GONE);
        }

        db.btnCloseDetail.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showDriverDetailDialog(DeliveryDriver driver) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogDriverDetailBinding db = DialogDriverDetailBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        db.driverDetailName.setText(driver.getName());
        db.driverDetailPhone.setText(driver.getPhone());
        db.driverDetailAge.setText("—");
        db.driverDetailVehicleType.setText(
                DeliveryDriver.VEHICLE_BICYCLE.equals(driver.getVehicle()) ? "Bicicleta" : "Motocicleta");
        db.driverDetailPlate.setText(
                driver.getPlate() != null && !driver.getPlate().isEmpty() ? driver.getPlate() : "Sin placa");

        db.driverDetailRating.setRating((float) driver.getRating());
        db.driverDetailRatingText.setText(String.format(Locale.getDefault(), "%.1f / 5.0", driver.getRating()));

        db.driverDetailStatus.setText(driver.isAvailable() ? "Disponible" : "No disponible");
        if (driver.isAvailable()) {
            db.driverDetailStatus.setTextColor(Color.parseColor("#2E7D32"));
            db.driverDetailStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
        } else {
            db.driverDetailStatus.setTextColor(Color.parseColor("#E65100"));
            db.driverDetailStatus.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
        }

        db.btnDriverCall.setOnClickListener(v ->
                Toast.makeText(getContext(),
                        "Llamando a " + driver.getName() + " (" + driver.getPhone() + ")...",
                        Toast.LENGTH_LONG).show());

        db.btnDriverClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private static String stageLabel(OrderStage stage) {
        switch (stage) {
            case PREPARED:
                return "Preparando";
            case ON_THE_WAY:
                return "En camino";
            case DELIVERED:
                return "Entregado";
            default:
                return "Recibido";
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
