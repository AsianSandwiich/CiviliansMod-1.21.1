package net.asian.civiliansmod;

import net.asian.civiliansmod.entity.ModEntities;
import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import java.awt.Color;

public class NPCConversionHandler {
    public static void register() {
        UseEntityCallback.EVENT.register(NPCConversionHandler::onEntityInteract);
    }

    private static InteractionResult onEntityInteract(net.minecraft.world.entity.player.Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hitResult) {
        if (!world.isClientSide() && hand == InteractionHand.MAIN_HAND) {
            if (entity instanceof Villager villager) {
                if (!player.isShiftKeyDown()) {
                    return InteractionResult.PASS;
                }
                ItemStack heldItem = player.getItemInHand(hand);

                if (villager.getVillagerData().profession().getRegisteredName().equals("minecraft:none")) {
                    if (heldItem.is(ModItems.NPC_TOTEM)) {
                        if (world instanceof ServerLevel serverWorld) {
                            try {
                                convertVillagerToNPC(villager, serverWorld, player);
                                if (!player.isCreative()) {
                                    heldItem.shrink(1);
                                }
                            } catch (Exception e) {
                                System.err.println("Error during NPC conversion: " + e.getMessage());
                                e.printStackTrace();
                            }
                            return InteractionResult.SUCCESS;
                        }
                    }
                } else {
                    player.sendOverlayMessage(Component.literal("This Villager is connected to a job site and cannot be converted."));
                }
            }
        }
        return InteractionResult.PASS;
    }

    private static void convertVillagerToNPC(Villager villager, ServerLevel world, net.minecraft.world.entity.player.Player player) {
        NPCEntity npcEntity = ModEntities.NPC_ENTITY.create(world, net.minecraft.world.entity.EntitySpawnReason.CONVERSION);

        if (npcEntity != null) {
            npcEntity.snapTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());

            if (villager.hasCustomName()) {
                npcEntity.setCustomName(villager.getCustomName());
                npcEntity.setCustomNameVisible(villager.isCustomNameVisible());
            }

            spawnRainbowParticles(villager.getX(), villager.getY() + 1, villager.getZ(), world);

            world.playSound(
                    null,
                    villager.blockPosition(),
                    ModSounds.NPC_CONVERSION_SOUND,
                    net.minecraft.sounds.SoundSource.PLAYERS,
                    1.0f,
                    1.0f
            );

            villager.discard();
            world.addFreshEntity(npcEntity);
            player.sendOverlayMessage(Component.literal("Villager has been successfully converted into an NPC!"));
        } else {
            System.err.println("Failed to convert Villager to NPCEntity!");
        }
    }

    private static void spawnRainbowParticles(double x, double y, double z, ServerLevel world) {
        for (float hue = 0; hue <= 1; hue += 0.1f) {
            int color = Color.HSBtoRGB(hue, 1.0F, 1.0F);
            DustParticleOptions rainbowParticle = new DustParticleOptions(
                    color,
                    1.0F
            );

            world.sendParticles(
                    rainbowParticle,
                    x, y, z,
                    10,
                    0.5, 0.5, 0.5,
                    0.01
            );
        }
    }
}