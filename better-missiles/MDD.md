# Create: Better Missiles – Design Doc

Dec 2, 2026 · @Lumareth

## Overview and goals

Create: Better Missiles turns the NeoForge 1.21.1 mod Warium: Better Missiles (repo `TheStarCraft09/moremissiles-1.21.1`, mod id `more_missiles`) into a Create addon. Players build missiles from blocks, assemble them into Sable sublevels, mount them on new hardpoints and fire them through the Create: Radars Radar Control Node (RCN). Warium-specific parts load only when Warium (`wariumce`) is installed.

**What changes**

- Missiles stop being Warium items and entities (today: seeker, radar and strike spear missiles). They become player-built, multi-block missiles.
- Hardpoints are new blocks written for this mod. The existing Warium hardpoints and missile types move into an optional compat module.
- Create, Create: Radars, Create Big Cannons (CBC) and Sable become the base. Warium becomes optional.

**Goals**

- Every missile part is a block the player chooses, so the build decides the performance.
- Warheads and fuzes reuse CBC content, so shells from CBC and its addons work without per-shell code.
- The mod runs without Warium, and with Warium installed the old content still works.

## Scope, non-goals and dependencies

| Mod | Role | Status |
| --- | --- | --- |
| NeoForge 1.21.1 | Loader | Required |
| Create (6.0.10+) | Base mod, Linked Controller | Required |
| Create: Radars (`create_radar`) | Radar data and RCN integration | Required |
| Create Big Cannons | Shells, fuzes | Required |
| Sable | Sublevel physics (source mod of the Physics Staff to be confirmed) | Required |
| GeckoLib | Animated models (current repo requires it) | Keep required if any geo model stays |
| WariumCE (`wariumce`) | Old Warium hardpoints and missile types | Optional |
| CBC addons | Extra shells accepted by the warhead tag | Optional |

Today the repo's `neoforge.mods.toml` has WariumCE as required and Create and Create: Radars as optional. This plan reverses that.

**Proposed non-goals (to confirm)**

- Forge 1.20.1 or Fabric builds.
- Support for setups without Sable or Create: Radars.
- Anything beyond the phases listed below.

**Mod id:** keep `more_missiles`. Changing it breaks existing blocks and items in existing worlds. Only the display name, jar name and main class change.

## Missile blocks

A missile is five block types placed in a line, nose to tail: Seeker, Warhead, Stabilizer Fins, Guidance Computer, Motor.

| # | Block | Role | Rules |
| --- | --- | --- | --- |
| 1 | Seeker | Finds and tracks the target; holds the fuze | One per missile. Right-click a CBC fuze onto it. Five types, below. |
| 2 | Warhead | Holds the payload | Copycat-style: holds exactly one item from the `warhead_eligible` tag (TNT or a CBC shell). |
| 3 | Stabilizer Fins | Keeps the missile stable in flight | Optional but recommended. |
| 4 | Guidance Computer | Passes seeker data to the motor and its guidance fins | Shift-right-click with an empty hand to assemble. |
| 5 | Missile Motor | Thrust and steering | GUI with 8 slots, one item per slot: CBC powder charge or gunpowder. |

**Motor details**

- Each of the 8 slots takes exactly one item.
- A CBC powder charge is the strong option. Gunpowder works but is weaker: 8 gunpowder equal 2 powder charges, so 4 gunpowder equal 1 charge.
- Right-clicking the motor with a guidance fin item adds a fin, up to 4. These fins are the ones that steer the missile.

**Seeker types**

- Infrared (IR): homes on blocks in the block tag more\_missiles:hot.
- SARH (semi-active radar homing): homes on radar returns from the launching radar's lock.
- ARH (active radar homing): carries its own radar and needs no outside lock after launch.
- ARM (anti-radiation): homes on radar emitters.
- Beam-riding: follows a designator beam from the launcher.

How the other seekers detect their targets in game (what counts as an emitter, what the beam is) is not decided yet. See the open questions.

## Assembly

Shift-right-clicking the Guidance Computer with an empty hand checks the build and, if valid, turns the blocks into one Sable sublevel.

**Checks**

1. All five required blocks are present in the order Seeker, Warhead, Stabilizer Fins, Guidance Computer, Motor. The fins may be left out.
2. All blocks sit one behind the other on a single axis and face the same way.
3. Proposed extra check: the Warhead holds an item and the Motor has at least one charge.

**On failure** the player gets a chat message saying which block or check failed, for example "Motor is not in line with the Guidance Computer".

**On success** the blocks become a sublevel and the player picks it up with the Physics Staff.

**Open points for the author:** what the sublevel stores (item stacks, fuze, fin count, charges), and whether a missile can be disassembled back into blocks.

## Flight model

The assembled missile is a Sable sublevel. The motor applies thrust and the guidance fins steer it toward the seeker's target.

- **Thrust and burn time:** set by the powder in the motor. The exact formula (more charges = longer burn or higher thrust) is still to be decided.
- **Steering:** the guidance fins added to the motor (up to 4) steer the missile. What happens with none is still open.
- **Stability:** Stabilizer Fins stabilize the missile. They can be omitted, but it is recommended to keep them.
- **Range:** limited by the burn. The main class registers a MissileChunkLoading class that is not in the public repo, so how missiles behave across unloaded chunks is still to be checked.

**Performance risks to test first**

- Each missile is a sublevel, so many missiles at once can cost a lot of server time. Plan a cap on simultaneous missiles, a maximum flight time and a despawn.
- Check what Sable offers for applying forces and torques to a sublevel before settling the steering design.

## Fuzes

The missile uses Create Big Cannons fuzes. The player right-clicks a fuze onto the Seeker. When the fuze's condition is met, the warhead detonates.

| CBC fuze | Trigger in this mod |
| --- | --- |
| Impact | The missile collides with a block, entity or sublevel. |
| Inertia | Same trigger as impact. CBC treats it as an improved impact fuze. |
| Delayed impact | Collision, then a timer before detonation. |
| Proximity | The missile is within a set radius of its locked target. |

CBC also has other fuze types. Each one gets mapped once its behavior is checked in the CBC source.

**Findings**

- CBC has a proximity fuze. Its 5.11.4 changelog lists a fix for proximity fuze detonation ([CBC 5.11.4](https://modrinth.com/mod/create-big-cannons/version/Ijsq5Kj6)). The page text was only seen as a search snippet. The exact radius and config are unchecked.
- CBC's own Sable support covers impact and inertia fuzes (and delayed variants) for shells landing on the ground as sublevels ([CBC release notes](https://modrinth.com/mod/create-big-cannons/version/ZRgu5o3x)). It does not cover missiles hitting aircraft, which are sublevels too. The mod needs its own collision and distance checks.

**Rules**

- The fuze is stored on the Seeker as a setting (type, delay, radius). The mod reads it and runs the trigger itself.
- Proposed: add an arming delay (minimum distance or time after launch) so the missile cannot detonate on its own hardpoint or carrier.
- Proposed: proximity only triggers while the seeker has a lock.
- Swapping a fuze returns the old one to the player.

## Warhead and explosion logic

The Warhead holds exactly one item, like a copycat block. Which items it accepts is listed in the item tag `warhead_eligible` (a JSON file in the mod's data, listing item ids).

- **Power:** there is no separate power table. A shell uses its own explosion logic and TNT uses vanilla TNT logic.
- **TNT:** one TNT item is one vanilla TNT explosion. Vanilla TNT summoned with `/summon` has a default fuse of 80 ticks, so the mod either creates it with a fuse of 0 or triggers the explosion directly at the missile's position. Decision still open.
- **Shells:** a helper method runs on the detonate signal. It checks which shell the warhead carries and calls that shell's explosion logic. The exact CBC method and the item-to-projectile mapping are unchecked and must be read in the CBC source.
- **Addon shells:** shells from CBC addons should work if they extend CBC's own classes. A shell that relies on being in flight (velocity, owner) may need those values set on the spawned entity.
- **Owner:** set the launching player as the owner so kills are credited.
- **Swapping:** right-click with another eligible item to replace the current one and return it.

## Hardpoints

The new hardpoints are written for this mod and contain nothing from Warium. The old Warium hardpoints stay in the optional compat module.

- **Attaching:** pick the missile up with the Physics Staff and move it under a hardpoint. When it is close enough it attaches automatically.
- **Holding:** the hardpoint holds the missile sublevel until launch. How Sable lets one sublevel hold another (a constraint or similar) is unchecked.
- **Launching:** on the fire signal the hardpoint releases the missile and the motor ignites.
- **States:** empty or loaded. The per-type loaded models of the old hardpoints (IR, SARH, SACLOCS) are no longer needed.
- **Which shapes return:** the repo has wing, dark wing, wingtip and external hardpoint blocks. Which of these come back as new blocks is open.

## Radar Control Node and targeting

The Radar Control Node (RCN) already exists in the repo. It connects a Create: Radars radar to hardpoints, picks a target, passes the position to the linked hardpoints and fires them. It is controlled with Create's Linked Controller or Redstone Links. The Radar Toolkit links radar, RCN and hardpoints, and each hardpoint has a channel from 0 to 15.

**Changes needed**

- Today the RCN writes target data in the format WariumCE hardpoints read (keys such as `TargetX` and `Trigger`, and a short fire pulse). The new hardpoints read from the RCN directly through an interface the mod owns. The Warium compat module keeps the old writer.
- The seeker types get their data from different places: SARH from the radar lock the RCN holds. IR, ARH, ARM and beam-riding are open (see open questions).
- The RCN's frequency screen, channels and Radar Toolkit behavior stay as they are.

## Warium compat, rename and migration

In the repo as read, Warium is lightly wired in. Only two Java files import Warium classes: `HardpointProcedures` (Warium missile items, entities and projectile classes) and `ModCreativeModeTabs` (the tab icon).

| Area | Today | Change |
| --- | --- | --- |
| `neoforge.mods.toml` | `wariumce` required; Create and Create: Radars optional | `wariumce` optional; Create, Create: Radars, CBC, Sable required |
| `build.gradle` | local WariumCE jar as `implementation` | `compileOnly`, so it is not bundled |
| `HardpointProcedures` | Warium missiles hard-wired | Warium branches move to a `compat/warium` class, registered only if `wariumce` is loaded (the pattern of `CreateRadarsCompat`) |
| Creative tab icon | A Warium item | One of the mod's own items |
| `linkable.json` | Lists `wariumce:` hardpoints | Warium entries marked optional |
| `assets/wariumce` models, `warium_vs` tag | Warium overrides | Harmless without Warium, keep |
| Rename | Warium: Better Missiles | Create: Better Missiles. Keep mod id `more_missiles`; change display name, jar name and main class |

**Repo gaps found:** the public repo is missing files that the code references: `ModEntities`, `MissileChunkLoading`, `ModServerConfig`, `StationaryRadarBlockEntityMixin` and the `entity/` package (including `HunterSpearMissileEntity`). The WariumCE jar in `libs/` is gitignored. The repo does not build from a fresh clone until these are pushed.

## Data, tags and configs

| File or setting | Purpose |
| --- | --- |
| `warhead_eligible` item tag | Items a warhead accepts (TNT, CBC shells, addon shells) |
| `linkable` block tag | Blocks the Radar Toolkit can link; Warium entries optional |
| `warium_vs` `triggerable` block tag | Existing Warium tag; keep for the compat module |
| CBC explosion power configs | Shell strength; set by server owners in CBC, not in this mod |
| Server config (proposed) | Cap on simultaneous missiles, maximum flight time, arming distance |

The Infrared seeker uses the block tag `more_missiles:hot`: any block in the tag counts as a heat source it can home on.

## Implementation phases

Proposed order. Each phase should work in game before the next starts.

1. **Repo and base:** push the missing files, make the repo build, switch dependencies, rename, and move Warium code into the compat module.
2. **Core missile:** IR seeker, Warhead (TNT and CBC shells), Guidance Computer, Motor and fins. Assemble, hand-launch and hit a fixed target.
3. **Fuzes:** impact first, then inertia, delayed impact and proximity, with an arming delay.
4. **Hardpoints:** new hardpoint blocks, Physics Staff attach, release and launch.
5. **Radar:** SARH through the RCN, then the RCN interface for the new hardpoints.
6. **More seekers:** ARM, then ARH and beam-riding.
7. **Polish:** server config caps, JEI or tooltips, Ponder scenes, balance.

## Open questions and things to verify

**Design decisions**

- [ ] What do the other seekers detect: emitter for ARM(Every block in the tag more\_missiles/radar\_emitter), beam for beam-riding(Will be implemented at some later pit)? (IR uses the more\_missiles:hot block tag.)
- [ ] Does the missile keep its own flight after a lost lock, or self-destruct(make it semi-realistic)?
- [ ] Motor formula: more charges means longer burn or higher thrust (Longer Burn Time)?
- [ ] Can an assembled missile be disassembled back into blocks(Yes, the same way you dissasemble the normal aeronautics contraptions)?
- [ ] Which of the wing, dark wing, wingtip and external hardpoint shapes come back(Nothing for now, they stay warium-only)?
- [ ] TNT: fuse of 0 or a direct explosion at the missile's position(fuse 0)?
- [ ] Is a hunter-style missile kept in the new mod (it is the only own missile item today)? it is an arh missile, so we have a corresponding seeker for that

**Technical checks (CBC and Sable source)**

- [ ] CBC: which method detonates a shell, and how does a shell item map to its projectile entity?
- [ ] CBC: exact proximity fuze behavior, radius and config; list of all fuze types and the `#createbigcannons:fuzes` tag in 1.21.1.
- [ ] Sable: applying forces to a sublevel, collision events with other sublevels, and holding one sublevel under another for the hardpoint.
- [ ] Performance of many missile sublevels at once.

**Repo**

- [ ] Push `ModEntities`, `MissileChunkLoading`, `ModServerConfig`, `StationaryRadarBlockEntityMixin` and the `entity/` package.
- [ ] Check the Create: Radars licence that applies to the build used as a dependency; the listings disagree.
