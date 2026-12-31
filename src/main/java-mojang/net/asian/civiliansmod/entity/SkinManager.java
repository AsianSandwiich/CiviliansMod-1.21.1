package net.asian.civiliansmod.entity;

import com.mojang.serialization.Codec;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.Optional;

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

    void writeView(ValueOutput writeView) {
        writeView.putInt("basevariat", baseVariant);
        if (skinByteArray != null) {
            writeView.putBoolean("slim_skin", slim);
            writeView.store("skin", Skin.CODEC, new Skin(skinByteArray));
        }
    }

    void readNbt(ValueInput readView) {
        setBaseVariant(readView.getIntOr("basevariat", 0));
        Optional<Skin> skin = readView.read("skin", Skin.CODEC);
        skin.ifPresent(s -> {
            this.skinByteArray = s.skin;
            this.slim = readView.getBooleanOr("slim_skin", slim);
        });
    }

    public static class Skin {
        public static final Codec<Skin> CODEC = ExtraCodecs.BASE64_STRING.xmap(Skin::new, s -> s.skin);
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
