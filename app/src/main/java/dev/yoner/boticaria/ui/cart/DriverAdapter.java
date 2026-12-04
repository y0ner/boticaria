package dev.yoner.boticaria.ui.cart;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.os.ConfigurationCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.DeliveryDriver;
import dev.yoner.boticaria.databinding.ItemDriverBinding;
import dev.yoner.boticaria.ui.common.Images;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Adaptador horizontal de domiciliarios disponibles con tarjeta seleccionable. */
public class DriverAdapter extends ListAdapter<DriverAdapter.DriverOption, DriverAdapter.ViewHolder> {

    /** Oyente de selección de domiciliario. */
    public interface OnDriverClickListener {
        void onDriverClick(DeliveryDriver driver);
    }

    /** Elemento inmutable para comparar estado de selección y datos del domiciliario. */
    public static final class DriverOption {
        final DeliveryDriver driver;
        final boolean selected;

        DriverOption(@NonNull DeliveryDriver driver, boolean selected) {
            this.driver = driver;
            this.selected = selected;
        }
    }

    private static final DiffUtil.ItemCallback<DriverOption> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<DriverOption>() {
                @Override
                public boolean areItemsTheSame(@NonNull DriverOption oldItem, @NonNull DriverOption newItem) {
                    return oldItem.driver.getId() == newItem.driver.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull DriverOption oldItem, @NonNull DriverOption newItem) {
                    DeliveryDriver a = oldItem.driver;
                    DeliveryDriver b = newItem.driver;
                    return oldItem.selected == newItem.selected
                            && Double.compare(a.getRating(), b.getRating()) == 0
                            && a.isAvailable() == b.isAvailable()
                            && Objects.equals(a.getName(), b.getName())
                            && Objects.equals(a.getVehicle(), b.getVehicle())
                            && Objects.equals(a.getAvatarName(), b.getAvatarName());
                }
            };

    private final OnDriverClickListener listener;

    public DriverAdapter(@NonNull OnDriverClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    /** Publica la lista de domiciliarios junto con el domiciliario actualmente elegido. */
    public void submitDrivers(@Nullable List<DeliveryDriver> drivers, @Nullable DeliveryDriver selected) {
        if (drivers == null || drivers.isEmpty()) {
            submitList(Collections.emptyList());
            return;
        }
        long selectedId = selected != null ? selected.getId() : -1L;
        List<DriverOption> options = new ArrayList<>(drivers.size());
        for (DeliveryDriver driver : drivers) {
            if (driver != null) {
                options.add(new DriverOption(driver, driver.getId() == selectedId));
            }
        }
        submitList(Collections.unmodifiableList(options));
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
        holder.bind(getItem(position));
    }

    /** Vista de una tarjeta de domiciliario. */
    public final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemDriverBinding binding;

        ViewHolder(@NonNull ItemDriverBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            binding.driverCard.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onDriverClick(getItem(pos).driver);
                }
            });
        }

        void bind(@NonNull DriverOption option) {
            DeliveryDriver driver = option.driver;
            Context context = binding.getRoot().getContext();

            int avatarRes = Images.drawableId(context, driver.getAvatarName());
            binding.imgDriverAvatar.setImageResource(avatarRes != 0 ? avatarRes : R.drawable.ic_driver);

            binding.txtDriverName.setText(driver.getName());

            Locale locale = ConfigurationCompat.getLocales(context.getResources().getConfiguration()).get(0);
            if (locale == null) {
                locale = Locale.getDefault();
            }
            String ratingText = String.format(locale, "%.1f", driver.getRating());
            binding.txtDriverRating.setText(ratingText);

            boolean isBicycle = DeliveryDriver.VEHICLE_BICYCLE.equals(driver.getVehicle());
            String vehicleText = context.getString(
                    isBicycle
                            ? R.string.cart_vehicle_bicycle
                            : R.string.cart_vehicle_motorcycle);
            binding.txtDriverVehicle.setText(vehicleText);
            int vehicleIconRes = isBicycle
                    ? R.drawable.ic_bicycle
                    : R.drawable.ic_motorcycle;
            bindVehicleIcon(binding.txtDriverVehicle, vehicleIconRes);

            binding.driverCard.setChecked(option.selected);
            binding.driverCard.setContentDescription(context.getString(
                    option.selected
                            ? R.string.cart_driver_card_selected_cd
                            : R.string.cart_driver_card_cd,
                    driver.getName(),
                    ratingText,
                    vehicleText
            ));
        }

        private void bindVehicleIcon(@NonNull TextView vehicleView, @DrawableRes int iconRes) {
            Context context = vehicleView.getContext();
            Drawable icon = AppCompatResources.getDrawable(context, iconRes);
            if (icon == null) {
                TextViewCompat.setCompoundDrawablesRelative(vehicleView, null, null, null, null);
                return;
            }
            Drawable mutated = icon.mutate();
            int size = context.getResources().getDimensionPixelSize(R.dimen.icon_sm);
            mutated.setBounds(0, 0, size, size);
            TextViewCompat.setCompoundDrawablesRelative(vehicleView, mutated, null, null, null);
            int tintColor = MaterialColors.getColor(
                    vehicleView,
                    com.google.android.material.R.attr.colorOnSurfaceVariant
            );
            TextViewCompat.setCompoundDrawableTintList(
                    vehicleView,
                    ColorStateList.valueOf(tintColor)
            );
        }
    }
}
