package team.bytephoria.itemblueprint.component.builtin;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.DyeColor;
import org.bukkit.Registry;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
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
 * Applies banner patterns from a list of {@code pattern} and {@code color} entries.
 */
public final class BannerPatternsComponent implements ItemComponent {

    /**
     * Creates a new BannerPatternsComponent.
     */
    public BannerPatternsComponent() { }


    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The banner-patterns component must be a list of patterns."
            );
        }

        final Registry<PatternType> patternTypeRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.BANNER_PATTERN);
        final List<Pattern> patterns = new ArrayList<>();

        int index = 0;
        for (final ConfigurationNode entry : configurationNode.childrenList()) {
            final BlueprintResponse<Pattern> patternResponse = this.compilePattern(entry, patternTypeRegistry);
            if (!patternResponse.isSuccess()) {
                return patternResponse.propagate("[" + index + "]");
            }

            patterns.add(patternResponse.value());
            index++;
        }

        if (patterns.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        final List<Pattern> finalPatterns = List.copyOf(patterns);
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                if (meta instanceof final BannerMeta bannerMeta) {
                    for (final Pattern pattern : finalPatterns) {
                        bannerMeta.addPattern(pattern);
                    }

                    return true;
                }

                return false;
            }
        });
    }

    private @NotNull BlueprintResponse<Pattern> compilePattern(
            final @NotNull ConfigurationNode entry,
            final @NotNull Registry<PatternType> patternTypeRegistry
    ) {
        if (!entry.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Banner pattern entry must be a map."
            );
        }

        final BlueprintResponse<String> patternIdResponse = ConfigNodes.requiredString(entry, "pattern");
        if (!patternIdResponse.isSuccess()) {
            return patternIdResponse.propagate("");
        }

        final PatternType patternType = ConfigNodes.registryValue(patternTypeRegistry, patternIdResponse.value());
        if (patternType == null) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "pattern",
                    "Unknown banner pattern '" + patternIdResponse.value() + "'."
            );
        }

        final BlueprintResponse<String> colorResponse = ConfigNodes.requiredString(entry, "color");
        if (!colorResponse.isSuccess()) {
            return colorResponse.propagate("");
        }

        final DyeColor color = ConfigNodes.kebabToEnum(colorResponse.value(), DyeColor.class);
        if (color == null) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "color",
                    "Unknown dye color '" + colorResponse.value() + "'."
            );
        }

        return BlueprintResponse.success(new Pattern(color, patternType));
    }
}
