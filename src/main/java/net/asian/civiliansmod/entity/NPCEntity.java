package net.asian.civiliansmod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.component.type.UnbreakableComponent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.Identifier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.network.packet.CustomPayload;
import net.asian.civiliansmod.entity.goal.NPCWanderGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.asian.civiliansmod.entity.goal.NPCFollowPlayerGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.goal.CustomDoorGoal;
import net.asian.civiliansmod.entity.goal.NPCAttackGoal;
import net.asian.civiliansmod.entity.goal.NPCDefendOwnerGoal;
import net.asian.civiliansmod.gui.CustomNPCScreen;
import net.asian.civiliansmod.gui.DefaultNPCScreen;
import net.asian.civiliansmod.gui.SlimNPCScreen;
import net.asian.civiliansmod.networking.payload.npc.dialogue.OpenScreenDialoguesPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ClientNpcSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.SyncSkinPayload;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Uuids;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.text.Text;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.math.Vec3d;
import java.util.*;

public class NPCEntity extends PathAwareEntity {
    private static final com.mojang.serialization.Codec<UUID> FOLLOW_UUID_CODEC =
            com.mojang.serialization.Codec.withAlternative(Uuids.CODEC, Uuids.STRING_CODEC);
    private static final TrackedData<Boolean> IS_PAUSED = DataTracker.registerData(NPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> IS_FOLLOWING = DataTracker.registerData(NPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    // NEW: Battle Buddy Mode
    private static final TrackedData<Boolean> IS_BATTLE_BUDDY = DataTracker.registerData(NPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> IS_DOWNED = DataTracker.registerData(NPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final String BATTLE_SWORD_TAG = "civiliansmod_battle_sword";
    private static final EntityAttributeModifier BATTLE_HEALTH = new EntityAttributeModifier(
            Identifier.of(CiviliansMod.MOD_ID, "battle_health"), 20, EntityAttributeModifier.Operation.ADD_VALUE);
    private ItemStack stowedMainHand = ItemStack.EMPTY;
    private UUID followPlayerUuid;
    private boolean followSingleplayerHost;

    // NEW: Wander Radius
    private Vec3d wanderCenter;
    private static final TrackedData<Float> WANDER_RADIUS = DataTracker.registerData(NPCEntity.class, TrackedDataHandlerRegistry.FLOAT);

    // NEW: Trade Preset
    private static final TrackedData<String> TRADE_PRESET = DataTracker.registerData(NPCEntity.class, TrackedDataHandlerRegistry.STRING);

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
    public void onSpawnPacket(EntitySpawnS2CPacket packet) {
        super.onSpawnPacket(packet);
        SkinIdentifier skinIdentifier = NPCUtil.waitingSync.remove(this.getId());
        if (skinIdentifier != null) {
            this.skinManager.setIdSkin(skinIdentifier);
        }

    }

    public void syncSkinTo(ServerPlayerEntity player) {
        byte[] customSkin = skinManager.getSkinByteArray();
        CustomPayload payload = customSkin == null
                ? new SyncSkinPayload(getId(), skinManager.getBaseVariant())
                : new ClientNpcSkinPayload(getId(), skinManager.isSlimModel(), customSkin);
        if (ServerPlayNetworking.canSend(player, payload.getId())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public NPCEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);

        if (!this.getWorld().isClient()) {
            this.setCustomNameVisible(true);
            this.sent = new HashSet<>();
        } else {
            this.dialoguesReceived = false;
        }
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        this.chatManager = new ChatManager(this);
        super.initDataTracker(builder);
        builder.add(IS_PAUSED, false);
        builder.add(IS_FOLLOWING, false);
        builder.add(IS_BATTLE_BUDDY, false);
        builder.add(IS_DOWNED, false);
        builder.add(WANDER_RADIUS, 16.0F); // Default 16 block radius
        builder.add(TRADE_PRESET, "none"); // Default no trade preset
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    // NEW: Battle Buddy getters/setters
    public boolean isBattleBuddy() {
        return this.dataTracker.get(IS_BATTLE_BUDDY);
    }

    public boolean isDowned() {
        return dataTracker.get(IS_DOWNED);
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
    public void pushAwayFrom(Entity other) {
        // Let civilians on a route pass each other in single-block corridors.
        if (other instanceof NPCEntity civilian
                && (!getNavigation().isIdle() || !civilian.getNavigation().isIdle())) return;
        super.pushAwayFrom(other);
    }

    @Override
    protected EntityDimensions getBaseDimensions(EntityPose pose) {
        EntityDimensions standing = super.getBaseDimensions(pose);
        return isDowned() ? standing.scaled(1.0F, 0.30F) : standing;
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> accessor) {
        super.onTrackedDataSet(accessor);
        if (IS_DOWNED.equals(accessor)) calculateDimensions();
    }

    private void setDowned(boolean downed) {
        dataTracker.set(IS_DOWNED, downed);
        if (downed) {
            getNavigation().stop();
            setTarget(null);
            setVelocity(new Vec3d(0, Math.min(0, getVelocity().y), 0));
        }
    }

    public boolean canEnterBattleMode() {
        return isFollowing() && !isPaused();
    }

    public void setBattleBuddy(boolean enabled) {
        boolean active = enabled && canEnterBattleMode();
        boolean wasActive = isBattleBuddy();
        dataTracker.set(IS_BATTLE_BUDDY, active);
        if (getWorld().isClient()) return;

        var health = getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (active) {
            boolean wasBoosted = health.hasModifier(BATTLE_HEALTH.id());
            if (!wasBoosted) health.addPersistentModifier(BATTLE_HEALTH);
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
        stowedMainHand = getMainHandStack();
        ItemStack sword = new ItemStack(Items.STONE_SWORD);
        sword.set(DataComponentTypes.UNBREAKABLE, new UnbreakableComponent(true));
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, sword, tag -> tag.putBoolean(BATTLE_SWORD_TAG, true));
        equipStack(EquipmentSlot.MAINHAND, sword);
    }

    private boolean hasBattleSword() {
        return getMainHandStack().getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT)
                .copyNbt().getBoolean(BATTLE_SWORD_TAG);
    }

    private void putAwayBattleSword() {
        if (!hasBattleSword()) return;
        equipStack(EquipmentSlot.MAINHAND, stowedMainHand);
        stowedMainHand = ItemStack.EMPTY;
    }

    @Override
    protected void dropEquipment(ServerWorld level, DamageSource source, boolean recentlyHit) {
        putAwayBattleSword();
        super.dropEquipment(level, source, recentlyHit);
    }

    public PlayerEntity getFollowPlayer() {
        PlayerEntity assigned = followPlayerUuid == null ? null : getWorld().getPlayerByUuid(followPlayerUuid);
        if (!(getWorld() instanceof ServerWorld serverLevel)) return assigned;

        var server = serverLevel.getServer();
        var profile = server.getHostProfile();
        if (profile == null) return assigned;

        if (followSingleplayerHost) return serverLevel.getPlayerByUuid(profile.getId());
        if (assigned != null) return assigned;

        // Older saves lack the host flag. Private IDE launches can generate a new offline profile each time.
        boolean oldLocalAssignment = followPlayerUuid == null
                || FabricLoader.getInstance().isDevelopmentEnvironment();
        return !server.isRemote() && oldLocalAssignment ? serverLevel.getPlayerByUuid(profile.getId()) : null;
    }

    public void updateFollowPlayer(boolean following, PlayerEntity player) {
        if (!following) {
            followPlayerUuid = null;
            followSingleplayerHost = false;
        } else if (!isFollowing() || followPlayerUuid == null || getFollowPlayer() == player) {
            followPlayerUuid = player.getUuid();
            var profile = getWorld() instanceof ServerWorld serverLevel ? serverLevel.getServer().getHostProfile() : null;
            followSingleplayerHost = profile != null && profile.getId().equals(followPlayerUuid);
        }
        setFollowing(following);
    }

    // NEW: Wander Radius getters/setters
    public float getWanderRadius() {
        return this.dataTracker.get(WANDER_RADIUS);
    }

    public void setWanderRadius(float radius) {
        if (!Float.isFinite(radius)) return;
        float clamped = MathHelper.clamp(radius, 1.0F, 64.0F);
        if (clamped != getWanderRadius() && !getWorld().isClient()) {
            wanderCenter = getPos();
            getNavigation().stop();
        }
        dataTracker.set(WANDER_RADIUS, clamped);
    }

    public Vec3d getWanderCenter() {
        if (wanderCenter == null) {
            wanderCenter = getPos();
        }
        return wanderCenter;
    }

    // NEW: Trade Preset getters/setters
    public String getTradePreset() {
        return this.dataTracker.get(TRADE_PRESET);
    }

    public void setTradePreset(String preset) {
        this.dataTracker.set(TRADE_PRESET, preset);
    }

    public boolean isFollowing() {
        return this.dataTracker.get(IS_FOLLOWING);
    }

    public void setFollowing(boolean following) {
        this.dataTracker.set(IS_FOLLOWING, following);
        if (!following && isBattleBuddy()) setBattleBuddy(false);
    }

    public boolean isPaused() {
        return this.dataTracker.get(IS_PAUSED);
    }

    public void setPaused(boolean paused) {
        this.dataTracker.set(IS_PAUSED, paused);
        if (paused && isBattleBuddy()) setBattleBuddy(false);
        if (paused && !getWorld().isClient()) {
            getNavigation().stop();
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);

        nbt.putBoolean("IsPaused", this.isPaused());
        nbt.putBoolean("IsFollowing", this.isFollowing());
        nbt.putBoolean("IsBattleBuddy", this.isBattleBuddy());
        if (isDowned()) nbt.putBoolean("IsDowned", true);
        nbt.putFloat("WanderRadius", this.getWanderRadius());
        NpcNbt.write(nbt, "WanderCenter", Vec3d.CODEC, getWanderCenter());
        nbt.putString("TradePreset", this.getTradePreset());
        NpcNbt.write(nbt, "dialogues", Dialogue.Dialogues.CODEC, Dialogue.Dialogues.fromMap(chatManager.getDialogues()));
        if (!chatManager.getCustomDialogues().isEmpty()) {
            NpcNbt.write(nbt, "CustomDialogues", Dialogue.LanguageDialogue.CODEC,
                    Dialogue.LanguageDialogue.fromMap(chatManager.getCustomDialogues()));
        }
        this.skinManager.writeNbt(nbt);

        if (!stowedMainHand.isEmpty()) {
            nbt.put("StowedMainHand", ItemStack.CODEC.encodeStart(getRegistryManager().getOps(NbtOps.INSTANCE), stowedMainHand).getOrThrow());
        }
        if (followPlayerUuid != null) {
            nbt.putUuid("FollowPlayerUUID", followPlayerUuid);
        }
        if (followSingleplayerHost) {
            nbt.putBoolean("FollowSingleplayerHost", true);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setPaused(nbt.getBoolean("IsPaused"));
        this.setFollowing(nbt.getBoolean("IsFollowing"));
        stowedMainHand = Optional.ofNullable(nbt.get("StowedMainHand"))
                .flatMap(stack -> ItemStack.CODEC.parse(getRegistryManager().getOps(NbtOps.INSTANCE), stack).result())
                .orElse(ItemStack.EMPTY);
        boolean savedBattleMode = nbt.getBoolean("IsBattleBuddy");
        var health = getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (savedBattleMode && !health.hasModifier(BATTLE_HEALTH.id()) && health.getBaseValue() == 40.0) {
            // Older saves stored the boost in the base attribute.
            health.setBaseValue(20.0);
            health.addPersistentModifier(BATTLE_HEALTH);
        }
        this.setBattleBuddy(savedBattleMode);
        setDowned(isBattleBuddy() && nbt.getBoolean("IsDowned"));
        this.setWanderRadius(nbt.contains("WanderRadius", NbtElement.NUMBER_TYPE) ? nbt.getFloat("WanderRadius") : 16.0F);
        wanderCenter = NpcNbt.read(nbt, "WanderCenter", Vec3d.CODEC).orElse(getPos());
        this.setTradePreset(nbt.contains("TradePreset", NbtElement.STRING_TYPE) ? nbt.getString("TradePreset") : "none");

        this.chatManager.setFromNbt(nbt);
        this.skinManager.readNbt(nbt);

        followSingleplayerHost = nbt.getBoolean("FollowSingleplayerHost");
        followPlayerUuid = NpcNbt.read(nbt, "FollowPlayerUUID", FOLLOW_UUID_CODEC)
                .or(() -> NpcNbt.read(nbt, "OwnerUUID", FOLLOW_UUID_CODEC)).orElse(null);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 20.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.ATTACK_DAMAGE, 2.0); // NEW: For battle buddy mode
    }

    @Override
    protected EntityNavigation createNavigation(World level) {
        MobNavigation navigation = new MobNavigation(this, level);
        navigation.getNodeMaker().setCanEnterOpenDoors(true);
        navigation.getNodeMaker().setCanOpenDoors(true);
        return navigation;
    }

    @Override
    public void tickMovement() {
        tickHandSwing();
        super.tickMovement();
    }

    @Override
    protected void initGoals() {
        super.initGoals();

        // Battle Buddy goals (highest priority when active)
        this.targetSelector.add(1, new NPCDefendOwnerGoal(this));
        this.goalSelector.add(2, new NPCAttackGoal(this, 1.0, false));

        this.goalSelector.add(3, new NPCFollowPlayerGoal(this));

        // Regular goals
        this.goalSelector.add(4, new NPCWanderGoal(this));

        this.goalSelector.add(6, new CustomDoorGoal(this));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 4.0F, 1.0F));
        this.goalSelector.add(7, new LookAroundGoal(this));

        // Target selector for battle buddy
        this.targetSelector.add(2, new RevengeGoal(this) {
            @Override
            public boolean canStart() {
                return !isDowned() && isBattleBuddy() && getAttacker() != getFollowPlayer() && super.canStart();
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
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!isDowned()) return interactStanding(player, hand);
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!getWorld().isClient()) {
            if (getFollowPlayer() == player) {
                setHealth(getMaxHealth());
                timeUntilRegen = 20;
                hurtTime = 0;
                setDowned(false);
                player.sendMessage(Text.translatable("civilians.battle_buddy.revived", getDisplayName()), true);
            } else {
                player.sendMessage(Text.translatable("civilians.battle_buddy.revive_owner_only"), true);
            }
        }
        return ActionResult.SUCCESS;
    }

    private ActionResult interactStanding(PlayerEntity player, Hand hand) {
        CiviliansMod.LOGGER.info("[CiviliansMod] NPC interacted: {}", this.getId());

        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;

        ItemStack heldItem = player.getStackInHand(hand);
        if (heldItem.isOf(Items.LEAD) && !this.hasPassengers()) {
            if (!this.getWorld().isClient()) {
                if (this.canBeLeashedBy(player)) {
                    this.attachLeash(player, true);
                    return ActionResult.SUCCESS;
                }
            }
        }

        if (player.isSneaking()) {
            if (!this.getWorld().isClient()) {
                this.getNavigation().stop();

                if (player instanceof ServerPlayerEntity serverPlayer && !hasSentTo(player.getUuid())) {
                    markSentTo(player.getUuid());
                    OpenScreenDialoguesPayload payload =
                            new OpenScreenDialoguesPayload(this.getId(), this.getChatManager().getDialogues());
                    ServerPlayNetworking.send(serverPlayer, payload);
                    CiviliansMod.LOGGER.info("[CiviliansMod] Sent dialogues for NPC {}", this.getId());
                }
                return ActionResult.SUCCESS;
            } else {
                if (this.dialoguesReceived) {
                    CiviliansMod.LOGGER.info("[CiviliansMod] Opening GUI for NPC {}", this.getId());
                    openCustomNPCScreen();
                } else {
                    CiviliansMod.LOGGER.warn("[CiviliansMod] No dialogues yet for NPC {}", this.getId());
                }
                return ActionResult.SUCCESS;
            }
        } else {
            if (!this.getWorld().isClient()) {
                this.getNavigation().stop();
                speakTo(player, NpcChat.ChatReason.INTERACT);
            }
            return ActionResult.SUCCESS;
        }
    }

    @Override
    protected void applyDamage(ServerWorld level, DamageSource source, float amount) {
        super.applyDamage(level, source, amount);
        // Damage has been applied, but vanilla has not started death processing yet.
        if (isBattleBuddy() && getHealth() <= 0 && source.getAttacker() instanceof MobEntity
                && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(1.0F);
            setDowned(true);
            PlayerEntity owner = getFollowPlayer();
            if (owner != null) {
                owner.sendMessage(Text.translatable("civilians.battle_buddy.downed", getDisplayName(), Text.keybind("key.use")), true);
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerWorld level, DamageSource source) {
        return ((isPaused() || isDowned()) && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY))
                || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean damage(ServerWorld level, DamageSource source, float amount) {
        boolean hurt = super.damage(level, source, amount);
        if (hurt && isDowned()) setVelocity(new Vec3d(0, Math.min(0, getVelocity().y), 0));
        if (hurt && source.getAttacker() instanceof ServerPlayerEntity attacker) {
            speakTo(attacker, NpcChat.ChatReason.HURT);
        }
        return hurt;
    }

    private void speakTo(PlayerEntity player, NpcChat.ChatReason reason) {
        String language = CiviliansMod.playerLanguages.getOrDefault(player.getUuid(), "en_us");
        String dialogue = chatManager.getRandomChat(language, reason);
        Text name = getCustomName();
        player.sendMessage(Text.literal((name == null ? "NPC" : name.getString()) + ": " + dialogue), true);
    }

    @Environment(EnvType.CLIENT)
    public void openCustomNPCScreen() {
        SkinManager skinManager = getSkinManager();

        if (skinManager == null) return;

        // default skin
        if (skinManager.isSlim() && skinManager.isDefaultSkin()) {
            MinecraftClient.getInstance().setScreen(new SlimNPCScreen(this));
        } else if (skinManager.isDefaultSkin()) {
            MinecraftClient.getInstance().setScreen(new DefaultNPCScreen(this));
        } else {
            // Custom skin
            MinecraftClient.getInstance().setScreen(new CustomNPCScreen(this));
        }
    }

    @Override
    public Vec3d getLeashOffset() {
        return new Vec3d(0.0, 0.9, 0.0);
    }

    public boolean canBeLeashedBy(PlayerEntity player) {
        return !this.isLeashed() && !player.isSneaking();
    }
}