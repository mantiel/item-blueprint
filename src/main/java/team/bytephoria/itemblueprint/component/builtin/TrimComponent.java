package team.bytephoria.itemblueprint.component.builtin;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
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
 * Applies an armor trim from required {@code material} and {@code pattern} fields.
 */
public final class TrimComponent implements ItemComponent {

    /**
     * Creates a new TrimComponent.
     */
    public TrimComponent() { }


    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode) || !configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The trim component must be a map with 'material' and 'pattern'."
            );
        }

        final BlueprintResponse<String> materialResponse = ConfigNodes.requiredString(configurationNode, "material");
        if (!materialResponse.isSuccess()) {
            return materialResponse.propagate("");
        }

        final Registry<TrimMaterial> materialRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_MATERIAL);
        final TrimMaterial trimMaterial = ConfigNodes.registryValue(materialRegistry, materialResponse.value());
        if (trimMaterial == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "material", "Unknown trim material '" + materialResponse.value() + "'.");
        }

        final BlueprintResponse<String> patternResponse = ConfigNodes.requiredString(configurationNode, "pattern");
        if (!patternResponse.isSuccess()) {
            return patternResponse.propagate("");
        }

        final Registry<TrimPattern> trimPatternRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN);
        final TrimPattern trimPattern = ConfigNodes.registryValue(trimPatternRegistry, patternResponse.value());
        if (trimPattern == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "pattern", "Unknown trim pattern '" + patternResponse.value() + "'.");
        }

        final ArmorTrim trim = new ArmorTrim(trimMaterial, trimPattern);
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (meta instanceof final ArmorMeta armorMeta) {
                    armorMeta.setTrim(trim);
                    return true;
                }
                return false;
            }
        });
    }
}
