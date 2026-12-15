package io.wispforest.idwtialsimmoedm.test;

import io.wispforest.idwtialsimmoedm.IdwtialsimmoedmConfig;
import io.wispforest.idwtialsimmoedm.api.GatherDescriptionCallback;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checks that enchantment and effect descriptions show up in item tooltips and in the inventory effect list.
 */
public class IdwtialsimmoedmClientTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("idwtialsimmoedm-gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        Set<MobEffect> effectsAskedFor = ConcurrentHashMap.newKeySet();
        GatherDescriptionCallback.STATUS_EFFECT.register(effect -> {
            effectsAskedFor.add(effect);
            return null;
        });

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();

            checkEnchantedBook(context, Enchantments.SHARPNESS, "enchantment.minecraft.sharpness.desc");
            // Lunge is new since the last supported version; the port adds its English description.
            checkEnchantedBook(context, Enchantments.LUNGE, "enchantment.minecraft.lunge.desc");
            checkNotOnSword(context);
            checkPotion(context);

            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("effect give @a minecraft:speed 600 1");
            context.waitTicks(5);
            context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            context.waitForScreen(InventoryScreen.class);

            // The test window is 854x480 with GUI scale 2, which leaves 124 pixels for the wide effect list.
            // Vanilla sets no tooltip there.
            int[] windowSize = context.computeOnClient(client -> new int[]{client.getWindow().getWidth(), client.getWindow().getHeight()});
            checkEffectTooltip(context, effectsAskedFor, false);
            // An 800x600 window also uses GUI scale 2 but leaves only 110 pixels, so the list is compact and vanilla
            // sets its own tooltip with the name and duration.
            context.getInput().resizeWindow(800, 600);
            context.waitTicks(2);
            checkEffectTooltip(context, effectsAskedFor, true);

            context.getInput().resizeWindow(windowSize[0], windowSize[1]);
            context.waitTicks(2);
            context.setScreen(() -> null);
        }
    }

    private static void checkEffectTooltip(ClientGameTestContext context, Set<MobEffect> effectsAskedFor, boolean compact) {
        String layout = compact ? "compact" : "wide";
        // Hover the first effect in the list to the right of the inventory.
        // InventoryScreen is 176x166 and centered while the recipe book is closed.
        int[] pos = context.computeOnClient(client -> {
            var screen = client.gui.screen();
            double scale = client.getWindow().getGuiScale();
            int leftPos = (screen.width - 176) / 2;
            int topPos = (screen.height - 166) / 2;
            int effectsX = leftPos + 176 + 2;
            LOGGER.info("Window {}x{}, GUI scale {}, screen {}x{}", client.getWindow().getWidth(), client.getWindow().getHeight(), scale, screen.width, screen.height);
            return new int[]{(int) ((effectsX + 10) * scale), (int) ((topPos + 10) * scale), screen.width - effectsX};
        });
        // EffectsInInventory uses the compact layout when less than 120 pixels are free.
        check(compact == (pos[2] < 120), "the inventory shows the " + layout + " effect list (" + pos[2] + " pixels free)");

        // Move away first so the next hover starts a fresh tooltip.
        context.getInput().setCursorPos(0, 0);
        context.waitTicks(2);
        effectsAskedFor.clear();
        DrawnTooltips.clear();
        context.getInput().setCursorPos(pos[0], pos[1]);
        context.waitTicks(3);
        boolean askedForSpeed = context.computeOnClient(client -> effectsAskedFor.contains(MobEffects.SPEED.value()));
        check(askedForSpeed, "hovering the Speed effect in the " + layout + " list asks for its description");

        List<String> drawn = DrawnTooltips.last();
        LOGGER.info("Drawn tooltip over the Speed effect ({} list): {}", layout, drawn);
        String speedName = Language.getInstance().getOrDefault("effect.minecraft.speed");
        String description = Language.getInstance().getOrDefault("effect.minecraft.speed.desc");
        String firstWords = description.substring(0, Math.min(15, description.length()));
        check(!drawn.isEmpty() && drawn.getFirst().startsWith(speedName), "the drawn tooltip in the " + layout + " list starts with the effect name");
        check(drawn.stream().anyMatch(line -> line.contains(firstWords)), "the drawn tooltip in the " + layout + " list shows the Speed description");
        context.takeScreenshot("idwtialsimmoedm-effect-tooltip-" + layout);
    }

    private static void checkEnchantedBook(ClientGameTestContext context, ResourceKey<Enchantment> key, String descriptionKey) {
        List<String> lines = context.computeOnClient(client -> {
            Holder<Enchantment> enchantment = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
            var enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            enchantments.set(enchantment, 1);
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            book.set(DataComponents.STORED_ENCHANTMENTS, enchantments.toImmutable());
            return tooltip(client, book);
        });
        LOGGER.info("Tooltip of an enchanted book with {}: {}", key.identifier(), lines);
        String description = Language.getInstance().getOrDefault(descriptionKey);
        check(!description.equals(descriptionKey), descriptionKey + " has an English translation");
        String firstWords = description.substring(0, Math.min(20, description.length()));
        int nameLine = indexOfStarting(lines, enchantmentName(context, key));
        check(nameLine >= 0, "the tooltip lists " + key.identifier());
        check(lines.size() > nameLine + 1 && lines.get(nameLine + 1).startsWith(IdwtialsimmoedmConfig.get().descriptionPrefix)
                && lines.get(nameLine + 1).contains(firstWords), "the line after " + key.identifier() + " is its description");
    }

    private static void checkNotOnSword(ClientGameTestContext context) {
        List<String> lines = context.computeOnClient(client -> {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 1);
            return tooltip(client, sword);
        });
        String prefix = IdwtialsimmoedmConfig.get().descriptionPrefix;
        check(lines.stream().noneMatch(line -> line.startsWith(prefix)), "with the default config, enchanted tools show no descriptions (books only)");
    }

    private static void checkPotion(ClientGameTestContext context) {
        List<String> lines = context.computeOnClient(client -> tooltip(client, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS)));
        LOGGER.info("Tooltip of a potion of swiftness: {}", lines);
        String description = Language.getInstance().getOrDefault("effect.minecraft.speed.desc");
        check(lines.stream().anyMatch(line -> line.contains(description.substring(0, Math.min(15, description.length())))), "a potion of swiftness shows the Speed description");
    }

    private static String enchantmentName(ClientGameTestContext context, ResourceKey<Enchantment> key) {
        return context.computeOnClient(client -> client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key).value().description().getString());
    }

    private static List<String> tooltip(Minecraft client, ItemStack stack) {
        return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
    }

    private static int indexOfStarting(List<String> lines, String start) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(start)) return i;
        }
        return -1;
    }

    private static void check(boolean condition, String what) {
        if (!condition) {
            throw new AssertionError("Check failed: " + what);
        }
        LOGGER.info("ok: {}", what);
    }
}
