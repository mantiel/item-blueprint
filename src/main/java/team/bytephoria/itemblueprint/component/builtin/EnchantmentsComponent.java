package team.bytephoria.itemblueprint.component.builtin;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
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
 * Applies enchantments from a list of {@code id} and optional {@code level} entries, bypassing
 * level restrictions. On enchanted books the enchantments are stored as book enchantments so the
 * same component works for items and books.
 */
public final class EnchantmentsComponent implements ItemComponent {

    /**
     * Creates a new EnchantmentsComponent.
     */
    public EnchantmentsComponent() { }


    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The enchantments component must be a list of enchantments."
            );
        }

        final Registry<Enchantment> enchantmentRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        final List<CompiledEnchant> enchants = new ArrayList<>();

        int index = 0;
        for (final ConfigurationNode entry : configurationNode.childrenList()) {
            final BlueprintResponse<CompiledEnchant> enchantResponse = this.compileEnchant(entry, enchantmentRegistry);
            if (!enchantResponse.isSuccess()) {
                return enchantResponse.propagate("[" + index + "]");
            }

            enchants.add(enchantResponse.value());
            index++;
        }

        if (enchants.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        final List<CompiledEnchant> finalEnchants = List.copyOf(enchants);
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (meta instanceof final EnchantmentStorageMeta storageMeta) {
                    for (final CompiledEnchant enchant : finalEnchants) {
                        storageMeta.addStoredEnchant(enchant.enchantment(), enchant.level(), true);
                    }
                } else {
                    for (final CompiledEnchant enchant : finalEnchants) {
                        meta.addEnchant(enchant.enchantment(), enchant.level(), true);
                    }
                }
                return true;
            }
        });
    }

    private @NotNull BlueprintResponse<CompiledEnchant> compileEnchant(
            final @NotNull ConfigurationNode entry,
            final @NotNull Registry<Enchantment> enchantmentRegistry
    ) {
        if (!entry.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Enchantment entry must be a map."
            );
        }

        final BlueprintResponse<String> idResponse = ConfigNodes.requiredString(entry, "id");
        if (!idResponse.isSuccess()) {
            return idResponse.propagate("");
        }

        final Enchantment enchantment = ConfigNodes.registryValue(enchantmentRegistry, idResponse.value());
        if (enchantment == null) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "id", "Unknown enchantment '" + idResponse.value() + "'.");
        }

        final BlueprintResponse<Integer> levelResponse = ConfigNodes.intField(entry, "level", 1);
        if (!levelResponse.isSuccess()) {
            return levelResponse.propagate("");
        }
        final int level = levelResponse.value();
        if (level < 1 || level > 255) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "level",
                    "Enchantment level must be between 1 and 255 (got " + level + ")."
            );
        }

        return BlueprintResponse.success(new CompiledEnchant(enchantment, level));
    }

    private record CompiledEnchant(@NotNull Enchantment enchantment, int level) { }
}
