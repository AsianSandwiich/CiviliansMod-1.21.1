package net.asian.civiliansmod.mixin;

import net.asian.civiliansmod.networking.PlayerLanguagePayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(LanguageSelectScreen.class)
public class LanguageOptionScreenMixin {

    @Inject(method = "onDone", at = @At("RETURN"))
    private void civiliansmod$syncLanguage(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && ClientPlayNetworking.canSend(PlayerLanguagePayload.ID)) {
            ClientPlayNetworking.send(new PlayerLanguagePayload(client.player.getUUID(), client.getLanguageManager().getSelected()));
        }
    }

}
