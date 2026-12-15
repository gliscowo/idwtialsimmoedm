package io.wispforest.idwtialsimmoedm.test.mixin;

import io.wispforest.idwtialsimmoedm.test.DrawnTooltips;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Records the text of every tooltip the GUI actually draws, so the test can check the tooltip that wins
 * after all screens and mixins have set theirs for the frame.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class TooltipRecorderMixin {
    @Inject(method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V", at = @At("HEAD"))
    private void idwtialsimmoedmTest$record(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, @Nullable Identifier style, int linesBeforeExtraSpace, CallbackInfo ci) {
        List<String> text = new ArrayList<>();
        for (ClientTooltipComponent line : lines) {
            if (line instanceof ClientTextTooltip textLine) {
                StringBuilder builder = new StringBuilder();
                ((ClientTextTooltipAccessor) textLine).idwtialsimmoedmTest$getText().accept((index, charStyle, codePoint) -> {
                    builder.appendCodePoint(codePoint);
                    return true;
                });
                text.add(builder.toString());
            }
        }
        DrawnTooltips.record(text);
    }
}
