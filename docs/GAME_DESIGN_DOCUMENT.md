# Arms of Another World: Game Design Document (MVP)

The rules, formulas and numbers of the first playable version. The pitch, pillars, lore, roster and roadmap are in the
[Concept Design Document](CONCEPT_DESIGN_DOCUMENT.md) and are not repeated here.

**Reading the tables:** every value has a status. **D** means decided by the owner. **P** means proposed, a starting
value to tune on a training dummy and change freely. Units: HP is health points (20 HP are 10 hearts), s is
seconds, "blocks" are Minecraft blocks.

## MVP scope

One playable class, the **Crimson Reaper**, on the full stat and damage model of NeoForge 1.21.1: its custom combo
and charged attack, passive, three abilities and ultimate; per-player mastery with an XP curve; the class switching
rules; rebindable controls; and the HUD. The weapon is obtained from the creative inventory and commands only. The
Reaper destroys no terrain, so the MVP has no terrain toggle.

**Out of scope** (see the CDD roadmap and open questions):
- Every other class, the Gravewarden included.
- The Forge of Another World, structures, dormant weapons and trials.
- Gear, enchantments and effects that give power or resistance. Resistances start at zero and can only be changed
  with commands and data packs.
- Sprint, airborne and fourth-hit attacks, and prestige.
- Other cast styles than cast on press, ability recasts, the cancel key and controller support.
- Terrain destruction, block creation, parties, friendly-fire rules beyond teams, arena mode, worlds as dimensions
  and the Connector of Worlds.
- A PvP cap on level scaling.

## Core loop

**Moment to moment**
1. Hold the scythe and wait out the class change delay (section 3).
2. Chain the attack button into the three-hit combo to stack Deep Wounds on a target (section 4, 5).
3. Cast Blood Siphon on a target within reach to heal while it drains (6).
4. Cast Crimson Pact when about to spend abilities, to raise power for a short window (7).
5. Plant Crimson Flower under grouped enemies and let them stay in it for the fuse (8).
6. Finish a wounded target with Verdict of the Blood God (9).
7. Repeat while cooldowns run down.

**Session:** fight mobs and players to earn mastery XP, reaching the ultimate unlock early and the top level later (10).

**Meta:** mastery scales the kit and persists through death and sessions, per player and per class.

## 1. Stats and damage types

**Rules**
- **Otherworldly Power (OP)** makes abilities stronger. Abilities state damage as a percentage of the user's OP.
- **Weapon Power (WP)** makes Weapon Damage stronger (D, owner's decision). The attack button's hits state their damage as a percentage of the
  user's WP, and Deep Wounds' bleed is a share of the WP it was applied with. Abilities give OP unless a pick says otherwise
  (Pact of the Blade gives WP).
- **The other stats** (Attack Speed, Cooldown Reduction, Health Regeneration, Life Steal, Otherworldly Vamp, the two
  Penetrations, Critical Chance and Critical Damage) have their own sub-sections below. Health, Movement Speed and Jump
  Height are vanilla's, shown in the mod's units.
- **Weapon Damage** is the attack button's combo and charged attack, and Deep Wounds' bleed (D, owner's decision).
- **Otherworldly Damage** is the damage of abilities. All of the Reaper's abilities use it.
- **Pure Damage** ignores all resistances, absorption hearts and shields, and deals its full amount.
- **Weapon Resistance (WR)** and **Otherworldly Resistance (OR)** reduce their damage type.
- **Knockback (D, decided by the owner):** Weapon Damage always knocks its target back, away from the attacker, unless a
  class kit says otherwise. Otherworldly Damage never knocks back, unless the ability says so. Pure Damage has no rule
  of its own, and Crimson Pact's self-damage has no causing entity, so it pushes nobody. In the game this is the vanilla
  tag `minecraft:no_knockback`, which holds Otherworldly Damage and not Weapon Damage. An ability that wants knockback
  applies it explicitly after its hit, and a kit that wants Weapon Damage without knockback gives that attack a damage
  type of its own in the tag: Deep Wounds' bleed does this (`bleed_damage`) and so does the Objective Verdict's landing (`verdict_damage`, which has the Weapon
  Damage death message), each in the Weapon Damage tag and in
  `minecraft:no_knockback`). No ability pushes its target yet. A target's own knockback resistance still applies.
- **Vanilla armor, armor toughness and Protection enchantments do not reduce** Weapon, Otherworldly or Pure Damage.
  Vanilla damage (fall, fire, plain mob hits) still uses them.
- **Power snapshot:** every effect that depends on OP or WP stores the value at the moment it was applied and ignores later
  changes to it. This is a rule for every present and future ability.
- **Mobs:** vanilla mobs get no resistances (open to debate). Mobs added by this mod may.
- Health values: 1 OP is worth 1 HP of damage when an ability says 100% of OP.

**Sources of OP and WP.** The game adds them where they are read (`PowerSources.of` for OP, `PowerSources.weaponPower` for WP): the
Otherworldly Power or Weapon Power attribute, which carries gear, potions and effects, plus the class base. The base is not an attribute
modifier, so `/attribute` shows only the first part. Mastery levels give no power.

| Source | In the MVP | Status |
|---|---|---|
| Class base power | The Reaper has 10 OP (`crimsonReaper.basePower`) and 10 WP (`crimsonReaper.baseWeaponPower`) | P |
| Mastery level | None. Mastery levels no longer give OP (the owner's decision); obtainable Fragments are planned for power | D |
| Potions and effects | Crimson Pact (in the game, as an attribute modifier); others by command | D (sources), P (values) |
| Gear and enchantments | Out of scope | D (source) |

**Formulas**

| Quantity | Formula |
|---|---|
| Damage multiplier for resistance `R` (`R >= 0`) | `100 / (100 + R)` |
| Damage multiplier for resistance `R` (`R < 0`) | `2 - 100 / (100 - R)` |
| Damage taken (Weapon, Otherworldly) | `damage * multiplier(R)` with `R` the target's WR or OR |
| Damage taken (Pure) | `damage` |
| Effective health against a type | `health * (1 + R / 100)` |
| Reaper power | `OP = 10 + gear, potions and effects` and `WP = 10 + gear, potions and effects` (neither depends on the mastery level) |

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Otherworldly Power | `OP` | 10 | 0 to 10,000 | HP of damage per 100% | P |
| Weapon Power | `WP` | 10 | 0 to 10,000 | HP of damage per 100% | P |
| Weapon Resistance | `WR` | 0 | -1,000 to 10,000 | points | D |
| Otherworldly Resistance | `OR` | 0 | -1,000 to 10,000 | points | D |

| Resistance | Damage taken | A 30 damage hit deals |
|---|---|---|
| -50 | 133.3% | 40 |
| 0 | 100% | 30 |
| 25 | 80% | 24 |
| 50 | 66.7% | 20 |
| 100 | 50% | 15 |
| 200 | 33.3% | 10 |

These values are asserted by `DamageResistanceTest`, and the in-game behavior by `DamageTypeGameTests`.

**Vanilla defences (D)**

| Vanilla defence | Weapon and Otherworldly Damage | Pure Damage |
|---|---|---|
| Armor and armor toughness | Ignored, and armor loses no durability | Ignored |
| Protection and other damage enchantments | Ignored | Ignored |
| The Resistance potion effect | Ignored | Ignored |
| Shields | Do not block | Do not block |
| The hurt cooldown (half a second of invulnerability) | Ignored, so every hit lands in full | Ignored |
| Absorption hearts | Absorb the damage first | Ignored, so absorption stays untouched |
| Totems of undying | Work as usual | Work as usual (Crimson Pact cannot kill, so it never matters) |

**Ids:** every stat is an entity attribute in the `armsofanotherworld` namespace and exists on every living entity:
`otherworldly_power`, `weapon_power`, `weapon_resistance`, `otherworldly_resistance`, `attack_speed`, `cooldown_factor`,
`health_regeneration`, `life_steal`, `otherworldly_vamp`, `weapon_penetration_flat`, `weapon_penetration_percent`,
`otherworldly_penetration_flat`, `otherworldly_penetration_percent`, `critical_chance` and `critical_damage`. The damage
types are `weapon_damage`, `bleed_damage` and `verdict_damage` (all three in the Weapon Damage tag
`armsofanotherworld:weapon_damage`), `otherworldly_damage` and `pure_damage`, so
`/damage <target> <amount> armsofanotherworld:weapon_damage` and
`/attribute <target> armsofanotherworld:weapon_resistance base set 100` work by hand. No damage type scales with the
difficulty.

**Worked example:** a 20 HP player with OR 50 is hit by Crimson Flower for 26 damage. The multiplier is
`100 / 150 = 0.667`, so they take 17.3 and keep 2.7 HP. With vanilla netherite armor and Protection IV, they still
take 17.3, because vanilla armor does not apply.

**Edge cases:** an infinite resistance blocks all non-Pure damage, and minus infinity doubles it. NaN is rejected.
Resistance read at damage time, not at cast. Pure Damage never calls the formula.

**Acceptance criteria**
- A hit of each type applies only its own resistance, in the table's values.
- Pure Damage on a target with 1,000 WR and OR deals its full amount.
- Netherite armor with Protection IV does not change the damage taken from any of the three types, and the armor loses
  no durability.
- The Resistance effect and shields do not reduce the three types, and two hits in the same tick both land in full.
- Absorption hearts absorb Weapon and Otherworldly Damage and are untouched by Pure Damage.
- Vanilla damage is not changed by Weapon or Otherworldly Resistance.
- Changing OP or WP after a stack or flower was applied does not change that stack's or flower's damage.

### Penetration

**Rules (D, the owner's decisions of 2026-12-02)**
- Weapon Penetration lowers the target's Weapon Resistance against Weapon Damage (bleeds and the Objective Verdict
  included), and Otherworldly Penetration lowers Otherworldly Resistance against Otherworldly Damage. Each comes as a
  flat amount and as a percent.
- The percent part is taken first, then the flat part.
- Penetration only removes protection: a positive resistance never goes below 0, and a resistance of 0 or below is not
  changed.
- It is read from the attacker at the moment of each hit (not snapshotted), so a bleed tick uses the attacker's
  penetration at that tick. A hit with no living attacker has no penetration.

| Quantity | Formula |
|---|---|
| Resistance after penetration (`R > 0`) | `R_eff = max(0, R * (1 - p / 100) - f)` |
| Resistance after penetration (`R <= 0`) | `R_eff = R` |
| Damage taken | `damage * multiplier(R_eff)` |

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Weapon / Otherworldly Penetration (percent) | `p` | 0 | 0 to 100 | % | D |
| Weapon / Otherworldly Penetration (flat) | `f` | 0 | 0 to 10,000 | resistance points | D |

**Worked example:** 100 WR against 30% and 20 flat Weapon Penetration: `100 * 0.7 - 20 = 50`, so a 30 damage hit deals
`30 * 100 / 150 = 20` instead of 15. (Flat first would leave 56.)

**Edge cases:** penetration above the resistance stops at 0; percent above 100 counts as 100; NaN is rejected.

**Acceptance criteria**
- 30% and 20 flat Weapon Penetration turn 100 WR into 50 for Weapon Damage and a bleed, and do nothing for
  Otherworldly Damage.
- A target with -50 resistance takes the same damage with or without penetration.
- A hit with no attacker is reduced by the full resistance.

### Critical hits

**Rules (D)**
- Only basic attacks can crit: the combo hits and the charged attack. Abilities and damage over time (bleeds, drains)
  never crit.
- Each target of a swing rolls on its own. A crit multiplies the hit by Critical Damage.
- Critical Chance stops at 100% (every hit crits). Critical Damage starts at 200% (a crit doubles the hit).
- The Infused Blade bonus (level 8 A) is half of the hit it rides on, crit included, with no roll of its own.
- A crit's damage number is drawn 1.5 times bigger and in bold. It pops in bigger still and settles to that size, and it
  flashes white-gold (`#FFF2B0`) before it turns into its damage type's color (owner, 2026-12-02).
- Every target a crit lands on shows a star burst and crit sparks, and a swing that crits plays one hard hit sound (a sharp
  crack, a heavy low thump and a short metallic ring) at the first target it crit, however many it crit (owner, 2026-12-02).

| Quantity | Formula |
|---|---|
| Is it a crit | `roll * 100 < c`, with `roll` uniform in [0, 1) |
| Crit damage | `damage * d / 100` |

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Critical Chance | `c` | 0 | 0 to 100 | % | D |
| Critical Damage | `d` | 200 | 100 to 1,000 | % | D |
| Crit number size | | 1.5 | 1 to 3 | times a plain number | D |
| Crit number pop start | | 2 | 1 to 4 | times its size | P |
| Crit number pop time | | 4 | 0 to 10 | ticks | P |
| Crit number flash time | | 8 | 0 to 24 | ticks | P |

**Worked example:** a 6 damage combo hit at 25% Critical Chance crits one hit in four, for 12 damage at 200%.

**Edge cases:** Critical Damage below 100% counts as 100%, so a crit never lowers a hit. 0% chance never rolls a crit.

**Acceptance criteria:** at 100% every combo hit and charged attack deals Critical Damage, at 0% none does, and no
ability or bleed ever crits.

**As built:** the roll is made per target in the Reaper's hit (`ReaperCombat`), and the hit carries whether it crit
(`HitSource`) so the damage number can be drawn bigger. The burst, sparks and sound are sent by `CriticalHitSync`; the
pop and flash curves are in `DamageNumberMotion`. Checked by `ReaperCombatGameTests` (also: a swing that crits two
targets bursts on both and plays the sound once), `DamageNumberGameTests` and `DamageNumberMotionTest`.

### Life Steal and Otherworldly Vamp

**Rules (D)**
- Life Steal heals its percent of every Weapon Damage instance the holder deals, and Otherworldly Vamp of every
  Otherworldly Damage instance, damage over time included (each bleed tick heals).
- The amount is the damage dealt after resistance, counting what absorption hearts took and not capped by the target's
  remaining health.
- An ability's own heal (Blood Siphon heals 100% of its drains) adds to the stat's percent in the same heal.
- Pure Damage and self-damage heal nothing.
- A heal shows a burst of dust around the healed player's body, seen by everyone near (#141, P): Weapon Damage orange for
  Life Steal and Otherworldly teal for Vamp, 2 particles per health healed by the stat's own share (at least 2, at most
  12), once a tick for each kind (a sweep healing from five targets shows one). Nothing shows at full health, and an
  ability's own heal does not count toward it (Blood Siphon has its own drain effects).

| Quantity | Formula |
|---|---|
| Health healed | `dealt * (s + a) / 100` |
| Burst particles | `clamp(ceil(2 * dealt * s / 100), 2, 12)` |

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Life Steal (Weapon Damage) or Otherworldly Vamp (Otherworldly Damage) | `s` | 0 | 0 to 1,000 | % | D |
| The ability's own heal | `a` | 0 (Blood Siphon 100) | 0 or more | % | D |
| Damage dealt after resistance | `dealt` | - | 0 or more | HP | D |

**Worked example:** 20% Life Steal and a 30 damage hit on 50 WR: dealt `30 * 100 / 150 = 20`, healed `20 * 0.2 = 4`.

**Edge cases:** no damage dealt or a share of 0 heals nothing; a dead attacker is not healed.

**As built:** one listener on the damage event (`LifeStealHandler`) heals from the damage dealt plus what absorption
took. An ability's own share travels in its hit (`HitSource`), so Blood Siphon has no heal code of its own. Checked by
`LifeStealGameTests`.

**Acceptance criteria:** 20% Life Steal heals 4 from the example; a bleed tick heals; Otherworldly Vamp heals from
Otherworldly Damage and not from Weapon Damage; Pure Damage heals nothing; a heal of 1.5 shows 3 orange particles, a
second in the same tick none, a Vamp heal of 10 is capped at 12, and a heal at full health or Blood Siphon's own drain
without Vamp shows none (`HealEffectsGameTests`).

### Cooldown Reduction

**Rules (D)**
- Every source of Cooldown Reduction multiplies the remaining cooldown factor, so sources never simply add: two 20%
  sources give 36%, and no number of sources reaches 100%.
- It shortens every cooldown of the class: its abilities, and its passive's cooldown when the passive has one (the
  Crimson Reaper's Deep Wounds has none). It does not shorten the charged attack's cooldown or the mastery respec.
- In the game it is the `cooldown_factor` attribute (base 1). A source is an `ADD_MULTIPLIED_TOTAL` modifier of minus its
  share, and a class's own sources (picks) multiply in when the cooldown is started.

| Quantity | Formula |
|---|---|
| Cooldown factor | `F = k * product(1 - r_i / 100)` over every source `r_i` |
| Cooldown Reduction shown | `(1 - F) * 100` % |
| Cooldown | `max(1, round(base * F))` ticks |

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Cooldown factor attribute | `k` | 1 | 0.01 to 1 | multiplier | D |
| One source's reduction | `r_i` | - | 0 to 99 | % | D |
| Factor floor | - | 0.01 | fixed | multiplier | D |

**Worked example:** three 10% sources give `0.9^3 = 0.729`, shown as 27.1%. A 26 s cooldown becomes `round(520 * 0.729)`
= 379 ticks, 18.95 s.

**Edge cases:** a cooldown never drops below 1 tick; the factor never drops below 0.01.

**As built:** every class cooldown is `CooldownReduction.ticks(base, ClassStats.cooldownFactor(player, class))`, the
attribute's factor times the class's picks (`ClassStatSource.cooldownFactor`). The Reaper's four abilities take theirs
from `ReaperAbilities.cooldownTicks`, so the cast, the HUD's sweep and the stats panel agree. A passive with a cooldown
uses the same call. Checked by `CooldownReductionTest` and `AttackSpeedCooldownGameTests`.

**Acceptance criteria:** two 20% sources show 36%; a 16 s cooldown at 27.1% is 233 ticks; a passive cooldown is reduced
by the same factor as an ability.

### Attack Speed

**Rules (D)**
- Attack Speed is a bonus percent on the speed of basic attacks: it shortens the time between combo hits, and the swing
  animations play faster by the same ratio. It does not change the combo window, the tap and charge times or the
  charged attack's cooldown.
- The panel shows attacks per second from the interval after rounding to whole ticks.

| Quantity | Formula |
|---|---|
| Interval | `max(1, round(base / (1 + A / 100)))` ticks |
| Attacks per second | `20 / interval` |
| Swing speed | `round(100 * base / interval)` % |

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Attack Speed | `A` | 0 | -90 to 1,000 | bonus % | D |
| Base interval | `base` | the class's (Reaper 16 ticks) | 1 or more | ticks | D |

**Worked example:** the Reaper's 16 tick interval at +30% is `round(16 / 1.3)` = 12 ticks, 1.67 attacks per second, with
swings at 133%. At +100% it is 8 ticks and 2.5 per second.

**Edge cases:** an interval never drops below 1 tick; a bonus below -90% counts as -90%.

**As built:** `ClassStats.attackIntervalTicks(player, class)` adds the attribute and the class's own bonus (Agile
Reaper's +100%) and applies the formula to the class's base interval; the combo hits on it and the panel shows it.
Checked by `AttackSpeedTest` and `AttackSpeedCooldownGameTests`.

**Acceptance criteria:** +100% turns 16 ticks into 8 and plays swings at 200%, from the attribute alone as from Agile
Reaper.

### Health Regeneration

**Rules (D)**
- Heals its amount in HP once every second, on top of vanilla's food regeneration, for players and mobs alike (#142).
  Nothing at full health or when dead.

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| Health Regeneration | 0 | 0 to 1,000 | HP per second | D |

**Acceptance criteria:** 2 Health Regeneration heals 2 HP each second and stops at full health; a mob given it heals
too, and one without it does not.

### Health, Movement Speed and Jump Height

These are vanilla's attributes, shown in the mod's units (D).

| Stat | Shown as | Formula | Default (player) |
|---|---|---|---|
| Health | max health in HP | `minecraft:max_health` | 20 |
| Movement Speed | blocks per second on normal ground | `speed * 0.98 * 20 / (1 - 0.6 * 0.91)` = `speed * 43.17` | 4.317 walking, 5.612 sprinting |
| Jump Height | blocks a jump rises | sum of `v` while `v > 0`, starting at `v = jump_strength + 0.1 * jump_boost_level`, each tick `v = (v - 0.08) * 0.98` | 1.2522 (Jump Boost I 1.836, II 2.517) |

These values are asserted by `MobilityTest`; the other stats' tables by `PenetrationTest`, `CriticalHitTest`,
`LifeStealTest`, `CooldownReductionTest` and `AttackSpeedTest`.

## 2. Class weapon, controls and keybinds

**Rules**
- A class weapon is a regular item. Holding it in the **main hand** gives you its kit. The off-hand never does.
- Class weapons **never mine** and never break blocks. The attack button always attacks.
- The Crimson Reaper's scythe (`armsofanotherworld:crimson_reaper_scythe`) is obtained from a creative tab named
  "Arms of Another World" and with `/give`. It has one stack size, no durability and cannot be enchanted. (P)
- Until its own model exists, the scythe uses the vanilla netherite hoe texture as a placeholder.
- The class of a player is read from the main hand every tick, on the server. A player who never holds a class weapon
  has no class state at all.
- The four ability keys apply only while a class weapon is in the main hand and the class is active (section 3).
  Without one, every key does its vanilla job.
- Casting needs a valid target or aim point. A failed cast (no target, out of range) costs no cooldown.
- A cast starts the ability's cooldown immediately. Cooldowns are per ability and per class, and keep counting down
  while the class is unequipped (D).

| Action | Default key | Rebindable | Status |
|---|---|---|---|
| Combo attack (tap) and charged attack (hold) | Left mouse button | Yes | D |
| Ability 1 | Right mouse button | Yes | D |
| Ability 2 | Left shift | Yes | D |
| Ability 3 | E | Yes | D |
| Ultimate | R | Yes | D |
| Open inventory while a class weapon is held | G | Yes | D |
| Mastery menu | M | Yes | P |
| Inspect HUD (hold): frees the cursor so the stats panel and the ability slots show tooltips ([section 11](#inspect-tooltips)) | Left Alt | Yes | D |

**As built:** the four keys are in the controls menu under "Arms of Another World" and can be rebound. A press while a
class weapon is held and no screen is open is sent to the server, which casts the ability only while the Reaper is the
active class (the client never decides). Only ability 1, Blood Siphon, exists so far, and the other keys do nothing
yet. Right click is already overridden: while a class weapon is held it stops using items and placing blocks, and with
them opening doors and chests and trading, until the weapon is put away. E is overridden too: while a class weapon is held, no
screen is open and ability 3 is on the inventory key (the default), E casts ability 3 and G opens the inventory,
the way vanilla does in survival and in creative. G and not Tab, because Tab is vanilla's player list and opening a
screen would hide it. With the weapon away, or ability 3 on another key, E opens the inventory as usual and G does
nothing. Cooldowns are saved with the player
and kept through death and logout, as the tick they are ready at, so they also run while the weapon is put away.

**Shift as built:** while a class weapon is held, no screen is open and ability 2 is on the same key as sneak (the
default), a tap of that key shorter than the tap threshold casts ability 2, and holding it longer sneaks, a moment late.
The sneak is held back on the client for that moment, and the cast is sent when the key is let go. The tap threshold is
a client setting (`controls.shiftTapThresholdSeconds`, section 12), because the server never sees the key. The key is
checked once a tick, so a tap shorter than a tick can be missed. When ability 2 is bound to another key, sneak works at
once and that key casts on press, like the other abilities. With the vanilla option "Sneak: Toggle" on, a tap is what
toggles sneaking and the key reads as held from then on, so a tap cannot be told from a hold: the key then casts ability
2 on press and also toggles sneaking, as it does without the mod.

**Handling of the vanilla clashes (P):** while a class weapon is active, right click does not use items or place
blocks, E does not open the inventory (G does), and left shift sneaks only when held longer than 0.25 s. A tap
shorter than that casts Crimson Pact instead.

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| Shift tap threshold | 0.25 | 0.1 to 1.0 | s | P |

**Worked example:** the player holds the scythe and presses E. Crimson Flower aims at the crosshair. With the
scythe in the off-hand instead, E opens the inventory.

**Edge cases:** an ability key held while a GUI is open does nothing. Rebinding two actions to one key follows
vanilla's conflict warning. Casting while riding or flying is allowed.

**Acceptance criteria**
- The scythe is in the creative tab, and `/give` works.
- Pressing RMB with the scythe in hand never places a block, and without it does.
- Attacking with the scythe pointed at a block never damages or breaks the block, in survival and in creative, while
  attacking a mob still works.
- A scythe in the off-hand gives no class.
- All four ability keys can be rebound in the controls menu and the HUD labels follow.
- A failed cast does not start a cooldown.

## 3. Class switching

**Rules (D unless marked)**
- Holding a class weapon in the main hand makes that class **attuning** for 2 s, whatever was held before. During
  attunement the abilities, combo and charged attack are locked, and the HUD shows an attunement bar.
- There is no swap lock: selecting a class weapon always starts attunement right away, including a different class
  weapon and the class just left. Leaving a class is always instant.
- Vanilla items always work.
- Cooldowns of every class keep counting down while it is attuning or unequipped.
- The state is not saved: logging out or dying clears it, with the timer (P).
- Until the HUD exists, every change of state shows one short message on the action bar: "Crimson Reaper: attuning
  (2 s)" and "Crimson Reaper: ready", counting the seconds left, rounded up. Nothing is shown for the neutral state.
  The HUD replaces these messages.
- Timing counts game ticks (20 a second), so a lagging server stretches them like everything else in the game.

| State | Trigger | Next state |
|---|---|---|
| Neutral (no class weapon held) | Select a class weapon | Attuning, 2 s timer |
| Attuning | The 2 s end | Active |
| Attuning or Active | Select nothing or another item | Neutral |
| Attuning or Active | Select another class weapon | Attuning, new 2 s timer |
| Any | Death or logout | Neutral, timer cleared (P) |

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| Attunement delay (`classes.attunementSeconds`) | 2 | 0 to 60 | s | D |

**Worked example:** at 0 s the player selects the scythe: attuning until 2 s. At 1 s they switch to a sword: neutral. At
1.5 s they re-select the scythe: it attunes again at once, and is usable at 3.5 s.

**Edge cases (P defaults, open in the CDD):** returning to the class just left repeats the full delay. Dropping or
losing the held weapon counts as leaving. Picking one up into the selected slot counts as selecting it. Death clears
the timer. A class change in the off-hand never counts.

**Acceptance criteria**
- Right after selecting the scythe, no ability or combo works for 2 s and the HUD bar fills.
- Selecting the scythe right after leaving it attunes at once, for the full 2 s again.
- A cooldown started before putting the scythe away is still running when it returns.
- Dying or logging out leaves no attunement behind.
- The action bar shows "attuning" and "ready" once per change, never every tick.

## 4. LMB combo and charged attack

**In the game now:** the whole section: the three-hit combo, swings at empty air and the charged attack, driven by the
attack button's press and release.

**Rules**
- **A tap or a hold is decided on release (D).** Releasing within the tap threshold does the next hit of the combo.
  Releasing after the charge time does the charged attack. Releasing in between does nothing. A swing is therefore
  felt when the button comes up, about a tenth of a second after the press.
- Each tap within the combo window of the last hit continues the **three-hit combo**: a
  horizontal sweep, a reverse sweep and an overhead slam. After the third hit, or when the window runs out, the combo
  resets. (P, D that the combo is custom per class)
- Each hit deals Weapon Damage to every living target in a frontal arc and applies **1 Deep Wounds stack** to each
  target hit (D).
- **Holding** the attack button charges. Releasing after the charge time (and outside the cooldown) does the charged
  attack: first the user **dashes 3 blocks forward over 0.33 s** (D), the way they face on the level (looking up or down
  does not tilt it), and only when the dash is over does the **360° reap** happen around the user, where they now stand,
  for Weapon Damage to every living target in range, applying **2 Deep Wounds stacks** to each (D). The combo starts
  again after the reap (P). The cooldown starts at the release and only blocks the next charged attack, and taps still work
  during it (P).
- **During the dash** the scythe keeps the charge pose and the reap's own swing, sound and ring start with the sweep. The
  attack button does nothing until the sweep is over. A wall stops the dash where it is, and the sweep happens there. If
  the user dies or puts the scythe away during the dash, there is no sweep (P).
- The attack never targets the user, allies by team, or items.

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| Hit 1 Weapon Damage (`hit_1`) | 60% of `WP` (6 at the base WP of 10) | 0 to 10,000% | of WP | P |
| Hit 2 Weapon Damage (`hit_2`) | 60% of `WP` (6) | 0 to 10,000% | of WP | P |
| Hit 3 Weapon Damage (`hit_3`) | 90% of `WP` (9) | 0 to 10,000% | of WP | P |
| Charged Weapon Damage (`charged`) | 120% of `WP` (12) | 0 to 10,000% | of WP | P |
| Hit interval (attack cooldown) | 0.8 | 0.2 to 3 | s | P |
| Combo window | 0.8 after the interval | 0.2 to 3 | s | P |
| Arc (frontal) | 120 | 30 to 360 | degrees | P |
| Reach | 3.5 | 1 to 8 | blocks | P |
| Tap threshold | 0.25 | 0.1 to 1 | s | P |
| Charge time | 0.5 | 0.3 to 5 | s | D |
| Charged radius | 3.5 | 1 to 8 | blocks | P |
| Dash distance before the charged sweep (`dash`) | 3 | 0 to 10 | blocks | D |
| Dash time (`dash_s`), which is also how long the sweep waits after the release | 0.33 | 0.05 to 2 | s | D |
| Longest wait of the sweep for the client's report (`sweep_wait_s`), past its own time; 0 means it never waits | 0.5 | 0 to 5 | s | D |
| Stacks per combo hit | 1 | 1 to 6 | stacks | D |
| Stacks per charged attack | 2 | 1 to 6 | stacks | D |
| Cooldown after a charged attack | 1.5 | 0 to 10 | s | P |

**Formula:** Weapon Damage dealt = `share_of_hit * WP * multiplier(WR of target)`, where `share_of_hit` is `hit_1`, `hit_2`, `hit_3` or
`charged`. It is not scaled by OP, so Crimson Pact does not make the attack button stronger. The WP is read at the hit.
Dash: `dash_ticks = max(1, round(dash_s * 20))` (the server counts 20 ticks a second, so 0.33 s is 7 ticks, 0.35 s) and the push is
`dash / dash_ticks` blocks on each of those ticks along the facing `(-sin(yaw), cos(yaw))`, so it ends exactly `dash` blocks away
in open ground; the sweep is due on the tick after the last push, `dash_ticks` ticks after the release, and then comes when the
player's client says its dash is over (see below).

**How the dash is driven (as built):** the player's movement belongs to their client, so the server does not push the player. At the release it
sends the player one message (ticks, distance and facing) and their client runs the dash, counting its own ticks: one push for each, then the
stop, through the player's normal movement, so it is smooth and a wall stops it. Counting its own ticks, the client always covers the whole
distance, however it stutters or whenever messages arrive (a version that pushed from the server's clock came up short, 1.78 blocks in a test
with a 250 ms stutter). The keys do not push the player while the dash runs, so a held key cannot lengthen or bend it. The server keeps
the timing, the cancel and the sweep.

**The sweep waits for the client (as built):** when its dash is over the client sends the server one more message, with nothing in it. The
server does the sweep from where it sees the player, which is where the dash ended because the position reports of all the pushes were sent
before that message on the same connection, and it never takes a position from the message. The sweep is never earlier than its own time
(`dash_ticks` after the release), so a client cannot bring its attack forward. It comes as soon as the report has arrived, or at the latest **10
ticks (0.5 s)** after its own time (the setting `chargedSweepWaitSeconds`, from 0 to 5 seconds, where 0 means it never waits), so a client that never reports (one that skips the dash, or has no client side of the mod) is not held back
for longer. This centers the sweep where the player really ended up, also after a stutter of the client. The cost is that the hit, swing,
sound and ring of the sweep come when the dash is over on the client, which is about one tick after the server's own time in singleplayer and
about the player's ping later on a server, plus any stutter, up to the cap (P). A client that skips the dash only costs itself the lunge, since
the sweep is decided by the server (accepted).

**Picks (mastery level 8, D, the owner's design, built).** They are read at each hit (and each dash), so nothing needs storing.
- **Infused Blade (A):** every hit of the combo and the charged attack, on each target its Weapon Damage landed on, also deals **50% of that Weapon Damage** (before resistance, after a crit, with no crit roll of its own)
  as a separate **Otherworldly Damage** hit, reduced by Otherworldly Resistance and shown as its own teal number (`AttackPickMath.bonusDamage`). The Deep Wounds stacks come from
  the Weapon hit only. At WP 10: hit 1 deals 6 + 3, hit 3 deals 9 + 4.5, the charged attack 12 + 6.
- **Agile Reaper (B):** **+100% Attack Speed** (section 1, added to the attribute's): the interval 0.8 s becomes 0.4 s (the window after it stays 0.8 s), the swings play **twice as
  fast** so they fit (the payload of a swing carries the speed, 200%), and the charged attack's dash is **twice as long** (3 blocks becomes 6, over the same 0.33 s; the sweep is
  still centered where the dash ends, section above).
- Acceptance: a press 8 ticks after a hit counts with Agile Reaper and 7 does not, and 16 without it; the string ends one window later; the combo swings are announced at 200% and
  the other swings at 100%; the dash message carries 6 blocks in 7 ticks; each Infused Blade hit deals its Weapon Damage plus half of it as Otherworldly Damage with the resistances
  applying to their own part, puts one stack and not two, and none for a target the Weapon hit did not land on (`AttackPickMathTest`, `ScytheSwingSpeedTest`,
  `AttackDeepWoundsPickGameTests`, and the `runClientShots` check of the work in progress when it was built: with real key presses the client ran a 6.00 block dash, counted a tap
  10 ticks after the first as the second hit, and its first swing lasted 5 ticks).

**Worked example:** a full combo on a zombie (20 HP, WR 0) deals `6 + 6 + 9 = 21`, killing it on the third hit, and
leaves 3 Deep Wounds stacks. Against a target with 50 WR, the combo deals `21 * 0.667 = 14`.

**Input as built:** the client sends only a press, a release or a cancel of the attack button, and the server measures
the time between them, so a client cannot shorten a charge or skip a cooldown. A cancel is sent when a screen opens or
the weapon is put away, so a charge never fires from a menu. The server ignores the messages while the Reaper is not
the active class and ends a hold when the weapon leaves the main hand. The vanilla attack, punch and block break are
cancelled on the client, and the arm swing is played by the server. The target of a tap is what the server finds
under the crosshair within reach, and it can be nothing, which is a swing at empty air that still hits the arc and
advances the combo. A reap needs a hold of at least the charge time, resets the combo and plays a ring of particles. A held button
is one press, whatever the crosshair is on: the game clicks again on every tick of a hold while the crosshair is on a block, and
the client reports only the first click (`AttackPressGate`), so the charge works at a block, at an entity and at air alike.

**Sounds and particles as built:** each hit of the combo plays the Reaper's own swing sound (one of three variants, picked at
random). A dark red crescent (the `blood_sweep` particle, six frames played once over 6 ticks) lies flat in the horizontal
plane at waist height around the player, and it is the hit area: its outer edge is at the reach (`crimsonReaper.reachBlocks`,
3.5), its two ends are the two edges of the frontal arc (`crimsonReaper.arcDegrees`, 120) centered on the way the player faces,
and its concave side is toward the player. It sweeps in from the player's right to the left and fades, and it follows the config
values. A reap plays its own longer, deeper sound and the same slash as a whole ring out to `chargedRadiusBlocks` (360 degrees),
whose bright head sweeps around once. The slash is a strip texture (64x16) that the client bends along the arc in pieces, with
the geometry (segments, edge angles, offsets) tested against the same `Arc` the hit uses (`SweepBandTest`). The sounds are
generated and the particle is pixel art, both stand-ins for final art and audio that can replace the files without any code
change. The combo's reverse sweep (hit 2) and overhead slam (hit 3) use the same flat crescent for now. 

**Model and swings as built:** the scythe is a cube model (GeckoLib draws it: 192 cubes in bones for the pommel, shaft, vines,
collar, hanging vines, blade and blood veins, a 16-color palette texture and a glow mask that keeps only the glowing colors): a
crimson stem shaft in rings, weeping vines spiraling up it and hanging from a dark collar, a crescent blade with a dark spine,
bright blood veins and a lighter cutting edge, and a glowing teal bulb (`#3EB489`) as the pommel. The blade leaves the top of the shaft going straight
forward, away from the player, and curves only gently down the shaft, so its tip points outward and not down (seen from above,
the scythe is a bar across the front of the player with the blade running forward from its right end). The model is made by a
script and fitted to the hand by moving it so the point the hand grips (28 sixteenths above the pommel) is its origin.

**Glow and pulse:** the glowing colors (the stem's glowing lines, the blood veins and the teal bulb) are drawn again at full
light on top of the model and pulse like a heartbeat, two throbs for each beat (a strong one, then a weaker one). The speed
follows the Deep Wounds stacks the passive slot of the HUD shows (section 11), so it tells the player how bleeding the target is.

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Beat speed with no stacks | `bpm_0` | 64 | 20 to 200 | beats per minute | D |
| Beat speed with every stack | `bpm_max` | 128 | 20 to 300 | beats per minute | D |
| Glow between beats | `dim` | 0.2 | 0 to 1 | share of full | P |

Formula: `bpm = bpm_0 + (bpm_max - bpm_0) * stacks / max_stacks`, so with the default cap of 6, each stack adds 10.67 bpm
(0 stacks 64, 3 stacks 96, 6 stacks 128). The beat carries on from where it was when the stacks change, and a stack count
the HUD does not show (no target) beats at `bpm_0`. The server does not tell the client about other players' stacks, so
another player's scythe beats at `bpm_0`. Acceptance: 0 stacks give 64 bpm and 6 give 128 (`ScythePulseTest`); the glow is
visibly brighter at the top of a throb than between beats (`runClientShots` pictures with the pulse held at both).

It is a **two-handed** weapon, in first and third person (D). Held, it lies diagonally across the body: the right hand higher near
the chest, the left hand lower near the hip, the blade up and out to the player's right (mirrored for a left-handed player). The
right hand holds it and the left hand is placed on the shaft. Both arms and the torso are posed by the game, and the vanilla arm
swing is not used. In first person, where vanilla draws no arms for a held item, both of the player's arms are drawn gripping it: the left hand low on
the shaft and the right hand on its upper part, the shaft coming out of the top of that hand so that the collar and the blade are clear
of it, with the shaft still diagonal and the middle of it seen between the hands.

Each kind of swing is its own motion (D), the same in first and third person and for everyone who can see the player:
- **Hit 1, horizontal sweep:** a wind-up to the right and a fast sweep across to the left, the torso turning with it.
- **Hit 2, reverse sweep:** the mirror image, from the left across to the right.
- **Hit 3, overhead slam:** raised high, then brought down hard in front.
- **Charge:** once the attack button has been held longer than a tap (0.25 s) the scythe is drawn back to the right and up, which
  takes a quarter second, so it is fully raised at 0.5 s, the charge time. It holds that pose until the hold ends and is lowered if
  the hold is cancelled or released without a swing. A tap, and clicks during another swing, show no charge pose and never
  interrupt or restart the swing that is playing.
- **Reap:** a wide wind-up and a sweep out to both sides.
The motions are a first version: the numbers (sweep and lift angles, timing) are one small table, to be tuned by eye.

The server tells the players near the swinger which motion started; a player who cannot take the message (a test player, or a
connection still joining) is skipped, so nothing fails for them. The charge time is 0.5 s (the tap threshold is 0.25 s).

**As built:** a press before the hit interval ends is ignored. A press up to interval + window after the last hit
continues the combo, a later one starts again at hit 1. The hits reach 3.5 blocks from the player's eyes, in the frontal
arc, and need line of sight. The clicked target is always hit. The attack skips the user, spectators, teammates and the
user's own tamed pets. While the class is still attuning, the attack does nothing, not even a punch. Damage is Weapon
Damage caused by the player, so kills, XP and PvP rules apply. Every hit, combo or charged, can crit
([Critical hits](#critical-hits)). Hit damage, interval, window, arc, reach and the
charged attack are in the server config (section 12).

**Edge cases:** hitting a bloodless mob deals damage but applies no stack. The combo resets when the class is
switched away, when the weapon is dropped and on death. A target at the edge of the arc counts. Hits are
server-authoritative.

**Acceptance criteria**
- Three presses within the window play three distinct swings with the listed damage, and a fourth restarts the combo.
- A hit on three zombies in the arc damages and stacks all three.
- Holding for the charge time then releasing dashes the user 3 blocks forward over 0.35 s (7 ticks), then hits everything
  around the user, where they stand then, for the charged damage and adds 2 stacks to each, and nothing is hit before the
  dash is over. A second release inside the cooldown does nothing and does not dash. Presses during the dash are ignored,
  and putting the scythe away during it cancels the sweep (`ReapDashTest`, `ReaperInputGameTests`, and the charge check of
  `runClientShots`, which measures the real dash: 3.00 blocks forward, within 0.05, with a 250 ms stutter of the client right after the
  release and the forward key held through the dash; `ReapDashRunTest`). With a 500 ms stutter that straddles the server's time for the sweep, the
  sweep waits for the client and still reaches something 6.3 blocks ahead of the start, 3.3 blocks from where the dash ended (`ReapDashTest`,
  `ReaperInputGameTests` and the charge check of `runClientShots`).
- A tap with nothing in front still counts as a hit of the combo.
- Looking at a block and holding the attack button charges and never mines.

## 5. Deep Wounds

**Rules**
- **Passive.** Main attacks apply bleed to the target, to a maximum of **6 stacks** (D).
- Each stack deals **Weapon Damage** once per second equal to `(15% + ML * 1.5%) * WP` (D, the owner's change from OP to WP). The
  amount comes from the Reaper's Weapon Power at application (the base and scaling are kept), and the damage is Weapon Damage, so
  Weapon Resistance reduces it and its number is the Weapon color. It uses its own damage type, `bleed_damage`, which is in
  the Weapon Damage tag and so counts as Weapon Damage everywhere (resistance, number, ignoring armor, enchantments and the
  hurt cooldown) but has no knockback, so a bleed that ticks every second does not push its target.
- A stack lasts **6 s** (D). Every main attack that would add a stack, even at the cap, **refreshes the duration of all
  stacks** to a full 6 s (D). If a hit adds more than the cap allows, the surplus is lost.
- Each stack stores the WP at application (D). The mastery level is read when the stack ticks (P).
- Bloodless mobs are immune and never receive a stack (D).
- The Reaper gets the kill credit and the drops.

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Maximum stacks | | 6 | 1 to 20 | stacks | D |
| Stack duration | | 6 | 1 to 60 | s | D |
| Tick interval | | 1 | 0.25 to 5 | s | P |
| Base share of WP | | 15% | 0 to 100% | of WP | D |
| Share per mastery level | | 1.5% | 0 to 10% | of WP per level | D |

**Formulas**
- Damage per stack per tick = `(0.15 + 0.015 * ML) * WP_at_application`, then `* multiplier(WR of target)`.
- Total over a full duration at 6 stacks = `6 * 6 * per_stack_tick` (before resistance).

| ML | WP (the base, the same at every level) | Share per stack | Per stack per second | 6 stacks per second | 6 stacks over 6 s |
|---|---|---|---|---|---|
| 0 | 10 | 15% | 1.5 | 9 | 54 |
| 4 | 10 | 21% | 2.1 | 12.6 | 75.6 |
| 10 | 10 | 30% | 3 | 18 | 108 |

**Worked example (ML 10, WP 10):** two charged attacks and a combo put 6 stacks on a boss. The boss takes
`6 * 3 = 18` per second while the stacks last. A potion that gives +10 WP afterwards leaves those stacks at 3 each because they stored
WP 10, and only stacks applied while it lasts use WP 20 (6 each). Crimson Pact gives OP and does not change the bleed at all.

**Picks (mastery level 9, D, the owner's design, built).** They are read when a stack is applied and stored in the stack (its power and its damage type), so a reset never
changes stacks that exist.
- **Infected Wounds (A):** the stacks made with it store the Reaper's **Otherworldly Power** (not the Weapon Power) and bleed **Otherworldly Damage**: `(15% + ML * 1.5%) * OP_at_application`,
  reduced by Otherworldly Resistance, shown in the Otherworldly color, with no knockback and skipping the hit cooldown as the bleed does. Stacks from every source (the attack button, Blood
  Siphon, Crimson Flower, Verdict) follow it, each storing the OP its source keeps (the flower's and the scythe's OP of planting and of the cast). A Crimson Pact of the usual kind therefore
  strengthens this bleed.
- **Deeper Wounds (B):** a Reaper can have **12 stacks** on a target instead of 6 (`DeepWoundsMath.maxStacks`). The stacks above a cap that is lowered later (a reset) stay until they expire and
  no more are added until there is room. The HUD shows n/12, and **Objective Verdict's "maximum stacks" is 12** with it. The drops over a target are drawn in two rows of six, so all 12 show (section 5, look).
- **Worked example (ML 9, OP 30, one Infected Wounds stack, OR 100):** `0.285 * 30 / 2 = 4.275` Otherworldly Damage per second; a stack of the usual kind with WP 10 and WR 100 deals `2.85 / 2`.
- Acceptance: a stack stores the power and type of the pick at its application, stacks of both kinds on one target bleed separately in one tick, 12 stacks fit with Deeper Wounds and 6 without
  it, a reset keeps the twelve and adds no more, and the Objective Verdict then applies 12 (`DeepWoundsPickStacksTest`, `AttackDeepWoundsPickGameTests`, and the `runClientShots` check of the work in
  progress when it was built: the display showed 12 of 12 stacks).

**Level 10 (D, the owner's design, built).** Read when a stack is applied (like a pick, with no pick to make): a Reaper of level 10 applies stacks that last
**12 s** instead of 6 (twice as long, `DeepWoundsMath.durationTicks`; a later hit refreshes all of that Reaper's stacks on the target to 12 s). While **any target has this
Reaper's maximum stacks** (6, or 12 with Deeper Wounds), the Reaper's **Weapon Power and Otherworldly Power are x1.3** (+30%, a named factor on the whole power, so it covers the
class base, gear and a Pact's bonus alike; `PowerMultipliers`), until no target does. A target stops counting when it dies, leaves the dimension, or its stacks run out or drop
below the maximum; this is looked at every 5 ticks, so the boost can outlast the last stack by up to a quarter of a second. Worked example: at base 10 and six stacks on a
zombie, WP and OP are 13; with a Pact's +6 on top they are 20.8 (16 x 1.3). The HUD shows no mark for the boost (P).

**As built:** the stacks are a transient attachment on the target, so a death, a reload or a logout clears them. Each
second the target is hurt once per Reaper with the sum of that Reaper's stacks as Weapon Damage (the bleed type) caused by them.
A Reaper who is offline or dead loses their stacks on that target. A late tick does not make up for missed ones. The
share uses the mastery level at the tick.

**Look and sound as built (everyone nearby sees it):** above the head of a bleeding target floats a row of 6 blood drops, one lit
(red) for each stack it carries in all, from every Reaper, the rest dark; with more than 6 stacks (the Deeper Wounds pick allows 12, and two Reapers' stacks add up)
a **second row of 6 drops floats above the first** and holds the 7th to 12th (at most 12 are drawn, the owner's choice), drawn facing the camera at full
light so that they read in the dark. Blood drips off its body, more often with more stacks (each stack adds a 3% chance each tick
that a drop falls: about 4 drops a second at 6 stacks, and twice as often at 12), and each drop forms, falls stretched and splats where it lands. A wound
opening (stacks applied) makes a short wet slice with a spatter of 6 drops, and each bleed tick makes two drops falling with a
spatter of 4 (both are quiet, the tick quieter, because they repeat). The server tells the players within 64 blocks of the target
the total and the tick the last stack runs out at whenever they change, and a player who comes into view of a bleeding target is
told at once; the client works out the expiry itself and forgets a target that died or left. The art is pixel art made in the
Pixelwright; the sounds are generated by `Assets/Audio/make_ability_sounds.py` and stand in for final recordings.

**Edge cases (P):** stacks vanish when the target dies, when the Reaper dies, or on a dimension change of the target.
Each Reaper has their own stacks on a target, with their own cap. Ticks ignore the hurt cooldown so none is lost.
The bloodless list starts as skeleton, stray, bogged, wither skeleton, iron golem, snow golem, blaze, breeze,
shulker, vex and wither, in the tag `armsofanotherworld:bloodless`, which data packs can extend.

**Acceptance criteria**
- Each hit adds 1 stack and each charged attack adds 2, up to 6.
- A seventh hit adds no stack but resets all stack timers to 6 s.
- A skeleton takes weapon damage and gets no stack.
- A stack applied before Crimson Pact does not increase after it.
- Stack damage is reduced by the target's OR.
- The bleed is Weapon Damage with no knockback: Weapon Resistance reduces it and Otherworldly Resistance does not, its number is
  orange, and a tick does not push the target (`DamageTypeGameTests`, `ReaperCombatGameTests`).
- A bleeding target shows as many lit drops over its head as it has stacks (all Reapers' stacks added up, at most 12, in two rows of 6), to
  every player near it, and shows none when the stacks ran out (`DeepWoundsVisualStoreTest`, `DeepWoundsVisibleStacksTest`,
  `DeepWoundsVisualGameTests`, and the `runClientShots` pictures of 1, 3 and 6 stacks, and the check of the work in progress when the Deeper Wounds pick was built, whose picture
  shows 12 stacks as two full rows).

## 6. Blood Siphon

**Rules**
- **Ability 1**, unlocked at mastery level 0 (D). Targets a mob or another player and links to them for 6 s, draining their life in **6 instances, one
  per second**, dealing Otherworldly Damage (D). The first instance lands 1 s after the cast (P).
- Cast range **9 blocks** from the crosshair target (D). The target is the living entity under the crosshair (P).
- The Reaper **heals for 100% of the amount drained, plus their Otherworldly Vamp** (D), up to their maximum health, with any excess lost (P).
- **Uncapped (D):** read as: an instance is not limited by the target's remaining health, so it always heals its
  full amount.
- The link **breaks** if the target is farther than double the cast range (18 blocks) from the Reaper, or if the
  Reaper or the target dies. Line of sight does not matter (D).
- Cooldown **16 s**, started on cast and shortened by Cooldown Reduction (section 1) (D).

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Cast range | | 9 | 1 to 64 | blocks | D |
| Break distance | | 18 | 2 to 128 | blocks | D |
| Duration | | 6 | 1 to 30 | s | D |
| Instances | | 6 | 1 to 30 | instances | D |
| Total drained at max level | | 19 | 1 to 1,000 | HP | D |
| Cooldown | | 16 | 1 to 600 | s | D |

**Formulas** (these are the verified code in `BloodSiphon`)
- Drain per instance = `(6 + ML) * 19 / 96` HP.
- Total over the cast = `(6 + ML) * 19 / 16` HP, so exactly 19 HP at ML 10.
- This is the earlier design of `2 + ML / 3` hearts per instance, scaled by `19 / 64`, which keeps every level's
  ratio.
- Damage dealt = `drain * multiplier(OR)` (after penetration), and healing = `dealt * (100 + v) / 100`, where `v` is
  the Reaper's Otherworldly Vamp in % (D, the owner's decision of 2026-12-02: 100% of what the drain dealt plus any
  Vamp, through the same heal as [Life Steal and Otherworldly Vamp](#life-steal-and-otherworldly-vamp)). `dealt`
  counts what absorption took and is not capped by the target's remaining health.

| ML | Per instance (HP) | Total (HP) |
|---|---|---|
| 0 | 1.1875 | 7.125 |
| 3 | 1.78125 | 10.6875 |
| 5 | 2.1771 | 13.0625 |
| 7 | 2.5729 | 15.4375 |
| 10 | 3.1667 | 19 |

**Worked example:** at ML 4 the drain is `10 * 19 / 96 = 1.979` HP per second, 11.875 HP in total. Against a target
with OR 100, the drain halves to 0.99 per second, and the Reaper heals 0.99 per second, 5.9 in total. With 50%
Otherworldly Vamp, the ML 0 drain of 1.1875 heals `1.1875 * 1.5 = 1.78` per second.

**As built:** the target is what the server finds under the crosshair within the cast range, with line of sight, and
never a teammate or the Reaper's own pet. A cast on cooldown shows the seconds left on the action bar, a cast with no
target shows "No target", and neither starts a cooldown. A link that is running blocks another cast. Each drain is
Otherworldly Damage caused by the Reaper, so mastery XP, kill credit and the Reaper's own resistance rules apply, and
the heal is the amount dealt after the target's resistance, up to maximum health. The drain is not capped by the
target's remaining health, so a drain that kills still heals in full. Duration and the number of instances are fixed at
6 s and 6; cast range, break distance and cooldown are in the server config (section 12).

**Edge cases:** a target that dies mid-cast ends the link, and remaining instances do not occur. The Reaper switching
class or dying ends it. Blood Siphon is not scaled by OP. A bloodless target can be drained.

**Look and sound (everyone nearby sees and hears it)**
- **The stream.** While a link runs, motes of blood leave the target's body, about 40 a second, and fly to the Reaper's
  chest, slowly at first and faster, with a sideways sway so it curls, following both of them as they move. A mote goes when
  it comes within 0.8 blocks of the Reaper (or after 2 s). It is shown to players within 64 blocks of the Reaper, and to a
  player who comes into view of the Reaper with a link already running. The message carries the tick the link ends at (the
  last drain plus 5 ticks), so a client that misses the end message stops drawing it by itself.
- **Each drain.** Teal Otherworldly sparks burst off the target with a soft gulp, and a crimson heal pulse (a ring and a plus
  that grow and fade over 8 ticks) shows on the Reaper with a low double thump.
- **Cast and end.** A deep suction that swells and ends in a gulp as the link opens, and a short snap when it ends or breaks.
- **Pose.** The scythe is drawn back a little and thrust out toward the target, and held there until the link ends, in first
  and third person (`ScytheAnimations.SIPHON`, held like the charge). The left hand stays on the shaft in it.
- **Sounds** (generated, quieter than the reap, with subtitles): `blood_siphon_cast` 0.75 s, `blood_siphon_drain` 0.28 s,
  `blood_siphon_heal` 0.35 s, `blood_siphon_end` 0.4 s.

**Picks (mastery level 1, D, the owner's design, built).** They are read at the cast and kept in the link, so a reset while it runs changes nothing.
- **Longer Siphon (A):** the duration is 50% longer, so the link drains **9 times** instead of 6, each drain the same size (`BloodSiphon.instances`). The
  total drained and healed is therefore 50% more: at ML 10, 28.5 instead of 19 (D, the owner's choice over spreading the same total over 9 s).
- **Deeper Siphon (B):** each drain that lands also applies **1 Deep Wounds stack** to the target (with the Weapon Power at that drain, section 5), unless the
  target is bloodless (it can still be drained) or the drain killed it. Six drains give up to 6 stacks, the cap.

**Level 10 (D, built).** Read at the cast and kept in the link: the link has **no end but the target dying or the link breaking** (a drain every second, so 30 s
is 30 drains and the healing goes on), it breaks **6 blocks farther away** (24 instead of 18 blocks), and every drain tells the viewers a new end so they keep drawing it.
Its stream of blood reaches the Reaper at any distance up to that (a mote flies for up to 5 s, about 45 blocks, and goes when it arrives). The
picks of level 1 still apply (Deeper Siphon stacks on every drain). A cast while a link is running still does nothing, and the cooldown starts at the cast as before.

**Acceptance criteria**
- Casting on a target within 9 blocks starts the link, and the HUD shows the cooldown immediately.
- Six instances occur at one second intervals and total the table value at each ML before resistance.
- Moving the target beyond 18 blocks breaks the link, and walls between them do not.
- The Reaper never heals above their maximum health.
- At 0% Otherworldly Vamp each drain heals exactly what it dealt; at 50% it heals 150% (`LifeStealGameTests`).
- Casting with no target within 9 blocks fails and starts no cooldown.
- A cast announces the link to the players near the Reaper, each of the six drains and the end are announced once, a link that breaks
  (too far, the target died) announces its end, and a cast that fails or is on cooldown announces nothing
  (`BloodSiphonVisualGameTests`, `SiphonLinkVisualStoreTest`).
- A link whose end was never received stops being drawn after its end tick, and the Reaper's pose is put away with the link.
- The `runClientShots` pictures show the stream from the target to the Reaper, the sparks and the thrust pose in first person
  (right and left handed), third person and from above.
- With Longer Siphon the link drains nine times at one second intervals, each the size of the usual drain, heals for all nine, and the client is told
  it ends nine drains later (`ReaperPickMathTest`, `SiphonPactPickGameTests`, and the `runClientShots` check of the work in progress when it was built).
- With Deeper Siphon each landed drain adds one stack storing the Weapon Power of that moment, a bloodless target gets none, and neither the Longer
  Siphon nor no pick adds any; a reset or a level below the pick's changes nothing about a link that is running or started without it.

## 7. Crimson Pact

**Rules**
- **Ability 2**, unlocked at mastery level 2 (D). Self-cast. The Reaper sacrifices **20% of their maximum health** as **Pure Damage** that ignores totems,
  and gains Otherworldly Power equal to **150% of the health sacrificed**, for **9 s** (D).
- Pure Damage ignores resistances, absorption and shields (D). The loss has no knockback (P).
- **It cannot kill the user (D):** the Reaper always keeps **1 HP** (half a heart). A Reaper with less than the full cost pays what leaves them
  1 HP, and gains power on what they actually paid. A Reaper at 1 HP or less pays nothing and gains nothing, and the cast still starts
  its cooldown (the pose, sound and aura still play, with a power of 0).
- Cooldown **26 s**, shortened by Cooldown Reduction (section 1) (D). The OP bonus is an effect that counts toward the OP snapshots taken while it is active.

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Health sacrificed | | 20% of max | 1% to 100% | of max HP | D |
| Health always kept | | 1 | fixed | HP | D |
| Power gained | | 150% | 0 to 1,000% | of health sacrificed | D |
| Duration | | 9 | 1 to 60 | s | D |
| Cooldown | | 26 | 1 to 600 | s | D |

**Formulas:** health sacrificed = `min(0.20 * max_hp, max(0, current_hp - 1))`. Power gained = `1.5 * health_sacrificed`.
Power while active = `OP + gained`.

**Worked example:** with 20 max HP at full health the Reaper sacrifices 4 HP and gains 6 OP, so an OP of 10 goes to 16 for 9 s. At
8 HP the cost is still 4 (a fifth of the maximum, not of what is left), leaving 4. At 3 HP they can pay only 2, leaving 1, and gain 3. At
1 HP they pay and gain nothing. With 40 max HP the cost is 8 and the gain 12.

**As built:** the power is a transient attribute modifier on Otherworldly Power (`armsofanotherworld:crimson_pact`), so
everything that reads OP sees it, including every snapshot taken while it lasts. The loss is Pure Damage with no causing
entity, so the Reaper earns no XP or kill credit from it. A running buff is a transient state, so a logout or a death
ends it, and the cooldown (saved with the player) keeps running. A cast on cooldown shows the seconds left on the
action bar and changes nothing. A creative player takes no damage but still gets the power, worked out from the health
the cast would have taken. A player who has just joined or respawned is protected for 3 s and takes no loss from it
either, but still gets the power (accepted, P). Health share, power ratio, duration and cooldown are in the server
config (section 12; the two settings are named `crimsonPactMaxHealthShare` and `crimsonPactPowerPerHealthSacrificed`, and the
older `crimsonPactHealthShare` and `crimsonPactPowerPerHealthLost` of a config file written before this change are no longer read).

**Edge cases:** healing during the buff does not remove it. Casting at very low health still works, costs only what leaves 1 HP and
never kills. Dying removes the effect. The buff is not extended by a recast, since the cooldown is longer than it.

**Picks (mastery level 5, D, the owner's design, built).** They are read at the cast and kept in the Pact, so a reset while it runs changes nothing.
- **Stabilized Pact (A):** **10% Cooldown Reduction** on every ability (section 1; alone, 26 s becomes 23.4 s) and the duration 3 s longer (9 s becomes 12 s). The HUD shows the
  real cooldown and duration (`ReaperAbilities.cooldownTicks(player, ability)`, `PactBuff.totalTicks`).
- **Pact of the Blade (B):** the bonus (150% of the health sacrificed) is **Weapon Power** instead of Otherworldly Power: its modifier is on the Weapon Power
  attribute. While it lasts the attack button and the Deep Wounds stacks made are stronger (at WP 16 the first combo hit deals 9.6 and a stack stores 16),
  and the abilities that scale with OP (Crimson Flower, Verdict) are not. The HUD writes "+6 WP" in the Weapon Damage orange.

**Level 10 (D, built).** The cast **costs no health and does not hurt**, and the bonus is always what a cast at full health would have cost: **150% of 20% of the
maximum health** (6 at 20 maximum health), however little health the Reaper has. Worked example: at 5 health the usual Pact pays 4 (it never takes the Reaper below 1 health) and
gives 6; at level 10 it pays nothing and gives 6.

**Look and sound (everyone nearby sees and hears it)**
- **The cast.** The scythe is swung across the body and pulled in a little, held for a heartbeat and let go (`ScytheAnimations.PACT`,
  0.65 s, not held), with a double heartbeat and a wet squelch, and a burst of blood drops off the Reaper.
- **The aura (9 s).** A ring of blood drops (radius 1.15 blocks) circles the Reaper and rises a little, and teal Otherworldly
  motes rise from a ring around their waist. In its last second the drops thin out. The Reaper's own first person view sees
  their drops faintly, because from inside the ring they would cover the screen.
- **The scythe glow turns teal** (`#3EB489`, solid over the model) in first and third person for as long as the Pact lasts, on
  the Reaper's scythe for everyone who sees it, and goes back to crimson when it ends.
- **The end.** A soft exhale when the power runs out. A Reaper who dies loses their aura at once (the client stops drawing it).
- Shown to players within 64 blocks and to a player who comes into view of a Reaper with a Pact already running. The message carries the
  tick the Pact ends at (plus 5 ticks), so a client stops drawing it by itself if the end message is lost.
- **Sounds** (generated, with subtitles): `crimson_pact_cast` 0.65 s and `crimson_pact_end` 0.5 s, both quieter than the reap.

**Acceptance criteria**
- At 20 max HP and full health, casting leaves 16 HP and sets OP to base plus 6 for 9 s.
- The loss ignores armor, Resistance effects, absorption hearts, shields and totems.
- Flowers and Verdict scythes made within the 9 s keep the higher OP after the buff ends, and with Pact of the Blade so do the stacks (they store the WP).
- It never leaves the Reaper with less than 1 HP, at any health and any maximum health (`CrimsonPactMathTest`, `CrimsonPactGameTests`).
- A Reaper with less than the full cost pays what is left and gains 150% of that; a Reaper at 1 HP pays and gains nothing and still gets the cooldown.
- A cast announces the Pact to the players near the Reaper with the tick it ends at, its end is announced once when it runs out, and a
  cast inside the cooldown announces nothing (`CrimsonPactVisualGameTests`, `PactAuraVisualStoreTest`).
- A Pact whose end message was never received stops being drawn after its end tick.
- The `runClientShots` pictures show the aura and the teal scythe glow in first person (right and left handed), third person and
  from above.
- Stabilized Pact: ready 468 ticks after the cast, ends 240 ticks after it, and the HUD says so; without it 520 and 180. Pact of the Blade: +6 on Weapon
  Power, OP unchanged, the HUD says "+6 WP", a hit and a new stack use the higher WP, and it ends on time on the right attribute also when the picks were
  reset meanwhile (`SiphonPactPickGameTests`, `ReaperPickMathTest`).

## 8. Crimson Flower

**Rules**
- **Ability 3**, unlocked at mastery level 3 (D). A skillshot that plants a **crimson flower entity** on the ground at the crosshair point, within
  **21 blocks** (D). If no block is in range, the cast fails and starts no cooldown (P).
- After **3 s** the flower bursts, dealing **260% of OP** as Otherworldly Damage to every living target within
  **6 blocks** of it (D). It does not hurt the user or allies, and there is no falloff (P).
- The OP is stored when the flower is planted (D).
- Cooldown **33 s**, shortened by Cooldown Reduction (section 1) (D).

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Cast range | | 21 | 1 to 64 | blocks | D |
| Fuse | | 3 | 0.5 to 30 | s | D |
| Burst radius | | 6 | 1 to 32 | blocks | D |
| Damage share | | 260% | 0 to 1,000% | of OP | D |
| Cooldown | | 33 | 1 to 600 | s | D |

**Formula:** burst damage per target = `2.6 * OP_at_planting * multiplier(OR of target)`.

| Case | OP stored | Burst before resistance |
|---|---|---|
| Base power (any mastery level) | 10 | 26 |
| During Crimson Pact (20 max HP) | 16 | 41.6 |

**Worked example:** three zombies (20 HP, OR 0) stand together and the Reaper has the base power. The burst deals 26 to each, killing all
three. A player with OR 50 standing in the area takes `26 * 0.667 = 17.3`.

**As built:** the flower is an entity that is saved with the world, so its fuse carries on through a restart. The cast
aims with a block ray from the Reaper's eyes along their look direction, and plants the flower at the first block it
hits within the cast range. A cast with no block in range, or on cooldown, plants nothing and starts no cooldown, and
the action bar says "No target" or shows the seconds left. The Otherworldly Power is read when the flower is planted, so
a Crimson Pact that is running then counts, and it is stored with the flower. The burst is Otherworldly Damage caused
by the owner when the owner is in the world (so mastery XP, kill credit and resistance apply), and with no cause when
they are not. Cast range, fuse, radius, damage share and cooldown are in the server config (section 12).

**Picks (mastery level 6, D, the owner's design, built).** They are read when the flower is planted and kept in it (saved with it), so a reset while it waits changes
nothing.
- **Quicker Bloom (A):** **10% Cooldown Reduction** on every ability (section 1; alone, 33 s becomes 29.7 s) and the fuse half as long (3 s becomes 1.5 s, 30 ticks).
- **Sharpened Petals (B):** the burst reaches 50% farther (6 blocks becomes 9), and everyone it hurts gets Deep Wounds stacks by how close they are to the flower:
  **6** within 3 blocks, **4** within 50% of the radius (4.5), **2** farther, out to the edge (`CrimsonFlowerMath.stacksAt`). The distance is to the nearest point of the
  target's hitbox, the measure the burst already uses to decide who is hit (D, the owner's choice). The stacks store the Weapon Power of planting (like the Otherworldly
  Power of the burst), use the same rule as the attack button (a bloodless target is hurt and does not bleed), and need the owner to be online (a burst of a flower whose
  owner is away still hurts and gives none).
- **Worked example (Sharpened Petals, WP 10, OP 10):** three zombies at 2, 4 and 7 blocks from the flower each take 26 and get 6, 4 and 2 stacks; one at 9.5 blocks takes nothing.

**Level 10 (D, built).** The flower remembers when it is planted whether its owner has the enhancement. At the burst, if the owner is online, alive, in the same
dimension and inside the burst (the same distance as for a target), they take no damage (the burst never hurt its owner) and get **+30 Weapon Resistance and +30 Otherworldly
Resistance for 12 s** (`TimedAttributeBoosts`), shown on the HUD with its time left (section 11). A second burst refreshes the 12 s and the two do not add up. An owner outside the burst, far away or offline gets nothing.

**Look and sound (everyone nearby sees and hears it)**
- **The model** is built from cubes (`Assets/Models/build_flower.py`): a root-stem with four leaves, six petals on hinges around a dark
  core, and a teal (`#3EB489`) glowing pistil. It is drawn 1.4 times its size, with the pistil glowing on top, slowly while it waits
  and fast in the last second.
- **Four animations** (GeckoLib): `sprout` (0.5 s, it grows with the petals closed), `idle` (a loop: a slow sway and the petals breathing),
  `arming` (the last 20 ticks: the petals open wide, the stem shakes and the core pulses), and `burst` (0.3 s: the petals fly out, the
  core swells and the flower collapses). Which one plays is worked out from numbers the server shares with the entity (when it was
  planted, when it bursts, whether it has burst) and the world time, so a player who walks up late sees the same (`FlowerPhase`).
  An arming flower is arming even if it is also still growing (a fuse under 1.5 s).
- **The ring.** Embers rise off a ring on the ground at the burst's radius, a few every 6 ticks while it waits and many every 2
  ticks in the last second. The radius is the configured one, shared with the clients.
- **The burst.** A deep wet boom, 36 leaf-shaped petals thrown out that tumble and fall (up to about 0.5 blocks a tick outward), a blood
  splash at the middle (a star of streaks that breaks into drops, 1.8 blocks across over 12 ticks), and teal Otherworldly
  sparks spread around each target hit, nine of them and spread over 0.45 of its width (at most 20 targets get sparks). The damage is dealt once at the burst, and the flower stays 8 ticks in
  its `burst` animation before it is removed. A flower saved while bursting loads back as burst and does not burst again.
- **Cast.** The scythe is raised to the right and driven down toward the ground (`ScytheAnimations.FLOWER`, 0.75 s, not held), and the
  planting has a wet thud and a sprout squelch. A pulse that swells and quickens plays when the last second starts.
- **Sounds** (generated, with subtitles, quieter than the reap): `crimson_flower_plant` 0.55 s, `crimson_flower_arm` 1.0 s and
  `crimson_flower_burst` 0.9 s.

**Edge cases (P):** the flower is invulnerable, and walls and terrain do not block the burst. It bursts even if the
user logs out, dies or changes dimension. Allies are the user's scoreboard team and their tamed pets. It does not
destroy blocks. Only one can be planted per cooldown.

**Acceptance criteria**
- The flower appears at the aimed point and bursts exactly 3 s later.
- Targets within 6 blocks take the table damage, and the user and team members take none.
- Planting inside Crimson Pact stores the higher damage even if the buff ends before the burst.
- No block is changed.
- The planted flower shares its burst tick (60 ticks later), its radius and that it has not burst, a burst flower is removed after 8
  ticks and hurts only once (a second burst of the same flower does nothing), and a flower saved while waiting or bursting loads back the
  same (`CrimsonFlowerVisualGameTests`, `FlowerPhaseTest`).
- The model has the four animations and the animations only move bones the model has (`FlowerModelFilesTest`).
- The `runClientShots` pictures show the sprout, the waiting flower, the ring from above, the arming flower and the burst.
- Quicker Bloom: ready 594 ticks after the planting, bursts 30 ticks after it, and the HUD says so; without it 660 and 60. Sharpened Petals: the radius the clients are told is 9,
  stacks of 6, 4 and 2 by distance, none past 9 blocks, none on a bloodless target or with the owner away, and a reset or a lower level after planting changes nothing; a flower
  saved before the picks existed loads with the usual radius (`FlowerVerdictPickMathTest`, `FlowerVerdictPickGameTests`, and the `runClientShots` check of the work in progress
  when it was built, which saw the radius, the fuse and the 6, 4 and 2 stacks on a real client).

## 9. Verdict of the Blood God

**Rules**
- **Ultimate**, unlocked at **mastery level 4** (D). Locked abilities show the requirement in the HUD.
- Single target within **6 blocks** (D). After a **3 s delay** a giant scythe in the Reaper's theme falls on the target
  and **tracks them** during the delay (D).
- It deals Otherworldly Damage of `100% of OP + 30% of the target's missing health` (D). The OP is stored at the
  cast. The missing health is read when the scythe lands (P).
- Cooldown **130 s**, shortened by Cooldown Reduction (section 1) (D), **refunded** when the scythe vanishes because its target died or left (D, decided by the owner).

| Variable | Symbol | Default | Range | Unit | Status |
|---|---|---|---|---|---|
| Unlock level | | 4 | 0 to 10 | mastery level | D |
| Cast range | | 6 | 1 to 64 | blocks | D |
| Delay | | 3 | 0.5 to 30 | s | D |
| OP share | | 100% | 0 to 1,000% | of OP | D |
| Missing health share | | 30% | 0 to 100% | of missing HP | D |
| Cooldown | | 130 | 1 to 3,600 | s | D |

**Formula:** damage = `(1.0 * OP_at_cast + 0.3 * (max_hp - hp_at_landing)) * multiplier(OR of target)`.

**Worked example:** with the base power (OP 10) against a target at 10 of 40 HP: `10 + 0.3 * 30 = 19`. Cast during Crimson Pact
(OP 16): `16 + 9 = 25`. At full health the missing term is 0, so only the OP share counts.

**As built:** the scythe is an invulnerable entity that is saved with the world and follows the target every tick,
hovering high at first and lower as the delay runs out. It stores the Otherworldly Power at the cast (so a Crimson Pact
that is running counts, even if it ends before the landing) and reads the target's health when it lands. It lands as
Otherworldly Damage caused by the owner when the owner is in the world, and with no cause when they are not. Below the
unlock level the cast does nothing and shows "Verdict of the Blood God needs mastery level 4" on the action bar, until
the HUD shows the lock. A cast with no target within the cast range, or on cooldown, costs no cooldown. Every number
except the delay's meaning is in the server config (section 12).

**Picks (mastery level 7, D, the owner's design, built).** They are read at the cast and kept in the scythe (saved with it), so a reset while it hovers changes nothing. Each
gives **10% Cooldown Reduction** on every ability (section 1; alone, 130 s becomes 117 s), and the two multiply with the other picks' and the attribute's.
- **Reaching Verdict (A):** the cast range is doubled (6 blocks becomes 12) and the landing deals **200% of the Otherworldly Power** plus 30% of the target's missing health as
  Otherworldly Damage (`VerdictMath.REACHING_POWER_SHARE`).
- **Objective Verdict (B):** the landing is **Weapon Damage that scales with Weapon Power**: 100% of the Weapon Power at the cast (the usual share) plus 30% of the missing
  health, reduced by Weapon Resistance and not Otherworldly Resistance, shown in the Weapon color, with **no knockback** (D, the owner's choice: the scythe falls from above;
  the damage type `verdict_damage`, section 1). After the damage, if the target survived, is alive and not bloodless, and the owner is online, it applies the **maximum Deep
  Wounds stacks** (`DeepWounds.maxStacks`, 6 now) with the Weapon Power of the cast. Its range stays 6 blocks.
- **Worked example (Objective Verdict, WP 10) against a target at 10 of 40 HP and WR 0:** `10 + 0.3 * 30 = 19` Weapon Damage and 6 stacks. **Reaching Verdict, OP 10:** `20 + 9 = 29`.

**Level 10 (D, built).** Each time the **landing's own damage kills the target**, the class's `verdict_kills` counter goes up by 1, and the next cast adds
**30% x 1.013^kills** of the target's missing health (compounding, so 10 kills make 34.1%, and the count is limited to 5,000 so the share stays a finite number). The count belongs to the
class: it is kept through resets of the picks, deaths and restarts, and the mastery menu shows it. The share is read at the cast and kept in the scythe. **A target that dies
before the scythe lands makes the scythe vanish, gives the cooldown back and adds nothing, so the count cannot be farmed that way** (the owner's rule), and neither does a
target that survives, one killed by something else afterwards, a landing whose owner is not online, or a Reaper below level 10. Worked example: the first kill (at 0 kills the share is 30%)
makes the next landing add 30.39% of the missing health; with 30 health missing the damage is the power plus 9.12.

**Look and sound (everyone nearby sees and hears it)**
- **The cast.** The Reaper's scythe is raised overhead and held there until the giant scythe lands or fades (`ScytheAnimations.VERDICT`,
  held like the charge), with a deep bell over a low drone (`verdict_cast`, 1.3 s). A Reaper who attacks while it is up replaces the pose,
  and the release at the landing then ends that swing early (accepted, P).
- **The giant scythe** is the Reaper's scythe model (copied for the entity by `Assets/Models/build_verdict.py`), turned blade down, drawn
  1.5 times its size, about six blocks long, with its veins glowing and flaring when it slashes and lands. It hangs from its pommel, which
  is 6.1 blocks above the target, and swings about it like a pendulum in the plane from the Reaper to the target, so the blade sweeps an arc
  that passes through the target at the bottom. Four animations (GeckoLib): `appear` (0.4 s, it grows and swings up), `hover` (a loop: it
  hangs raised behind the target, on the far side from the Reaper, 130 degrees from hanging straight down, breathing and swaying),
  `slash` (named `fall` in the files: the last 10 ticks, it swings down through the target, slowly at first and fast at the end, to
  straight down) and `impact` (it shudders and sinks a little, held). The entity is turned to face the Reaper when the scythe is cast.
  Which animation plays is worked out from numbers the server shares with the entity (when it appeared, when it lands, how long the
  delay is, whether it has landed) and the world time (`VerdictPhase`), so a player who walks up late sees the same. A scythe that is
  about to land is slashing even if it has only just appeared.
- **The slash.** The angles of the arc are one list of keyframes (`VerdictMath.swingDegrees`, 130, 112, 60, 15 and 0 degrees at 0, 0.2, 0.35,
  0.45 and 0.5 s) that the animation of the model also holds, and a test checks that they agree. Embers and a few teal motes are laid along the
  path of the blade as it sweeps, so the cut is a crescent in the air. The scythe is at the target's feet all the time: only its angle
  changes, so how high it is plays no part in the damage, the timing or the tracking.
- **The target's mark.** A dark crimson mist with teal glints gathers on the target and thickens as the scythe comes (one puff a tick at the
  start, up to five at the end). It is only a look: the target is not held and nothing else changes.
- **The sigil.** A ring of crimson embers on the ground around the target tightens from 2.6 blocks to 0.8 as the delay runs out, with four
  teal Otherworldly motes turning around it, denser in the last 10 ticks. It follows the target.
- **The warning.** A whoosh that rises (`verdict_fall`, 0.8 s) is played at the target when the last 10 ticks begin.
- **The landing.** A deep boom, a crunch and the ring of the blade (`verdict_impact`, 1.4 s), a shockwave ring that spreads over the
  ground, three blood splashes, a shower of embers and 14 teal sparks around the target. The scythe stays 10 ticks in its `impact`
  animation, stuck in the ground, and is then removed; the damage is dealt once at the landing. A scythe saved while landed loads
  back landed and does not land again.
- **If it fades** (the target died, left or disconnected), the scythe goes with a soft exhale and a few sparks and the raised pose is
  released. The cooldown refund is as before.
- Shown to everyone who can see the entity, with no extra messages.

**Edge cases:** if the target dies, leaves the dimension or disconnects before the scythe lands, it vanishes, no damage
is dealt and the cooldown is refunded (D). The refund needs the owner to be online, since the cooldown is kept on them;
an owner who is away when it vanishes cannot be refunded (P). After the cast the target can move out of range and the scythe still
follows. Only the target is hit. The impact destroys no blocks. A bloodless target is a valid target. Bosses take it
normally.

**Acceptance criteria**
- Below level 4, the ultimate key does nothing and the HUD shows the lock.
- The scythe lands 3 s after the cast on the target's current position, even if they ran.
- Damage matches the formula, including the missing health term.
- Killing the target during the delay prevents the damage and gives the cooldown back.
- The giant scythe shares when it lands (60 ticks after the cast) and that it has not landed yet, a landed scythe is removed after 10 ticks and
  hurts only once, the raised pose is announced at the cast and released at the landing and when the scythe fades, a saved scythe loads back
  as it was (a hovering one does not appear again), and the angle of the slash never rises, passes through every keyframe and agrees with
  the model's animation (`VerdictVisualGameTests`, `VerdictPhaseTest`, `VerdictSwingTest`).
- The model has the four animations and the animations only move bones the model has (`VerdictModelFilesTest`).
- The `runClientShots` pictures show the scythe appearing, hovering raised behind the target, mid-slash and landing, seen from the side, and the sigil from above.
- Reaching Verdict: a target 7.5 blocks away is picked only with it, the cooldown is 2340 ticks, and the landing is `2 * OP + 0.3 * missing` reduced by Otherworldly Resistance.
  Objective Verdict: the cooldown is 2340 ticks, the range stays 6, the landing is the Weapon Power of the cast (also when a Pact of the Blade that gave it has ended) plus 30%
  of the missing health, reduced by Weapon Resistance, pushes nobody, and fills the target with stacks only if it survived, is not bloodless and the owner is online; a reset
  during the delay changes nothing. The `verdict_damage` type is Weapon Damage with no knockback that skips vanilla defences (`FlowerVerdictPickGameTests`,
  `FlowerVerdictPickMathTest`, and the `runClientShots` check of the work in progress when it was built, which saw a Weapon colored number and 6 stacks on a real client).

## 10. Mastery

**Rules**
- Mastery is stored **per player per class** (D), as total XP. The level is derived from it with the curve, 0 to 10 (D).
- XP is a decimal number, so small gains (a quarter of the damage dealt) are never rounded away. Only whole XP counts
  toward a level, so 149.9 XP is still level 0. Stored values that are negative or not numbers load as 0.
- It persists through death, logouts and the weapon being lost. Any copy of the scythe uses the holder's mastery.
- It is sent only to its owner's client, since nobody else's client needs it.
- A level gives the unlocks of the ladder below, and the scaling of Deep Wounds and Blood Siphon (D). It gives no OP. The picks system and
  its menu are built (see Picks below). Each pick's effect is added with its own change, so until then a pick is stored but changes
  nothing in play. Respec is free: it resets every pick of the class, with a 5 min cooldown per class.
- Gaining a level plays a sound and shows a chat message. The HUD message comes with the HUD. Losing a level (a lower
  `set`) shows nothing.
- No XP is gained while the class is attuning, and none from training dummies.
- **Operator command (D):** `/armsofanotherworld mastery <player> <class> get | add <xp> | set <xp>`, for operators
  (permission level 2). The class is a resource location such as `armsofanotherworld:crimson_reaper`, and an unknown
  class is rejected. `add` and `set` use the exact amount, without the XP multiplier. It is how mastery is given, reset
  and checked until play awards it.
- **Cooldown command (D):** `/armsofanotherworld cooldowns refresh [players]`, for operators (permission level 2). It clears every
  ability cooldown (Crimson Pact, Crimson Flower, Verdict of the Blood God and the others) and the charged attack's cooldown of the players
  given, or of the player who runs it when none is given (`CooldownCommand`, `CooldownCommandGameTests`). It also clears the wait before the
  mastery picks can be reset again (the Reset Picks cooldown, of every class) and keeps the picks (`MasteryPickGameTests`). A Blood Siphon link or a
  Crimson Pact that is running is not ended, and a flower or a scythe already in the world still lands.
- **Awards from play (D):** experience goes to the class the player has **active** (section 3), so never while
  attuning, locked or holding no class weapon. It is paid through the award function, so the server's XP multiplier
  applies and a level-up shows its message. Damage and kills count only when the player is the cause (their own hits and
  their arrows), never a pet's or a mob's. Damage to animals, villagers, golems and other players gives nothing.
- **Which mobs (D):** hostile mobs and bosses only, which is every mob of the monster category. Healing and ability-hit
  experience wait for the abilities.

**The level ladder (D, the owner's design for every class).** Each mastery level gives something fixed, the same for all classes:

| Level | What it gives | Status |
|---|---|---|
| 0 | The first ability is available from the start | In the game |
| 1 | Pick option A or option B, either of which enhances the 1st ability | Built |
| 2 | Unlocks the 2nd ability | In the game |
| 3 | Unlocks the 3rd ability | In the game |
| 4 | Unlocks the 4th ability, the ultimate | In the game |
| 5 | Pick A or B, either of which enhances the 2nd ability | Built |
| 6 | Pick A or B, either of which enhances the 3rd ability | Built |
| 7 | Pick A or B, either of which enhances the ultimate | Built |
| 8 | Pick A or B, either of which enhances the weapon's basic attacks and charged attacks; the weapon's appearance is also visually improved as a cosmetic bonus | Built (the look: Scythe looks below) |
| 9 | Pick A or B, either of which enhances the passive ability | Built |
| 10 | No pick. All abilities are enhanced again (a new mechanic or a plain stat buff) | Built (the look: Scythe looks below) |

What every option and the level 10 enhancement do is designed (the Picks table below), and so is the scythe's look at levels 8 and 10
(Scythe looks below). A pick is saved per player per class and can be changed for free by resetting all picks of the class,
with a 5 minute cooldown (the respec rule below). Mastery levels give **no Otherworldly Power** (the owner's decision): power comes from the class's base power and from gear,
potions and effects, and a different system for it, obtainable **Fragments** (items bought or found, in the spirit of a MOBA's shop but
made for Minecraft), is planned and not designed. The ability unlock levels are config values (`crimsonReaper.bloodSiphonUnlockLevel`,
`crimsonPactUnlockLevel`, `crimsonFlowerUnlockLevel`, `verdictUnlockLevel`), and a cast of a locked ability does nothing, costs no
cooldown and shows "<ability> needs mastery level N" on the action bar.

### Picks

**Rules**
- **A pick** is made at a pick level of the class that the player has reached (1, 5, 6, 7, 8 and 9 for the Crimson Reaper), as option A or B, **once per
  level** (D). Level 10 has no pick. A level that has no pick, one not reached yet and a second pick at a level are refused. Changing a pick is a
  reset (D, the owner's decision: a respec resets all picks of the class, and they are then picked again freely).
- A pick **below the player's level** (an operator lowered it) stays stored but does nothing until the level is back (P).
- **Reset (respec):** resets every pick of the class at once and starts a cooldown of **5 min** per class (`mastery.respecCooldownSeconds`, D).
  A reset when nothing is picked does nothing and starts no cooldown. After a reset, picking is free at once.
- **The server decides.** The menu's client only asks (the class, the level, the option), and the server checks the class, the level reached,
  the one pick per level and the cooldown, and says why in chat when it refuses. An option id this version does not have is ignored.
- **Counters:** a class can keep counters, permanent progress such as the kills of an ultimate. They are stored with the picks, saved, sent to the owner, kept through death and
  **kept by every reset of the picks** (the operator's too); a pick book lists them and the menu draws a line for each (`MasteryPickService.counter/addCounter`).
- **Stored** per player per class (the picks, the counters and the time the next reset is allowed), saved, kept through death and sent only to its owner,
  like the mastery itself (`PickData`, `MasteryPickService`). The pure rules are in the framework (`MasteryPicks`, `PickRules`), and a class
  lists its pick levels in a pick book (`ClassPickBook`, the Reaper's is `ReaperPicks.BOOK`), whose texts are found by a naming convention in the
  language file, so a new class needs no new code for the menu.
- A pick's effect asks `MasteryPickService.isPicked(player, class, level, option)` at the moment it is used, so a reset never changes something
  that is already running (P).
- **Level-up hint:** a level-up that reaches a pick level with no pick says so in chat and names the menu key.
- **Menu (P for the layout):** the key M (rebindable) opens it for the class the player holds, or the first class. It shows the class, its level and a
  bar of the way to the next level, a row for each pick level with both options (hover a button for what it does), the chosen option in green and the
  other one disabled, rows above the player's level disabled, a row for the capstone level, and a Reset button that shows the seconds left of the
  cooldown, and under it a line for each counter (the Reaper's: "Verdict of the Blood God kills: N"). It does not pause the game. The button is called "Reset Picks".
- **Menu tooltips (#154, P):** a pick's tooltip is its text in the tooltips' light gray with the stat, damage type and ability names in their
  colors, as in the inspect tooltips (section 11). The capstone level's tooltip is a line for the whole class ("Every ability is enhanced
  again, and the scythe is visually upgraded.") and then one line for each ability, in the order of the HUD's slots: the ability's name in
  gold, then what the level does for it (the same texts as the ability tooltips' level 10 line, #143). It is drawn up to 300 px wide and
  kept on the screen beside the pointer, because at vanilla's 170 px it was about 20 lines tall and ran off the top. A class lists its
  capstone per ability under `pick.<mod>.<class>.<level>.capstone.<ability>`, and the menu adds a line for each slot that has one.
- **Operator commands (D):** `/armsofanotherworld mastery <player> <class> pick <level> <a|b>` (the same rules as the menu) and `respec` (resets the picks
  and clears the cooldown, so an operator can set picks up again at once), permission level 2.

**The Crimson Reaper's picks (D, the owner's design).** A pick is the owner's wording with its numbers. The option names are the owner's: Longer Siphon and Deeper
Siphon (1), Stabilized Pact and Pact of the Blade (5), Quicker Bloom and Sharpened Petals (6), Reaching Verdict and Objective Verdict (7), Infused
Blade and Agile Reaper (8), Infected Wounds and Deeper Wounds (9).
Status: every pick (levels 1, 5, 6, 7, 8 and 9), the level 10 enhancements and the scythe's two looks (levels 8 and 10) are **built**.

| Level | Enhances | Option A | Option B |
|---|---|---|---|
| 1 | Blood Siphon | Duration +50% of the original | Each drain instance also applies 1 Deep Wounds stack to the target |
| 5 | Crimson Pact | 10% Cooldown Reduction on every ability and duration +3 s | Grants 150% of the sacrificed health as Weapon Power instead of Otherworldly Power |
| 6 | Crimson Flower | 10% Cooldown Reduction on every ability and burst delay -50% | Burst radius +50%, and everyone hit gets 2, 4 or 6 Deep Wounds stacks: 2 at the outer edge, 4 within 50% of the radius, 6 within 3 blocks of the flower |
| 7 | Verdict of the Blood God | 10% Cooldown Reduction on every ability, cast range x2, deals 200% of OP plus 30% of the target's missing health as Otherworldly Damage | 10% Cooldown Reduction on every ability, the damage becomes Weapon Damage that scales with WP, and it applies the maximum Deep Wounds stacks after the delay |
| 8 | Combo and charged attack | Each hit also deals 50% of its Weapon Damage as bonus Otherworldly Damage | +100% Attack Speed and the charged attack's dash distance x2 |
| 9 | Deep Wounds | The bleed becomes Otherworldly Damage and scales with OP | Stacks up to 12 times |
| 10 | Everything (no pick) | Deep Wounds: duration x2, and while any target has the maximum stacks the wielder's WP and OP are +30%. Blood Siphon: lasts until the target dies or it breaks, break distance +6 blocks. Crimson Pact: no health is lost, the bonus is always 150% of 20% of the maximum health. Crimson Flower: being hit by its burst gives the wielder +30 WR and +30 OR for 12 s (and no damage). Verdict: each kill by its own landing permanently raises its missing health share by 1.3%, compounding (a target that dies before the scythe lands counts nothing). The scythe's look changes at levels 8 and 10 (Scythe looks below). | |

**Acceptance criteria (as built, the system):** a pick at a reached level is stored and only that option counts; a level not reached, a level without a
pick, an unknown class and a second pick are refused and store nothing; a pick below the level stops counting and counts again when the level is back; a
reset clears every pick and starts the cooldown, one inside it is refused, one with nothing picked starts none; picks and the reset time survive
death; the saved and the network forms of the data round trip, and bad stored entries load as no pick (`MasteryPickGameTests`, `MasteryPicksTest`,
`PickRulesTest`); the real client opens the menu, a click on an option comes back as a stored pick and a click on Reset as no picks
(`runClientShots`, pictures `01_mastery_menu_with_picks` and `02_mastery_menu_after_reset`).

**Acceptance criteria (as built, the menu tooltips):** no pick tooltip and not the level 10 one shows a "Format error", a "%%" or a raw
language key; Reaching Verdict's tooltip, hovered, reads its whole text with Cooldown Reduction, Otherworldly Power and Otherworldly Damage
in their colors and the rest in gray; the level 10 tooltip, hovered, starts with the line for the whole class, has a line for each of the
five abilities in the HUD's order that starts with its name in gold, colors Weapon Power and Otherworldly Resistance, and is drawn whole
on a 427x240 GUI (`runClientShots`, pictures `01_pick_tooltip.png` and `02_capstone_tooltip.png`).

### Scythe looks (levels 8 and 10)

**Rules (D, the owner's picks of 2026-11-28)**
- The held scythe looks the way its holder's Crimson Reaper mastery level says: below level 8 the base look; at levels 8 and 9 a row of six hooked thorns with
  glowing tips grows along the blade's back and its cutting edge glows crimson; at level 10 everything of level 8 stays, the blade is a third longer with a
  serrated, glowing edge, and the Verdict's sigil turns above the collar as a halo (sixteen crimson embers and four teal motes, one turn every 8 s). The glowing
  parts pulse with the scythe's beat and turn teal with it while a Crimson Pact runs.
- Every player sees each holder's look. A scythe in a menu, in the hotbar or on the ground has the base look, and the giant scythe of Verdict of the Blood God
  never changes.
- The look follows the level at once: a level an operator lowers takes it back, and it is worked out again at login and after a respawn.
- A class lists the levels at which its weapon's look changes in its pick book (`lookLevels`, the Reaper's are 8 and 10), so another class's weapon can have
  looks of its own (`MasteryLooks`, `WeaponLooks`, the renderer shows the model parts of the look).

**Acceptance criteria:** levels 7, 8, 9 and 10 give the looks 0, 1, 1 and 2, a lowered level gives the base look back, and a respawn and a login keep the
right look (`ScytheLookGameTests`, `MasteryLooksTest`); the held scythe's model has the parts of both looks and the giant Verdict scythe has none of them;
the real client reads its own look and draws it in the player's hands at levels 7, 8 and 10 (`runClientShots`, pictures `scythe_look_0` to `scythe_look_2`,
first person and third person from the front).

**XP curve (D that the base is 150 and the exponent 1.6, adjustable):** level `n` costs `round(150 * n^1.6)` XP.

| Level | XP for the level | Total XP | Time at about 1,200 XP/h |
|---|---|---|---|
| 1 | 150 | 150 | 8 min |
| 2 (ability 2 unlocks) | 455 | 605 | 30 min |
| 3 (ability 3 unlocks) | 870 | 1,475 | 1.2 h |
| 4 (ultimate unlocks) | 1,378 | 2,853 | 2.4 h |
| 5 | 1,970 | 4,823 | 4 h |
| 6 | 2,637 | 7,460 | 6.2 h |
| 7 | 3,375 | 10,835 | 9 h |
| 8 | 4,179 | 15,014 | 12.5 h |
| 9 | 5,045 | 20,059 | 16.7 h |
| 10 (max) | 5,972 | 26,031 | 21.7 h |

These values are asserted by `MasteryCurveTest`. The time column assumes the pacing target of about 1,200 XP per hour.

**XP sources (the amounts are P and to be tuned; the rules around them are D):**

| Source | XP | Rules |
|---|---|---|
| Damage dealt to a hostile mob | 1 per 4 damage | Counted as the damage that really lands, capped at the mob's remaining health, so a huge hit is not turned into experience |
| Hostile mob kill | max HP / 2 | A zombie (20 HP) gives 10. A boss gives its boss reward instead |
| Ability hit | 2 per target | Capped at 5 targets per cast. Not built yet |
| Healing done | 1 per 4 HP healed | Only HP that was missing. Not built yet |
| Boss kill | 500 (Ender Dragon, Wither), 250 (Warden, Elder Guardian) | Paid **instead of** the kill XP to everyone who hit the boss, for the class they hit it with, if they are online. Damage XP still counts per hit |
| Player kill | 25 | Halved for each earlier kill or assist on the same player within 10 min, per killer |
| Player assist | 10 | Anyone with an active class who hit the victim in the 10 s before the kill, apart from the killer. Halved the same way |
| Spawner mobs and mobs hurt mostly by the environment | 10% of the normal XP | A mob from a spawner or a trial spawner is marked. A mob is hurt mostly by the environment when more than half of its damage had no causing entity (falls, lava, cramming, drowning) |

**What the game remembers:** a mob from a spawner carries a saved flag. A hostile mob carries a saved ledger of the
damage it took and how much of it was environmental. A boss carries a saved list of who hit it. A player carries an
unsaved list of who hit them lately (a death clears it), and a killer carries a saved list of the players they killed or
assisted on within 10 min, which a death does not clear. A mob that nothing happened to carries nothing.

**Formulas:** level = highest `n` with `total(n) <= xp`, capped at 10. `total(n)` is the sum of the costs of levels 1
to `n`.

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| Curve base | 150 | 10 to 10,000 | XP | D |
| Curve exponent | 1.6 | 0.5 to 3 | | D |
| Maximum level | 10 | fixed | level | D |
| XP gain multiplier | 1 | 0 to 10 | | P |
| Respec cooldown (`mastery.respecCooldownSeconds`) | 300 | 0 to 3,600 | s | D |

**Worked example:** a player kills 60 zombies in an hour: each gives 10 (kill) + about 5 (damage) + about 5 (ability
hits), so about 1,200 XP. After about 2.4 hours they pass 2,853 XP and unlock the ultimate at level 4.

**Edge cases:** XP cannot be negative. Above the last total, XP still accumulates but the level stays 10. A change of
the curve in the config recomputes levels from stored XP at load. Huge curve values are rejected at load.

**Acceptance criteria**
- 149 XP is level 0, 150 is level 1, 26,031 and more is level 10, and 149.9 XP is still level 0.
- Dying does not reduce level or XP.
- Level 4 unlocks the ultimate on the same tick the XP arrives.
- Two different players have separate mastery for the same scythe, and each class is kept apart.
- The command gets, adds and sets XP for operators only, and rejects an unknown class, a negative amount and an
  infinite amount without changing anything.
- A level-up sends a chat message and a sound to that player only.
- A hit of 8 on a creeper gives 2 XP, and a hit of 1000 that kills it gives 15 (5 for its 20 health and 10 for the
  kill), not 250 for the damage.
- Nothing is given while attuning or locked, with no class weapon, for damage that is not from the player, or for
  pigs, villagers and golems.
- A creeper from a spawner or a trial spawner gives a tenth, and so does one that took 15 of its 20 damage from the
  environment, but not one that took only 5.
- Everyone who hit a boss gets the boss reward and the killer gets no kill XP on top.
- Killing a player gives 25, a recent helper 10, and killing the same player again within 10 min gives half of that.
  Killing yourself, or killing without an active class, gives nothing.

## 11. HUD

The HUD is built in parts, and all of it is in the game: the passive slot with its Deep Wounds count, the four ability
slots with key labels and cooldown sweeps, the ultimate's lock and ready pulse, the attunement bar, the combo counter, the Crimson Pact timer, the mastery bar with the level, and the `hud.scale` setting. Floating
damage numbers are in the game too, and are described last. An ability on
cooldown still shows the seconds left on the action bar when it is cast, and a locked ultimate still says what it needs
there, as a fallback.

**Part 1 as built:** the server sends the client one small message with the class phase, the running cooldowns and the
unlock levels of the four abilities, and sends it again only when one of them changes (a relog, a respawn or a dimension change sends it
afresh). The client draws nothing until it has a state, and nothing unless a class weapon is held. The layout is worked
out from the sizes alone (`HudLayout`) and tested so that nothing overlaps. It starts 10 pixels to the right of the
hotbar and, from the bottom up, has a row of slots (the passive and three abilities of 32 pixels and the ultimate of 40,
3 pixels apart, 180 in all), a label row above each slot that stays inside that slot's own columns, and one status row
above the highest label. Each slot has its own icon, which is 32 by 32 pixels with its own frame and is drawn at that size
(drawn with the Pixelwright in the project's crimson palette: Deep Wounds is the scythe in its real shape with blood dripping from its edge, Blood Siphon
a drop of the target's blood drawn up in a stream into a heart, Crimson Pact a goblet brimming with blood under a dagger, Crimson Flower the flower with
six petals around its teal pistil, and Verdict of the Blood God the scythe coming down on a skull standing in the sigil);
the larger ultimate slot keeps its icon in the middle with a border around it. If the HUD would not fit between the hotbar
and the right edge of the screen, as at a large GUI scale, it is drawn smaller to fit, on top of `hud.scale`, and never
below a quarter size. The key label above a slot is taken from the key binding as it is now and shortened (RMB, LShift, E, R); a long
name is shrunk to fit its column, down to half size, and clipped to it. **Part 2 as built:** the status row above the labels is shared. While attuning it holds the attunement bar, since no ability can be used then. At other times its left half holds the **combo counter**, the label
"Combo" and three pips that light up for each hit of the string done so far, and its right half holds the **Crimson Pact
effect**, a small icon of its own (16 by 16 pixels, drawn with the Pixelwright in the same style as the ability icons) with the power it gives ("+15 OP", or "+15 WP" in the Weapon Damage orange with the Pact of the Blade pick) and the seconds left. The **Crimson Flower's level 10 resistance** shows the same way, with an icon of its own (a teal shield with
the crimson flower on it, drawn with the Pixelwright), "+30 WR" in the Weapon Damage orange, "+30 OR" in the Otherworldly teal and the seconds left; when the Pact runs as well,
the resistance is drawn on a row of its own just above the Pact's (the first running effect takes the right half of the status row, the next one the row above). Each shows only while it is
running: the combo until its window runs out (the last tick that still continues the string, so about 1.6 s after the last
hit) or a charged attack resets the string, and the pact until it ends. Under the slots is a footer row with the **mastery
bar**, filled by how far through the current level the player is (from the mastery curve, in thousandths), and the level
at its right end as "Lv 4", or "Max" with a full bar at the top level. The whole HUD sits above the footer. The pact and the
mastery progress travel in the same state message as the cooldowns, which is sent again when they change, and the combo has
a small message of its own after each combo hit and each charged attack.

**Floating damage numbers as built (D, decided by the owner):** only the player who caused the damage sees a number, and
only for damage of the mod's three types; nobody else sees it, and a player does not see what hit them. The server sends
it from the damage event, so the amount is the damage actually dealt after resistance and every other reduction. Nothing
is shown for vanilla damage, for damage with no causing entity (Crimson Pact's own cost, or a Crimson Flower or Verdict
whose owner is away), for a hit that dealt nothing, or for a player hurting themselves. The number is written as a whole
number from 10 up and with one decimal below 10, left off when it would be zero (26, 18, 4.5, 1.2, 6). It starts just
above the top of the target with a small random sideways offset, rises about 0.8 blocks fast and then slowly, stays fully
visible for the first half of its 1.2 s and fades out. It is drawn in the world facing the camera, over walls like a name
tag, and larger the farther away it is, up to four times. A critical hit's number is drawn 1.5 times bigger and in bold,
popping in and flashing white-gold first ([Critical hits](#critical-hits); the message carries whether the hit crit). At most 48 are shown at once. The `hud.damageNumbers` client
setting (on by default) turns them off. The kit has no Pure Damage with a causing entity yet, so the light gold is not
seen in the game until an ability deals it.

**The passive slot** is the first slot, left of ability 1, with the label "Passive" in place of a key. It shows how many
Deep Wounds stacks of the player's own are on a target, as "n/6" on the bottom of its icon: the target under the
crosshair when it has stacks that are still running, otherwise the target hit most recently that still has some, and a dark
icon with no number when there is none. The server tells the player's client when one of their hits adds or refreshes
stacks, with the tick they run out at, so the client works out the expiry by itself. A target that dies or leaves the world
stops being shown at once. While an ability cools down its icon is dark,
a dark layer over it shrinks clockwise and ends at the top, and the seconds are written at the bottom of the slot, centered
across it (tenths under 10 s). A locked ability has a dark icon with a padlock, and "Mastery N" (its unlock level) in its label row in
place of its key. When the ultimate becomes ready its border pulses and a sound plays once, but not when joining a world
in which it is already ready. The attunement bar and its "Attuning" text are in the status row. Only the Crimson Reaper has slots so far. A main arm set to left puts the offhand slot
where this HUD is, which is not handled yet.

**Rules (P for all layout values)**
- While a class weapon is held, five slots show to the right of the hotbar: the passive, ability 1, 2, 3 and the
  ultimate, which is larger.
- Each slot shows an icon and its label: the live key, or "Passive". A cooling-down ability also shows a radial sweep
  with the seconds left.
- A locked ability (Crimson Pact below level 2, Crimson Flower below 3, the ultimate below 4) shows a lock and "Mastery N". A ready ultimate pulses and plays a sound.
- An attunement bar shows during the 2 s delay.
- A combo counter shows the hit number in the string, while a combo is running.
- The passive slot shows the number of Deep Wounds stacks on the target (for example 4/6). An effect icon with a timer
  shows Crimson Pact's power bonus.
- A small XP bar and the level show under the slots.
- Floating damage numbers use the type colors: Weapon Damage orange `#FF8A3D`, Otherworldly Damage teal green `#3EB489`
  and Pure Damage light gold `#FFEAA5` (D), the midpoint between white and gold `#FFD54A`. Otherworldly Power has the same
  teal green `#3EB489` (D): the Crimson Pact's "+N OP" text on the HUD is written in it (and "+N WP" in the Weapon Damage orange with the Pact of the Blade pick), and the time left beside it stays gold. They can be turned off in
  the client config (`hud.damageNumbers`).

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| HUD scale | 1.0 | 0.5 to 2.0 | multiplier | P |
| Damage numbers | on | on or off | | P |
| Stats panel | on | on or off | | P |
| Stats panel corner (`hud.statsPanelCorner`, #140) | top left | top left, top right, bottom left | | P |

**Acceptance criteria**
- The HUD appears with the scythe and disappears without it.
- Rebinding a key updates its label.
- Each damage type shows in its color.

### Stats panel

**Rules**
- A compact panel in a corner of the screen (D: compact, two stats per row, 9 by 9 icons) shows every stat of section 1 while a
  class weapon is held. It hides without one, while the debug screen (F3) or a hidden interface (F1) is up, and when the client
  setting `hud.statsPanel` is off (P: the F3 rule and the setting).
- The corner is the client setting `hud.statsPanelCorner` (#140, P): top left (the default), top right or bottom left. The bottom
  right one is the class HUD's. At the top right the panel starts below vanilla's potion effect icons (25 pixels with a good
  effect, 51 with a bad one); at the bottom left it shares the corner with the chat.
- The server works out the values with the same functions gameplay uses (`StatSheets`: `PowerSources` for the powers, the class's
  own combo interval, the cooldown factor, the vanilla attributes and the Jump Boost effect) and sends them to their player only, at
  most every 5 ticks and only when one changed. So the panel cannot show a value the game does not use.
- Icons are generic (not in a class's colors) so every class can share them; drawn in the Pixelwright (project "Stat Icons").
- It is drawn at the HUD scale, made smaller if it would reach the middle 182 pixels of the screen: the boss bar's at the top,
  the hotbar's and the off-hand slot's at the bottom.

| Row | Left | Right | Written as |
|---|---|---|---|
| 1 | Weapon Power | Otherworldly Power | `10.0` |
| 2 | Attack Speed | Cooldown Reduction | `1.25/s` (attacks per second, two decimals), `27.1%` |
| 3 | Weapon Resistance | Otherworldly Resistance | `0` (at most one decimal) |
| 4 | Health | Health Regeneration | `20.0` (maximum health), `0.0/s` |
| 5 | Movement Speed | Jump Height | `4.3/s` (blocks per second), `1.25` (blocks) |
| 6 | Life Steal | Otherworldly Vamp | `0%` |
| 7 | Weapon Penetration | Otherworldly Penetration | `20 \| 30%` (flat, then percent) |
| 8 | Critical Chance | Critical Damage | `25%`, `200%` |

| Variable | Default | Range | Unit | Status |
|---|---|---|---|---|
| Check interval | 5 | fixed | ticks | P |
| Icon size | 9 | fixed | pixels | D |
| Padding, gap between icon and text, gap between columns, row height | 3, 2, 6, 11 | fixed | pixels | P |

**Worked example:** a fresh Crimson Reaper at any mastery level shows `10.0 10.0 / 1.25/s 0% / 0 0 / 20.0 0.0/s / 4.3/s 1.25 /
0% 0% / 0 | 0% 0 | 0% / 0% 200%`. With Agile Reaper the second row starts `2.50/s`.

**Edge cases:** a value that is not a number shows as 0; a stat changed by a command shows within a quarter second.

**Acceptance criteria**
- The panel shows with a class weapon held and hides without it, under F3, under F1 and with the setting off.
- Nothing is sent while the values are unchanged.
- A Critical Chance set on the server shows on the panel (checked by the client run, `ScreenshotDirector`).
- Moved to the top right with a Speed effect on, the panel is drawn below the effect's icon; moved to the bottom left it is
  drawn there; in both the inspect key finds its cells (the client run, `03_panel_top_right.png`, `04_panel_bottom_left.png`;
  the corner math in `HudCornerTest`).

### Inspect tooltips

**Rules**
- Holding the **Inspect HUD** key (Left Alt, rebindable, section 2; D) with a class weapon in hand opens a see-through overlay that does
  not pause the game: the cursor is free, the player cannot look around or move, and letting the key go closes it and gives the
  movement keys still held back (D). A press opens it once, so Escape while holding closes it for good until the next press, and it
  never opens while the interface is hidden (F1) (P).
- The overlay draws only the tooltip of what is under the cursor, in vanilla's tooltip box, up to 200 pixels wide (P):
  - **A stat cell:** its name in its color, its value as the panel writes it, one line on what it means, and for a resistance the
    share of that damage that gets through (`100 / (100 + R)`, section 1).
  - **An ability slot:** its name, its key (or "Passive"), the mastery level it unlocks at while it is locked, its cooldown after the
    player's Cooldown Reduction, and its description with the numbers of the server config. The picks do not change the
    description's numbers; below it come the player's pick for that ability, its name in the mastery menu's green and its
    text, and from level 10 that ability's part of the capstone, "Level 10" in gold and its text (#143, P). The attack
    button's pick (level 8) has no slot, so it shows in no tooltip.
- In every description, stat names, the three damage type names and ability names (#144) are colored (whole words only, the
  longest name first, so "Health Regeneration" is one keyword and "Healthy" none). The colors (P): Weapon Power, Weapon Resistance, Weapon Penetration, Life
  Steal and Weapon Damage orange; their Otherworldly counterparts and Otherworldly Damage teal; Health and Health Regeneration red;
  Critical Chance and Critical Damage gold; Attack Speed, Cooldown Reduction, Movement Speed and Jump Height light blue; Pure Damage
  light gold; ability names gold, the gold of a tooltip's title.

**As built:** `InspectClient` reads the key from the keyboard or mouse itself each tick (a key mapping hears nothing while a screen is
open) and opens `InspectScreen`; `StatPanelLayer.statAt` and `ClassHudLayer.slotAt` find what is under the cursor from where they were
drawn that frame; `KeywordSpans` (framework) finds the keywords and `Keywords` holds the colors; `ReaperAbilityTexts` gives each
description its numbers and its pick and capstone lines (`pickLines`, keys `pick.armsofanotherworld.crimson_reaper.<level>.<a|b>.*`
and `...10.capstone.<ability>`), and `ReaperAbilities.baseCooldownTicks` the cooldown before the reduction the stats panel shows.

**Acceptance criteria**
- Holding the key opens the overlay, the pointer over the Attack Speed cell shows its name, the panel's value and its meaning, over
  Blood Siphon's slot its name, key, cooldown, a filled description and, with Longer Siphon picked at level 10, the pick's
  line and then the capstone's, and letting the key go closes it; held with F1 on it never opens (the client run,
  `ScreenshotDirector`, pictures `01_stat_tooltip.png` and `02_ability_tooltip.png`).
- An ability gets no line before its pick, its own pick's line and not another ability's, and the capstone's after it; every line's
  name and text is in the language file (`AbilityTextGameTests`).
- Every ability description gets exactly as many numbers as it has placeholders (`AbilityTextGameTests`); every stat and ability has
  its texts (`StatTest`, `ReaperAbilityLangTest`); keywords are found as whole words, longest first (`KeywordSpansTest`); a text naming Blood Siphon, Deep Wounds and Verdict
  of the Blood God gets all three in gold and nothing else (the client run).
- Every tooltip reads naturally: texts are translated the way the game translates its own, so a lone "%" stays a percent
  sign, and the client run fails on a "Format error", a "%%" or a raw language key in any stat or ability tooltip.

## 12. Config

The server file is `serverconfig/armsofanotherworld-server.toml` in the world folder. The `mastery`, `classes` and `crimsonReaper`
rows are in the game now; the others are planned.

| File | Setting | Default | Range | Status |
|---|---|---|---|---|
| Server | `mastery.baseXp` | 150 | 10 to 10,000 | D |
| Server | `mastery.exponent` | 1.6 | 0.5 to 3 | D |
| Server | `mastery.xpMultiplier` | 1.0 | 0 to 10 | P |
| Server | `mastery.respecCooldownSeconds` | 300 | 0 to 3,600 | D |
| Server | `classes.attunementSeconds` | 2 | 0 to 60 | D |
| Server | `damage.playerMultiplier` | 1.0 | 0 to 10 | P |
| Server | `damage.mobMultiplier` | 1.0 | 0 to 10 | P |
| Client | `controls.shiftTapThresholdSeconds` | 0.25 | 0.1 to 1.0 | P |
| Client | `hud.scale` | 1.0 | 0.5 to 2.0 | P |
| Client | `hud.damageNumbers` | true | true or false | P |
| Client | `hud.statsPanel` | true | true or false | P |

The `crimsonReaper` rows (hit damage, hit interval, combo window, arc, reach, tap threshold, charge time, charged
damage shares of Weapon Power, charged radius, charged cooldown, charged dash distance and time, the charged sweep's longest wait for the client, Blood Siphon's cast range, break distance and cooldown, Crimson Pact's
health share (of maximum health), power per health sacrificed, duration and cooldown, Crimson Flower's cast range, fuse, burst radius, damage
share and cooldown, Verdict's unlock level, cast range, delay, power share, missing health share and cooldown, ability unlock levels, base power and base Weapon Power) are in the game
now, with the defaults and ranges of sections 1, 4, 6, 7 and 9, and so are the four client rows (`controls.shiftTapThresholdSeconds`, `hud.scale`, `hud.damageNumbers` and `hud.statsPanel`).

The Reaper has no terrain toggle, because nothing in its kit destroys terrain.

**Acceptance criteria**
- Every value is read from the config while the server runs. A value outside its range is replaced by its default and
  logged, and the ranges cannot produce a curve that overflows.
- The server values sync to the HUD where they are shown.

## Tests that back this document

The following numbers are asserted in unit tests and must change together with them: the resistance table
(`DamageResistanceTest`), the stat formulas of section 1 (`PenetrationTest`, `CriticalHitTest`, `LifeStealTest`,
`CooldownReductionTest`, `AttackSpeedTest`, `MobilityTest`), the stats panel's texts, layout and files (`StatTextTest`,
`StatPanelLayoutTest`, `StatTest`, with the sheet itself in `StatSheetGameTests`), the XP curve (`MasteryCurveTest`), Blood Siphon's per-level values (`BloodSiphonTest`) and the
XP sources table (`XpRulesTest`), the ledgers (`DamageLedgerTest`, `PlayerKillLedgerTest`, `HitLedgerTest`) and the boss
list (`XpBossesTest`), and the combo and Deep Wounds numbers (`ComboTrackerTest`, `ArcTest`, `DeepWoundsMathTest`,
`DeepWoundsStacksTest`, `ScythePulseTest`, `AttackHoldTest`, `CooldownTrackerTest`, `SiphonLinkTest`, `CrimsonPactMathTest`, `PactBuffTest`, `CrimsonFlowerMathTest`, `VerdictMathTest`, `RadialSweepTest`, `CooldownTextTest`, `KeyLabelTest`, `HudLayoutTest`, `LabelFitTest`, `AbilityIconFilesTest`, `StackDisplayTest`, `HudFitTest`, `ComboDisplayTest`, `MasteryProgressTest`, `SweepBandTest`, `ParticleFilesTest`, `SoundFilesTest`, `ScytheAnimationsTest`, `ScytheSwingTest`, `ScytheArmsTest`, `ScytheSwingStoreTest`, `ScytheModelFilesTest` `DamageNumberKindTest`, `DamageNumberTextTest`, `DamageNumberMotionTest`). `DamageTypeGameTests`, `MasteryGameTests`, `XpEventsGameTests`,
`ReaperCombatGameTests`, `ReaperInputGameTests`, `BloodSiphonGameTests`, `CrimsonPactGameTests`, `CrimsonFlowerGameTests`, `VerdictGameTests`, `HudStateGameTests`, `DamageKnockbackGameTests`, `DeepWoundsHudGameTests`, `HudPartTwoGameTests`, `DamageNumberGameTests`, `LifeStealGameTests`, `ReaperEffectsGameTests` and `ScytheSwingGameTests` check the in-game behavior of sections 1, 4, 5 and 10.
