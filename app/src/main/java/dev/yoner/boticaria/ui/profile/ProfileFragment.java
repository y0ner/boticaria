package dev.yoner.boticaria.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.FragmentProfileBinding;
import dev.yoner.boticaria.ui.auth.AuthActivity;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private BoticariaViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(BoticariaViewModel.class);

        observeViewModel();
        setupListeners();
    }

    private void observeViewModel() {
        viewModel.getCurrentUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                // Asignar cabeceras
                binding.txtProfileNameHeader.setText(user.getName());
                binding.txtProfileEmailHeader.setText(user.getEmail());
                
                if (!TextUtils.isEmpty(user.getName())) {
                    binding.txtProfileInitials.setText(user.getName().substring(0, 1).toUpperCase());
                }

                // Cargar campos de edición si están vacíos o no tienen el foco actual del teclado (para ver cambios desde Firebase)
                if (TextUtils.isEmpty(binding.profileName.getText()) || !binding.profileName.hasFocus()) {
                    binding.profileName.setText(user.getName());
                }
                if (TextUtils.isEmpty(binding.profilePhone.getText()) || !binding.profilePhone.hasFocus()) {
                    binding.profilePhone.setText(user.getPhone());
                }
                if (TextUtils.isEmpty(binding.profileAddress.getText()) || !binding.profileAddress.hasFocus()) {
                    binding.profileAddress.setText(user.getAddress());
                }
            }
        });
    }

    private void setupListeners() {
        // Guardar cambios del perfil
        binding.btnSaveProfile.setOnClickListener(v -> {
            User user = viewModel.getCurrentUser().getValue();
            if (user == null) return;

            String name = binding.profileName.getText().toString().trim();
            String phone = binding.profilePhone.getText().toString().trim();
            String address = binding.profileAddress.getText().toString().trim();

            if (TextUtils.isEmpty(name)) {
                binding.profileName.setError("Nombre requerido");
                return;
            }
            if (TextUtils.isEmpty(phone)) {
                binding.profilePhone.setError("Teléfono requerido");
                return;
            }
            if (TextUtils.isEmpty(address)) {
                binding.profileAddress.setError("Dirección requerida");
                return;
            }

            // Deshabilitar botón mientras guarda
            binding.btnSaveProfile.setEnabled(false);
            binding.btnSaveProfile.setText("Guardando...");

            // Guardar localmente en Room
            viewModel.updateUserProfile(name, phone, address, new Callback<User>() {
                @Override
                public void onSuccess(User updatedUser) {
                    if (getContext() == null) return;
                    binding.btnSaveProfile.setEnabled(true);
                    binding.btnSaveProfile.setText("Guardar Cambios");
                    Toast.makeText(getContext(), "Perfil actualizado", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(int message) {
                    if (getContext() == null) return;
                    binding.btnSaveProfile.setEnabled(true);
                    binding.btnSaveProfile.setText("Guardar Cambios");
                    Toast.makeText(getContext(), getString(message), Toast.LENGTH_LONG).show();
                }
            });

        });

        // Cerrar sesión
        binding.btnLogout.setOnClickListener(v -> {
            viewModel.logout();
            Toast.makeText(getContext(), "Sesión cerrada", Toast.LENGTH_SHORT).show();
            
            // Navegar a la pantalla de Auth y limpiar pila de actividades
            Intent intent = new Intent(getContext(), AuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
