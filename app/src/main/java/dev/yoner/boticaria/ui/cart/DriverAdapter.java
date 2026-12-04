package dev.yoner.boticaria.ui.cart;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.databinding.ItemDriverBinding;

import java.util.ArrayList;
import java.util.List;

public class DriverAdapter extends RecyclerView.Adapter<DriverAdapter.ViewHolder> {

    private List<DeliveryDriver> drivers = new ArrayList<>();
    private DeliveryDriver selectedDriver = null;
    private final OnDriverClickListener listener;

    public interface OnDriverClickListener {
        void onDriverClick(DeliveryDriver driver);
    }

    public DriverAdapter(OnDriverClickListener listener) {
        this.listener = listener;
    }

    public void setDrivers(List<DeliveryDriver> drivers) {
        this.drivers = drivers;
        notifyDataSetChanged();
    }

    public void setSelectedDriver(DeliveryDriver selectedDriver) {
        this.selectedDriver = selectedDriver;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDriverBinding binding = ItemDriverBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DeliveryDriver driver = drivers.get(position);
        boolean isSelected = selectedDriver != null && selectedDriver.getId() == driver.getId();
        holder.bind(driver, isSelected, listener);
    }

    @Override
    public int getItemCount() {
        return drivers.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemDriverBinding binding;

        public ViewHolder(ItemDriverBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(DeliveryDriver driver, boolean isSelected, OnDriverClickListener listener) {
            binding.txtDriverName.setText(driver.getName());
            binding.txtDriverRating.setText(String.format(java.util.Locale.getDefault(), "%.1f", driver.getRating()));
            binding.txtDriverStatus.setText(driver.isAvailable() ? "Disponible" : "No disponible");

            // Asignar avatar dinámico
            android.content.Context context = binding.getRoot().getContext();
            binding.imgDriverAvatar.setImageResource(getDriverDrawable(context, driver.getAvatarName()));

            // Resaltado visual si está seleccionado
            if (isSelected) {
                // Amarillo suave de la marca
                binding.driverCard.setCardBackgroundColor(Color.parseColor("#FFF59D"));
                binding.driverCard.setStrokeColor(Color.parseColor("#E51A24")); // contorno rojo
                binding.driverCard.setStrokeWidth(4);
            } else {
                binding.driverCard.setCardBackgroundColor(Color.parseColor("#FFFFFF"));
                binding.driverCard.setStrokeColor(Color.parseColor("#E0E0E0"));
                binding.driverCard.setStrokeWidth(2);
            }

            // Click para elegir repartidor
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDriverClick(driver);
                }
            });
        }

        private int getDriverDrawable(android.content.Context context, String imageName) {
            if (imageName == null) return R.drawable.ic_driver;
            int resId = context.getResources().getIdentifier(imageName, "drawable", context.getPackageName());
            if (resId != 0) {
                return resId;
            }
            return R.drawable.ic_driver;
        }
    }
}
