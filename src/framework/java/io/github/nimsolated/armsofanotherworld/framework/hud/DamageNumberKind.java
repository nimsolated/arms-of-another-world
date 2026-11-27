package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.Optional;

/** The kinds of floating damage number, one for each damage type, with the color each is written in. */
public enum DamageNumberKind {
    /** Orange. */
    WEAPON(0xFF8A3D),
    /** Teal green. It is also the color of Otherworldly Power wherever that is shown. */
    OTHERWORLDLY(0x3EB489),
    /** Light gold, the middle between white and gold. */
    PURE(0xFFEAA5);

    private final int rgb;

    DamageNumberKind(int rgb) {
        this.rgb = rgb;
    }

    /** The color as 0xRRGGBB, without an alpha. */
    public int rgb() {
        return rgb;
    }

    /** The number that stands for this kind in a message, which is its place in this list and must not change. */
    public int id() {
        return ordinal();
    }

    /** None for an id that this version does not know, so a message from a newer one is ignored and not guessed at. */
    public static Optional<DamageNumberKind> byId(int id) {
        DamageNumberKind[] all = values();
        return id >= 0 && id < all.length ? Optional.of(all[id]) : Optional.empty();
    }
}
