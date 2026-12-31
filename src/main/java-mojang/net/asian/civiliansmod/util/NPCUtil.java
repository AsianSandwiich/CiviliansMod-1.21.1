package net.asian.civiliansmod.util;

import java.util.HashSet;

import java.util.Set;

import net.asian.civiliansmod.CiviliansMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.UUID;
import java.util.stream.Stream;

@Environment(EnvType.CLIENT)
public class NPCUtil {
    public static final Map<Integer, SkinIdentifier> waitingSync = new HashMap<>();
    public static final Set<Identifier> syncedSkinTextures = new HashSet<>();

    public static void clearSyncedSkins(Minecraft client) {
        waitingSync.clear();
        syncedSkinTextures.forEach(client.getTextureManager()::release);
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
        Minecraft.getInstance().getResourceManager().listResources("textures/entity/npc/wide", path -> path.toString().endsWith(".png")).forEach((id, resource) -> {
            skins.add(new SkinIdentifier(id, false, false));
        });
    }

    private static void registerSlimSkins() {
        Minecraft.getInstance().getResourceManager().listResources("textures/entity/npc/slim", path -> path.toString().endsWith(".png")).forEach((id, resource) -> {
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
            return new SkinIdentifier(Identifier.fromNamespaceAndPath("minecraft", "textures/entity/steve.png"), false, true);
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
        AtomicInteger i = new AtomicInteger();
        files.forEach((file) -> {
            if (file.getFileName().toString().endsWith(".png")) {
                try {
                    InputStream stream = Files.newInputStream(file);
                    try {
                        byte[] skin = stream.readAllBytes();
                        stream.close();
                        try (NativeImage image = NativeImage.read(skin)) {
                            if (image.getHeight() != 64 || image.getWidth() != 64) {
                                return;
                            }
                            String textureName = "custom_skin_" + UUID.randomUUID();
                            var provider = new ExternalTextureProvider(TextureResources.from2dImage(() -> textureName, image));
                            Identifier textureId = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, textureName);
                            Minecraft.getInstance().getTextureManager().registerProvider(textureId, provider);
                            skins.add(new SkinIdentifier(textureId, slim, true));
                            images.put(skins.getLast(), skin);
                        }
                    } catch (Exception e) {
                        CiviliansMod.LOGGER.error("Error while converting skin files", e);
                    }

                } catch (IOException e) {
                    CiviliansMod.LOGGER.error("Error while converting skin files", e);
                }
            }
        });
    }

    public static void registerSkin(){

    }

}
