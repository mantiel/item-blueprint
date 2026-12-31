package team.bytephoria.itemblueprint.base.builtin;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.base.ItemBase;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Base that builds player heads from a Bukkit {@link org.bukkit.inventory.meta.SkullMeta}
 * profile. Requires {@code source} ({@code player}, {@code base64} or {@code texture-id}) and
 * {@code value}; values may contain placeholders.
 */
public final class SkullBase implements ItemBase {

    /**
     * Creates a new SkullBase.
     */
    public SkullBase() { }


    private static final Pattern TEXTURE_ID_PATTERN = Pattern.compile("^[0-9a-fA-F]{64}$");
    private static final Pattern PLAYER_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{1,16}$");

    @Override
    public @NotNull BlueprintResponse<CompiledBase> compile(final @NotNull ConfigurationNode node) {
        final BlueprintResponse<String> sourceResponse = ConfigNodes.requiredString(node, "source");
        if (!sourceResponse.isSuccess()) {
            return sourceResponse.propagate("");
        }

        final BlueprintResponse<String> valueResponse = ConfigNodes.requiredString(node, "value");
        if (!valueResponse.isSuccess()) {
            return valueResponse.propagate("");
        }

        final String source = sourceResponse.value().trim().toLowerCase(Locale.ROOT);
        if (!source.equals("player") && !source.equals("base64") && !source.equals("texture-id")) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "source", "'source' must be one of: player, base64, texture-id.");
        }

        final String rawValue = valueResponse.value();
        final String staticValue = rawValue.trim();
        if (!BlueprintContext.hasPlaceholders(rawValue)) {
            switch (source) {
                case "player" -> {
                    if (!PLAYER_NAME_PATTERN.matcher(staticValue).matches()) {
                        return BlueprintResponse.error(
                                BlueprintResult.INVALID_VALUE,
                                "value",
                                "'" + rawValue + "' is not a valid player name."
                        );
                    }
                }
                case "base64" -> {
                    if (!isValidBase64(staticValue)) {
                        return BlueprintResponse.error(
                                BlueprintResult.INVALID_VALUE,
                                "value",
                                "Field 'value' is not valid base64."
                        );
                    }
                }
                case "texture-id" -> {
                    if (!TEXTURE_ID_PATTERN.matcher(staticValue).matches()) {
                        return BlueprintResponse.error(
                                BlueprintResult.INVALID_VALUE,
                                "value",
                                "'" + rawValue + "' is not a valid texture id (expected 64 hexadecimal characters)."
                        );
                    }
                }
                default -> throw new IllegalStateException("Unreachable: source already validated.");
            }
        }

        return BlueprintResponse.success(context -> {
            final String resolvedValue = context.resolve(rawValue).trim();
            final ItemStack itemStack = new ItemStack(Material.PLAYER_HEAD);
            final ItemMeta itemMeta = itemStack.getItemMeta();
            if (!(itemMeta instanceof final SkullMeta meta)) {
                return itemStack;
            }

            final @Nullable PlayerProfile profile = switch (source) {
                case "player" -> PLAYER_NAME_PATTERN.matcher(resolvedValue).matches() ? profileForName(resolvedValue) : null;
                case "base64" -> isValidBase64(resolvedValue) ? profileFromBase64(resolvedValue) : null;
                case "texture-id" -> TEXTURE_ID_PATTERN.matcher(resolvedValue).matches() ? profileFromTextureId(resolvedValue) : null;
                default -> throw new IllegalStateException("Unreachable: source already validated.");
            };

            if (profile != null) {
                meta.setPlayerProfile(profile);
                itemStack.setItemMeta(meta);
            }

            return itemStack;
        });
    }

    private static @NotNull PlayerProfile profileForName(final @NotNull String playerName) {
        final Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return online.getPlayerProfile();
        }

        final UUID offlineId = UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
        return Bukkit.createProfile(offlineId, playerName);
    }

    private static @NotNull PlayerProfile profileFromBase64(final @NotNull String base64Texture) {
        final UUID id = UUID.nameUUIDFromBytes(("item-blueprint:textures:" + base64Texture).getBytes(StandardCharsets.UTF_8));
        final PlayerProfile profile = Bukkit.createProfile(id);
        profile.setProperty(new ProfileProperty("textures", base64Texture));
        return profile;
    }

    private static @NotNull PlayerProfile profileFromTextureId(final @NotNull String textureId) {
        final String url = "https://textures.minecraft.net/texture/" + textureId;
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        final String base64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return profileFromBase64(base64);
    }

    private static boolean isValidBase64(final @NotNull String raw) {
        if (raw.isEmpty()) {
            return false;
        }

        try {
            Base64.getDecoder().decode(raw);
            return true;
        } catch (final IllegalArgumentException exception) {
            return false;
        }
    }

}
