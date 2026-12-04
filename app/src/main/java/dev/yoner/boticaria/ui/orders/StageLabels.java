package dev.yoner.boticaria.ui.orders;

import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.google.android.material.color.MaterialColors;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.domain.OrderStage;

/** Asocia cada etapa de un pedido con su recurso de texto y estilo visual en el tema actual. */
public final class StageLabels {

    private StageLabels() {
    }

    /** Devuelve el identificador de texto correspondiente a {@code stage}. */
    @StringRes
    public static int labelRes(@NonNull OrderStage stage) {
        if (stage == null) {
            return R.string.order_stage_received;
        }
        switch (stage) {
            case PREPARED:
                return R.string.order_stage_prepared;
            case ON_THE_WAY:
                return R.string.order_stage_on_the_way;
            case DELIVERED:
                return R.string.order_stage_delivered;
            case RECEIVED:
            default:
                return R.string.order_stage_received;
        }
    }

    /** Aplica el texto y la apariencia de insignia (Éxito o Fórmula) correspondiente a {@code stage}. */
    static void bindBadge(@NonNull TextView badge, @NonNull OrderStage stage) {
        badge.setText(labelRes(stage));
        if (stage == OrderStage.DELIVERED) {
            badge.setBackgroundResource(R.drawable.bg_badge_success);
            badge.setTextColor(MaterialColors.getColor(badge, R.attr.colorSuccess));
        } else {
            badge.setBackgroundResource(R.drawable.bg_badge_rx);
            badge.setTextColor(MaterialColors.getColor(
                    badge, com.google.android.material.R.attr.colorOnPrimaryContainer));
        }
    }
}
