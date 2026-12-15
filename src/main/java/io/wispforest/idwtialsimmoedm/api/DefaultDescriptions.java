package io.wispforest.idwtialsimmoedm.api;

import io.wispforest.idwtialsimmoedm.IdwtialsimmoedmConfig;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.enchantment.Enchantment;

public final class DefaultDescriptions {

    private static final Map<Enchantment, List<Component>> ENCHANTMENT_CACHE = new HashMap<>();
    private static final Map<MobEffect, List<Component>> EFFECT_CACHE = new HashMap<>();

    private DefaultDescriptions() {}

    /**
     * Get the raw, unformatted, translated form of {@code enchantment}'s description (as provided through
     * {@code <enchantment translation key>.desc}) for {@code enchantment}, or {@code null} if no description
     * is provided by any language file and {@link IdwtialsimmoedmConfig#hideMissingDescriptions} is {@code true}
     */
    public static @Nullable Component forEnchantmentRaw(Enchantment enchantment) {
        String translationKey;
        if (enchantment.description().getContents() instanceof TranslatableContents translatable) {
            translationKey = translatable.getKey() + ".desc";
        } else {
            return null;
        }

        if (IdwtialsimmoedmConfig.get().hideMissingDescriptions && !Language.getInstance().has(translationKey)) {
            return null;
        }

        return Component.translatable(translationKey);
    }

    /**
     * Get the default description (as provided by {@link #forEnchantmentRaw(Enchantment)}) for
     * {@code enchantment}, or {@code null} if no description is provided by any language file and
     * {@link IdwtialsimmoedmConfig#hideMissingDescriptions} is {@code true}
     */
    public static @Nullable List<Component> forEnchantmentFormatted(Enchantment enchantment) {
        return ENCHANTMENT_CACHE.computeIfAbsent(enchantment, $ -> {
            var raw = forEnchantmentRaw(enchantment);
            if (raw == null) return null;

            return GatherDescriptionCallback.wrapDescription(raw);
        });
    }

    /**
     * Get the raw, unformatted, translated form of {@code effect}'s description (as provided through
     * {@code <effect translation key>.desc}) for {@code enchantment}, or {@code null} if no description
     * is provided by any language file and {@link IdwtialsimmoedmConfig#hideMissingDescriptions} is {@code true}
     */
    public static @Nullable Component forStatusEffectRaw(MobEffect effect) {
        var primaryTranslationKey = effect.getDescriptionId() + ".desc";
        var secondaryTranslationKey = effect.getDescriptionId() + ".description";

        if (Language.getInstance().has(primaryTranslationKey)) return Component.translatable(primaryTranslationKey);
        if (Language.getInstance().has(secondaryTranslationKey)) return Component.translatable(secondaryTranslationKey);

        if (IdwtialsimmoedmConfig.get().hideMissingDescriptions) {
            return null;
        }

        return Component.translatable(primaryTranslationKey);
    }

    /**
     * Get the default description (as provided by {@link #forStatusEffectRaw(MobEffect)}) for
     * {@code effect}, or {@code null} if no description is provided by any language file and
     * {@link IdwtialsimmoedmConfig#hideMissingDescriptions} is {@code true}
     */
    public static @Nullable List<Component> forStatusEffectFormatted(MobEffect effect) {
        return EFFECT_CACHE.computeIfAbsent(effect, $ -> {
            var raw = forStatusEffectRaw(effect);
            if (raw == null) return null;

            return GatherDescriptionCallback.wrapDescription(raw);
        });
    }

    @ApiStatus.Internal
    public static void clearCache() {
        ENCHANTMENT_CACHE.clear();
        EFFECT_CACHE.clear();
    }
}
