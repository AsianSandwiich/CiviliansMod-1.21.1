package net.asian.civiliansmod.util;

import net.asian.civiliansmod.CiviliansMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

@Environment(EnvType.CLIENT)
public class NPCUtil {
    public static final Map<Integer, SkinIdentifier> waitingSync = new HashMap<>();
    public static final java.util.Set<Identifier> syncedSkinTextures = new java.util.HashSet<>();

    public static void clearSyncedSkins(MinecraftClient client) {
        waitingSync.clear();
        syncedSkinTextures.forEach(client.getTextureManager()::destroyTexture);
        syncedSkinTextures.clear();
    }


    static final List<SkinIdentifier> skins = new ArrayList<>();

    public static List<SkinIdentifier> getSkins() {
        return skins;
    }

    public static Map<SkinIdentifier, byte[]> images = new HashMap<>();

    public static boolean isSlim(int index) {
        return skins.get(index).slim();
    }


    private static void registerDefaultSkins() {
        MinecraftClient.getInstance().getResourceManager().findResources("textures/entity/npc/wide", path -> path.toString().endsWith(".png")).forEach((id, resource) -> {
            skins.add(new SkinIdentifier(id, false, false));
        });
    }

    private static void registerSlimSkins() {
        MinecraftClient.getInstance().getResourceManager().findResources("textures/entity/npc/slim", path -> path.toString().endsWith(".png")).forEach((id, resource) -> {
            skins.add(new SkinIdentifier(id, true, false));
        });
    }

    private static void registerDefaultCustomSkins() {
        try (var files = Files.list(FolderUtil.WIDE_SKIN_PATH)) {
            searchAndConvertSkins(files, false);
        } catch (
                IOException e) {
            CiviliansMod.LOGGER.error("error while listing skin files");
            e.printStackTrace();
        }
    }

    private static void registerSlimCustomSkins() {
        try (var files = Files.list(FolderUtil.SLIM_SKIN_PATH)) {
            searchAndConvertSkins(files, true);
        } catch (
                IOException e) {
            CiviliansMod.LOGGER.error("error while listing skin files");
            e.printStackTrace();
        }
    }

    public static SkinIdentifier getNPCTexture(int texture) {
        if (skins.isEmpty()) {
            CiviliansMod.LOGGER.error("Tried to get NPC skin but no skins are loaded!");
            return new SkinIdentifier(new Identifier("minecraft", "textures/entity/steve.png"), false, true);
        }

        if (texture < 0 || texture >= skins.size()) {
            CiviliansMod.LOGGER.warn("Invalid skin index {} (skins.size = {}). Using 0 as fallback.", texture, skins.size());
            texture = 0;
        }

        return skins.get(texture);
    }


    /**
     * method to refresh all the npc textures.
     */
    public static void refreshTextures() {
        var textures = MinecraftClient.getInstance().getTextureManager();
        images.keySet().forEach(skin -> textures.destroyTexture(skin.id()));
        images.clear();
        skins.clear();
        registerDefaultSkins();
        registerSlimSkins();

        registerDefaultCustomSkins();
        registerSlimCustomSkins();
    }


    /**
     * Method to convert an image to an Identifier used to display skins.
     * The method will verify for each file that it is a png file and that has the good dimension({@code 64x64} pixels
     *
     * @param files the {@code Stream<Path>} that represents the files in the directory.
     */
    private static void searchAndConvertSkins(Stream<@NotNull Path> files, boolean slim) {
        files.forEach((file) -> {
            if (!file.getFileName().toString().endsWith(".png")) return;
            try {
                NativeImage image = NativeImage.read(Files.readAllBytes(file));
                byte[] skin;
                try {
                    if (image.getHeight() != 64 || image.getWidth() != 64) {
                        image.close();
                        return;
                    }
                    skin = image.getBytes();
                } catch (IOException | RuntimeException e) {
                    image.close();
                    throw e;
                }

                Identifier textureId = new Identifier(CiviliansMod.MOD_ID, "custom_skin_" + UUID.randomUUID());
                MinecraftClient.getInstance().getTextureManager().registerTexture(textureId, new NativeImageBackedTexture(image));
                var identifier = new SkinIdentifier(textureId, slim, true);
                skins.add(identifier);
                images.put(identifier, skin);
            } catch (IOException | RuntimeException e) {
                CiviliansMod.LOGGER.error("Could not load custom skin {}", file, e);
            }
        });
    }

    public static void registerSkin(){

    }


}
