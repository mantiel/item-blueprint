package team.bytephoria.itemblueprint;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;

public final class TestSupport {

    private TestSupport() { }

    public static ConfigurationNode yaml(final String yaml) {
        try {
            return YamlConfigurationLoader.builder()
                    .source(() -> new BufferedReader(new StringReader(yaml)))
                    .build()
                    .load();
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static <T> T orThrow(final BlueprintResponse<T> response) {
        return response.orElseThrow();
    }

}
