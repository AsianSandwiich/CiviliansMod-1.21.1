package net.asian.civiliansmod;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.ModEntities;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.entity.goal.CustomDoorGoal;
import net.asian.civiliansmod.entity.goal.NPCFollowPlayerGoal;
import net.asian.civiliansmod.entity.goal.NPCWanderGoal;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.asian.civiliansmod.gui.EditDialogueScreen;
import net.asian.civiliansmod.gui.AbstractNPCScreen;
import net.asian.civiliansmod.networking.NPCDataPayload;
import net.asian.civiliansmod.networking.payload.npc.dialogue.AddDialoguePayload;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload;
import net.asian.civiliansmod.networking.payload.npc.dialogue.EditDialoguePayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeBaseSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeSkinPayload;
import net.minecraft.util.Identifier;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.MouseInput;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.storage.NbtReadView;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class CiviliansClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var game = context.worldBuilder().create()) {
            var server = game.getServer();
            server.runCommand("recipe give @a civiliansmod:npc_totem");
            int id = server.computeOnServer(minecraft -> {
                var player = minecraft.getPlayerManager().getPlayerList().getFirst();
                var world = player.getEntityWorld();
                var villager = EntityType.VILLAGER.create(world, SpawnReason.COMMAND);
                require(villager != null, "Villager creation");
                villager.setPosition(player.getEntityPos().add(0, 0, 2));
                world.spawnEntity(villager);
                player.equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.NPC_TOTEM));
                player.setSneaking(true);
                require(UseEntityCallback.EVENT.invoker().interact(player, world, Hand.MAIN_HAND, villager, null).isAccepted(),
                        "Totem conversion");
                require(villager.isRemoved(), "Converted villager was removed");
                player.setSneaking(false);
                player.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                return world.getEntitiesByType(ModEntities.NPC_ENTITY, npc -> true).getFirst().getId();
            });
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity);
            var uuid = context.computeOnClient(client -> client.world.getEntityById(id).getUuid());

            context.getInput().holdKey(options -> options.sneakKey);
            context.waitFor(client -> client.player.isSneaking());
            context.waitTicks(3);
            context.runOnClient(client -> {
                client.interactionManager.interactEntity(client.player, client.world.getEntityById(id), Hand.MAIN_HAND);
            });
            context.waitForScreen(AbstractNPCScreen.class);
            context.getInput().releaseKey(options -> options.sneakKey);
            context.clickScreenButton("Dialogues");
            context.waitForScreen(CustomChatScreen.class);
            context.waitTicks(5);
            context.runOnClient(client -> {
                var screen = client.currentScreen;
                var firstDialogue = new Click(screen.width / 2.0 - 100, screen.height / 2.0 - 40, new MouseInput(0, 0));
                require(screen.mouseClicked(firstDialogue, false), "Dialogue row handles clicks");
            });
            context.waitForScreen(EditDialogueScreen.class);
            context.waitTicks(5);
            context.runOnClient(client -> client.setScreen(null));

            context.runOnClient(client -> {
                ClientPlayNetworking.send(new NPCDataPayload(uuid, "Port Test", false, true, true, 12));
                ClientPlayNetworking.send(new ChangeBaseSkinPayload(uuid, 44));
                ClientPlayNetworking.send(new AddDialoguePayload(uuid, "INTERACT", "en_us", "Port test dialogue", false));
            });
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity npc && npc.isBattleBuddy());
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity npc
                    && npc.getSkinManager().getIdSkin().id().getPath().endsWith("/slim_0.png"));
            byte[] skin = context.computeOnClient(client -> {
                var resource = Identifier.of("civiliansmod", "textures/entity/npc/wide/default_0.png");
                try (var stream = client.getResourceManager().open(resource)) {
                    return stream.readAllBytes();
                } catch (IOException exception) {
                    throw new UncheckedIOException(exception);
                }
            });
            context.runOnClient(client -> {
                ClientPlayNetworking.send(new ChangeSkinPayload(uuid, false, skin));
                ClientPlayNetworking.send(new EditDialoguePayload(uuid, "en_us", "INTERACT", 0, "Edited dialogue", false));
            });
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity npc
                    && npc.getSkinManager().getIdSkin().custom() && !npc.getSkinManager().isSlim());
            server.runOnServer(minecraft -> {
                var player = minecraft.getPlayerManager().getPlayerList().getFirst();
                var world = player.getEntityWorld();
                var npc = (NPCEntity) world.getEntity(uuid);
                require(npc.getName().getString().equals("Port Test"), "Name packet");
                require(npc.getFollowPlayer() == player, "Follow owner");
                require(npc.getMainHandStack().isOf(Items.STONE_SWORD), "Battle buddy sword");
                require(npc.getWanderRadius() == 12, "Wander radius packet");
                require(npc.getChatManager().getTranslatedDialogues("en_us").get(NpcChat.ChatReason.INTERACT)
                        .contains("Edited dialogue"), "Dialogue edit packet");
                require(new NPCFollowPlayerGoal(npc).canStart(), "Follow goal accepts the owner");
                var written = NbtWriteView.create(ErrorReporter.EMPTY, world.getRegistryManager());
                require(npc.saveData(written), "Civilian can be serialized");
                var restored = ModEntities.NPC_ENTITY.create(world, SpawnReason.LOAD);
                require(restored != null, "Saved civilian can be re-created");
                restored.readData(NbtReadView.create(ErrorReporter.EMPTY, world.getRegistryManager(), written.getNbt()));
                require(restored.getFollowPlayer() == player && restored.isBattleBuddy(), "Follow owner and battle mode persist");
                require(restored.getWanderCenter().equals(npc.getWanderCenter()) && restored.getWanderRadius() == 12,
                        "Wander center and radius persist");
                require(java.util.Arrays.equals(skin, restored.getSkinManager().getSkinByteArray()), "Custom skin persists");
                require(restored.getChatManager().getTranslatedDialogues("en_us").get(NpcChat.ChatReason.INTERACT)
                        .contains("Edited dialogue"), "Edited dialogue persists");

                var zombie = EntityType.ZOMBIE.create(world, SpawnReason.COMMAND);
                require(zombie != null, "Zombie creation");
                npc.damage(world, world.getDamageSources().mobAttack(zombie), 1000);
                require(npc.isDowned(), "Battle buddy downed");
            });
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity npc && npc.isDowned());
            context.waitTicks(5);
            context.runOnClient(client -> client.interactionManager.interactEntity(client.player, client.world.getEntityById(id), Hand.MAIN_HAND));
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity npc && !npc.isDowned());

            context.runOnClient(client -> {
                ClientPlayNetworking.send(new DeleteSelectedDialoguesPayload(uuid, "en_us", List.of(
                        new DeleteSelectedDialoguesPayload.Selection(NpcChat.ChatReason.INTERACT, false, 0, "Edited dialogue"))));
                ClientPlayNetworking.send(new NPCDataPayload(uuid, "Port Test", true, false, false, 12));
            });
            context.waitFor(client -> client.world.getEntityById(id) instanceof NPCEntity npc && npc.isPaused());
            server.runOnServer(minecraft -> {
                var world = minecraft.getOverworld();
                var npc = (NPCEntity) world.getEntity(uuid);
                require(!npc.getChatManager().getTranslatedDialogues("en_us")
                        .getOrDefault(NpcChat.ChatReason.INTERACT, List.of()).contains("Edited dialogue"), "Bulk dialogue deletion");
                require(!npc.isFollowing() && !npc.isBattleBuddy(), "Stay disables follow and battle mode");
                require(!npc.damage(world, world.getDamageSources().generic(), 1), "Stay prevents normal damage");
                require(!new NPCWanderGoal(npc).canStart(), "Stay disables wandering");

                var player = minecraft.getPlayerManager().getPlayerList().getFirst();
                player.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.LEAD));
                npc.interact(player, Hand.MAIN_HAND);
                require(npc.isLeashed(), "Civilian accepts a lead");
                npc.detachLeashWithoutDrop();

                npc.setPaused(false);
                var doorPos = npc.getBlockPos().east();
                var doorState = Blocks.OAK_DOOR.getDefaultState();
                world.setBlockState(doorPos.down(), Blocks.STONE.getDefaultState());
                world.setBlockState(doorPos, doorState);
                world.setBlockState(doorPos.up(), doorState.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
                var path = new Path(List.of(new PathNode(doorPos.getX(), doorPos.getY(), doorPos.getZ())), doorPos, true);
                require(npc.getNavigation().startMovingAlong(path, 1), "Door path is accepted");
                var goal = new CustomDoorGoal(npc);
                require(goal.canStart(), "Door goal finds a wooden door on the path");
                goal.tick();
                require(world.getBlockState(doorPos).get(DoorBlock.OPEN), "Civilian opens the door");
                npc.getNavigation().stop();
                npc.setPosition(Vec3d.ofBottomCenter(doorPos.east(3)));
                goal.tick();
                require(!world.getBlockState(doorPos).get(DoorBlock.OPEN), "Civilian closes the door after passing");
            });
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
