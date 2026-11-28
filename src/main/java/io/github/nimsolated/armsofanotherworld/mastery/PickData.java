package io.github.nimsolated.armsofanotherworld.mastery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A player's mastery picks for each class. Immutable, so a change is a new value, which is also what makes the attachment sync it.
 * Stored data can be edited by hand or damaged, so an entry that is not a level with a known option is dropped, not trusted.
 */
public record PickData(Map<ResourceLocation, ClassPicks> byClass) {

    public static final PickData EMPTY = new PickData(Map.of());

    /** At most this many classes and picks are read from a message, so a broken one cannot ask for a huge map. */
    private static final int MAX_CLASSES = 64;
    private static final int MAX_PICKS = 64;
    private static final int MAX_COUNTERS = 32;
    private static final int MAX_COUNTER_NAME_LENGTH = 64;

    private static final Codec<ClassPicks> CLASS_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("picks", Map.of()).forGetter(classPicks -> toStored(classPicks.picks())),
            Codec.LONG.optionalFieldOf("respecReadyAt", 0L).forGetter(ClassPicks::respecReadyAt),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counters", Map.of()).forGetter(ClassPicks::counters))
            .apply(instance, (stored, readyAt, counters) -> new ClassPicks(fromStored(stored), Math.max(0L, readyAt), sanitizedCounters(counters))));

    public static final Codec<PickData> CODEC = Codec.unboundedMap(ResourceLocation.CODEC, CLASS_CODEC).xmap(PickData::new, PickData::byClass);

    public static final StreamCodec<ByteBuf, PickData> STREAM_CODEC = StreamCodec.of(PickData::write, PickData::read);

    public PickData {
        byClass = Map.copyOf(byClass);
    }

    public ClassPicks of(ResourceLocation classId) {
        return byClass.getOrDefault(classId, ClassPicks.EMPTY);
    }

    public PickData with(ResourceLocation classId, ClassPicks picks) {
        Map<ResourceLocation, ClassPicks> updated = new HashMap<>(byClass);
        updated.put(classId, picks);
        return new PickData(updated);
    }

    /** Stored data can be edited by hand: a counter with no name or a negative value is dropped. */
    private static Map<String, Integer> sanitizedCounters(Map<String, Integer> stored) {
        Map<String, Integer> clean = new HashMap<>();
        stored.forEach((name, value) -> {
            if (!name.isBlank() && name.length() <= MAX_COUNTER_NAME_LENGTH && value >= 0) {
                clean.put(name, value);
            }
        });
        return clean;
    }

    private static Map<String, String> toStored(MasteryPicks picks) {
        Map<String, String> stored = new HashMap<>();
        picks.byLevel().forEach((level, option) -> stored.put(Integer.toString(level), option.name()));
        return stored;
    }

    private static MasteryPicks fromStored(Map<String, String> stored) {
        MasteryPicks picks = MasteryPicks.EMPTY;
        for (Map.Entry<String, String> entry : stored.entrySet()) {
            try {
                int level = Integer.parseInt(entry.getKey());
                PickOption option = PickOption.byName(entry.getValue()).orElse(null);
                if (level >= 1 && option != null) {
                    picks = picks.with(level, option);
                }
            } catch (NumberFormatException notALevel) {
                // An entry whose key is not a number is dropped, as wanted.
            }
        }
        return picks;
    }

    private static void write(ByteBuf raw, PickData data) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(raw);
        buffer.writeVarInt(data.byClass.size());
        data.byClass.forEach((classId, classPicks) -> {
            buffer.writeResourceLocation(classId);
            buffer.writeVarLong(classPicks.respecReadyAt());
            buffer.writeVarInt(classPicks.picks().byLevel().size());
            classPicks.picks().byLevel().forEach((level, option) -> {
                buffer.writeVarInt(level);
                buffer.writeVarInt(option.id());
            });
            buffer.writeVarInt(classPicks.counters().size());
            classPicks.counters().forEach((name, value) -> {
                buffer.writeUtf(name, MAX_COUNTER_NAME_LENGTH);
                buffer.writeVarInt(value);
            });
        });
    }

    private static PickData read(ByteBuf raw) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(raw);
        int classes = buffer.readVarInt();
        if (classes < 0 || classes > MAX_CLASSES) {
            throw new DecoderException("too many classes in the picks: " + classes);
        }
        Map<ResourceLocation, ClassPicks> byClass = new HashMap<>();
        for (int index = 0; index < classes; index++) {
            ResourceLocation classId = buffer.readResourceLocation();
            long readyAt = Math.max(0L, buffer.readVarLong());
            int count = buffer.readVarInt();
            if (count < 0 || count > MAX_PICKS) {
                throw new DecoderException("too many picks in a class: " + count);
            }
            MasteryPicks picks = MasteryPicks.EMPTY;
            for (int pick = 0; pick < count; pick++) {
                int level = buffer.readVarInt();
                PickOption option = PickOption.byId(buffer.readVarInt()).orElse(null);
                if (level >= 1 && option != null) {
                    picks = picks.with(level, option);
                }
            }
            int counterCount = buffer.readVarInt();
            if (counterCount < 0 || counterCount > MAX_COUNTERS) {
                throw new DecoderException("too many counters in a class: " + counterCount);
            }
            Map<String, Integer> counters = new HashMap<>();
            for (int counter = 0; counter < counterCount; counter++) {
                String name = buffer.readUtf(MAX_COUNTER_NAME_LENGTH);
                int value = buffer.readVarInt();
                if (!name.isBlank() && value >= 0) {
                    counters.put(name, value);
                }
            }
            byClass.put(classId, new ClassPicks(picks, readyAt, counters));
        }
        return new PickData(byClass);
    }
}
