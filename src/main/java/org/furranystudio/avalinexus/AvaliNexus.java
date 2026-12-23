/**
 * File: AvaliNexus.java
 * Author: Maxime66410
 * Created: 2026-09-27
 * Last Modified: 2026-12-23
 */
package org.furranystudio.avalinexus;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.DispenserBlock;
import org.furranystudio.avalinexus.advancement.ModTriggers;
import org.furranystudio.avalinexus.block.ModBlockEntities;
import org.furranystudio.avalinexus.block.ModBlocks;
import org.furranystudio.avalinexus.block.AerogelBlocks;
import org.furranystudio.avalinexus.block.NanocanvasBlocks;
import org.furranystudio.avalinexus.effect.ModEffects;
import org.furranystudio.avalinexus.fluid.AvaliLiquids;
import org.furranystudio.avalinexus.fluid.FluidParticles;
import org.furranystudio.avalinexus.fluid.ModFluids;
import org.furranystudio.avalinexus.entity.ModEntities;
import org.furranystudio.avalinexus.item.AvaliClothes;
import org.furranystudio.avalinexus.item.ModCreativeTabs;
import org.furranystudio.avalinexus.item.ModItems;
import org.furranystudio.avalinexus.item.ModMaps;
import org.furranystudio.avalinexus.item.NanocanvasDyedRecipe;
import org.furranystudio.avalinexus.item.NexiteGear;
import org.furranystudio.avalinexus.inventory.ModMenus;
import org.furranystudio.avalinexus.item.TapestryItems;
import org.furranystudio.avalinexus.network.ModPackets;
import org.furranystudio.avalinexus.sound.ModSounds;
import org.furranystudio.avalinexus.worldgen.ModFeatures;
import org.furranystudio.avalinexus.worldgen.ModStructures;
import org.slf4j.Logger;

public final class AvaliNexus {

    public static final String MODID = "avalinexus";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AvaliNexus() {
    }

    public static void registerContent() {
        ModSounds.init();
        ModEffects.init();
        ModBlocks.init();
        NanocanvasBlocks.init();
        AerogelBlocks.init();
        ModFluids.init();
        AvaliLiquids.init();
        FluidParticles.init();
        ModEntities.init();
        ModItems.init();
        ModMaps.init();
        NexiteGear.init();
        AvaliClothes.init();
        NanocanvasDyedRecipe.init();
        org.furranystudio.avalinexus.item.weapon.AerotechWeapons.init();
        org.furranystudio.avalinexus.item.weapon.RailWeapons.init();
        TapestryItems.init();
        ModBlockEntities.init();
        ModMenus.init();
        ModCreativeTabs.init();
        ModFeatures.init();
        ModStructures.init();
        ModTriggers.init();
        ModPackets.init();
    }

    public static void debug(String message, Object... args) {
        if (Config.DEBUG_LOGGING.get()) {
            LOGGER.info("[AvaliNexus] [Debug] " + message, args);
        }
    }

    public static void commonSetup() {
        LOGGER.info("[AvaliNexus] Common setup done.");
    }

    public static void registerDispenseBehaviors() {
        DispenserBlock.registerProjectileBehavior(ModItems.AVALI_EGG.get());
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
