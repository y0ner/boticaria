package dev.yoner.boticaria.data.remote;

import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.OrderItem;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.data.model.User;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface BoticariaApi {

    @GET("api/products")
    Call<List<Product>> getProducts();

    @POST("api/auth/register")
    Call<User> register(@Body User user);

    @POST("api/auth/login")
    Call<User> login(@Body LoginRequest loginRequest);

    @POST("api/orders/sync")
    Call<Order> syncOrder(@Body Order order);

    @POST("api/orders/sync-items")
    Call<Void> syncOrderItems(@Body List<OrderItem> items);

    @POST("api/prescriptions/upload")
    Call<Prescription> uploadPrescription(@Body Prescription prescription);

    // DTO for login request
    class LoginRequest {
        public String email;
        public String password;

        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }
}
