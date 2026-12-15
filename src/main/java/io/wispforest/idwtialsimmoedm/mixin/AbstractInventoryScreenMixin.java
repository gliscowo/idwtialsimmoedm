package io.wispforest.idwtialsimmoedm.mixin;

import com.google.common.collect.Lists;
import com.llamalad7.mixinextras.sugar.Local;
import io.wispforest.idwtialsimmoedm.api.GatherDescriptionCallback;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

@Mixin(EffectsInInventory.class)
public abstract class AbstractInventoryScreenMixin {

    @Unique
    private @Nullable MobEffectInstance idwtialsimmoedm$currentEffect;

    // extractText only gets the effect's name and duration, so remember which effect it is drawing
    @Inject(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/EffectsInInventory;extractText(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;IIII)V"))
    private void captureEffect(GuiGraphicsExtractor graphics, Collection<MobEffectInstance> activeEffects, int x0, int yStep, int maxWidth, CallbackInfo ci, @Local MobEffectInstance effect) {
        this.idwtialsimmoedm$currentEffect = effect;
    }

    // Show the description whenever an effect is hovered. Vanilla only sets a tooltip in the compact layout, where the
    // name is clipped. Vanilla sets it earlier in this method, so this tooltip has to replace it explicitly.
    @Inject(method = "extractText", at = @At("TAIL"))
    private void addDescription(GuiGraphicsExtractor graphics, Component effectText, Component duration, Font font, int x0, int y0, int textureWidth, int yStep, CallbackInfo ci) {
        var effect = this.idwtialsimmoedm$currentEffect;
        this.idwtialsimmoedm$currentEffect = null;
        if (effect == null) return;

        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (mouseX < x0 || mouseX > x0 + textureWidth || mouseY < y0 || mouseY > y0 + yStep) return;

        var description = GatherDescriptionCallback.STATUS_EFFECT.invoker().gatherDescription(effect.getEffect().value());
        if (description == null) return;

        var tooltip = new ArrayList<Component>();
        // effectText is the effect name with its level, as built by getEffectName
        tooltip.add(effectText.copy()
            .append(Component.literal(" ").append(duration).withStyle(ChatFormatting.GRAY)));
        tooltip.addAll(Lists.reverse(description));

        graphics.setTooltipForNextFrame(font, tooltip.stream().map(Component::getVisualOrderText).toList(), Optional.empty(),
            DefaultTooltipPositioner.INSTANCE, mouseX, mouseY, true, null);
    }
}
