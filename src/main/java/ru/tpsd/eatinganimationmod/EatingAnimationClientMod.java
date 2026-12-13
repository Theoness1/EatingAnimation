package ru.tpsd.eatinganimationmod;

import java.util.List;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Since Minecraft 1.21.4 the eating and drinking frames are selected entirely by item model
 * definitions in {@code assets/<namespace>/items/} (the vanilla {@code minecraft:using_item}
 * condition plus a {@code minecraft:use_duration} range dispatch), so no Java rendering code is needed.
 *
 * <p>Frames for food from other mods ship as one built-in resource pack per supported mod. Each
 * pack is only registered when that mod is installed, because item model definitions are loaded
 * even for items that do not exist, which would otherwise fill the log with missing-model warnings.
 */
public class EatingAnimationClientMod implements ClientModInitializer {

    public static final String MOD_ID = "eatinganimationid";

    /** Mod ids with a bundled support pack at {@code resourcepacks/supporteatinganimation_<id>}. */
    private static final List<String> SUPPORTED_MODS = List.of(
            "additionaladditions", "adorn", "betterend", "betternether", "botania", "create", "duckling",
            "expandeddelight", "farmersdelight", "foodplusid", "hybrid-aquatic", "naturalist", "snowpig",
            "the_bumblezone", "winterly");

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        ModContainer container = loader.getModContainer(MOD_ID).orElseThrow();
        for (String modId : SUPPORTED_MODS) {
            if (loader.isModLoaded(modId)) {
                ResourceLoader.registerBuiltinPack(
                        Identifier.fromNamespaceAndPath(MOD_ID, "supporteatinganimation_" + modId.replace('-', '_')),
                        container,
                        Component.literal("Eating Animation: " + modId + " support"),
                        PackActivationType.DEFAULT_ENABLED);
            }
        }
    }
}
