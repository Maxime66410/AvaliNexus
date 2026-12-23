/**
 * File: AvaliSpreadPlacement.java
 * Author: Maxime66410
 * Created: 2026-12-23
 * Last Modified: 2026-12-23
 */
package org.furranystudio.avalinexus.worldgen.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import org.furranystudio.avalinexus.Config;
import org.furranystudio.avalinexus.ConfigValue;

import java.util.Map;
import java.util.Optional;

public class AvaliSpreadPlacement extends RandomSpreadStructurePlacement {

    private static final Map<String, ConfigValue<Integer>> SETTINGS = Map.of(
        "villageSpacing", Config.VILLAGE_SPACING,
        "campSpacing", Config.CAMP_SPACING);
    private static final int MIN_SPACING = 2;

    public static final MapCodec<AvaliSpreadPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> placementCodec(i)
        .and(i.group(
            Codec.STRING.validate(AvaliSpreadPlacement::validSetting).fieldOf("setting").forGetter(AvaliSpreadPlacement::setting),
            Codec.intRange(0, 99).fieldOf("separation_percent").forGetter(AvaliSpreadPlacement::separationPercent)))
        .apply(i, AvaliSpreadPlacement::new));

    private final String setting;
    private final int separationPercent;

    public AvaliSpreadPlacement(Vec3i locateOffset, FrequencyReductionMethod frequencyReductionMethod, float frequency, int salt,
                                Optional<ExclusionZone> exclusionZone, String setting, int separationPercent) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone, MIN_SPACING, 0, RandomSpreadType.LINEAR);
        this.setting = setting;
        this.separationPercent = separationPercent;
    }

    private static DataResult<String> validSetting(String setting) {
        return SETTINGS.containsKey(setting) ? DataResult.success(setting) : DataResult.error(() -> "Unknown spacing setting " + setting);
    }

    public String setting() {
        return setting;
    }

    public int separationPercent() {
        return separationPercent;
    }

    @Override
    public int spacing() {
        return Math.max(MIN_SPACING, SETTINGS.get(setting).get());
    }

    @Override
    public int separation() {
        int spacing = spacing();
        return Math.min(spacing - 1, spacing * separationPercent / 100);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int sourceX, int sourceZ) {
        int spacing = spacing();
        int gridX = Math.floorDiv(sourceX, spacing);
        int gridZ = Math.floorDiv(sourceZ, spacing);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureWithSalt(seed, gridX, gridZ, salt());
        int limit = spacing - separation();
        int spreadX = spreadType().evaluate(random, limit);
        int spreadZ = spreadType().evaluate(random, limit);
        return new ChunkPos(gridX * spacing + spreadX, gridZ * spacing + spreadZ);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<RandomSpreadStructurePlacement> codec() {
        return (MapCodec<RandomSpreadStructurePlacement>) (MapCodec<?>) CODEC;
    }
}
