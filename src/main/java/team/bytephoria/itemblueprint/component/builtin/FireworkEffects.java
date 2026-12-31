package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared parser for firework effect maps used by the firework components.
 */
final class FireworkEffects {

    private FireworkEffects() { }

    static @NotNull BlueprintResponse<FireworkEffect> compile(final @NotNull ConfigurationNode entry) {
        if (!entry.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Firework effect must be a map."
            );
        }

        final BlueprintResponse<String> shapeResponse = ConfigNodes.stringField(entry, "shape", "ball");
        if (!shapeResponse.isSuccess()) {
            return shapeResponse.propagate("");
        }

        final FireworkEffect.Type shape = ConfigNodes.kebabToEnum(shapeResponse.value(), FireworkEffect.Type.class);
        if (shape == null) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    "shape",
                    "Unknown firework shape '" + shapeResponse.value() + "'."
            );
        }

        final BlueprintResponse<List<Color>> colorsResponse = readColors(entry, "colors", true);
        if (!colorsResponse.isSuccess()) {
            return colorsResponse.propagate("");
        }

        final BlueprintResponse<List<Color>> fadeResponse = readColors(entry, "fade-colors", false);
        if (!fadeResponse.isSuccess()) {
            return fadeResponse.propagate("");
        }

        final BlueprintResponse<Boolean> trailResponse = ConfigNodes.booleanField(entry, "trail", false);
        if (!trailResponse.isSuccess()) {
            return trailResponse.propagate("");
        }

        final BlueprintResponse<Boolean> flickerResponse = ConfigNodes.booleanField(entry, "flicker", false);
        if (!flickerResponse.isSuccess()) {
            return flickerResponse.propagate("");
        }

        final FireworkEffect effect = FireworkEffect.builder()
                .with(shape)
                .withColor(colorsResponse.value())
                .withFade(fadeResponse.value())
                .trail(trailResponse.value())
                .flicker(flickerResponse.value())
                .build();

        return BlueprintResponse.success(effect);
    }

    private static @NotNull BlueprintResponse<List<Color>> readColors(
            final @NotNull ConfigurationNode entry,
            final @NotNull String field,
            final boolean required
    ) {
        final ConfigurationNode colorsNode = entry.node(field);
        if (ConfigNodes.isAbsent(colorsNode)) {
            if (required) {
                return BlueprintResponse.error(
                        BlueprintResult.MISSING_FIELD,
                        field,
                        "Firework effect requires at least one color in '" + field + "'."
                );
            }

            return BlueprintResponse.success(List.of());
        }

        if (!colorsNode.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    field,
                    "Field '" + field + "' must be a list of hex colors."
            );
        }

        final List<Color> colors = new ArrayList<>();
        int index = 0;
        for (final ConfigurationNode colorNode : colorsNode.childrenList()) {
            if (colorNode.isMap() || colorNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        field + "[" + index + "]",
                        "Color must be a hex string."
                );
            }

            final String rawColor = colorNode.getString("");
            final Color color = ConfigNodes.parseHexColor(rawColor);
            if (color == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        field + "[" + index + "]",
                        "'" + rawColor + "' is not a valid hex color."
                );
            }

            colors.add(color);
            index++;
        }

        if (required && colors.isEmpty()) {
            return BlueprintResponse.error(
                    BlueprintResult.MISSING_FIELD,
                    field,
                    "Firework effect requires at least one color in '" + field + "'."
            );
        }

        return BlueprintResponse.success(List.copyOf(colors));
    }
}
