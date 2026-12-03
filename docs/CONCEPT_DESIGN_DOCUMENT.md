# Arms of Another World: Concept Design Document

The concept, ideas, approaches, roadmap and open questions of the mod. Rules, formulas, numbers and acceptance
criteria live in the [Game Design Document](GAME_DESIGN_DOCUMENT.md), which covers only the first playable version
(the MVP). Nothing numeric is written here on purpose.

## 1. High concept

Weapons from other worlds, each one a character class. Pick up a weapon and you get its whole kit: a combo of your
own on the attack button, a passive, three abilities and an ultimate that appear in the HUD, like a champion in a
MOBA. Abilities cost nothing but time, and what you learn with a weapon stays with you, not with the item.

The mod borrows the feel of MOBA kits (distinct roles, skillshots, ultimates, a sense of mastery) without a lane map
or a copy of any existing champion. Every kit has to feel native to Minecraft's world: its mobs, biomes, dimensions
and blocks.

## 2. Genre, audience and platform

- **Genre:** class-based combat mod for Minecraft, in survival, creative and multiplayer.
- **Platform:** NeoForge for Minecraft 1.21.1, Java 21. Client and dedicated server.
- **Play focus:** both PvE (mobs, bosses) and PvP. Every kit must work against both, and be fair enough in PvP that
  a veteran does not simply erase a newcomer.
- **Audience:** players who like action combat and kit-based characters, and server owners who want classes without a
  whole new game mode.

## 3. Design pillars

1. **A weapon is a character.** The kit defines how you play, and each class feels different from the others.
2. **Skill over resources.** No mana or energy: cooldowns, positioning and timing decide fights.
3. **Mastery is yours.** Progress belongs to the player and each class they play. It gives options first, and
   power only in small, carefully chosen places.
4. **Native to Minecraft.** Kits use the world: terrain, mobs, dimensions, day and night, the Nether and the End.
5. **Readable fights.** Every effect shows what it is, how long it lasts and what damage type it is.
6. **Everything tunable.** Numbers live in data and configuration, so servers can rebalance without code.

## 4. Inspirations and references

- MOBA champion kits: a passive, three abilities and an ultimate, shown in the HUD with cooldown sweeps.
- League of Legends for the damage and resistance model, and Dota 2 for the idea of an ultimate that arrives later.
- Action RPG combo strings for the main attack.
- Vanilla Minecraft's own weapons, enchantments and mobs as the baseline the mod has to feel at home next to.

## 5. Core ideas

- **Class weapons.** Holding a class weapon in the main hand gives you its kit. Several can be carried, but changing
  class has a short delay so swapping is a decision, not a trick.
- **The kit.** A custom attack string, a passive, three abilities and an ultimate. The ultimate unlocks through
  mastery rather than a per-match level.
- **Stat and damage model.** Two power stats, one for weapon hits and one for abilities, with a damage type and a
  resistance each, and a third damage type that ignores resistance. Around them sit the stats a MOBA player expects:
  Attack Speed, Cooldown Reduction, Health and Health Regeneration, Movement Speed and Jump Height, Life Steal and
  Otherworldly Vamp, Weapon and Otherworldly Penetration (each flat and percent), and Critical Chance and Critical
  Damage. All of them are shown in a stats panel while a class weapon is held. Vanilla armor does not apply to the
  mod's damage, so the mod's own gear and effects decide how tough someone is against it.
- **Mastery.** Stored on the player for each class, from level 0 to 10, and the same ladder for every class: level 0 the first
  ability; level 1 pick A or B to enhance it; levels 2, 3 and 4 unlock the second ability, the third ability and the ultimate;
  levels 5, 6 and 7 pick A or B to enhance the second ability, the third ability and the ultimate; level 8 picks A or B to
  enhance the basic and charged attacks and also improves the weapon's look; level 9 picks A or B to enhance the passive; level 10
  has no pick and enhances every ability again. The picks have no content yet. Mastery gives no power: that is planned to come from
  obtainable Fragments (items found or bought, in the spirit of a MOBA's shop but made for Minecraft), not designed yet.
- **Per-class worlds.** Each class comes from its own world with its own lore. In time some worlds become real
  dimensions to explore.
- **Terrain and blocks.** Some abilities break terrain, controlled by a per-class server setting. Some create
  temporary or permanent blocks.
- **Workstations.** The Forge of Another World makes the weapons, and the Connector of Worlds opens the way to the
  worlds they come from.

## 6. Art and audio direction

- **Models:** each weapon is a unique 3D model made of cubes in Minecraft's blocky style, built in code (the Crimson
  Reaper's) or generated with Meshy and rebuilt as cubes, and refined in Blockbench. Animated with GeckoLib.
- **Weapon feedback:** the model reacts to the kit, for example veins that glow as the effect builds, or a flash when
  the ultimate is cast.
- **HUD:** ability slots next to the hotbar with an icon, a cooldown sweep and a live key label. The ultimate slot is
  larger and glows when ready.
- **Damage type colors:** orange for weapon damage, teal green (`#3EB489`) for ability damage and Otherworldly Power and light gold for damage that
  ignores resistance, used for floating numbers, tooltips and particles.
- **Audio:** distinct sounds for every cast and a musical sting for each ultimate.
- **Ability effects:** blood is crimson and the Otherworldly parts get teal sparks. Deep Wounds is on the target for everyone to
  see: a row of blood drops over its head (one lit per stack) and blood dripping from it, with wet sounds. Blood Siphon is a stream
  of blood motes that flies from the target to the Reaper while the link runs, with teal sparks on the target and a crimson heal
  pulse on the Reaper at each drain, a suction when it opens and a snap when it ends, and the scythe thrust out toward the target.
  Crimson Pact is a heartbeat and a burst of blood at the cast, then a ring of blood drops circling the Reaper with teal motes rising
  and the scythe's glow turning teal while the power lasts, and an exhale when it fades. Crimson Flower is a crimson flower with a teal
  pistil that sprouts where the scythe strikes the ground, sways, shakes and swells in its last second above a ring of embers showing
  how far it reaches, and bursts into a splash of blood, flying petals and teal sparks around everything it hits. Verdict of the Blood God is a bell and a raised
  scythe, a giant blade-down version of the Reaper's scythe that grows in raised behind the target, hangs there while a dark mist gathers on
  the target and a sigil of embers tightens on the ground, and then, with a rising whoosh, swings down through the target in one huge arc,
  slowly and then fast, to land in a boom, a shockwave ring, blood and teal sparks, and stand stuck in the ground for a moment.
- **Crimson Reaper look:** a great scythe with a crimson stem shaft wrapped in weeping vines, a dark red blade with
  glowing blood veins, and a glowing teal bulb as the pommel. The sound is wet and visceral, with a heartbeat that speeds up as
  the passive builds. The model ships with its own swing animation for each hit of the combo, a charge pose and a reap
  spin, its own swing and reap sounds and crimson blood particles. The swing and reap sounds and the blood sweep particle
  are in the game (generated sounds and pixel art that can be replaced by final ones). The model is built in code as cubes
  and is held in two hands, with a first version of each swing motion, both still to be refined.

## 7. Narrative premise and worlds

The weapons are arms that reached the Overworld from other worlds. Each world has its own people, rules and lore,
which explain the weapon's look, kit and theme. "Another world" means any world, not one shared setting, so the
roster can mix fantasy, tech, cosmic and strange ideas.

- The Crimson Reaper's world is not written yet. Its current direction is blood magic and the Nether's crimson forest.
- Lore can be told through item tooltips, a codex screen per class, structures and, later, the worlds themselves.
- **Worlds as dimensions (far future):** some worlds become explorable dimensions. The Connector of Worlds, a
  multiblock station, would open a portal to one, likely tuned with a key item. A world could hold its class's trial,
  structures, mobs and bosses, and the materials for its weapon.

## 8. Classes

### Crimson Reaper (first class)

A great scythe and a drain bruiser: a melee fighter who stacks bleed on a target, drains life to heal, and trades
health for power. Blood magic rooted in the crimson forest.

- **Passive:** its main attacks open wounds that bleed over time.
- **Abilities:** a life drain that heals, a pact that costs health for power, a flower planted on the ground that
  bursts after a delay, and an ultimate where a giant scythe falls on a single target.
- **Counterplay:** creatures without blood do not bleed, and the kit rewards staying close and committing.
- **Gaps and ideas:** the model, sounds and its world lore. Unused earlier ideas stay as a pool: lifesteal that
  grows during a fight, blood orbs from kills, a nylium trail under the Reaper's feet, a transformation ultimate,
  and an ultimate that turns the area into a crimson forest.

### Gravewarden (planned second candidate)

A soul-lantern staff and a necro-support or summoner role, set in soul sand valley. It is the Reaper's thematic
foil: where the Reaper drains life, the Gravewarden guides souls to heal allies, summons temporary phantoms, makes a
soul-fire zone and can give a downed ally a last breath. Life drain belongs to the Reaper, not to it.

### Roster ideas

| Class | Weapon | Role | Hook |
|---|---|---|---|
| Tidecaller | Chain anchor | Tank, engage | Strong in rain and water, hooks and whirlpools |
| Chronoblade | Twin clock-hand swords | Duelist | Time freezes, rewinds and stops |
| Starforger | Meteor hammer | Builder, bruiser | Star-metal walls and a falling meteor |
| Hexweaver | Bone-and-thread staff | Mage, debuffer | Stacking curses that link targets |
| Brass Gunslinger | Clockwork revolver | Ranged carry | Reload rhythm and ricochets |
| Verdant Warden | Living longbow | Control, support | Seeds that become root traps |
| Stormherald | Lightning spear | Skirmisher | Static charge and teleporting to the spear |
| Voidwalker | End crystal daggers | Assassin | Blinks and a pocket-dimension duel |
| Bulwark | Tower shield and mace | Frontline | Shared shields and a protective dome |
| Bard of Echoes | Note-block lute | Support | Songs that buff, heal and push |
| Geomancer | Stone gauntlets | Controller | Pillars, boulders and earthquakes |
| Pyre Alchemist | Flask bandolier | Zone denial | Thrown flasks and a combined blast |
| Puppeteer | String marionette cross | Summoner | Puppets and control of a target |
| Mirage | Mirror fan | Trickster | Decoys, illusions and reflection |
| Frostbinder | Glacial halberd | Control | Slows, ice bridges and a blizzard |
| Beastcaller | Bone horn | Pet class | A companion beast and a stampede |
| Echo Hunter | Sculk crossbow | Tracker | Sonar, noise and the deep dark |
| Rift Engineer | Portal wrench | Utility | Linked portals and gadgets |
| Fencer | Rapier | Precise duelist | Weak points, parries and an execute |
| Windrider | Glider blade | Aerial skirmisher | Gusts, dives and a tornado |
| Gambler | Cursed card deck | Chaos | Random cards and a slot-machine ultimate |
| Nether Pyromancer | Blaze-rod staff | Burst mage | Fire, lava and a hellfire rain |
| Clockwork Golem pilot | Control lever | Transform | An iron-golem suit with its own abilities |
| Chef | Cleaver and pan | Off-beat support | Buff meals and a feast |
| Cartographer | Compass staff | Scout, mobility | Waypoints and a team recall |
| Plague Doctor | Censer | Damage over time, healing | Poison that heals allies and spreads on enemies |
| Gravity Monk | Prayer beads | Controller | Pulls, pushes and a singularity |

### Choosing the launch set

The mod does not launch before it has at least four classes. Ideas for choosing them: cover different roles (the
Reaper is melee and draining, so a ranged class, a tank or protector and a controller or support), draw from
different dimensions and biomes, include at least one class that builds blocks so the terrain systems are shown
off, and include one that counters life steal so the Reaper has a natural rival.

## 9. Feature ideas beyond the MVP

- **Controls:** rebindable keys and alternate presets, a tap-or-hold shift, a combat-mode toggle, cast styles (cast
  on press, aimed, or hold to aim and release), a cancel key, recast abilities and controller support.
- **Cooldown design levers:** stored charges, refunds on hit, shared cooldowns, recast windows, toggles and stances,
  cooldown reduction sources, an ultimate that charges from combat, and combo windows.
- **HUD:** a mastery ring, a buff and debuff row, a cast bar for channels, ground indicators for areas and lines, and
  a party strip.
- **Mastery:** choices at each level, cosmetic tiers (trails, model variants, kill effects, titles), a codex screen,
  prestige after the top level, and an option to cap level scaling in PvP.
- **Group play:** parties without friendly fire, cross-class synergies (one class sets up what another finishes),
  duels and boss raids built around roles.
- **Acquiring weapons:** crafting at the Forge of Another World, structures tied to each theme, dormant weapons that
  must be awakened by a trial, villager trainers and wandering class masters.
- **Terrain and blocks:** per-class terrain destruction, hardness caps, respect for spawn protection and claims, and
  temporary or permanent blocks created by abilities.
- **Vanilla integration:** class enchantments, taunt and fear against mobs, boss resistance to crowd control,
  abilities that react to redstone, and rules for flying and riding.
- **Balance tools:** separate damage multipliers for players and mobs, a training dummy that shows damage and
  healing, and per-ability settings.
- **Arena mode (far future):** two teams, mob minions and block towers as a real MOBA mode, possibly as a world or
  structure generation.
- **Accessibility:** color-blind safe damage colors with an optional icon, audio cues for a ready ultimate and a
  larger HUD.

## 10. Technical approach

- **One mod, two layers.** A framework layer that knows no class, and the mod on top of it. The framework can later
  ship as its own library so other mods add classes through it.
- **Data-driven.** Class and ability numbers live in data files and configuration, so balance needs no code.
- **Server-authoritative.** Cooldowns, timers, hits, stats and mastery are decided on the server. The client predicts
  animations and shows indicators.
- **Per-player mastery** is stored on the player and synced to the client for the HUD.
- **Libraries:** GeckoLib for animated models and an animation library for the swing, both added when needed.
- **Tests:** pure logic is unit tested, and in-game rules are checked with game tests on a headless server.

## 11. Roadmap

1. **MVP:** one playable class, the Crimson Reaper, on the full stat and damage model, with mastery, class
   switching rules, controls and HUD. Obtained from the creative inventory and commands.
2. **Launch set:** at least four classes, the Forge of Another World, ways to find weapons, mastery choices and
   cosmetics, more controls options and server balance tools.
3. **Worlds:** the Connector of Worlds and the first class worlds as dimensions, with their trials and structures.
4. **Beyond:** group features, cross-class synergies, an arena mode and more classes from the roster.

## 12. Risks

- **Input conflicts:** the default keys clash with vanilla actions (use, sneak, inventory). Needs careful handling so
  it never feels broken.
- **Balance:** a stat system with percentage scaling and snapshotted values can create burst windows. Needs a
  training dummy and tuning tools early.
- **PvP fairness:** scaling with mastery gives veterans an edge. A cap for PvP may be needed.
- **Defence gap:** vanilla armor does not apply, so players need another way to get resistance or the mod's damage
  feels unstoppable.
- **Animation work:** custom combos, first- and third-person swings and animated models are a lot of art and
  technical effort.
- **Scope:** a large roster. The launch set and a data-driven framework keep it manageable.
- **Version risk:** details of NeoForge 1.21.1 for custom damage types and attributes need checking while building.

## 13. Open questions & choices

**Decided** (details and numbers in the GDD):

| Choice | Decision | GDD |
|---|---|---|
| Platform | NeoForge 1.21.1 | [Scope](GAME_DESIGN_DOCUMENT.md#mvp-scope) |
| Ability cost | Cooldowns only | [Scope](GAME_DESIGN_DOCUMENT.md#mvp-scope) |
| Damage model | Weapon, ability and resistance-ignoring damage, with their resistances | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Vanilla defences | Armor, enchantments, the Resistance effect, shields and the hurt cooldown do not apply to the mod's damage. Absorption applies to all of it except the resistance-ignoring type | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Knockback | Weapon Damage always knocks back unless the class kit says otherwise, Otherworldly Damage never does unless the ability says so | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Player stats | Attack Speed, Cooldown Reduction, Health Regeneration, Life Steal, Otherworldly Vamp, flat and percent Penetration of both kinds, Critical Chance and Critical Damage, beside the powers and resistances; Health, Movement Speed and Jump Height are vanilla's (the owner's list, 2026-12-02) | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Penetration | Percent is taken first, then flat; it never pushes a resistance below 0 or touches a negative one | [1](GAME_DESIGN_DOCUMENT.md#penetration) |
| Critical hits | Only basic attacks crit, each target rolls on its own; 100% chance is the ceiling and Critical Damage starts at 200% | [1](GAME_DESIGN_DOCUMENT.md#critical-hits) |
| Life Steal and Otherworldly Vamp | Heal a share of every instance of their damage type after resistance, damage over time included | [1](GAME_DESIGN_DOCUMENT.md#life-steal-and-otherworldly-vamp) |
| What Blood Siphon heals | All of what its drains dealt after resistance, plus Otherworldly Vamp, through the same heal (decided 2026-12-02) | [6](GAME_DESIGN_DOCUMENT.md#6-blood-siphon) |
| Cooldown Reduction | Sources multiply, so 100% is never reached; it shortens every class cooldown, a passive's too, but not the charged attack or the respec | [1](GAME_DESIGN_DOCUMENT.md#cooldown-reduction) |
| Basic attack and charged attack | Custom combo on attack, charged on hold, weapons never mine | [4](GAME_DESIGN_DOCUMENT.md#4-lmb-combo-and-charged-attack) |
| Class change rule | Delay and lock together, cooldowns keep running | [3](GAME_DESIGN_DOCUMENT.md#3-class-switching) |
| Reaper speed and cooldown picks | Agile Reaper gives Attack Speed and the four cooldown picks give Cooldown Reduction on every ability, so they work through the stats and stack with other sources | [10](GAME_DESIGN_DOCUMENT.md#picks) |
| Reaper mastery picks | Every A/B pick at levels 1, 5, 6, 7, 8 and 9 and the level 10 enhancements are designed, with a menu (key M) to see and make them and a reset of all picks with a 5 minute cooldown (decided) | [10](GAME_DESIGN_DOCUMENT.md#picks) |
| Reaper scythe cosmetics | Level 8: hooked thorns with glowing tips along the blade's back and a glowing edge; level 10 keeps them and adds a third longer, jagged blade and the Verdict's sigil as a turning halo; only the held scythe, seen by every player (the owner's picks, decided 2026-11-28) | [10](GAME_DESIGN_DOCUMENT.md#scythe-looks-levels-8-and-10) |
| Mastery model | Per player per class: the level ladder (unlocks at levels 0, 2, 3 and 4, an A/B pick at 1, 5, 6, 7, 8 and 9, an enhancement of everything at 10), no power from levels, free respec with a cooldown | [10](GAME_DESIGN_DOCUMENT.md#10-mastery) |
| Terrain destruction | Real, with a per-class toggle for destructive classes only, no restore mode | [Scope](GAME_DESIGN_DOCUMENT.md#mvp-scope) |
| Verdict when its target dies or leaves before it lands | The scythe vanishes and the cooldown is refunded | [9](GAME_DESIGN_DOCUMENT.md#9-verdict-of-the-blood-god) |
| Kit snapshots | Power-based values use the value at application | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Crimson Reaper kit | Deep Wounds, Blood Siphon, Crimson Pact, Crimson Flower, Verdict of the Blood God | [5](GAME_DESIGN_DOCUMENT.md#5-deep-wounds) to [9](GAME_DESIGN_DOCUMENT.md#9-verdict-of-the-blood-god) |
| Mob resistances | Vanilla mobs have none (open to debate), mod mobs may | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Models | Cubes built in code or from Meshy, Blockbench refined | CDD only |
| Layout | Framework and mod in one repo, one jar for now | CDD only |

**Undecided:**

| Question | Options | GDD default |
|---|---|---|
| Do stacks of one effect from two players on one target stay separate | Separate per owner, or shared | [5](GAME_DESIGN_DOCUMENT.md#5-deep-wounds) |
| Which vanilla mobs are bloodless | A list, extendable by data | [5](GAME_DESIGN_DOCUMENT.md#5-deep-wounds) |
| Class change edge cases: returning to the class just left, death, dropped weapon | Skip or repeat the delay, clear timers or keep | [3](GAME_DESIGN_DOCUMENT.md#3-class-switching) |
| The Reaper's base power | A number to tune on the training dummy (mastery levels give no power) | [1](GAME_DESIGN_DOCUMENT.md#1-stats-and-damage-types) |
| Weapon damage per hit and the Reaper's base attack interval (Attack Speed scales it) | Numbers to tune | [4](GAME_DESIGN_DOCUMENT.md#4-lmb-combo-and-charged-attack) |
| Mastery experience sources and the curve's pacing | Adjust after play-testing | [10](GAME_DESIGN_DOCUMENT.md#10-mastery) |
| Cap level scaling in PvP | Cap, or accept the veteran gap | [10](GAME_DESIGN_DOCUMENT.md#10-mastery) |
| Fragments | How obtainable Fragments (items bought or found) give power, and how they differ from a MOBA shop in Minecraft | Not designed |
| Does block creation get a per-class toggle like terrain destruction | Yes or no | Out of the MVP |
| Where players get resistance and power (gear, enchantments, effects) | Items and enchantments to design | Out of the MVP |
| The other three launch classes | Candidates in the roster | Out of the MVP |
| Library: ship the framework as its own mod from the start, or split at launch | Now, or at launch | CDD only |
| World lore for each class, and how it is told in game | Codex, tooltips, structures | Out of the MVP |
| How the Connector of Worlds opens a world, and which worlds come first | Multiblock, key item | Out of the MVP |
| How the Reaper's scythe is obtained after the MVP | Forge recipe, structure, trial | Out of the MVP |
