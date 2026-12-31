package team.bytephoria.itemblueprint.base.builtin;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.base.ItemBase;
import team.bytephoria.itemblueprint.util.ConfigNodes;

/**
 * Base that builds items from a Bukkit {@link org.bukkit.Material} named in the {@code material}
 * field. Only item materials (not air or blocks without an item form) are accepted.
 */
public final class MaterialBase implements ItemBase {

    /**
     * Creates a new MaterialBase.
     */
    public MaterialBase() { }


    @Override
    public @NotNull BlueprintResponse<CompiledBase> compile(final @NotNull ConfigurationNode node) {
        final BlueprintResponse<String> materialNameResponse = ConfigNodes.requiredString(node, "material");
        if (!materialNameResponse.isSuccess()) {
            return materialNameResponse.propagate("");
        }

        final String rawMaterial = materialNameResponse.value();
        final Material material = ConfigNodes.materialByName(rawMaterial);
        if (material == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "material", "Unknown material '" + rawMaterial + "'.");
        }

        if (!material.isItem()) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "material", "Material '" + rawMaterial + "' is not an item.");
        }

        if (material.isAir()) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "material", "Material '" + rawMaterial + "' cannot be used as an item base.");
        }

        return BlueprintResponse.success(context -> new ItemStack(material));
    }

}
