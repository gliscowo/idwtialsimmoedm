package io.wispforest.idwtialsimmoedm.api;

import io.wispforest.idwtialsimmoedm.IdwtialsimmoedmClient;
import io.wispforest.idwtialsimmoedm.IdwtialsimmoedmConfig;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public interface GatherDescriptionCallback<T> {

    Event<GatherDescriptionCallback<Enchantment>> ENCHANTMENT = event();
    Event<GatherDescriptionCallback<MobEffect>> STATUS_EFFECT = event();

    /**
     * Gather the description for the given game object instance, or return {@code null} if this
     * callback does not provide a description for said instance.
     * <p>
     * {@link DefaultDescriptions} may be used for obtaining the standard descriptions provided
     * to Idwtialsimmoedm through language files
     *
     * @apiNote Implementors should use {@link #wrapDescription(Component)} for wrapping their
     * text, to comply with the default format used by Idwtialsimmoedm. Further, as this method
     * is likely invoked very frequently, it is desirable to cache the wrapped description for a given
     * instance, if possible (check {@link DefaultDescriptions} for a reference implementation).
     */
    @Nullable List<Component> gatherDescription(T instance);

    static List<Component> wrapDescription(Component description) {
        var lines = Minecraft.getInstance().font.getSplitter()
                .splitLines(description, 150, Style.EMPTY.withColor(ChatFormatting.DARK_GRAY))
                .stream()
                .map(IdwtialsimmoedmClient.VisitableTextContent::new)
                .map(MutableComponent::create).toList();

        var output = new ArrayList<Component>();
        for (int i = 0; i < lines.size(); i++) {
            if (i == 0) {
                output.add(0, Component.literal(IdwtialsimmoedmConfig.get().descriptionPrefix).withStyle(ChatFormatting.GRAY).append(lines.get(i)));
            } else {
                output.add(0, Component.literal(IdwtialsimmoedmConfig.get().descriptionIndent).withStyle(ChatFormatting.GRAY).append(lines.get(i)));
            }
        }

        return output;
    }

    private static <T> Event<GatherDescriptionCallback<T>> event() {
        return EventFactory.createArrayBacked(GatherDescriptionCallback.class, callbacks -> instance -> {
            for (var callback : callbacks) {
                var description = callback.gatherDescription(instance);
                if (description == null) continue;

                return description;
            }

            return null;
        });
    }
}
