package net.asian.civiliansmod;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class ModSounds {
    public static final Identifier NPC_CONVERSION_ID = Identifier.fromNamespaceAndPath("civiliansmod", "npc_conversion");
    public static final SoundEvent NPC_CONVERSION_SOUND = SoundEvent.createVariableRangeEvent(NPC_CONVERSION_ID);
}