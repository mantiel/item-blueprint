package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.FireworkEffect;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkEffectMeta;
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

/**
 * Configures firework stars with a single firework effect map.
 * <p>
 * Accepts the same effect fields as entries in the {@code firework} component:
 * {@code shape}, {@code colors}, optional {@code fade-colors}, {@code trail} and
 * {@code flicker}.
 */
public final class FireworkEffectComponent implements ItemComponent {

    /**
     * Creates a new FireworkEffectComponent.
     */
    public FireworkEffectComponent() { }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The firework-effect component must be a map."
            );
        }

        final BlueprintResponse<FireworkEffect> effectResponse = FireworkEffects.compile(configurationNode);
        if (!effectResponse.isSuccess()) {
            return effectResponse.propagate("");
        }

        final FireworkEffect effect = effectResponse.value();
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (meta instanceof final FireworkEffectMeta effectMeta) {
                    effectMeta.setEffect(effect);
                    return true;
                }
                return false;
            }
        });
    }
}
