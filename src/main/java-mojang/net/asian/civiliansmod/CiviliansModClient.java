package net.asian.civiliansmod;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.networking.CustomS2CNetworking;
import net.asian.civiliansmod.networking.PlayerLanguagePayload;
import net.asian.civiliansmod.util.FolderUtil;
import net.asian.civiliansmod.custom_skins.SkinFolderManager;
import net.asian.civiliansmod.entity.ModEntities;
import net.asian.civiliansmod.util.NPCUtil;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.asian.civiliansmod.renderer.NPCRenderer;
import net.asian.civiliansmod.model.NPCModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

public class CiviliansModClient implements ClientModInitializer {

    public static final ModelLayerLocation WIDE_ENTITY_MODEL_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath("civiliansmod", "npc_default"), "main");

    public static final ModelLayerLocation SLIM_ENTITY_MODEL_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath("civiliansmod", "npc_slim"), "main");

    @Override
    public void onInitializeClient() {
        SkinFolderManager.register();

        EntityRendererProvider<NPCEntity> renderer = NPCRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.NPC_ENTITY), renderer);

        ModelLayerRegistry.registerModelLayer(WIDE_ENTITY_MODEL_LAYER, () -> LayerDefinition.create(NPCModel.getTexturedModelData( CubeDeformation.NONE, false), 64, 64));

        ModelLayerRegistry.registerModelLayer(SLIM_ENTITY_MODEL_LAYER, () -> LayerDefinition.create(NPCModel.getTexturedModelData( CubeDeformation.NONE, true), 64, 64));

        //Since some libraries and minecraft methods are not registered during the client initializer,
        //we gather the textures when a client joins a server.
        ClientPlayConnectionEvents.INIT.register((phase, listener) -> {
            FolderUtil.init();

            NPCUtil.refreshTextures();
            NpcChat.registerChat();
        });

        CustomS2CNetworking.intialize();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> NPCUtil.clearSyncedSkins(client));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            String lang = client.getLanguageManager().getSelected();
            sender.sendPacket(new PlayerLanguagePayload(client.player.getUUID(), lang));
        });
        CiviliansMod.LOGGER.info("[CiviliansMod] Model layers registered!");
    }
}