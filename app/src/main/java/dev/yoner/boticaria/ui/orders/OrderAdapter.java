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
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.domain.OrderStatusSimulator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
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
        this.orders = orders != null ? orders : new ArrayList<>();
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
            String dateText = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    .format(new Date(order.getCreatedAt()));
            binding.txtOrderDate.setText(dateText);
            binding.txtOrderPrice.setText(Money.format(order.getTotal()));

            // App 100 % local: sin indicador de sincronización remota
            binding.imgOrderSync.setVisibility(View.GONE);

            OrderStage stage = OrderStatusSimulator.stageAt(order.getCreatedAt(), System.currentTimeMillis());
            binding.txtOrderStatus.setText(stageLabel(stage));
            switch (stage) {
                case RECEIVED:
                    binding.txtOrderStatus.setTextColor(Color.parseColor("#FF9800"));
                    binding.txtOrderStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                    binding.txtOrderStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
                    break;
                case PREPARED:
                case ON_THE_WAY:
                    binding.txtOrderStatus.setTextColor(Color.parseColor("#F57C00"));
                    binding.txtOrderStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                    binding.txtOrderStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFFDE7")));
                    break;
                case DELIVERED:
                    binding.txtOrderStatus.setTextColor(Color.parseColor("#2E7D32"));
                    binding.txtOrderStatus.setBackgroundResource(R.drawable.bg_badge_online);
                    binding.txtOrderStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
                    break;
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOrderClick(order);
                }
            });
        }

        private static String stageLabel(OrderStage stage) {
            switch (stage) {
                case PREPARED:
                    return "Preparando";
                case ON_THE_WAY:
                    return "En camino";
                case DELIVERED:
                    return "Entregado";
                default:
                    return "Recibido";
            }
        }
    }
}
