package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.Color;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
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

        return BlueprintResponse.success((itemStack, context) -> {
            final ItemMeta meta = itemStack.getItemMeta();
            if (!(meta instanceof final LeatherArmorMeta leatherMeta)) {
                return;
            }

            leatherMeta.setColor(color);
            itemStack.setItemMeta(leatherMeta);
        });
    }
}
