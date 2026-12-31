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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Base that builds player heads from a Bukkit {@link org.bukkit.inventory.meta.SkullMeta}
 * profile. Requires {@code source} ({@code player}, {@code base64} or {@code texture-id}) and
 * {@code value}; values may contain placeholders.
 * <p>
 * Static values precompute their deterministic UUID and profile property at compile time.
 * Dynamic {@code base64} and {@code texture-id} values are cached in a bounded per-base cache so
 * repeated placeholder values do not rebuild the same profile data on every build.
 */
public final class SkullBase implements ItemBase {

    /**
     * Creates a new SkullBase.
     */
    public SkullBase() { }

    private static final Pattern TEXTURE_ID_PATTERN = Pattern.compile("^[0-9a-fA-F]{64}$");
    private static final Pattern PLAYER_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final int DYNAMIC_CACHE_SIZE = 128;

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
        final boolean hasPlaceholders = BlueprintContext.hasPlaceholders(rawValue);
        @Nullable ProfileData resolvedStaticProfileData = null;
        if (!hasPlaceholders) {
            switch (source) {
                case "player" -> {
                    if (!PLAYER_NAME_PATTERN.matcher(staticValue).matches()) {
                        return BlueprintResponse.error(
                                BlueprintResult.INVALID_VALUE,
                                "value",
                                "'" + rawValue + "' is not a valid player name."
                        );
                    }

                    resolvedStaticProfileData = profileDataForName(staticValue);
                }

                case "base64" -> {
                    if (!isValidBase64(staticValue)) {
                        return BlueprintResponse.error(
                                BlueprintResult.INVALID_VALUE,
                                "value",
                                "Field 'value' is not valid base64."
                        );
                    }

                    resolvedStaticProfileData = profileDataFromBase64(staticValue);
                }

                case "texture-id" -> {
                    if (!TEXTURE_ID_PATTERN.matcher(staticValue).matches()) {
                        return BlueprintResponse.error(
                                BlueprintResult.INVALID_VALUE,
                                "value",
                                "'" + rawValue + "' is not a valid texture id (expected 64 hexadecimal characters)."
                        );
                    }

                    resolvedStaticProfileData = profileDataFromTextureId(staticValue);
                }

                default -> throw new IllegalStateException("Unreachable: source already validated.");
            }
        }

        final @Nullable ProfileData staticProfileData = resolvedStaticProfileData;
        final ProfileCache base64Cache = new ProfileCache(DYNAMIC_CACHE_SIZE);
        final ProfileCache textureIdCache = new ProfileCache(DYNAMIC_CACHE_SIZE);

        return BlueprintResponse.success(context -> {
            final @Nullable PlayerProfile profile;
            if (staticProfileData != null) {
                profile = source.equals("player")
                        ? resolvePlayerProfile(staticValue, staticProfileData)
                        : staticProfileData.createProfile();
            } else {
                final String resolvedValue = context.resolve(rawValue).trim();
                profile = switch (source) {
                    case "player" -> PLAYER_NAME_PATTERN.matcher(resolvedValue).matches()
                            ? resolvePlayerProfile(resolvedValue, null)
                            : null;

                    case "base64" -> {
                        final @Nullable ProfileData data = base64Cache.getOrCompute(
                                resolvedValue,
                                () -> isValidBase64(resolvedValue) ? profileDataFromBase64(resolvedValue) : null
                        );

                        yield data != null ? data.createProfile() : null;
                    }

                    case "texture-id" -> {
                        final @Nullable ProfileData data = textureIdCache.getOrCompute(
                                resolvedValue,
                                () -> TEXTURE_ID_PATTERN.matcher(resolvedValue).matches()
                                        ? profileDataFromTextureId(resolvedValue)
                                        : null
                        );

                        yield data != null ? data.createProfile() : null;
                    }
                    default -> throw new IllegalStateException("Unreachable: source already validated.");
                };
            }

            final ItemStack itemStack = new ItemStack(Material.PLAYER_HEAD);
            if (profile == null) {
                return itemStack;
            }

            final ItemMeta itemMeta = itemStack.getItemMeta();
            if (!(itemMeta instanceof final SkullMeta meta)) {
                return itemStack;
            }

            meta.setPlayerProfile(profile);
            itemStack.setItemMeta(meta);
            return itemStack;
        });
    }

    private static @NotNull PlayerProfile resolvePlayerProfile(
            final @NotNull String playerName,
            final @Nullable ProfileData offlineFallback
    ) {
        final Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return online.getPlayerProfile();
        }

        final ProfileData offlineData = offlineFallback != null
                ? offlineFallback
                : profileDataForName(playerName);

        return offlineData.createProfile();
    }

    private static @NotNull ProfileData profileDataForName(final @NotNull String playerName) {
        final UUID offlineId = UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
        return new ProfileData(offlineId, playerName, null);
    }

    private static @NotNull ProfileData profileDataFromBase64(final @NotNull String base64Texture) {
        final UUID id = UUID.nameUUIDFromBytes(("item-blueprint:textures:" + base64Texture).getBytes(StandardCharsets.UTF_8));
        return new ProfileData(id, null, new ProfileProperty("textures", base64Texture));
    }

    private static @NotNull ProfileData profileDataFromTextureId(final @NotNull String textureId) {
        final String url = "https://textures.minecraft.net/texture/" + textureId;
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        final String base64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return profileDataFromBase64(base64);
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

    private record ProfileData(
            @NotNull UUID id,
            @Nullable String name,
            @Nullable ProfileProperty property
    ) {

        @NotNull PlayerProfile createProfile() {
            final PlayerProfile profile = this.name != null
                    ? Bukkit.createProfile(this.id, this.name)
                    : Bukkit.createProfile(this.id);
            if (this.property != null) {
                profile.setProperty(this.property);
            }

            return profile;
        }
    }

    private static final class ProfileCache {

        private final int maxEntries;
        private final Map<String, ProfileData> entries;

        private ProfileCache(final int maxEntries) {
            this.maxEntries = maxEntries;
            this.entries = new LinkedHashMap<>(16, 0.75f, true);
        }

        private synchronized @Nullable ProfileData getOrCompute(
                final @NotNull String key,
                final @NotNull Supplier<ProfileData> factory
        ) {
            ProfileData data = this.entries.get(key);
            if (data != null) {
                return data;
            }

            data = factory.get();
            if (data == null) {
                return null;
            }

            this.entries.put(key, data);
            if (this.entries.size() > this.maxEntries) {
                final var iterator = this.entries.entrySet().iterator();
                if (iterator.hasNext()) {
                    iterator.next();
                    iterator.remove();
                }
            }

            return data;
        }
    }

}
