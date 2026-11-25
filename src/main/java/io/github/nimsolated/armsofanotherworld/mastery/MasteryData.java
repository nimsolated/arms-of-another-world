package io.github.nimsolated.armsofanotherworld.mastery;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A player's total mastery experience for each class. It is immutable, so a change is a new value, which is also what
 * makes the attachment sync it.
 */
public record MasteryData(Map<ResourceLocation, Double> totalXp) {

    public static final MasteryData EMPTY = new MasteryData(Map.of());

    public static final Codec<MasteryData> CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.DOUBLE).xmap(MasteryData::sanitized, MasteryData::totalXp);

    public static final StreamCodec<ByteBuf, MasteryData> STREAM_CODEC = ByteBufCodecs
            .map(HashMap<ResourceLocation, Double>::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.DOUBLE)
            .map(MasteryData::sanitized, data -> new HashMap<>(data.totalXp()));

    public MasteryData {
        totalXp = Map.copyOf(totalXp);
    }

    /** Stored data can be edited by hand or damaged, and a bad number must load as nothing earned, not crash. */
    private static MasteryData sanitized(Map<ResourceLocation, Double> stored) {
        Map<ResourceLocation, Double> clean = new HashMap<>();
        stored.forEach((classId, xp) -> clean.put(classId, Double.isFinite(xp) && xp > 0 ? xp : 0.0));
        return new MasteryData(clean);
    }

    public double xp(ResourceLocation classId) {
        return totalXp.getOrDefault(classId, 0.0);
    }

    public MasteryData with(ResourceLocation classId, double xp) {
        MasteryXp.requireXp(xp, "xp");
        Map<ResourceLocation, Double> updated = new HashMap<>(totalXp);
        updated.put(classId, xp);
        return new MasteryData(updated);
    }
}
