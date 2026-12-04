package dev.yoner.boticaria.ui.orders;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.domain.OrderStatusSimulator;

/** ViewModel de seguimiento de pedidos: separa el pedido en curso, actualiza el reloj en vivo y expone el historial y el detalle. */
public class OrdersViewModel extends AndroidViewModel {

    private static final long TICK_INTERVAL_MS = 30_000L;

    private final BoticariaRepository repository;
    private final LongSupplier clock;
    private final MutableLiveData<Long> nowMillis;
    private final MutableLiveData<Long> activeDriverId = new MutableLiveData<>();
    private final LiveData<DeliveryDriver> activeDriver;
    private final MediatorLiveData<ActiveOrder> activeOrder = new MediatorLiveData<>();
    private final MediatorLiveData<List<HistoryOrder>> history = new MediatorLiveData<>();

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = this::onTick;

    private List<Order> latestOrders;
    private DeliveryDriver latestDriver;
    private boolean hasEmittedActive;
    private boolean hasEmittedHistory;
    private boolean ticking;

    /** Constructor usado por {@link androidx.lifecycle.ViewModelProvider} en la aplicación. */
    public OrdersViewModel(@NonNull Application application) {
        this(
                application,
                BoticariaApp.from(application).repository(),
                BoticariaApp.from(application).cart(),
                System::currentTimeMillis
        );
    }

    /** Constructor estándar de pruebas con repositorio y carrito inyectados. */
    public OrdersViewModel(@NonNull Application application,
                           @NonNull BoticariaRepository repository,
                           @NonNull CartStore cart) {
        this(application, repository, cart, System::currentTimeMillis);
    }

    /** Constructor con reloj inyectado para probar transiciones de etapa sin esperas reales. */
    public OrdersViewModel(@NonNull Application application,
                           @NonNull BoticariaRepository repository,
                           @NonNull CartStore cart,
                           @NonNull LongSupplier clock) {
        super(application);
        this.repository = Objects.requireNonNull(repository, "repository requerido");
        this.clock = Objects.requireNonNull(clock, "clock requerido");
        Objects.requireNonNull(cart, "cart requerido");

        this.nowMillis = new MutableLiveData<>(this.clock.getAsLong());
        this.activeDriver = Transformations.switchMap(activeDriverId, id -> {
            if (id == null || id <= 0L) {
                return new MutableLiveData<>(null);
            }
            return this.repository.driver(id);
        });

        LiveData<List<Order>> ordersSource = this.repository.orders();
        activeOrder.addSource(ordersSource, orders -> {
            latestOrders = orders != null ? orders : Collections.emptyList();
            recomputeActive();
        });
        activeOrder.addSource(nowMillis, now -> recomputeActive());
        activeOrder.addSource(activeDriver, driver -> {
            latestDriver = driver;
            recomputeActive();
        });

        history.addSource(ordersSource, orders -> {
            latestOrders = orders != null ? orders : Collections.emptyList();
            recomputeHistory();
        });
        history.addSource(nowMillis, now -> recomputeHistory());
    }

    /** Pedido activo más reciente (no entregado), o {@code null} si todos están entregados o no hay pedidos. */
    public LiveData<ActiveOrder> activeOrder() {
        return activeOrder;
    }

    /** Lista de pedidos restantes ordenados del más reciente al más antiguo. */
    public LiveData<List<HistoryOrder>> history() {
        return history;
    }

    /** Líneas de productos de un pedido para la vista de detalle. */
    public LiveData<List<OrderItem>> orderItems(long orderId) {
        return repository.orderItems(orderId);
    }

    /** Fórmula médica adjunta al pedido, o {@code null} si no tiene. */
    public LiveData<Prescription> prescriptionForOrder(long orderId) {
        return repository.prescriptionForOrder(orderId);
    }

    /** Domiciliario asignado a un pedido. */
    public LiveData<DeliveryDriver> driver(long driverId) {
        return repository.driver(driverId);
    }

    /** Marca de tiempo actual según el reloj del ViewModel. */
    public long currentNow() {
        Long value = nowMillis.getValue();
        return value != null ? value : clock.getAsLong();
    }

    /** Inicia las actualizaciones periódicas en el hilo principal mientras la vista está visible. */
    public void startTicking() {
        ticking = true;
        refreshNow();
        scheduleFromLatest();
    }

    /** Detiene el temporizador cuando la pantalla deja de ser visible. */
    public void stopTicking() {
        ticking = false;
        mainHandler.removeCallbacks(tickRunnable);
    }

    /** Lee el reloj actual y publica el nuevo instante para recalcular etapas y minutos. */
    public void refreshNow() {
        nowMillis.setValue(clock.getAsLong());
    }

    @Override
    protected void onCleared() {
        stopTicking();
        super.onCleared();
    }

    private void onTick() {
        if (!ticking) {
            return;
        }
        refreshNow();
        scheduleFromLatest();
    }

    private void scheduleFromLatest() {
        if (!ticking || latestOrders == null) {
            return;
        }
        long now = currentNow();
        Order active = findActiveOrder(latestOrders, now);
        scheduleNextTick(active, now);
    }

    private void scheduleNextTick(@Nullable Order active, long now) {
        mainHandler.removeCallbacks(tickRunnable);
        if (!ticking || active == null) {
            return;
        }
        long toNextStage = OrderStatusSimulator.millisToNextStage(active.getCreatedAt(), now);
        if (toNextStage < 0L) {
            return;
        }
        long delayMs = Math.max(1L, Math.min(TICK_INTERVAL_MS, toNextStage));
        mainHandler.postDelayed(tickRunnable, delayMs);
    }

    private void recomputeActive() {
        if (latestOrders == null) {
            return;
        }
        long now = currentNow();
        Order active = findActiveOrder(latestOrders, now);
        Long nextDriverId = active == null ? null : active.getDriverId();
        if (!Objects.equals(activeDriverId.getValue(), nextDriverId)) {
            activeDriverId.setValue(nextDriverId);
        }

        if (active == null) {
            if (!hasEmittedActive || activeOrder.getValue() != null) {
                hasEmittedActive = true;
                activeOrder.setValue(null);
            }
            if (ticking) {
                mainHandler.removeCallbacks(tickRunnable);
            }
            return;
        }

        if (latestDriver == null || latestDriver.getId() != active.getDriverId()) {
            return;
        }

        OrderStage stage = OrderStatusSimulator.stageAt(active.getCreatedAt(), now);
        int minutes = OrderStatusSimulator.minutesToDelivery(active.getCreatedAt(), now);
        ActiveOrder next = new ActiveOrder(active, stage, minutes, latestDriver);
        if (!hasEmittedActive || !Objects.equals(activeOrder.getValue(), next)) {
            hasEmittedActive = true;
            activeOrder.setValue(next);
        }
        if (ticking) {
            scheduleNextTick(active, now);
        }
    }

    private void recomputeHistory() {
        if (latestOrders == null) {
            return;
        }
        long now = currentNow();
        Order active = findActiveOrder(latestOrders, now);
        Long activeId = active == null ? null : active.getId();

        List<HistoryOrder> list = new ArrayList<>(latestOrders.size());
        for (Order order : latestOrders) {
            if (activeId != null && order.getId() == activeId) {
                continue;
            }
            OrderStage stage = OrderStatusSimulator.stageAt(order.getCreatedAt(), now);
            list.add(new HistoryOrder(order, stage));
        }

        List<HistoryOrder> immutable = Collections.unmodifiableList(list);
        if (!hasEmittedHistory || !Objects.equals(history.getValue(), immutable)) {
            hasEmittedHistory = true;
            history.setValue(immutable);
        }
    }

    @Nullable
    private static Order findActiveOrder(List<Order> orders, long now) {
        for (Order order : orders) {
            if (OrderStatusSimulator.stageAt(order.getCreatedAt(), now) != OrderStage.DELIVERED) {
                return order;
            }
        }
        return null;
    }

    /** Estado completo del pedido en curso con etapa, minutos restantes y domiciliario. */
    public static final class ActiveOrder {
        private final Order order;
        private final OrderStage stage;
        private final int minutesRemaining;
        private final DeliveryDriver driver;

        public ActiveOrder(@NonNull Order order,
                           @NonNull OrderStage stage,
                           int minutesRemaining,
                           @NonNull DeliveryDriver driver) {
            this.order = Objects.requireNonNull(order);
            this.stage = Objects.requireNonNull(stage);
            this.minutesRemaining = minutesRemaining;
            this.driver = Objects.requireNonNull(driver);
        }

        @NonNull
        public Order order() {
            return order;
        }

        @NonNull
        public OrderStage stage() {
            return stage;
        }

        public int minutesRemaining() {
            return minutesRemaining;
        }

        @NonNull
        public DeliveryDriver driver() {
            return driver;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof ActiveOrder)) {
                return false;
            }
            ActiveOrder that = (ActiveOrder) o;
            return order.getId() == that.order.getId()
                    && order.getCreatedAt() == that.order.getCreatedAt()
                    && order.getTotal() == that.order.getTotal()
                    && minutesRemaining == that.minutesRemaining
                    && stage == that.stage
                    && driver.getId() == that.driver.getId()
                    && Objects.equals(driver.getName(), that.driver.getName())
                    && Objects.equals(driver.getPhone(), that.driver.getPhone())
                    && Objects.equals(driver.getVehicle(), that.driver.getVehicle());
        }

        @Override
        public int hashCode() {
            return Objects.hash(order.getId(), order.getCreatedAt(), order.getTotal(),
                    stage, minutesRemaining, driver.getId(), driver.getName());
        }
    }

    /** Fila inmutable del historial de pedidos con su etapa calculada. */
    public static final class HistoryOrder {
        private final Order order;
        private final OrderStage stage;

        public HistoryOrder(@NonNull Order order, @NonNull OrderStage stage) {
            this.order = Objects.requireNonNull(order);
            this.stage = Objects.requireNonNull(stage);
        }

        @NonNull
        public Order order() {
            return order;
        }

        @NonNull
        public OrderStage stage() {
            return stage;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof HistoryOrder)) {
                return false;
            }
            HistoryOrder that = (HistoryOrder) o;
            return order.getId() == that.order.getId()
                    && order.getCreatedAt() == that.order.getCreatedAt()
                    && order.getTotal() == that.order.getTotal()
                    && order.getDriverId() == that.order.getDriverId()
                    && Objects.equals(order.getPaymentMethod(), that.order.getPaymentMethod())
                    && Objects.equals(order.getAddress(), that.order.getAddress())
                    && stage == that.stage;
        }

        @Override
        public int hashCode() {
            return Objects.hash(order.getId(), order.getCreatedAt(), order.getTotal(),
                    order.getDriverId(), stage);
        }
    }
}
