package dev.yoner.boticaria.ui.orders;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.databinding.ItemOrderBinding;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.ui.common.Dates;

/** Adaptador del historial de pedidos basado en {@link ListAdapter} y {@link DiffUtil}. */
public class OrderAdapter extends ListAdapter<OrdersViewModel.HistoryOrder, OrderAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<OrdersViewModel.HistoryOrder> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<OrdersViewModel.HistoryOrder>() {
                @Override
                public boolean areItemsTheSame(@NonNull OrdersViewModel.HistoryOrder oldItem,
                                               @NonNull OrdersViewModel.HistoryOrder newItem) {
                    return oldItem.order().getId() == newItem.order().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull OrdersViewModel.HistoryOrder oldItem,
                                                  @NonNull OrdersViewModel.HistoryOrder newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final OnOrderClickListener listener;

    /** Listener invocado al tocar una fila del historial. */
    public interface OnOrderClickListener {
        void onOrderClick(@NonNull Order order);
    }

    /** Crea el adaptador con el manejador de selección de pedidos. */
    public OrderAdapter(@Nullable OnOrderClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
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
        holder.bind(getItem(position), listener);
    }

    /** ViewHolder de cada tarjeta del historial de pedidos. */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemOrderBinding binding;

        ViewHolder(@NonNull ItemOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull OrdersViewModel.HistoryOrder item, @Nullable OnOrderClickListener listener) {
            Context context = itemView.getContext();
            Order order = item.order();
            OrderStage stage = item.stage();

            String numberText = context.getString(R.string.order_number_format, order.getId());
            String dateText = Dates.shortDate(context, order.getCreatedAt());
            String totalText = Money.format(order.getTotal());
            String stageText = context.getString(StageLabels.labelRes(stage));

            binding.txtOrderNumber.setText(numberText);
            binding.txtOrderDate.setText(dateText);
            binding.txtOrderTotal.setText(totalText);
            StageLabels.bindBadge(binding.txtOrderStage, stage);

            itemView.setContentDescription(context.getString(
                    R.string.order_row_content_description,
                    order.getId(),
                    dateText,
                    totalText,
                    stageText
            ));
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOrderClick(order);
                }
            });
        }
    }
}
