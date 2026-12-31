package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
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
 * Sets the leather armor color from a hex string such as {@code #00FF00}.
 */
public final class DyedColorComponent implements ItemComponent {

    /**
     * Creates a new DyedColorComponent.
     */
    public DyedColorComponent() { }


    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode) || configurationNode.isMap() || configurationNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "'dyed-color' requires a hex color value (e.g. '#00FF00')."
            );
        }

        final String raw = configurationNode.getString();
        if (raw == null || raw.isBlank()) {
            return BlueprintResponse.error(BlueprintResult.MISSING_FIELD, "", "'dyed-color' requires a hex color value.");
        }

        final Color color = ConfigNodes.parseHexColor(raw);
        if (color == null) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "",
                    "'" + raw + "' is not a valid hex color (expected e.g. '#00FF00')."
            );
        }

        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (meta instanceof final LeatherArmorMeta leatherMeta) {
                    leatherMeta.setColor(color);
                    return true;
                }
                return false;
            }
        });
    }
}
