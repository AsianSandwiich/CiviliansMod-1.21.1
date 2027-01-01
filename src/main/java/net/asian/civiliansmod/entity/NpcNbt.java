package net.asian.civiliansmod.entity;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;

import java.util.Optional;

final class NpcNbt {
    private NpcNbt() {
    }

    static <T> Optional<T> read(NbtCompound nbt, String key, Codec<T> codec) {
        return Optional.ofNullable(nbt.get(key)).flatMap(value -> codec.parse(NbtOps.INSTANCE, value).result());
    }

    static <T> void write(NbtCompound nbt, String key, Codec<T> codec, T value) {
        nbt.put(key, codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow(false, error -> { throw new IllegalStateException(error); }));
    }
}
