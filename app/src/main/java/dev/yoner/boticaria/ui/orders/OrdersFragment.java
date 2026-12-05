package dev.yoner.boticaria.ui.orders;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.databinding.DialogOrderDetailBinding;
import dev.yoner.boticaria.databinding.FragmentOrdersBinding;
import dev.yoner.boticaria.databinding.ViewOrderStepsBinding;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.domain.OrderStatusSimulator;
import dev.yoner.boticaria.ui.MainNavigator;
import dev.yoner.boticaria.ui.common.Dates;
import dev.yoner.boticaria.ui.common.Images;

/** Pantalla de seguimiento en vivo del pedido activo e historial de pedidos locales. */
public class OrdersFragment extends Fragment {

    private static final int TOTAL_STEPS = 4;

    private FragmentOrdersBinding binding;
    private OrdersViewModel viewModel;
    private OrderAdapter adapter;

    @Nullable
    private OrdersViewModel.ActiveOrder currentActiveOrder;
    @Nullable
    private List<OrdersViewModel.HistoryOrder> latestHistory;
    private boolean activeLoaded;
    private boolean historyLoaded;
    @Nullable
    private AlertDialog detailDialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOrdersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(OrdersViewModel.class);

        ViewCompat.setAccessibilityHeading(binding.txtOrdersTitle, true);
        ViewCompat.setAccessibilityHeading(binding.txtHistoryTitle, true);

        adapter = new OrderAdapter(this::showOrderDetail);
        binding.rvOrdersHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvOrdersHistory.setAdapter(adapter);

        binding.activeOrderCard.setOnClickListener(v -> {
            if (currentActiveOrder != null) {
                showOrderDetail(currentActiveOrder.order());
            }
        });
        binding.btnViewCatalog.setOnClickListener(v -> {
            if (getActivity() instanceof MainNavigator) {
                ((MainNavigator) requireActivity()).showTab(R.id.navigation_catalog);
            }
        });

        observeViewModel();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (viewModel != null) {
            viewModel.startTicking();
        }
    }

    @Override
    public void onStop() {
        if (viewModel != null) {
            viewModel.stopTicking();
        }
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        if (detailDialog != null) {
            detailDialog.dismiss();
            detailDialog = null;
        }
        super.onDestroyView();
        binding = null;
    }

    private void observeViewModel() {
        viewModel.activeOrder().observe(getViewLifecycleOwner(), active -> {
            activeLoaded = true;
            currentActiveOrder = active;
            if (active != null) {
                renderActiveOrder(active);
            }
            updateScreenVisibility();
        });

        viewModel.history().observe(getViewLifecycleOwner(), history -> {
            historyLoaded = true;
            latestHistory = history;
            adapter.submitList(history);
            updateScreenVisibility();
        });
    }

    private void updateScreenVisibility() {
        if (binding == null || !activeLoaded || !historyLoaded) {
            return;
        }
        boolean hasActive = currentActiveOrder != null;
        boolean hasHistory = latestHistory != null && !latestHistory.isEmpty();
        boolean isEmpty = !hasActive && !hasHistory;

        binding.activeOrderCard.setVisibility(hasActive ? View.VISIBLE : View.GONE);
        binding.txtHistoryTitle.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
        binding.rvOrdersHistory.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
        binding.layoutEmptyOrders.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private void renderActiveOrder(@NonNull OrdersViewModel.ActiveOrder active) {
        Order order = active.order();
        OrderStage stage = active.stage();
        int minutes = active.minutesRemaining();

        binding.txtActiveOrderTitle.setText(getString(R.string.order_number_format, order.getId()));
        binding.txtActiveEta.setText(getResources().getQuantityString(
                R.plurals.order_eta_minutes, minutes, minutes));
        StageLabels.bindBadge(binding.txtActiveStageBadge, stage);

        renderSteps(stage);

        DeliveryDriver driver = active.driver();
        binding.layoutActiveDriver.setVisibility(View.VISIBLE);
        bindDriverInfo(requireContext(), binding.imgActiveDriverAvatar, binding.txtActiveDriverInfo, driver);
        binding.btnCallDriver.setContentDescription(
                getString(R.string.order_call_driver_cd, driver.getName()));
        binding.btnCallDriver.setOnClickListener(v -> dialDriver(driver.getPhone()));
    }

    private void renderSteps(@NonNull OrderStage stage) {
        ViewOrderStepsBinding steps = binding.orderSteps;
        int currentStep = stage.stepNumber();

        int colorPrimary = MaterialColors.getColor(
                steps.getRoot(), androidx.appcompat.R.attr.colorPrimary);
        int colorOnSurface = MaterialColors.getColor(
                steps.getRoot(), com.google.android.material.R.attr.colorOnSurface);
        int colorOnSurfaceVariant = MaterialColors.getColor(
                steps.getRoot(), com.google.android.material.R.attr.colorOnSurfaceVariant);
        int colorOutline = MaterialColors.getColor(
                steps.getRoot(), com.google.android.material.R.attr.colorOutline);

        FrameLayout[] circles = {
                steps.stepCircle1, steps.stepCircle2, steps.stepCircle3, steps.stepCircle4
        };
        ImageView[] checks = {
                steps.stepCheck1, steps.stepCheck2, steps.stepCheck3, steps.stepCheck4
        };
        TextView[] numbers = {
                steps.stepNumber1, steps.stepNumber2, steps.stepNumber3, steps.stepNumber4
        };
        TextView[] labels = {
                steps.stepLabel1, steps.stepLabel2, steps.stepLabel3, steps.stepLabel4
        };
        View[] lines = {steps.stepLine1, steps.stepLine2, steps.stepLine3};

        for (int i = 0; i < circles.length; i++) {
            int stepNumber = i + 1;
            if (stepNumber < currentStep) {
                circles[i].setBackgroundResource(R.drawable.bg_step_done);
                checks[i].setVisibility(View.VISIBLE);
                numbers[i].setVisibility(View.GONE);
                labels[i].setTextColor(colorOnSurface);
                labels[i].setTypeface(Typeface.DEFAULT);
            } else if (stepNumber == currentStep) {
                circles[i].setBackgroundResource(R.drawable.bg_step_current);
                checks[i].setVisibility(View.GONE);
                numbers[i].setVisibility(View.VISIBLE);
                numbers[i].setTextColor(colorPrimary);
                labels[i].setTextColor(colorOnSurface);
                labels[i].setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                circles[i].setBackgroundResource(R.drawable.bg_step_pending);
                checks[i].setVisibility(View.GONE);
                numbers[i].setVisibility(View.VISIBLE);
                numbers[i].setTextColor(colorOnSurfaceVariant);
                labels[i].setTextColor(colorOnSurfaceVariant);
                labels[i].setTypeface(Typeface.DEFAULT);
            }
        }

        for (int i = 0; i < lines.length; i++) {
            lines[i].setBackgroundColor(currentStep > i + 1 ? colorPrimary : colorOutline);
        }

        String stageLabel = getString(StageLabels.labelRes(stage));
        steps.getRoot().setContentDescription(getString(
                R.string.order_steps_content_description, currentStep, TOTAL_STEPS, stageLabel));
    }

    private void dialDriver(@Nullable String phone) {
        if (phone == null) {
            return;
        }
        String cleanPhone = phone.replace(" ", "").trim();
        if (cleanPhone.isEmpty()) {
            return;
        }
        Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + cleanPhone));
        try {
            startActivity(dialIntent);
        } catch (ActivityNotFoundException e) {
            showBottomMessage(R.string.order_no_dialer);
        }
    }

    private void showBottomMessage(@StringRes int messageRes) {
        if (binding == null || getActivity() == null) {
            return;
        }
        Snackbar snackbar = Snackbar.make(binding.getRoot(), messageRes, Snackbar.LENGTH_SHORT);
        View bottomNavigation = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNavigation != null) {
            snackbar.setAnchorView(bottomNavigation);
        }
        snackbar.show();
    }

    private void showOrderDetail(@NonNull Order order) {
        if (!isAdded()) {
            return;
        }
        if (detailDialog != null) {
            detailDialog.dismiss();
            detailDialog = null;
        }

        DialogOrderDetailBinding db = DialogOrderDetailBinding.inflate(getLayoutInflater());
        Context context = requireContext();

        ViewCompat.setAccessibilityHeading(db.detailOrderNumber, true);
        ViewCompat.setAccessibilityHeading(db.detailProductsHeading, true);

        db.detailOrderNumber.setText(getString(R.string.order_number_format, order.getId()));
        db.detailOrderDate.setText(Dates.shortDate(context, order.getCreatedAt()));
        OrderStage stage = OrderStatusSimulator.stageAt(order.getCreatedAt(), viewModel.currentNow());
        StageLabels.bindBadge(db.detailOrderStage, stage);

        db.detailSubtotal.setText(Money.format(order.getSubtotal()));
        if (order.getDiscount() > 0L) {
            db.detailDiscountRow.setVisibility(View.VISIBLE);
            String coupon = order.getCouponCode();
            if (coupon != null && !coupon.trim().isEmpty()) {
                db.detailDiscountLabel.setText(
                        getString(R.string.order_detail_discount_coupon, coupon));
            } else {
                db.detailDiscountLabel.setText(R.string.order_detail_discount);
            }
            db.detailDiscountValue.setText(Money.format(-order.getDiscount()));
        } else {
            db.detailDiscountRow.setVisibility(View.GONE);
        }

        if (order.getShipping() <= 0L) {
            db.detailShippingFreeBadge.setVisibility(View.VISIBLE);
            db.detailShippingValue.setVisibility(View.GONE);
        } else {
            db.detailShippingFreeBadge.setVisibility(View.GONE);
            db.detailShippingValue.setVisibility(View.VISIBLE);
            db.detailShippingValue.setText(Money.format(order.getShipping()));
        }
        db.detailTotal.setText(Money.format(order.getTotal()));

        if (Order.PAYMENT_CASH.equals(order.getPaymentMethod())) {
            db.imgDetailPaymentIcon.setImageResource(R.drawable.ic_cash);
            db.detailPaymentMethod.setText(R.string.order_detail_payment_cash);
        } else {
            db.imgDetailPaymentIcon.setImageResource(R.drawable.ic_card_terminal);
            db.detailPaymentMethod.setText(R.string.order_detail_payment_card_terminal);
        }

        db.detailAddress.setText(order.getAddress());

        LiveData<List<OrderItem>> itemsLive = viewModel.orderItems(order.getId());
        Observer<List<OrderItem>> itemsObserver = items ->
                populateOrderItems(db.detailItemsContainer, items);

        LiveData<DeliveryDriver> driverLive = viewModel.driver(order.getDriverId());
        Observer<DeliveryDriver> driverObserver = driver -> {
            if (driver != null) {
                db.detailDriverRow.setVisibility(View.VISIBLE);
                bindDriverInfo(context, db.imgDetailDriverAvatar, db.detailDriverName, driver);
            } else {
                db.detailDriverRow.setVisibility(View.GONE);
            }
        };

        LiveData<Prescription> prescriptionLive = viewModel.prescriptionForOrder(order.getId());
        Observer<Prescription> prescriptionObserver = prescription -> {
            if (prescription != null) {
                db.detailPrescriptionRow.setVisibility(View.VISIBLE);
                db.detailPrescriptionTitle.setText(prescription.getTitle());
            } else {
                db.detailPrescriptionRow.setVisibility(View.GONE);
            }
        };

        itemsLive.observe(getViewLifecycleOwner(), itemsObserver);
        driverLive.observe(getViewLifecycleOwner(), driverObserver);
        prescriptionLive.observe(getViewLifecycleOwner(), prescriptionObserver);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(db.getRoot())
                .setPositiveButton(R.string.order_detail_close, null)
                .create();
        dialog.setOnDismissListener(d -> {
            itemsLive.removeObserver(itemsObserver);
            driverLive.removeObserver(driverObserver);
            prescriptionLive.removeObserver(prescriptionObserver);
            if (detailDialog == dialog) {
                detailDialog = null;
            }
        });
        detailDialog = dialog;
        dialog.show();
    }

    private void populateOrderItems(@NonNull LinearLayout container,
                                    @Nullable List<OrderItem> items) {
        container.removeAllViews();
        if (items == null || items.isEmpty()) {
            return;
        }
        Context context = container.getContext();
        int spaceXs = getResources().getDimensionPixelSize(R.dimen.space_xs);
        int spaceSm = getResources().getDimensionPixelSize(R.dimen.space_sm);

        for (int i = 0; i < items.size(); i++) {
            OrderItem item = items.get(i);
            long lineTotal = item.getUnitPrice() * item.getQuantity();
            String leftText = getString(
                    R.string.order_detail_item_format, item.getQuantity(), item.getProductName());
            String rightText = Money.format(lineTotal);

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (i > 0) {
                rowLp.topMargin = spaceXs;
            }
            row.setLayoutParams(rowLp);
            row.setFocusable(true);
            ViewCompat.setScreenReaderFocusable(row, true);
            row.setContentDescription(getString(
                    R.string.order_detail_item_content_description,
                    item.getQuantity(),
                    item.getProductName(),
                    rightText
            ));

            TextView nameView = new TextView(context);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nameLp.setMarginEnd(spaceSm);
            nameView.setLayoutParams(nameLp);
            TextViewCompat.setTextAppearance(nameView, R.style.TextAppearance_Boticaria_Body);
            nameView.setText(leftText);
            nameView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

            TextView totalView = new TextView(context);
            TextViewCompat.setTextAppearance(totalView, R.style.TextAppearance_Boticaria_BodyStrong);
            totalView.setText(rightText);
            totalView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

            row.addView(nameView);
            row.addView(totalView);
            container.addView(row);
        }
    }

    private void bindDriverInfo(@NonNull Context context,
                                @NonNull ImageView avatarView,
                                @NonNull TextView infoView,
                                @NonNull DeliveryDriver driver) {
        int avatarRes = Images.drawableId(context, driver.getAvatarName());
        if (avatarRes != 0) {
            avatarView.setImageResource(avatarRes);
        } else {
            avatarView.setImageResource(R.drawable.img_avatar_1);
        }
        String vehicle = getString(vehicleLabelRes(driver.getVehicle()));
        infoView.setText(getString(R.string.order_driver_info_format, driver.getName(), vehicle));
    }

    @StringRes
    private static int vehicleLabelRes(@Nullable String vehicle) {
        if (DeliveryDriver.VEHICLE_BICYCLE.equals(vehicle)) {
            return R.string.order_vehicle_bicycle;
        }
        return R.string.order_vehicle_motorcycle;
    }
}
