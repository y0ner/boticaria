package dev.yoner.boticaria.data.local;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.security.PasswordHasher;

/** Semilla local genérica para catálogo, domiciliarios y cuenta demo de Boticaria. */
public final class SeedData {
    public static final String DEMO_EMAIL = "ana@demo.boticaria";
    public static final String DEMO_PASSWORD = "demo1234";

    private static final long DAY_MS = 86_400_000L;
    private static final String DEMO_NAME = "Ana Gómez";
    private static final String DEMO_PHONE = "300 000 0000";
    private static final String DEMO_ADDRESS = "Cra. 15 # 22-40, apto 302";

    private SeedData() {
    }

    /** Catálogo inicial de 17 productos en el orden definido por el contrato. */
    public static List<Product> products() {
        List<Product> list = new ArrayList<>(17);
        list.add(new Product(
                1L,
                "Acetaminofén 500 mg",
                "Caja x 10 tabletas",
                "Acetaminofén",
                "Analgésico y antipirético de venta libre. Consulta las indicaciones del empaque.",
                3_200L,
                Product.CATEGORY_MEDICINES,
                "img_prod_acetaminofen",
                false
        ));
        list.add(new Product(
                2L,
                "Amoxicilina 500 mg",
                "Caja x 21 cápsulas",
                "Amoxicilina",
                "Antibiótico de uso bajo fórmula médica. Sigue las indicaciones de tu profesional de salud y del empaque.",
                12_900L,
                Product.CATEGORY_MEDICINES,
                "img_prod_amoxicilina",
                true
        ));
        list.add(new Product(
                3L,
                "Protector solar FPS 50",
                "Frasco x 60 ml",
                null,
                "Protector solar de amplio espectro para el cuidado diario de la piel. Aplica según las instrucciones del empaque.",
                38_000L,
                Product.CATEGORY_PERSONAL_CARE,
                "img_prod_protector_solar",
                false
        ));
        list.add(new Product(
                4L,
                "Vitamina C 1 g efervescente",
                "Tubo x 10 tabletas",
                "Ácido ascórbico",
                "Suplemento dietario en tabletas efervescentes. Revisa el modo de preparación en el empaque.",
                14_500L,
                Product.CATEGORY_WELLNESS,
                "img_prod_vitamina_c",
                false
        ));
        list.add(new Product(
                5L,
                "Ibuprofeno 400 mg",
                "Caja x 10 tabletas",
                "Ibuprofeno",
                "Antiinflamatorio y analgésico de venta libre. Lee las indicaciones y precauciones del empaque.",
                4_500L,
                Product.CATEGORY_MEDICINES,
                "img_prod_ibuprofeno",
                false
        ));
        list.add(new Product(
                6L,
                "Loratadina 10 mg",
                "Caja x 10 tabletas",
                "Loratadina",
                "Antihistamínico de venta libre para uso oral. Consulta la información del empaque.",
                5_800L,
                Product.CATEGORY_MEDICINES,
                "img_prod_loratadina",
                false
        ));
        list.add(new Product(
                7L,
                "Losartán 50 mg",
                "Caja x 30 tabletas",
                "Losartán potásico",
                "Medicamento de venta con fórmula médica. Úsalo únicamente bajo indicación profesional y revisa el empaque.",
                9_900L,
                Product.CATEGORY_MEDICINES,
                "img_prod_losartan",
                true
        ));
        list.add(new Product(
                8L,
                "Omeprazol 20 mg",
                "Caja x 14 cápsulas",
                "Omeprazol",
                "Inhibidor de la acidez gástrica de presentación oral. Consulta las indicaciones del empaque.",
                6_700L,
                Product.CATEGORY_MEDICINES,
                "img_prod_omeprazol",
                false
        ));
        list.add(new Product(
                9L,
                "Sales de rehidratación oral",
                "Caja x 4 sobres",
                "Sales de rehidratación oral",
                "Mezcla en polvo para preparar solución de hidratación oral. Sigue las instrucciones de preparación del empaque.",
                8_400L,
                Product.CATEGORY_MEDICINES,
                "img_prod_suero_oral",
                false
        ));
        list.add(new Product(
                10L,
                "Jarabe para la tos",
                "Frasco x 120 ml",
                "Dextrometorfano",
                "Jarabe antitusivo de venta libre. Consulta las indicaciones y advertencias en el empaque.",
                13_200L,
                Product.CATEGORY_MEDICINES,
                "img_prod_jarabe_tos",
                false
        ));
        list.add(new Product(
                11L,
                "Crema dental con flúor",
                "Tubo x 100 ml",
                "Fluoruro de sodio",
                "Crema dental de uso diario para la higiene bucal. Sigue las recomendaciones de uso del empaque.",
                7_900L,
                Product.CATEGORY_PERSONAL_CARE,
                "img_prod_crema_dental",
                false
        ));
        list.add(new Product(
                12L,
                "Champú anticaspa",
                "Frasco x 400 ml",
                "Piritiona de zinc",
                "Champú de uso tópico para la limpieza del cuero cabelludo. Lee el modo de uso en el empaque.",
                21_500L,
                Product.CATEGORY_PERSONAL_CARE,
                "img_prod_champu",
                false
        ));
        list.add(new Product(
                13L,
                "Gel antibacterial",
                "Frasco x 250 ml",
                "Alcohol etílico 70 %",
                "Gel higienizante para manos a base de alcohol. Solo para uso externo; consulta el empaque.",
                9_800L,
                Product.CATEGORY_PERSONAL_CARE,
                "img_prod_gel_antibacterial",
                false
        ));
        list.add(new Product(
                14L,
                "Pañales etapa 3",
                "Paquete x 30",
                null,
                "Pañales desechables diseñados para la comodidad y absorción diaria. Revisa la guía de tallas en el empaque.",
                41_000L,
                Product.CATEGORY_BABY,
                "img_prod_panales",
                false
        ));
        list.add(new Product(
                15L,
                "Crema antipañalitis",
                "Tubo x 60 g",
                "Óxido de zinc",
                "Crema protectora de uso tópico para la piel del bebé. Aplica según las indicaciones del empaque.",
                16_900L,
                Product.CATEGORY_BABY,
                "img_prod_crema_antipanalitis",
                false
        ));
        list.add(new Product(
                16L,
                "Fórmula infantil etapa 1",
                "Tarro x 400 g",
                null,
                "Alimento lácteo en polvo para lactantes. Prepara siguiendo exactamente las instrucciones del empaque.",
                52_000L,
                Product.CATEGORY_BABY,
                "img_prod_formula_infantil",
                false
        ));
        list.add(new Product(
                17L,
                "Multivitamínico",
                "Frasco x 30 tabletas",
                "Vitaminas y minerales",
                "Suplemento dietario con combinación de vitaminas y minerales. Consulta la información nutricional en el empaque.",
                24_900L,
                Product.CATEGORY_WELLNESS,
                "img_prod_multivitaminico",
                false
        ));
        return Collections.unmodifiableList(list);
    }

    /** Lista inicial de 4 domiciliarios ficticios en el orden del contrato. */
    public static List<DeliveryDriver> drivers() {
        List<DeliveryDriver> list = new ArrayList<>(4);
        list.add(new DeliveryDriver(
                1L,
                "Andrés P.",
                "300 000 0001",
                4.9,
                DeliveryDriver.VEHICLE_MOTORCYCLE,
                "ABC 12D",
                "img_avatar_1",
                true
        ));
        list.add(new DeliveryDriver(
                2L,
                "Valentina R.",
                "300 000 0002",
                4.8,
                DeliveryDriver.VEHICLE_BICYCLE,
                null,
                "img_avatar_2",
                true
        ));
        list.add(new DeliveryDriver(
                3L,
                "Camilo T.",
                "300 000 0003",
                4.7,
                DeliveryDriver.VEHICLE_MOTORCYCLE,
                "XYZ 34E",
                "img_avatar_3",
                true
        ));
        list.add(new DeliveryDriver(
                4L,
                "Laura M.",
                "300 000 0004",
                4.6,
                DeliveryDriver.VEHICLE_MOTORCYCLE,
                "KLM 56F",
                "img_avatar_4",
                true
        ));
        return Collections.unmodifiableList(list);
    }

    /** Inserta catálogo, domiciliarios, la usuaria demo y su historial (3 pedidos
     *  entregados con sus líneas y 2 recetas) en una transacción. Idempotente: si
     *  ya hay productos, no hace nada. Las fechas se calculan desde nowMillis. */
    public static void populate(BoticariaDatabase db, PasswordHasher hasher, long nowMillis) {
        db.runInTransaction(() -> {
            if (db.productDao().count() > 0) {
                return;
            }

            List<Product> productList = products();
            db.productDao().insertAll(productList);
            db.driverDao().insertAll(drivers());

            Map<Long, Product> productsById = new HashMap<>(productList.size());
            for (Product product : productList) {
                productsById.put(product.getId(), product);
            }

            User demoUser = new User(
                    DEMO_NAME,
                    DEMO_EMAIL,
                    hasher.hash(DEMO_PASSWORD),
                    DEMO_PHONE,
                    DEMO_ADDRESS,
                    nowMillis - 60L * DAY_MS
            );
            long userId = db.userDao().insert(demoUser);

            insertOrderWithItems(
                    db.orderDao(),
                    productsById,
                    1027L,
                    userId,
                    2L,
                    20_900L,
                    0L,
                    0L,
                    20_900L,
                    null,
                    Order.PAYMENT_CASH,
                    nowMillis - 35L * DAY_MS,
                    new long[]{1L, 4L},
                    new int[]{2, 1}
            );

            insertOrderWithItems(
                    db.orderDao(),
                    productsById,
                    1031L,
                    userId,
                    1L,
                    53_800L,
                    10_760L,
                    0L,
                    43_040L,
                    "SALUD20",
                    Order.PAYMENT_CARD_TERMINAL,
                    nowMillis - 25L * DAY_MS,
                    new long[]{3L, 11L},
                    new int[]{1, 2}
            );

            insertOrderWithItems(
                    db.orderDao(),
                    productsById,
                    1038L,
                    userId,
                    3L,
                    17_400L,
                    0L,
                    5_000L,
                    22_400L,
                    null,
                    Order.PAYMENT_CASH,
                    nowMillis - 13L * DAY_MS,
                    new long[]{2L, 5L},
                    new int[]{1, 1}
            );

            Prescription rx1 = new Prescription(
                    userId,
                    "Medicina general",
                    "drawable:img_rx_demo_1",
                    null,
                    nowMillis - 14L * DAY_MS,
                    true,
                    1038L
            );
            rx1.setId(1L);
            db.prescriptionDao().insert(rx1);

            Prescription rx2 = new Prescription(
                    userId,
                    "Control de tensión",
                    "drawable:img_rx_demo_2",
                    null,
                    nowMillis - 3L * DAY_MS,
                    true,
                    null
            );
            rx2.setId(2L);
            db.prescriptionDao().insert(rx2);
        });
    }

    private static void insertOrderWithItems(
            OrderDao orderDao,
            Map<Long, Product> productsById,
            long orderId,
            long userId,
            long driverId,
            long subtotal,
            long discount,
            long shipping,
            long total,
            String couponCode,
            String paymentMethod,
            long createdAt,
            long[] productIds,
            int[] quantities
    ) {
        Order order = new Order(
                userId,
                driverId,
                subtotal,
                discount,
                shipping,
                total,
                couponCode,
                paymentMethod,
                DEMO_ADDRESS,
                createdAt
        );
        order.setId(orderId);
        orderDao.insert(order);

        List<OrderItem> items = new ArrayList<>(productIds.length);
        for (int i = 0; i < productIds.length; i++) {
            Product product = productsById.get(productIds[i]);
            if (product == null) {
                throw new IllegalStateException("Producto no encontrado en la semilla: " + productIds[i]);
            }
            items.add(new OrderItem(
                    orderId,
                    product.getId(),
                    product.getName(),
                    product.getImageName(),
                    product.getPrice(),
                    quantities[i]
            ));
        }
        orderDao.insertItems(items);
    }
}
