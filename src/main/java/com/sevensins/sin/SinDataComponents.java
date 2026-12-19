package com.sevensins.sin;

import com.mojang.serialization.Codec;
import com.sevensins.SevenSinsMod;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class SinDataComponents {
    public static final ComponentType<String> SIN_TYPE = register("sin_type", Codec.STRING, PacketCodecs.STRING);
    public static final ComponentType<Boolean> AWAKENED = register("awakened", Codec.BOOL, PacketCodecs.BOOL);
    public static final ComponentType<Integer> AWAKENING_PROGRESS = register("awakening_progress", Codec.INT, PacketCodecs.VAR_INT);
    public static final ComponentType<Integer> DROWSINESS = register("drowsiness", Codec.INT, PacketCodecs.VAR_INT);
    public static final ComponentType<Integer> GLUTTONY_SIZE = register("gluttony_size", Codec.INT, PacketCodecs.VAR_INT);
    public static final ComponentType<Long> LAST_ACTION_TICK = register("last_action_tick", Codec.LONG, PacketCodecs.VAR_LONG);

    private static <T> ComponentType<T> register(String name, Codec<T> codec, net.minecraft.network.codec.PacketCodec<? super net.minecraft.network.RegistryByteBuf, T> packetCodec) {
        return Registry.register(
                Registries.DATA_COMPONENT_TYPE,
                Identifier.of(SevenSinsMod.MOD_ID, name),
                ComponentType.<T>builder().codec(codec).packetCodec(packetCodec).build()
        );
    }

    public static void init() {}
}