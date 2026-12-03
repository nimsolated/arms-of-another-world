package io.github.nimsolated.armsofanotherworld.stats;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Every stat the panel shows, in the units it shows them, as the server works them out for gameplay. Built on the server
 * and sent to its player, so the panel can never show something the game does not use.
 */
public record StatSheet(double weaponPower, double otherworldlyPower, double attacksPerSecond, double cooldownReductionPercent,
        double weaponResistance, double otherworldlyResistance, double maxHealth, double healthRegeneration,
        double movementSpeed, double jumpHeight, double lifeSteal, double otherworldlyVamp, double weaponPenetrationFlat,
        double weaponPenetrationPercent, double otherworldlyPenetrationFlat, double otherworldlyPenetrationPercent,
        double criticalChance, double criticalDamage) {

    /** Written by hand: the record has more fields than {@code StreamCodec.composite} takes. */
    public static final StreamCodec<ByteBuf, StatSheet> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StatSheet decode(ByteBuf buffer) {
            return new StatSheet(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        }

        @Override
        public void encode(ByteBuf buffer, StatSheet sheet) {
            buffer.writeDouble(sheet.weaponPower());
            buffer.writeDouble(sheet.otherworldlyPower());
            buffer.writeDouble(sheet.attacksPerSecond());
            buffer.writeDouble(sheet.cooldownReductionPercent());
            buffer.writeDouble(sheet.weaponResistance());
            buffer.writeDouble(sheet.otherworldlyResistance());
            buffer.writeDouble(sheet.maxHealth());
            buffer.writeDouble(sheet.healthRegeneration());
            buffer.writeDouble(sheet.movementSpeed());
            buffer.writeDouble(sheet.jumpHeight());
            buffer.writeDouble(sheet.lifeSteal());
            buffer.writeDouble(sheet.otherworldlyVamp());
            buffer.writeDouble(sheet.weaponPenetrationFlat());
            buffer.writeDouble(sheet.weaponPenetrationPercent());
            buffer.writeDouble(sheet.otherworldlyPenetrationFlat());
            buffer.writeDouble(sheet.otherworldlyPenetrationPercent());
            buffer.writeDouble(sheet.criticalChance());
            buffer.writeDouble(sheet.criticalDamage());
        }
    };
}
