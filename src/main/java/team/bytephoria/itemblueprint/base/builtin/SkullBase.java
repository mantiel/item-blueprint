package team.bytephoria.itemblueprint.base.builtin;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.base.ItemBase;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class SkullBase implements ItemBase {

    @Override
    public @NotNull BlueprintResponse<CompiledBase> compile(final @NotNull ConfigurationNode node) {
        final BlueprintResponse<String> sourceResponse = ConfigNodes.requiredString(node, "source");
        if (!sourceResponse.isSuccess()) {
            return sourceResponse.propagate("source");
        }

        final BlueprintResponse<String> valueResponse = ConfigNodes.requiredString(node, "value");
        if (!valueResponse.isSuccess()) {
            return valueResponse.propagate("value");
        }

        final String source = Objects.requireNonNull(sourceResponse.value()).toLowerCase(Locale.ROOT);
        if (!source.equals("player") && !source.equals("base64") && !source.equals("texture-id")) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "source", "'source' must be one of: player, base64, texture-id.");
        }

        final String rawValue = valueResponse.value();
        return BlueprintResponse.success(context -> {
            final String resolvedValue = context.resolve(rawValue);
            final ItemStack itemStack = new ItemStack(Material.PLAYER_HEAD);
            final SkullMeta meta = (SkullMeta) itemStack.getItemMeta();

            if (meta != null) {
                switch (source) {
                    case "player" -> meta.setPlayerProfile(this.profileForName(resolvedValue));
                    case "base64" -> meta.setPlayerProfile(this.profileFromBase64(resolvedValue));
                    case "texture-id" -> meta.setPlayerProfile(this.profileFromTextureId(resolvedValue));
                    default -> throw new IllegalStateException("Unreachable: source already validated.");
                }

                itemStack.setItemMeta(meta);
            }

            return itemStack;
        });
    }

    private @NotNull PlayerProfile profileForName(final @NotNull String playerName) {
        final Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return online.getPlayerProfile();
        }

        return Bukkit.createProfile(playerName);
    }

    private @NotNull PlayerProfile profileFromBase64(final @NotNull String base64Texture) {
        final PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID());
        profile.setProperty(new ProfileProperty("textures", base64Texture));
        return profile;
    }

    private @NotNull PlayerProfile profileFromTextureId(final @NotNull String textureId) {
        final String url = "https://textures.minecraft.net/texture/" + textureId;
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        final String base64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return this.profileFromBase64(base64);
    }
}
