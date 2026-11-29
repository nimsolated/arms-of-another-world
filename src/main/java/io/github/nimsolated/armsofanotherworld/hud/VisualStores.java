package io.github.nimsolated.armsofanotherworld.hud;

/** The effects the server last said are running on the entities near this player, which the client draws. */
public final class VisualStores {

    /** @param targetId who the link drains, @param endsAt the world tick it ends at */
    public record SiphonLink(int targetId, long endsAt) {
    }

    /** @param stacks how many Deep Wounds stacks to show, @param expiresAt the world tick the last of them runs out at */
    public record Wounds(int stacks, long expiresAt) {
    }

    /** The Crimson Pacts running, by Reaper, for the aura and the scythe's teal glow: the tick each ends at, where 0 or less means it is over. */
    public static final TimedEntityStore<Long> PACT_AURAS = new TimedEntityStore<>(endsAt -> endsAt, endsAt -> endsAt <= 0);

    /** The Blood Siphon links running, by Reaper, for the stream of blood. An end of 0 or less means the link is over. */
    public static final TimedEntityStore<SiphonLink> SIPHON_LINKS = new TimedEntityStore<>(SiphonLink::endsAt, link -> link.endsAt() <= 0);

    /** How many stacks each bleeding entity carries in all, for the blood drops and the dripping. No stacks means it stopped bleeding. */
    public static final TimedEntityStore<Wounds> DEEP_WOUNDS = new TimedEntityStore<>(Wounds::expiresAt, wounds -> wounds.stacks() <= 0);

    private VisualStores() {
    }

    /** For when the player joins or leaves a world. */
    public static void clear() {
        PACT_AURAS.clear();
        SIPHON_LINKS.clear();
        DEEP_WOUNDS.clear();
    }
}
