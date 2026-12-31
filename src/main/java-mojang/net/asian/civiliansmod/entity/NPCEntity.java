package net.asian.civiliansmod.entity;

import net.minecraft.world.entity.Entity;

import net.minecraft.world.entity.ai.navigation.PathNavigation;

import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;

import net.minecraft.world.entity.Pose;

import net.minecraft.world.entity.Mob;

import net.minecraft.world.entity.EntityDimensions;

import net.minecraft.tags.DamageTypeTags;

import net.minecraft.world.item.component.CustomData;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import net.minecraft.world.entity.EquipmentSlot;

import net.minecraft.util.Unit;

import net.minecraft.resources.Identifier;

import net.minecraft.core.component.DataComponents;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.asian.civiliansmod.entity.goal.NPCWanderGoal;

import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;

import net.asian.civiliansmod.entity.goal.NPCFollowPlayerGoal;

import net.minecraft.world.damagesource.DamageSource;

import net.minecraft.server.level.ServerLevel;

import net.asian.civiliansmod.CiviliansMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.asian.civiliansmod.chat.DefaultChat;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.goal.CustomDoorGoal;
import net.asian.civiliansmod.entity.goal.NPCAttackGoal;
import net.asian.civiliansmod.entity.goal.NPCDefendOwnerGoal;
import net.asian.civiliansmod.gui.CustomNPCScreen;
import net.asian.civiliansmod.gui.DefaultNPCScreen;
import net.asian.civiliansmod.gui.SlimNPCScreen;
import net.asian.civiliansmod.networking.payload.npc.dialogue.ClientDialogueSyncPayload;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DialogueSyncPayload;
import net.asian.civiliansmod.networking.payload.npc.dialogue.OpenScreenDialoguesPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ClientNpcSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.SyncSkinPayload;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.*;
import java.util.function.BiConsumer;

public class NPCEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> IS_PAUSED = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.BOOLEAN);
    private int regenerationCooldown = 0;
    private static final EntityDataAccessor<Boolean> IS_FOLLOWING = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.BOOLEAN);

    // NEW: Battle Buddy Mode
    private static final EntityDataAccessor<Boolean> IS_BATTLE_BUDDY = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_DOWNED = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.BOOLEAN);
    private static final String BATTLE_SWORD_TAG = "civiliansmod_battle_sword";
    private static final AttributeModifier BATTLE_HEALTH = new AttributeModifier(
            Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "battle_health"), 20, AttributeModifier.Operation.ADD_VALUE);
    private ItemStack stowedMainHand = ItemStack.EMPTY;
    private UUID followPlayerUuid;
    private boolean followSingleplayerHost;

    // NEW: Wander Radius
    private Vec3 wanderCenter;
    private static final EntityDataAccessor<Float> WANDER_RADIUS = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.FLOAT);

    // NEW: Trade Preset
    private static final EntityDataAccessor<String> TRADE_PRESET = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);

    int updateDialoguesTicks = 0;

    Set<UUID> sent;

    @Environment(EnvType.CLIENT)
    public boolean dialoguesReceived;

    public NameManager getNameManager() {
        return nameManager;
    }

    public SkinManager getSkinManager() {
        return skinManager;
    }

    public ChatManager getChatManager() { return chatManager; }

    NameManager nameManager = new NameManager(this);
    SkinManager skinManager = new SkinManager(this);
    ChatManager chatManager = new ChatManager(this);

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        SkinIdentifier skinIdentifier = NPCUtil.waitingSync.remove(this.getId());
        if (skinIdentifier != null) {
            this.skinManager.setIdSkin(skinIdentifier);
        }

        updateDialoguesTicks = 10;
    }

    public void syncSkinTo(ServerPlayer player) {
        byte[] customSkin = skinManager.getSkinByteArray();
        CustomPacketPayload payload = customSkin == null
                ? new SyncSkinPayload(getId(), skinManager.getBaseVariant())
                : new ClientNpcSkinPayload(getId(), skinManager.isSlimModel(), customSkin);
        if (ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public NPCEntity(EntityType<? extends PathfinderMob> entityType, Level world) {
        super(entityType, world);

        if (!this.level().isClientSide()) {
            this.setCustomNameVisible(true);
            this.sent = new HashSet<>();
        } else {
            this.dialoguesReceived = false;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        this.chatManager = new ChatManager(this);
        super.defineSynchedData(builder);
        builder.define(IS_PAUSED, false);
        builder.define(IS_FOLLOWING, false);
        builder.define(IS_BATTLE_BUDDY, false);
        builder.define(IS_DOWNED, false);
        builder.define(WANDER_RADIUS, 16.0F); // Default 16 block radius
        builder.define(TRADE_PRESET, "none"); // Default no trade preset
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    // NEW: Battle Buddy getters/setters
    public boolean isBattleBuddy() {
        return this.entityData.get(IS_BATTLE_BUDDY);
    }

    public boolean isDowned() {
        return entityData.get(IS_DOWNED);
    }

    @Override
    public boolean isEffectiveAi() {
        return !isDowned() && super.isEffectiveAi();
    }

    @Override
    protected boolean isImmobile() {
        return isDowned() || super.isImmobile();
    }

    @Override
    public boolean isPushable() {
        return !isDowned() && super.isPushable();
    }

    @Override
    public void push(Entity other) {
        // Let civilians on a route pass each other in single-block corridors.
        if (other instanceof NPCEntity civilian
                && (!getNavigation().isDone() || !civilian.getNavigation().isDone())) return;
        super.push(other);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isDowned() && super.canBeSeenAsEnemy();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions standing = super.getDefaultDimensions(pose);
        return isDowned() ? standing.scale(1.0F, 0.30F) : standing;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (IS_DOWNED.equals(accessor)) refreshDimensions();
    }

    private void setDowned(boolean downed) {
        entityData.set(IS_DOWNED, downed);
        if (downed) {
            getNavigation().stop();
            setTarget(null);
            setDeltaMovement(new Vec3(0, Math.min(0, getDeltaMovement().y), 0));
        }
    }

    public boolean canEnterBattleMode() {
        return isFollowing() && !isPaused();
    }

    public void setBattleBuddy(boolean enabled) {
        boolean active = enabled && canEnterBattleMode();
        boolean wasActive = isBattleBuddy();
        entityData.set(IS_BATTLE_BUDDY, active);
        if (level().isClientSide()) return;

        var health = getAttribute(Attributes.MAX_HEALTH);
        if (active) {
            boolean wasBoosted = health.hasModifier(BATTLE_HEALTH.id());
            if (!wasBoosted) health.addPermanentModifier(BATTLE_HEALTH);
            if (!wasActive && !wasBoosted) setHealth(getMaxHealth());
            equipBattleSword();
        } else {
            if (health.hasModifier(BATTLE_HEALTH.id())) {
                health.removeModifier(BATTLE_HEALTH.id());
                setHealth(Math.min(getHealth(), getMaxHealth()));
            }
            putAwayBattleSword();
            if (wasActive) {
                setTarget(null);
                getNavigation().stop();
            }
        }
    }

    private void equipBattleSword() {
        if (hasBattleSword()) return;
        stowedMainHand = getMainHandItem();
        ItemStack sword = new ItemStack(Items.STONE_SWORD);
        sword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        CustomData.update(DataComponents.CUSTOM_DATA, sword, tag -> tag.putBoolean(BATTLE_SWORD_TAG, true));
        setItemSlot(EquipmentSlot.MAINHAND, sword);
    }

    private boolean hasBattleSword() {
        return getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getBooleanOr(BATTLE_SWORD_TAG, false);
    }

    private void putAwayBattleSword() {
        if (!hasBattleSword()) return;
        setItemSlot(EquipmentSlot.MAINHAND, stowedMainHand);
        stowedMainHand = ItemStack.EMPTY;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        putAwayBattleSword();
        super.dropCustomDeathLoot(level, source, recentlyHit);
    }

    public Player getFollowPlayer() {
        Player assigned = followPlayerUuid == null ? null : level().getPlayerByUUID(followPlayerUuid);
        if (!(level() instanceof ServerLevel serverLevel)) return assigned;

        var server = serverLevel.getServer();
        var profile = server.getSingleplayerProfile();
        if (profile == null) return assigned;

        if (followSingleplayerHost) return serverLevel.getPlayerByUUID(profile.id());
        if (assigned != null) return assigned;

        // Older saves lack the host flag. Private IDE launches can generate a new offline profile each time.
        boolean oldLocalAssignment = followPlayerUuid == null
                || followPlayerUuid.equals(server.getWorldData().getSinglePlayerUUID())
                || FabricLoader.getInstance().isDevelopmentEnvironment();
        return !server.isPublished() && oldLocalAssignment ? serverLevel.getPlayerByUUID(profile.id()) : null;
    }

    public void updateFollowPlayer(boolean following, Player player) {
        if (!following) {
            followPlayerUuid = null;
            followSingleplayerHost = false;
        } else if (!isFollowing() || followPlayerUuid == null || getFollowPlayer() == player) {
            followPlayerUuid = player.getUUID();
            var profile = level() instanceof ServerLevel serverLevel ? serverLevel.getServer().getSingleplayerProfile() : null;
            followSingleplayerHost = profile != null && profile.id().equals(followPlayerUuid);
        }
        setFollowing(following);
    }

    // NEW: Wander Radius getters/setters
    public float getWanderRadius() {
        return this.entityData.get(WANDER_RADIUS);
    }

    public void setWanderRadius(float radius) {
        if (!Float.isFinite(radius)) return;
        float clamped = Math.clamp(radius, 1.0F, 64.0F);
        if (clamped != getWanderRadius() && !level().isClientSide()) {
            wanderCenter = position();
            getNavigation().stop();
        }
        entityData.set(WANDER_RADIUS, clamped);
    }

    public Vec3 getWanderCenter() {
        if (wanderCenter == null) {
            wanderCenter = position();
        }
        return wanderCenter;
    }

    // NEW: Trade Preset getters/setters
    public String getTradePreset() {
        return this.entityData.get(TRADE_PRESET);
    }

    public void setTradePreset(String preset) {
        this.entityData.set(TRADE_PRESET, preset);
    }

    public boolean isFollowing() {
        return this.entityData.get(IS_FOLLOWING);
    }

    public void setFollowing(boolean following) {
        this.entityData.set(IS_FOLLOWING, following);
        if (!following && isBattleBuddy()) setBattleBuddy(false);
    }

    public boolean isPaused() {
        return this.entityData.get(IS_PAUSED);
    }

    public void setPaused(boolean paused) {
        this.entityData.set(IS_PAUSED, paused);
        if (paused && isBattleBuddy()) setBattleBuddy(false);
        if (paused && !level().isClientSide()) {
            getNavigation().stop();
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput writeView) {
        super.addAdditionalSaveData(writeView);

        writeView.putBoolean("IsPaused", this.isPaused());
        writeView.putBoolean("IsFollowing", this.isFollowing());
        writeView.putBoolean("IsBattleBuddy", this.isBattleBuddy());
        if (isDowned()) writeView.putBoolean("IsDowned", true);
        writeView.putFloat("WanderRadius", this.getWanderRadius());
        writeView.store("WanderCenter", Vec3.CODEC, getWanderCenter());
        writeView.putString("TradePreset", this.getTradePreset());
        writeView.store("dialogues", Dialogue.Dialogues.CODEC, Dialogue.Dialogues.fromMap(chatManager.getDialogues()));
        if (!chatManager.getCustomDialogues().isEmpty()) {
            writeView.store("CustomDialogues", Dialogue.LanguageDialogue.CODEC,
                    Dialogue.LanguageDialogue.fromMap(chatManager.getCustomDialogues()));
        }
        this.skinManager.writeView(writeView);

        if (!stowedMainHand.isEmpty()) {
            writeView.store("StowedMainHand", ItemStack.CODEC, stowedMainHand);
        }
        if (followPlayerUuid != null) {
            writeView.store("FollowPlayerUUID", UUIDUtil.AUTHLIB_CODEC, followPlayerUuid);
        }
        if (followSingleplayerHost) {
            writeView.putBoolean("FollowSingleplayerHost", true);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput readView) {
        super.readAdditionalSaveData(readView);
        this.setPaused(readView.getBooleanOr("IsPaused", false));
        this.setFollowing(readView.getBooleanOr("IsFollowing", false));
        stowedMainHand = readView.read("StowedMainHand", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        boolean savedBattleMode = readView.getBooleanOr("IsBattleBuddy", false);
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (savedBattleMode && !health.hasModifier(BATTLE_HEALTH.id()) && health.getBaseValue() == 40.0) {
            // Older saves stored the boost in the base attribute.
            health.setBaseValue(20.0);
            health.addPermanentModifier(BATTLE_HEALTH);
        }
        this.setBattleBuddy(savedBattleMode);
        setDowned(isBattleBuddy() && readView.getBooleanOr("IsDowned", false));
        this.setWanderRadius(readView.getFloatOr("WanderRadius", 16.0F));
        wanderCenter = readView.read("WanderCenter", Vec3.CODEC).orElse(position());
        this.setTradePreset(readView.getStringOr("TradePreset", "none"));

        this.chatManager.setFromReadView(readView);
        this.skinManager.readNbt(readView);

        followSingleplayerHost = readView.getBooleanOr("FollowSingleplayerHost", false);
        followPlayerUuid = readView.read("FollowPlayerUUID", UUIDUtil.AUTHLIB_CODEC)
                .or(() -> readView.read("OwnerUUID", UUIDUtil.AUTHLIB_CODEC)).orElse(null);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0); // NEW: For battle buddy mode
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.getNodeEvaluator().setCanPassDoors(true);
        navigation.getNodeEvaluator().setCanOpenDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        // Battle Buddy goals (highest priority when active)
        this.targetSelector.addGoal(1, new NPCDefendOwnerGoal(this));
        this.goalSelector.addGoal(2, new NPCAttackGoal(this, 1.0, false));

        this.goalSelector.addGoal(3, new NPCFollowPlayerGoal(this));

        // Regular goals
        this.goalSelector.addGoal(4, new NPCWanderGoal(this));

        this.goalSelector.addGoal(6, new CustomDoorGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 4.0F, 1.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        // Target selector for battle buddy
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isBattleBuddy() && getLastHurtByMob() != getFollowPlayer() && super.canUse();
            }
        });
    }

    public boolean hasSentTo(UUID playerId) {
        return sent != null && sent.contains(playerId);
    }

    public void markSentTo(UUID playerId) {
        if (sent != null) {
            sent.add(playerId);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 hitPosition) {
        if (!isDowned()) return super.interact(player, hand, hitPosition);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide()) {
            if (getFollowPlayer() == player) {
                setHealth(getMaxHealth());
                damageCooldownTime = 20;
                hurtTime = 0;
                setDowned(false);
                player.sendOverlayMessage(Component.translatable("civilians.battle_buddy.revived", getDisplayName()));
            } else {
                player.sendOverlayMessage(Component.translatable("civilians.battle_buddy.revive_owner_only"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        CiviliansMod.LOGGER.info("[CiviliansMod] NPC interacted: {}", this.getId());

        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        ItemStack heldItem = player.getItemInHand(hand);
        if (heldItem.is(Items.LEAD) && !this.isVehicle()) {
            if (!this.level().isClientSide()) {
                if (this.canBeLeashedBy(player)) {
                    this.setLeashedTo(player, true);
                    return InteractionResult.SUCCESS;
                }
            }
        }

        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide()) {
                this.getNavigation().stop();

                if (player instanceof ServerPlayer serverPlayer && !hasSentTo(player.getUUID())) {
                    markSentTo(player.getUUID());
                    OpenScreenDialoguesPayload payload =
                            new OpenScreenDialoguesPayload(this.getId(), this.getChatManager().getDialogues());
                    ServerPlayNetworking.send(serverPlayer, payload);
                    CiviliansMod.LOGGER.info("[CiviliansMod] Sent dialogues for NPC {}", this.getId());
                }
                return InteractionResult.SUCCESS;
            } else {
                if (this.dialoguesReceived) {
                    CiviliansMod.LOGGER.info("[CiviliansMod] Opening GUI for NPC {}", this.getId());
                    openCustomNPCScreen();
                } else {
                    CiviliansMod.LOGGER.warn("[CiviliansMod] No dialogues yet for NPC {}", this.getId());
                }
                return InteractionResult.SUCCESS;
            }
        } else {
            if (!this.level().isClientSide()) {
                this.getNavigation().stop();
                speakTo(player, NpcChat.ChatReason.INTERACT);
            }
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        super.actuallyHurt(level, source, amount);
        // Damage has been applied, but vanilla has not started death processing yet.
        if (isBattleBuddy() && getHealth() <= 0 && source.getEntity() instanceof Mob
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(1.0F);
            setDowned(true);
            Player owner = getFollowPlayer();
            if (owner != null) {
                owner.sendOverlayMessage(Component.translatable("civilians.battle_buddy.downed", getDisplayName(), Component.keybind("key.use")));
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return ((isPaused() || isDowned()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
                || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isDowned()) setDeltaMovement(new Vec3(0, Math.min(0, getDeltaMovement().y), 0));
        if (hurt && source.getEntity() instanceof ServerPlayer attacker) {
            speakTo(attacker, NpcChat.ChatReason.HURT);
        }
        return hurt;
    }

    private void speakTo(Player player, NpcChat.ChatReason reason) {
        String language = CiviliansMod.playerLanguages.getOrDefault(player.getUUID(), "en_us");
        String dialogue = chatManager.getRandomChat(language, reason);
        Component name = getCustomName();
        player.sendOverlayMessage(Component.literal((name == null ? "NPC" : name.getString()) + ": " + dialogue));
    }

    @Environment(EnvType.CLIENT)
    public void openCustomNPCScreen() {
        SkinManager skinManager = getSkinManager();

        if (skinManager == null) return;

        // default skin
        if (skinManager.isSlim() && skinManager.isDefaultSkin()) {
            Minecraft.getInstance().gui.setScreen(new SlimNPCScreen(this));
        } else if (skinManager.isDefaultSkin()) {
            Minecraft.getInstance().gui.setScreen(new DefaultNPCScreen(this));
        } else {
            // Custom skin
            Minecraft.getInstance().gui.setScreen(new CustomNPCScreen(this));
        }
    }

    @Override
    public Vec3 getLeashOffset() {
        return new Vec3(0.0, 0.9, 0.0);
    }

    public boolean canBeLeashedBy(Player player) {
        return !this.isLeashed() && !player.isShiftKeyDown();
    }
}