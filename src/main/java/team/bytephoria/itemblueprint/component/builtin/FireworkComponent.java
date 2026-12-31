package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.FireworkEffect;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.List;

/**
 * Configures firework rockets with an optional {@code power} and a list of {@code effects}.
 * <p>
 * Each effect accepts a {@code shape}, {@code colors}, optional {@code fade-colors},
 * {@code trail} and {@code flicker}. Use {@code firework-effect} for firework stars.
 */
public final class FireworkComponent implements ItemComponent {

    /**
     * Creates a new FireworkComponent.
     */
    public FireworkComponent() { }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The firework component must be a map."
            );
        }

        Integer power = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("power"))) {
            final BlueprintResponse<Integer> powerResponse = ConfigNodes.intField(configurationNode, "power", 0);
            if (!powerResponse.isSuccess()) {
                return powerResponse.propagate("");
            }
            power = powerResponse.value();
            if (power < 0 || power > 255) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "power",
                        "Field 'power' must be between 0 and 255 (got " + power + ")."
                );
            }
        }

        final List<FireworkEffect> effects = new ArrayList<>();
        final ConfigurationNode effectsNode = configurationNode.node("effects");
        if (!ConfigNodes.isAbsent(effectsNode)) {
            if (!effectsNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_SHAPE,
                        "effects",
                        "Field 'effects' must be a list of firework effects."
                );
            }

            int index = 0;
            for (final ConfigurationNode entry : effectsNode.childrenList()) {
                final BlueprintResponse<FireworkEffect> effectResponse = FireworkEffects.compile(entry);
                if (!effectResponse.isSuccess()) {
                    return effectResponse.propagate("effects[" + index + "]");
                }
                effects.add(effectResponse.value());
                index++;
            }
        }

        final Integer finalPower = power;
        final List<FireworkEffect> finalEffects = List.copyOf(effects);
        if (finalPower == null && finalEffects.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (!(meta instanceof final FireworkMeta fireworkMeta)) {
                    return false;
                }

                if (finalPower != null) {
                    fireworkMeta.setPower(finalPower);
                }
                for (final FireworkEffect effect : finalEffects) {
                    fireworkMeta.addEffect(effect);
                }
                return true;
            }
        });
    }
}
