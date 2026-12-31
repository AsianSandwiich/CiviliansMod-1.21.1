package net.asian.civiliansmod.entity;

import com.mojang.serialization.Codec;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.dynamic.Codecs;
import net.minecraft.nbt.NbtCompound;

public class SkinManager {

    private byte[] skinByteArray;
    private SkinIdentifier skinIdentifier;

    private int baseVariant;
    private boolean slim;
    public static final int WIDE_VARIANT_COUNT = 44;
    public static final int BASE_VARIANT_COUNT = 88;

    private final NPCEntity npcEntity;

    public SkinManager(NPCEntity npcEntity) {
        this.npcEntity = npcEntity;

        // random basevariant
        this.baseVariant = npcEntity.getRandom().nextInt(BASE_VARIANT_COUNT);
        this.slim = this.baseVariant >= WIDE_VARIANT_COUNT;

        // random name
        if (npcEntity.nameManager != null) {
            npcEntity.nameManager.setRandomName(this.slim);
        } else {
            CiviliansMod.LOGGER.warn("[CiviliansMod] nameManager is null in SkinManager constructor");
        }
    }

    public boolean isSlim() {
        return slim;
    }

    public void setSlim(boolean slim) {
        this.slim = slim;
    }

    public void setBaseVariant(int baseVariant) {
        this.baseVariant = baseVariant;
        this.slim = baseVariant >= WIDE_VARIANT_COUNT;
        this.skinByteArray = null;
    }

    public void setSkinByteArray(byte[] skinByteArray) {
        this.skinByteArray = skinByteArray;
    }

    @Environment(EnvType.CLIENT)
    public void setIdSkin(SkinIdentifier skin) {
        this.skinIdentifier = skin;
        this.slim = skin.slim();
    }

    @Environment(EnvType.CLIENT)
    public SkinIdentifier getIdSkin() {
        if (this.skinIdentifier == null) {
            return NPCUtil.getNPCTexture(baseVariant);
        }
        return this.skinIdentifier;
    }

    void writeNbt(NbtCompound nbt) {
        nbt.putInt("basevariat", baseVariant);
        if (skinByteArray != null) {
            nbt.putBoolean("slim_skin", slim);
            nbt.put("skin", Skin.CODEC, new Skin(skinByteArray));
        }
    }

    void readNbt(NbtCompound nbt) {
        int variant = nbt.getInt("basevariat").or(() -> nbt.getInt("basevariant")).orElse(0);
        setBaseVariant(variant >= 0 && variant < BASE_VARIANT_COUNT ? variant : 0);
        nbt.get("skin", Skin.CODEC).map(skin -> skin.skin)
                .or(() -> nbt.getByteArray("skin"))
                .filter(bytes -> bytes.length > 0)
                .ifPresent(bytes -> {
                    this.skinByteArray = bytes;
                    this.slim = nbt.getBoolean("slim_skin").orElse(slim);
                });
    }

    public static class Skin {
        public static final Codec<Skin> CODEC = Codecs.BASE_64.xmap(Skin::new, s -> s.skin);
        public final byte[] skin;

        public Skin(byte[] skin) {
            this.skin = skin;
        }
    }
    public byte[] getSkinByteArray() {
        return skinByteArray;
    }

    public int getBaseVariant() {
        return baseVariant;
    }

    public boolean isSlimModel() {
        return slim;
    }
    public boolean isDefaultSkin() {
        return skinIdentifier == null ? skinByteArray == null : !skinIdentifier.custom();
    }
}
