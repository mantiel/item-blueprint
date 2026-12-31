package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.util.ConfigNodes;

/**
 * Configures the food data component with optional {@code nutrition}, {@code saturation},
 * {@code can-always-eat} and {@code eat-seconds} fields.
 */
public final class FoodComponent implements ItemComponent {

    /**
     * Creates a new FoodComponent.
     */
    public FoodComponent() { }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The food component must be a map."
            );
        }

        Integer nutrition = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("nutrition"))) {
            final BlueprintResponse<Integer> nutritionResponse = ConfigNodes.intField(configurationNode, "nutrition", 0);
            if (!nutritionResponse.isSuccess()) {
                return nutritionResponse.propagate("");
            }
            nutrition = nutritionResponse.value();
            if (nutrition < 0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "nutrition",
                        "Field 'nutrition' must be 0 or greater (got " + nutrition + ")."
                );
            }
        }

        Float saturation = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("saturation"))) {
            final BlueprintResponse<Double> saturationResponse = ConfigNodes.doubleField(configurationNode, "saturation", 0.0);
            if (!saturationResponse.isSuccess()) {
                return saturationResponse.propagate("");
            }
            final double value = saturationResponse.value();
            if (!Double.isFinite(value) || value < 0.0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "saturation",
                        "Field 'saturation' must be a non-negative finite number."
                );
            }
            saturation = (float) value;
        }

        Boolean canAlwaysEat = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("can-always-eat"))) {
            final BlueprintResponse<Boolean> canAlwaysEatResponse = ConfigNodes.booleanField(configurationNode, "can-always-eat", false);
            if (!canAlwaysEatResponse.isSuccess()) {
                return canAlwaysEatResponse.propagate("");
            }
            canAlwaysEat = canAlwaysEatResponse.value();
        }

        Float eatSeconds = null;
        if (!ConfigNodes.isAbsent(configurationNode.node("eat-seconds"))) {
            final BlueprintResponse<Double> eatSecondsResponse = ConfigNodes.doubleField(configurationNode, "eat-seconds", 1.6);
            if (!eatSecondsResponse.isSuccess()) {
                return eatSecondsResponse.propagate("");
            }
            final double value = eatSecondsResponse.value();
            if (!Double.isFinite(value) || value <= 0.0) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        "eat-seconds",
                        "Field 'eat-seconds' must be a positive finite number."
                );
            }
            eatSeconds = (float) value;
        }

        final Integer finalNutrition = nutrition;
        final Float finalSaturation = saturation;
        final Boolean finalCanAlwaysEat = canAlwaysEat;
        final Float finalEatSeconds = eatSeconds;
        if (finalNutrition == null && finalSaturation == null && finalCanAlwaysEat == null && finalEatSeconds == null) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                final org.bukkit.inventory.meta.components.FoodComponent food = meta.getFood();
                if (finalNutrition != null) {
                    food.setNutrition(finalNutrition);
                }
                if (finalSaturation != null) {
                    food.setSaturation(finalSaturation);
                }
                if (finalCanAlwaysEat != null) {
                    food.setCanAlwaysEat(finalCanAlwaysEat);
                }
                if (finalEatSeconds != null) {
                    food.setEatSeconds(finalEatSeconds);
                }
                meta.setFood(food);
                return true;
            }
        });
    }
}
