package io.wispforest.idwtialsimmoedm;

import com.mojang.serialization.MapCodec;
import io.wispforest.idwtialsimmoedm.api.DefaultDescriptions;
import io.wispforest.idwtialsimmoedm.api.GatherDescriptionCallback;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashSet;
import java.util.Optional;

@Environment(EnvType.CLIENT)
public class IdwtialsimmoedmClient implements ClientModInitializer {

    public static final Logger LOGGER = LogManager.getLogger("idwtialsimmoedm");
    private static final Identifier LATE_PHASE = Identifier.fromNamespaceAndPath("idwtialsimmoedm", "descriptions");

    @Override
    public void onInitializeClient() {
        IdwtialsimmoedmConfig.load();

        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
            Identifier.fromNamespaceAndPath("idwtialsimmoedm", "cache-yeeter"),
            (ResourceManagerReloadListener) manager -> DefaultDescriptions.clearCache()
        );

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (IdwtialsimmoedmConfig.get().displayOnlyWhenShiftIsHeld) {
                if (!Minecraft.getInstance().hasShiftDown()) return;
            }

            if (IdwtialsimmoedmConfig.get().displayOnBooksOnly) {
                if (stack.getItem() != Items.ENCHANTED_BOOK) return;
            }

            final var enchantments = new HashSet<>(stack.getEnchantments().keySet());
            enchantments.addAll(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet());
            if (enchantments.isEmpty()) return;

            for (var enchantmentEntry : enchantments) {
                var enchantment = enchantmentEntry.value();

                for (int i = 0; i < lines.size(); i++) {
                    if (!lines.get(i).getContents().equals(enchantment.description().getContents())) continue;

                    var description = GatherDescriptionCallback.ENCHANTMENT.invoker().gatherDescription(enchantment);
                    if (description == null) return;

                    for (var descLine : description) {
                        lines.add(i + 1, descLine);
                    }
                }
            }
        });

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (IdwtialsimmoedmConfig.get().displayOnlyWhenShiftIsHeld) {
                if (!Minecraft.getInstance().hasShiftDown()) return;
            }

            for (int i = 0; i < lines.size(); i++) {
                Component line = lines.get(i);

                if (line.getContents() instanceof TranslatableContents translatable
                    && translatable.getKey().equals("potion.withDuration")) {
                    var arg = translatable.getArgs()[0];
                    if (!(arg instanceof Component text)) continue;

                    line = text;
                }

                if (line.getContents() instanceof TranslatableContents translatable
                    && translatable.getKey().equals("potion.withAmplifier")) {
                    var arg = translatable.getArgs()[0];
                    if (!(arg instanceof Component text)) continue;

                    line = text;
                }

                if (!(line.getContents() instanceof TranslatableContents translatable)) continue;

                String key = translatable.getKey();

                if (!key.startsWith("effect.")) continue;

                int firstDot = 6;
                int secondDot = key.indexOf('.', firstDot + 1);

                if (secondDot == -1) continue;

                String namespace = key.substring(firstDot + 1, secondDot);
                String path = key.substring(secondDot + 1);
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.getValue(Identifier.fromNamespaceAndPath(namespace, path));

                if (effect == null) continue;

                var description = GatherDescriptionCallback.STATUS_EFFECT.invoker().gatherDescription(effect);
                if (description == null) return;

                for (var descLine : description) {
                    lines.add(i + 1, descLine);
                }
            }
        });

        GatherDescriptionCallback.ENCHANTMENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_PHASE);
        GatherDescriptionCallback.ENCHANTMENT.register(LATE_PHASE, DefaultDescriptions::forEnchantmentFormatted);

        GatherDescriptionCallback.STATUS_EFFECT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_PHASE);
        GatherDescriptionCallback.STATUS_EFFECT.register(LATE_PHASE, DefaultDescriptions::forStatusEffectFormatted);
    }

    public record VisitableTextContent(FormattedText content) implements ComponentContents {

        private static final MapCodec<VisitableTextContent> DUMMY_CODEC = MapCodec.unit(new VisitableTextContent(FormattedText.EMPTY));

        @Override
        public <T> Optional<T> visitUnbounded(FormattedText.StyledContentConsumer<T> visitor, Style style) {
            return content.visitUnbounded(visitor, style);
        }

        @Override
        public <T> Optional<T> visitUnbounded(FormattedText.ContentConsumer<T> visitor) {
            return content.visitUnbounded(visitor);
        }

        @Override
        public MapCodec<VisitableTextContent> codec() {
            return DUMMY_CODEC;
        }
    }
}
