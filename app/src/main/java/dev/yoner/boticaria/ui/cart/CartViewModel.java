package dev.yoner.boticaria.ui.cart;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.repository.OrderRequest;
import dev.yoner.boticaria.domain.CartCalculator;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.CartSummary;
import dev.yoner.boticaria.domain.Coupons;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.domain.OrderStatusSimulator;
import dev.yoner.boticaria.domain.PrescriptionState;
import dev.yoner.boticaria.ui.common.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ViewModel compartido a nivel de actividad para gestionar el carrito, las opciones de entrega,
 * el cupón, la fórmula médica requerida y el envío local del pedido.
 */
public class CartViewModel extends AndroidViewModel {

    private final BoticariaRepository repository;
    private final CartStore cart;

    private final MutableLiveData<String> appliedCoupon = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> couponError = new MutableLiveData<>(null);
    private final MediatorLiveData<CartSummary> summary = new MediatorLiveData<>();

    private final LiveData<List<DeliveryDriver>> drivers;
    private final MutableLiveData<Long> selectedDriverId = new MutableLiveData<>(null);
    private final MediatorLiveData<DeliveryDriver> selectedDriver = new MediatorLiveData<>();

    private final MediatorLiveData<List<Prescription>> availablePrescriptions = new MediatorLiveData<>();
    private final MutableLiveData<Long> selectedPrescriptionId = new MutableLiveData<>(null);
    private final MediatorLiveData<Prescription> selectedPrescription = new MediatorLiveData<>();

    private final MutableLiveData<String> paymentMethod = new MutableLiveData<>(Order.PAYMENT_CASH);
    private final MediatorLiveData<String> address = new MediatorLiveData<>();

    private final MutableLiveData<Boolean> placingOrder = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Long>> orderPlacedEvent = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> errorEvent = new MutableLiveData<>();

    private List<CartLine> latestLines;
    private List<Prescription> latestPrescriptions = Collections.emptyList();
    private List<Order> latestOrders = Collections.emptyList();
    private boolean prescriptionClearedByUser = false;
    private long lastUserId = -1L;
    private boolean addressEditedByUser = false;

    /** Construye el ViewModel usando las instancias compartidas en {@link BoticariaApp}. */
    public CartViewModel(@NonNull Application application) {
        this(application, BoticariaApp.from(application).repository(), BoticariaApp.from(application).cart());
    }

    /** Constructor inyectable para pruebas unitarias. */
    public CartViewModel(
            @NonNull Application application,
            @NonNull BoticariaRepository repository,
            @NonNull CartStore cart
    ) {
        super(application);
        this.repository = Objects.requireNonNull(repository, "repository requerido");
        this.cart = Objects.requireNonNull(cart, "cart requerido");
        this.latestLines = cart.snapshot();

        summary.setValue(CartCalculator.summarize(latestLines, null));
        summary.addSource(cart.lines(), lines -> {
            latestLines = lines != null ? lines : Collections.emptyList();
            recomputeSummary();
        });
        summary.addSource(appliedCoupon, code -> recomputeSummary());

        drivers = repository.drivers();
        selectedDriver.setValue(null);
        selectedDriver.addSource(drivers, this::syncSelectedDriver);
        selectedDriver.addSource(selectedDriverId, id -> syncSelectedDriver(drivers.getValue()));

        availablePrescriptions.setValue(Collections.emptyList());
        availablePrescriptions.addSource(repository.prescriptions(), prescriptions -> {
            latestPrescriptions = prescriptions != null ? prescriptions : Collections.emptyList();
            recomputeAvailablePrescriptions();
        });
        availablePrescriptions.addSource(repository.orders(), orders -> {
            latestOrders = orders != null ? orders : Collections.emptyList();
            recomputeAvailablePrescriptions();
        });

        selectedPrescription.setValue(null);
        selectedPrescription.addSource(availablePrescriptions, this::syncSelectedPrescription);
        selectedPrescription.addSource(selectedPrescriptionId,
                id -> syncSelectedPrescription(availablePrescriptions.getValue()));

        address.setValue("");
        address.addSource(repository.currentUser(), this::syncAddressFromUser);
    }

    public LiveData<List<CartLine>> lines() {
        return cart.lines();
    }

    public LiveData<CartSummary> summary() {
        return summary;
    }

    public LiveData<List<DeliveryDriver>> drivers() {
        return drivers;
    }

    public LiveData<DeliveryDriver> selectedDriver() {
        return selectedDriver;
    }

    public LiveData<List<Prescription>> availablePrescriptions() {
        return availablePrescriptions;
    }

    public LiveData<Prescription> selectedPrescription() {
        return selectedPrescription;
    }

    public LiveData<String> paymentMethod() {
        return paymentMethod;
    }

    public LiveData<Integer> couponError() {
        return couponError;
    }

    public LiveData<String> address() {
        return address;
    }

    public LiveData<Boolean> placingOrder() {
        return placingOrder;
    }

    public LiveData<Event<Long>> orderPlacedEvent() {
        return orderPlacedEvent;
    }

    public LiveData<Event<Integer>> errorEvent() {
        return errorEvent;
    }

    /** Incrementa en 1 la cantidad del producto en el carrito. */
    public void increment(long productId) {
        cart.increment(productId);
    }

    /** Decrementa en 1 la cantidad del producto o retira la línea si estaba en 1. */
    public void decrement(long productId) {
        cart.decrement(productId);
    }

    /** Selecciona el domiciliario por su identificador. */
    public void selectDriver(long driverId) {
        if (!Objects.equals(selectedDriverId.getValue(), driverId)) {
            selectedDriverId.setValue(driverId);
        }
    }

    /** Selecciona el método de pago al recibir ({@link Order#PAYMENT_CASH} o {@link Order#PAYMENT_CARD_TERMINAL}). */
    public void selectPaymentMethod(@Nullable String method) {
        if (!Order.PAYMENT_CASH.equals(method) && !Order.PAYMENT_CARD_TERMINAL.equals(method)) {
            return;
        }
        if (!Objects.equals(paymentMethod.getValue(), method)) {
            paymentMethod.setValue(method);
        }
    }

    /** Selecciona la fórmula médica a adjuntar o {@code null} para limpiar la selección. */
    public void selectPrescription(@Nullable Long prescriptionId) {
        prescriptionClearedByUser = (prescriptionId == null);
        if (!Objects.equals(selectedPrescriptionId.getValue(), prescriptionId)) {
            selectedPrescriptionId.setValue(prescriptionId);
        }
        if (prescriptionId == null && selectedPrescription.getValue() != null) {
            selectedPrescription.setValue(null);
        }
    }

    /** Valida y aplica el cupón normalizado; si no existe, deja error y sin descuento. */
    public void applyCoupon(@Nullable String rawCode) {
        String normalized = Coupons.normalize(rawCode);
        if (normalized != null && Coupons.isValid(normalized)) {
            couponError.setValue(null);
            if (!Objects.equals(appliedCoupon.getValue(), normalized)) {
                appliedCoupon.setValue(normalized);
            }
        } else {
            if (appliedCoupon.getValue() != null) {
                appliedCoupon.setValue(null);
            }
            couponError.setValue(R.string.cart_coupon_invalid);
        }
    }

    /** Quita el cupón aplicado y limpia su error. */
    public void removeCoupon() {
        couponError.setValue(null);
        if (appliedCoupon.getValue() != null) {
            appliedCoupon.setValue(null);
        }
    }

    /** Limpia el error del campo de cupón cuando la usuaria edita el código. */
    public void clearCouponError() {
        if (couponError.getValue() != null) {
            couponError.setValue(null);
        }
    }

    /** Actualiza la dirección de entrega ingresada por la usuaria. */
    public void setAddress(@Nullable String value) {
        addressEditedByUser = true;
        String safe = value != null ? value : "";
        if (!Objects.equals(address.getValue(), safe)) {
            address.setValue(safe);
        }
    }

    /** Construye el {@link OrderRequest} y lo envía al repositorio local. */
    public void placeOrder() {
        if (Boolean.TRUE.equals(placingOrder.getValue())) {
            return;
        }

        List<CartLine> lines = cart.snapshot();
        CartSummary currentSummary = CartCalculator.summarize(lines, appliedCoupon.getValue());
        DeliveryDriver driver = selectedDriver.getValue();
        Long fallbackDriverId = selectedDriverId.getValue();
        long driverId;
        if (driver != null) {
            driverId = driver.getId();
        } else if (fallbackDriverId != null) {
            driverId = fallbackDriverId.longValue();
        } else {
            driverId = -1L;
        }

        Long prescriptionId = null;
        if (currentSummary.requiresPrescription()) {
            Prescription chosen = selectedPrescription.getValue();
            prescriptionId = chosen != null
                    ? Long.valueOf(chosen.getId())
                    : selectedPrescriptionId.getValue();
        }

        placingOrder.setValue(true);
        OrderRequest request = new OrderRequest(
                lines,
                driverId,
                paymentMethod.getValue(),
                currentSummary.couponCode(),
                address.getValue(),
                prescriptionId
        );

        repository.placeOrder(request, new Callback<Order>() {
            @Override
            public void onSuccess(Order order) {
                placingOrder.setValue(false);
                cart.clear();
                appliedCoupon.setValue(null);
                couponError.setValue(null);
                prescriptionClearedByUser = false;
                selectedPrescriptionId.setValue(null);
                orderPlacedEvent.setValue(new Event<>(order.getId()));
            }

            @Override
            public void onError(@StringRes int message) {
                placingOrder.setValue(false);
                errorEvent.setValue(new Event<>(message));
            }
        });
    }

    private void recomputeSummary() {
        summary.setValue(CartCalculator.summarize(latestLines, appliedCoupon.getValue()));
    }

    private void syncSelectedDriver(@Nullable List<DeliveryDriver> available) {
        if (available == null || available.isEmpty()) {
            if (selectedDriver.getValue() != null) {
                selectedDriver.setValue(null);
            }
            return;
        }

        Long chosenId = selectedDriverId.getValue();
        DeliveryDriver match = null;
        if (chosenId != null) {
            for (DeliveryDriver candidate : available) {
                if (candidate != null && candidate.getId() == chosenId) {
                    match = candidate;
                    break;
                }
            }
        }

        if (match == null) {
            match = highestRatedDriver(available);
        }

        if (match != null && !Objects.equals(selectedDriverId.getValue(), match.getId())) {
            selectedDriverId.setValue(match.getId());
        }

        DeliveryDriver current = selectedDriver.getValue();
        if (current == null || (match != null && current.getId() != match.getId())) {
            selectedDriver.setValue(match);
        }
    }

    @Nullable
    private static DeliveryDriver highestRatedDriver(List<DeliveryDriver> list) {
        DeliveryDriver best = null;
        for (DeliveryDriver candidate : list) {
            if (candidate == null) {
                continue;
            }
            if (best == null || candidate.getRating() > best.getRating()) {
                best = candidate;
            }
        }
        return best;
    }

    private void recomputeAvailablePrescriptions() {
        Map<Long, Order> ordersById = new HashMap<>(latestOrders.size());
        for (Order order : latestOrders) {
            if (order != null) {
                ordersById.put(order.getId(), order);
            }
        }

        long now = System.currentTimeMillis();
        List<Prescription> available = new ArrayList<>();
        for (Prescription prescription : latestPrescriptions) {
            if (prescription == null) {
                continue;
            }
            Long orderId = prescription.getOrderId();
            OrderStage stage = null;
            if (orderId != null) {
                Order order = ordersById.get(orderId);
                if (order != null) {
                    stage = OrderStatusSimulator.stageAt(order.getCreatedAt(), now);
                }
            }
            if (PrescriptionState.of(orderId, stage) == PrescriptionState.AVAILABLE) {
                available.add(prescription);
            }
        }
        availablePrescriptions.setValue(Collections.unmodifiableList(available));
    }

    private void syncSelectedPrescription(@Nullable List<Prescription> available) {
        if (available == null || available.isEmpty()) {
            if (selectedPrescription.getValue() != null) {
                selectedPrescription.setValue(null);
            }
            if (selectedPrescriptionId.getValue() != null) {
                selectedPrescriptionId.setValue(null);
            }
            return;
        }

        Long chosenId = selectedPrescriptionId.getValue();
        Prescription match = null;
        if (chosenId != null) {
            for (Prescription candidate : available) {
                if (candidate.getId() == chosenId) {
                    match = candidate;
                    break;
                }
            }
        }

        if (match == null) {
            if (prescriptionClearedByUser && chosenId == null) {
                if (selectedPrescription.getValue() != null) {
                    selectedPrescription.setValue(null);
                }
                return;
            }
            match = available.get(0);
            prescriptionClearedByUser = false;
        }

        if (!Objects.equals(selectedPrescriptionId.getValue(), match.getId())) {
            selectedPrescriptionId.setValue(match.getId());
        }

        Prescription current = selectedPrescription.getValue();
        if (current == null || current.getId() != match.getId()) {
            selectedPrescription.setValue(match);
        }
    }

    private void syncAddressFromUser(@Nullable User user) {
        if (user == null) {
            lastUserId = -1L;
            addressEditedByUser = false;
            if (!Objects.equals(address.getValue(), "")) {
                address.setValue("");
            }
            return;
        }

        if (user.getId() != lastUserId) {
            lastUserId = user.getId();
            addressEditedByUser = false;
        }

        if (!addressEditedByUser) {
            String userAddress = user.getAddress() != null ? user.getAddress() : "";
            if (!Objects.equals(address.getValue(), userAddress)) {
                address.setValue(userAddress);
            }
        }
    }
}
