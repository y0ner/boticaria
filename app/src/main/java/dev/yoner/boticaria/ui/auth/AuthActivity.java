package dev.yoner.boticaria.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import dev.yoner.boticaria.MainActivity;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.ActivityAuthBinding;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private BoticariaViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(BoticariaViewModel.class);

        // Inicializar vistas
        setupListeners();
    }

    private void setupListeners() {
        // Alternar a Registro
        binding.btnToRegister.setOnClickListener(v -> {
            binding.loginCard.setVisibility(View.GONE);
            binding.registerCard.setVisibility(View.VISIBLE);
        });

        // Alternar a Login
        binding.btnToLogin.setOnClickListener(v -> {
            binding.registerCard.setVisibility(View.GONE);
            binding.loginCard.setVisibility(View.VISIBLE);
        });

        // Botón Iniciar Sesión
        binding.btnLogin.setOnClickListener(v -> handleLogin());

        // Botón Registrarse
        binding.btnRegister.setOnClickListener(v -> handleRegister());
    }

    private void handleLogin() {
        String email = binding.loginEmail.getText().toString().trim().toLowerCase();
        String password = binding.loginPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.loginEmail.setError("El correo es requerido");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            binding.loginPassword.setError("La contraseña es requerida");
            return;
        }

        binding.btnLogin.setEnabled(false);
        viewModel.login(email, password, new BoticariaRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                runOnUiThread(() -> {
                    Toast.makeText(AuthActivity.this, "¡Bienvenido, " + user.getName() + "!", Toast.LENGTH_SHORT).show();
                    navigateToMain();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    binding.btnLogin.setEnabled(true);
                    Toast.makeText(AuthActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void handleRegister() {
        String name = binding.registerName.getText().toString().trim();
        String email = binding.registerEmail.getText().toString().trim().toLowerCase();
        String phone = binding.registerPhone.getText().toString().trim();
        String address = binding.registerAddress.getText().toString().trim();
        String password = binding.registerPassword.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            binding.registerName.setError("El nombre es requerido");
            return;
        }
        if (TextUtils.isEmpty(email)) {
            binding.registerEmail.setError("El correo es requerido");
            return;
        }
        if (TextUtils.isEmpty(phone)) {
            binding.registerPhone.setError("El teléfono es requerido");
            return;
        }
        if (TextUtils.isEmpty(address)) {
            binding.registerAddress.setError("La dirección de entrega es requerida");
            return;
        }
        if (TextUtils.isEmpty(password) || password.length() < 4) {
            binding.registerPassword.setError("Contraseña requiere mínimo 4 caracteres");
            return;
        }

        binding.btnRegister.setEnabled(false);
        viewModel.register(name, email, password, phone, address, new BoticariaRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                runOnUiThread(() -> {
                    Toast.makeText(AuthActivity.this, "Registro exitoso", Toast.LENGTH_SHORT).show();
                    navigateToMain();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    binding.btnRegister.setEnabled(true);
                    Toast.makeText(AuthActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void navigateToMain() {
        Intent intent = new Intent(AuthActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
