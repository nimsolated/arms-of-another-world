package io.github.nimsolated.armsofanotherworld.mastery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What the experience events remember about mobs and players. Each saved one is only written when it holds something,
 * so a mob that nothing happened to carries no extra data, and none of them is sent to a client.
 */
public final class XpAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    public static final Codec<DamageLedger> DAMAGE_LEDGER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("total").forGetter(DamageLedger::total),
            Codec.DOUBLE.fieldOf("environmental").forGetter(DamageLedger::environmental)
    ).apply(instance, DamageLedger::repaired));

    private static final Codec<PlayerKillLedger.Entry> KILL_ENTRY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("victim").forGetter(PlayerKillLedger.Entry::victim),
            Codec.LONG.fieldOf("tick").forGetter(PlayerKillLedger.Entry::tick)
    ).apply(instance, PlayerKillLedger.Entry::new));

    public static final Codec<PlayerKillLedger> KILL_LEDGER_CODEC =
            KILL_ENTRY_CODEC.listOf().xmap(PlayerKillLedger::new, PlayerKillLedger::entries);

    private static final Codec<HitLedger.Hit<ResourceLocation>> HIT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("class").forGetter(HitLedger.Hit::classKey),
            Codec.LONG.fieldOf("tick").forGetter(HitLedger.Hit::tick)
    ).apply(instance, HitLedger.Hit::new));

    public static final Codec<HitLedger<ResourceLocation>> HIT_LEDGER_CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, HIT_CODEC)
                    .xmap(HitLedger::new, HitLedger::hits);

    /** On a mob that came out of a spawner or a trial spawner. Saved only when true. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> FARMED_MOB =
            REGISTER.register("farmed_mob", () -> AttachmentType.builder(() -> Boolean.FALSE)
                    .serialize(Codec.BOOL, farmed -> farmed)
                    .build());

    /** On a hostile mob: how much damage it took and how much of that had no one behind it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DamageLedger>> DAMAGE_LEDGER =
            REGISTER.register("damage_ledger", () -> AttachmentType.builder(() -> DamageLedger.EMPTY)
                    .serialize(DAMAGE_LEDGER_CODEC, ledger -> ledger.total() > 0)
                    .build());

    /** On a boss: everyone who hit it, with the class they hit with. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HitLedger<ResourceLocation>>> BOSS_HITS =
            REGISTER.register("boss_hits", () -> AttachmentType.builder(() -> HitLedger.<ResourceLocation>empty())
                    .serialize(HIT_LEDGER_CODEC, ledger -> !ledger.isEmpty())
                    .build());

    /** On a player: who hit them lately, for assists. Not saved or copied, so a death clears it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HitLedger<ResourceLocation>>> RECENT_HITTERS =
            REGISTER.register("recent_hitters", () -> AttachmentType.builder(() -> HitLedger.<ResourceLocation>empty()).build());

    /** On a killer: the players they killed or assisted on lately. Kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerKillLedger>> KILL_LEDGER =
            REGISTER.register("kill_ledger", () -> AttachmentType.builder(() -> PlayerKillLedger.EMPTY)
                    .serialize(KILL_LEDGER_CODEC, ledger -> !ledger.isEmpty())
                    .copyOnDeath()
                    .build());

    private XpAttachments() {
    }
}
