package team.bytephoria.itemblueprint.component.builtin;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Color;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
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
 * Configures potion items with an optional base {@code type}, {@code color} and custom
 * {@code effects}.
 */
public final class PotionComponent implements ItemComponent {

    /**
     * Creates a new PotionComponent.
     */
    public PotionComponent() { }


    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode) || !configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The potion component must be a map."
            );
        }

        PotionType potionType = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("type"))) {
            final BlueprintResponse<String> typeResponse = ConfigNodes.stringField(configurationNode, "type", "");
            if (!typeResponse.isSuccess()) {
                return typeResponse.propagate("");
            }
            potionType = ConfigNodes.kebabToEnum(typeResponse.value(), PotionType.class);
            if (potionType == null) {
                return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "type", "Unknown potion type '" + typeResponse.value() + "'.");
            }
        }

        Color color = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("color"))) {
            final BlueprintResponse<String> colorResponse = ConfigNodes.stringField(configurationNode, "color", "");
            if (!colorResponse.isSuccess()) {
                return colorResponse.propagate("");
            }
            color = ConfigNodes.parseHexColor(colorResponse.value());
            if (color == null) {
                return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "color", "'" + colorResponse.value() + "' is not a valid hex color.");
            }
        }

        final BlueprintResponse<List<CompiledEffect>> effectsResponse = this.compileEffects(configurationNode.node("effects"));
        if (!effectsResponse.isSuccess()) {
            return effectsResponse.propagate("effects");
        }

        final PotionType finalType = potionType;
        final Color finalColor = color;
        final List<CompiledEffect> finalEffects = effectsResponse.value();
        if (finalType == null && finalColor == null && finalEffects.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (!(meta instanceof final PotionMeta potionMeta)) {
                    return false;
                }

                if (finalType != null) {
                    potionMeta.setBasePotionType(finalType);
                }
                if (finalColor != null) {
                    potionMeta.setColor(finalColor);
                }
                for (final CompiledEffect effect : finalEffects) {
                    potionMeta.addCustomEffect(effect.effect(), true);
                }
                return true;
            }
        });
    }

    private @NotNull BlueprintResponse<List<CompiledEffect>> compileEffects(final @NotNull ConfigurationNode effectsNode) {
        if (ConfigNodes.isAbsent(effectsNode)) {
            return BlueprintResponse.success(List.of());
        }
        if (!effectsNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Potion effects must be a list."
            );
        }

        final Registry<PotionEffectType> potionEffectRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT);
        final List<CompiledEffect> effects = new ArrayList<>();

        int index = 0;
        for (final ConfigurationNode entry : effectsNode.childrenList()) {
            final BlueprintResponse<CompiledEffect> effectResponse = this.compileEffect(entry, potionEffectRegistry);
            if (!effectResponse.isSuccess()) {
                return effectResponse.propagate("[" + index + "]");
            }

            effects.add(effectResponse.value());
            index++;
        }

        return BlueprintResponse.success(List.copyOf(effects));
    }

    private @NotNull BlueprintResponse<CompiledEffect> compileEffect(
            final @NotNull ConfigurationNode entry,
            final @NotNull Registry<PotionEffectType> potionEffectRegistry
    ) {
        if (!entry.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Potion effect entry must be a map."
            );
        }

        final BlueprintResponse<String> typeResponse = ConfigNodes.requiredString(entry, "type");
        if (!typeResponse.isSuccess()) {
            return typeResponse.propagate("");
        }

        final PotionEffectType effectType = ConfigNodes.registryValue(potionEffectRegistry, typeResponse.value());
        if (effectType == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "type", "Unknown potion effect '" + typeResponse.value() + "'.");
        }

        final BlueprintResponse<Integer> durationResponse = ConfigNodes.intField(entry, "duration", 200);
        if (!durationResponse.isSuccess()) {
            return durationResponse.propagate("");
        }
        final int duration = durationResponse.value();
        if (duration < -1) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "duration",
                    "Potion effect duration must be -1 (infinite) or greater (got " + duration + ")."
            );
        }

        final BlueprintResponse<Integer> amplifierResponse = ConfigNodes.intField(entry, "amplifier", 0);
        if (!amplifierResponse.isSuccess()) {
            return amplifierResponse.propagate("");
        }
        final int amplifier = amplifierResponse.value();
        if (amplifier < 0 || amplifier > 255) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "amplifier",
                    "Potion effect amplifier must be between 0 and 255 (got " + amplifier + ")."
            );
        }

        return BlueprintResponse.success(new CompiledEffect(new PotionEffect(effectType, duration, amplifier)));
    }

    private record CompiledEffect(@NotNull PotionEffect effect) { }
}
