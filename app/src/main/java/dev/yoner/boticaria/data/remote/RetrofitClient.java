package dev.yoner.boticaria.data.remote;

import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.User;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // Cambiar esta IP y puerto por los de tu servidor real de SQL Server / MySQL en producción.
    // 10.0.2.2 es la dirección IP por defecto para acceder al localhost de la máquina host desde el emulador.
    public static final String BASE_URL = "http://10.0.2.2:3000/";

    // FLAG DE SIMULACIÓN:
    // true: intercepta todas las peticiones http y simula respuestas exitosas localmente sin servidor.
    // false: realiza peticiones reales de red a BASE_URL.
    public static boolean SIMULATE_CLOUD = true;

    private static Retrofit retrofit = null;

    public static BoticariaApi getApi() {
        if (retrofit == null) {
            OkHttpClient.Builder httpClient = new OkHttpClient.Builder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(5, TimeUnit.SECONDS)
                    .addInterceptor(new MockInterceptor());

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(httpClient.build())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(BoticariaApi.class);
    }

    private static class MockInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            if (!SIMULATE_CLOUD) {
                // Proceder con la petición real
                return chain.proceed(chain.request());
            }

            // Simular retraso de red de 1.2 segundos para hacer la UI interactiva e ilustrativa
            try {
                Thread.sleep(1200);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            okhttp3.Request request = chain.request();
            String path = request.url().encodedPath();
            String method = request.method();
            String responseJson = "";
            int responseCode = 200;

            Gson gson = new Gson();

            if (path.contains("api/products") && method.equals("GET")) {
                // El catálogo de productos inicial se obtiene principalmente de Room (BD local)
                responseJson = "[]";
            } else if (path.contains("api/auth/register") && method.equals("POST")) {
                // Simular registro exitoso devolviendo el mismo usuario
                responseJson = "{\"id\":999,\"name\":\"Usuario Registrado\",\"email\":\"demo@example.com\",\"phone\":\"3123456789\",\"address\":\"Calle Falsa 123\"}";
            } else if (path.contains("api/auth/login") && method.equals("POST")) {
                // Simular login exitoso
                responseJson = "{\"id\":999,\"name\":\"Usuario Demo\",\"email\":\"demo@example.com\",\"phone\":\"3123456789\",\"address\":\"Calle Falsa 123\"}";
            } else if (path.contains("api/orders/sync") && method.equals("POST")) {
                // Leer el request body para devolver el mismo objeto de orden pero con isSynced = true y un ID de la nube
                try {
                    // Nota: en interceptores complejos, leer el body puede ser costoso, simulamos una respuesta estándar
                    responseJson = "{\"id\":1001,\"userId\":999,\"deliveryDriverId\":1,\"prescriptionId\":0,\"totalPrice\":15000.0,\"address\":\"Calle Falsa 123\",\"status\":\"Preparando\",\"createdAt\":\"Justo ahora\",\"isSynced\":true}";
                } catch (Exception e) {
                    responseJson = "{\"isSynced\":true}";
                }
            } else if (path.contains("api/orders/sync-items") && method.equals("POST")) {
                responseJson = "{}";
            } else if (path.contains("api/prescriptions/upload") && method.equals("POST")) {
                responseJson = "{\"id\":5001,\"userId\":999,\"imageUrl\":\"recipe_mock_url\",\"notes\":\"Simulada en nube\",\"status\":\"Subida\",\"uploadDate\":\"Hoy\"}";
            } else {
                responseCode = 404;
                responseJson = "{\"error\":\"Not Found\"}";
            }

            return new Response.Builder()
                    .code(responseCode)
                    .message("OK")
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .body(ResponseBody.create(
                            MediaType.parse("application/json"),
                            responseJson.getBytes()
                    ))
                    .addHeader("content-type", "application/json")
                    .build();
        }
    }
}
