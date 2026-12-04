package dev.yoner.boticaria.ui.orders;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.databinding.ItemOrderBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    private List<Order> orders = new ArrayList<>();
    private final OnOrderClickListener listener;

    public interface OnOrderClickListener {
        void onOrderClick(Order order);
    }

    public OrderAdapter(OnOrderClickListener listener) {
        this.listener = listener;
    }

    public void setOrders(List<Order> orders) {
        this.orders = orders;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOrderBinding binding = ItemOrderBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Order order = orders.get(position);
        holder.bind(order, listener);
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemOrderBinding binding;

        public ViewHolder(ItemOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Order order, OnOrderClickListener listener) {
            binding.txtOrderNum.setText("Pedido #" + order.getId());
            binding.txtOrderDate.setText(order.getCreatedAt());

            // Formato de moneda
            NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
            format.setMaximumFractionDigits(0);
            binding.txtOrderPrice.setText(format.format(order.getTotalPrice()));

            // Estado de sincronización
            if (order.isSynced()) {
                binding.imgOrderSync.setImageResource(android.R.drawable.stat_sys_upload);
                binding.imgOrderSync.setImageTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50")));
            } else {
                binding.imgOrderSync.setImageResource(android.R.drawable.ic_menu_recent_history);
                binding.imgOrderSync.setImageTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FF9800")));
            }

            // Estado del pedido
            binding.txtOrderStatus.setText(order.getStatus());
            switch (order.getStatus()) {
                case "Pendiente":
                    binding.txtOrderStatus.setTextColor(Color.parseColor("#FF9800"));
                    binding.txtOrderStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                    binding.txtOrderStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
                    break;
                case "Preparando":
                case "En camino":
                    binding.txtOrderStatus.setTextColor(Color.parseColor("#F57C00"));
                    binding.txtOrderStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                    binding.txtOrderStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFFDE7")));
                    break;
                case "Entregado":
                    binding.txtOrderStatus.setTextColor(Color.parseColor("#2E7D32"));
                    binding.txtOrderStatus.setBackgroundResource(R.drawable.bg_badge_online);
                    binding.txtOrderStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
                    break;
            }

            // Click para cargar en la sección de rastreo superior
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOrderClick(order);
                }
            });
        }
    }
}
