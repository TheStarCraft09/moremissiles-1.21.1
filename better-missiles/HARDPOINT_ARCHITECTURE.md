# Hardpoint: build guide

A hardpoint holds a missile sublevel with a Sable fixed constraint. On command it releases the missile, ignites the
motor and gives it a launch speed.

Work through the steps in order. Every step ends with a **Check**. Do not start the next step until the check passes.
Package root: `dev.lumareth.moremissiles`. Names are suggestions.

## The classes at a glance

```
AbstractHardpointBlock              block: facing, redstone, ticking, breaking
   └─ MissileHardpointBlock         concrete: shape, model, block entity type

AbstractMissileHardpointBlockEntity        slots, attach, launch, save and load
   └─ MissileHardpointBlockEntity   concrete: one slot, the dark wing anchor point

Missile           helper over a ServerSubLevel: ignite, mass, centre of mass, nose, launch speed
HardpointSlot     data for one held missile
HardpointGeometry anchor and orientation maths
```

Already in the repo, all empty: `AbstractHardpointBlock`, `MissileHardpointBlock`, `MissileHardpointBlockEntity`.
Missing: `AbstractMissileHardpointBlockEntity`.

Two rules that hold for the whole guide:
- Every state change (attach, launch, release) happens in the block entity's `serverTick()`. Block updates and redstone
  only set a flag. This keeps constraint changes out of block updates and out of Sable's loops.
- The block id must **not** be `dark_wing_hardpoint`. The Warium compat module already registers that id.

---

## Step 1: Register the block with no logic

**Goal:** you can place a hardpoint and see the model.

**Files:** `ModBlocks`, `ModItems`, `ModBlockEntities`, creative tab, resources.

**Do:**
1. Pick a new block id, for example `dark_missile_hardpoint`.
2. Register `MissileHardpointBlock` in `ModBlocks` and a `BlockItem` in `ModItems`. Add it to the creative tab.
3. Make `AbstractHardpointBlock` extend `HorizontalDirectionalBlock` and implement `EntityBlock`. Copy the `FACING`
   handling from `MissilePartBlock`.
4. Create `AbstractMissileHardpointBlockEntity extends BlockEntity` (empty for now) and make `MissileHardpointBlockEntity`
   extend it. Register its type in `ModBlockEntities` with the new block as the valid block.
5. Resources:
   - a blockstate with a variant per `facing`, every variant pointing at `more_missiles:block/empty_dark_wing_hardpoint`
     (the missile is a real sublevel now, so the loaded models are not needed)
   - lang entry
   - loot table that drops the block
   - add the block to `minecraft:mineable/pickaxe`
   - a new recipe with **no** `wariumce` condition. The existing `dark_wing_hardpoint.json` cannot be reused: it is
     conditional on Warium and crafts from the compat block.

**Check:** the block is in the creative tab, places facing the right way, shows the dark wing model, drops itself.

---

## Step 2: Add `ignite()` to the motor and stop redstone switching it off

**Goal:** something other than redstone can start the motor safely.

**Files:** `MissileMotorBlockEntity`, `MissileMotorBlock`.

**Do:**
1. In `MissileMotorBlockEntity` add:
   ```java
   public boolean ignite() {
       if (!canBurn()) return false;
       setBurning(true);
       return true;
   }
   ```
   It returns `false` when there is no fuel, so the hardpoint can react.
2. In `MissileMotorBlock.neighborChanged`, the line `motor.setBurning(level.hasNeighborSignal(pos))` also turns
   burning **off** on any neighbour change. Either remove this test path, or change it so it only ever turns burning on
   (`if (level.hasNeighborSignal(pos)) motor.ignite();`).

**Check:** put fuel in a motor, power it with a redstone link, it burns. Break and place a block next to the missile
while it burns: it keeps burning.

---

## Step 3: The `Missile` helper

**Goal:** one class that answers every question the hardpoint asks about a missile.

**Files:** new `missile/Missile`.

**Do:** wrap a `ServerSubLevel`. Never save it, create it when needed.

| Member | Implementation |
| --- | --- |
| `static Optional<Missile> of(SubLevel)` | present only if it is a `ServerSubLevel` that contains a `MissileMotorBlockEntity` |
| `UUID id()` | `subLevel.getUniqueId()` |
| `Vector3dc centerOfMass()` | `subLevel.getMassTracker().getCenterOfMass()`, in the missile's own coordinates |
| `double mass()` | `subLevel.getMassTracker().getMass()` |
| `Optional<MissileMotorBlockEntity> motor()` | loop `subLevel.getPlot().getBlockEntityActors()` and use `instanceof` |
| `Vector3d noseLocal()` | the motor block's `FACING` normal, as a vector in the missile's own coordinates |
| `boolean ignite()` | `motor().map(MissileMotorBlockEntity::ignite).orElse(false)` |
| `void launchSpeed(double mps)` | `RigidBodyHandle.applyLinearImpulse(noseLocal * mass * mps)`. Get the handle from `SubLevelPhysicsSystem.getPhysicsHandle(subLevel)` |

**Check:** a temporary command or right click prints, for a missile you stand next to, the mass, the centre of mass and
the nose direction. They match what you built.

---

## Step 4: `HardpointSlot`

**Goal:** the data for one held missile, with save and load.

**Files:** new `missile/HardpointSlot`.

**Do:** fields

```
UUID         missileId           null means empty
Vector3d     pos1                anchor, in the carrier's plot space (world space if the carrier is the world)
Vector3d     pos2                missile centre of mass, in the missile's plot space
Quaterniond  orientation         orientation of the missile relative to the carrier, fixed at attach time

transient FixedConstraintHandle handle   created by Sable, never saved
```

Methods: `isEmpty()`, `isHeld()` (id set and handle valid), `clear()`, `toNbt()`, `fromNbt()`.

**Check:** write a slot to NBT and read it back, and the values match.

---

## Step 5: `HardpointGeometry`

**Goal:** the maths for the anchor, the tolerances and the orientation.

**Files:** new `missile/HardpointGeometry`.

**Do:**
1. **Anchor:** `pos1 = Vec3.atLowerCornerOf(worldPosition).add(anchorLocal)`. This is correct in the world and on a
   sublevel, because on a sublevel the block position is already in plot coordinates. For the dark wing the anchor is
   about `(0.5, -0.22, 0.5)`, taken from the model's rail and body bounds.
2. **Distance test:** project the missile's centre of mass and the anchor into world space and check the distance is at
   most the attach radius (1.5 blocks to start).
3. **Angle test:** turn the missile's nose and the hardpoint's nose into world space and check the angle is at most
   25 degrees.
4. **Orientation:** the missile turned about the vertical axis so its nose matches the hardpoint's nose, expressed
   relative to the carrier. Copy Create's sticker composition (`align.mul(second).premul(first.conjugate())`). Do not
   derive it yourself. The carrier orientation is the identity if the hardpoint is in the world.

**Check:** log the three results for a missile near a hardpoint. Move the missile around and the numbers behave.

---

## Step 6: The block entity skeleton

**Goal:** the block entity holds slots and saves them.

**Files:** `AbstractMissileHardpointBlockEntity`.

**Do:**
1. Add `HardpointSlot[] slots`, sized from `getSlotCount()`.
2. Add the hooks, each with a default that the concrete class overrides:

   | Hook | Default | Dark wing |
   | --- | --- | --- |
   | `int getSlotCount()` | 1 | 1 |
   | `Vec3 getAnchorLocal(int slot)` | block centre | `(0.5, -0.22, 0.5)` |
   | `Direction getNoseDirection()` | the block's `FACING` | same |
   | `double getLaunchSpeed()` | about 40 to 55 m/s, from config | same |
   | `double getAttachRadius()` | 1.5 | same |
   | `double getAttachAngleDegrees()` | 25 | same |

3. `saveAdditional` and `loadAdditional`: save each slot's data from Step 4. Constraint handles are **not** saved,
   so after loading every handle is `null`.
4. Fields that are not saved: `wasPowered`, `fireRequested`.

**Check:** place, reload the world, nothing breaks.

---

## Step 7: Attach and release

**Goal:** the hardpoint can hold a missile.

**Files:** `AbstractMissileHardpointBlockEntity`.

**Do:**
1. `boolean tryAttach(ServerSubLevel missileSubLevel, int slot)`:
   - `Missile.of(...)` must be present, and not already held by another slot.
   - run the distance and angle tests from Step 5
   - create the constraint:
     ```java
     container.physicsSystem().getPipeline().addConstraint(
         carrierBodyOrNull, missileSubLevel,
         new FixedConstraintConfiguration(pos1, pos2, orientation));
     ```
     The carrier body is the hardpoint's own sublevel, or `null` if the hardpoint is in the world. Get the container
     with `SubLevelContainer.getContainer(serverLevel)`.
   - store `missileId`, `pos1`, `pos2`, `orientation` and the handle in the slot, then `setChanged()`
2. `void releaseAll()`: for each held slot call `handle.remove()` and `clear()`.

**Check:** with a temporary right click (or command) that finds the nearest missile and calls `tryAttach`, a missile
near the hardpoint snaps under it and hangs there. Break the hardpoint with the missile attached: it falls.
Use a small distance at first, because the constraint pulls hard.

---

## Step 8: Restore after load

**Goal:** a held missile is still held after a world reload.

**Files:** `AbstractMissileHardpointBlockEntity.serverTick()`.

**Do:** in `serverTick`, for each slot that has a `missileId` but no handle:
1. Look the missile up with `container.getSubLevel(uuid)`.
2. If it exists, create the constraint from the saved `pos1`, `pos2` and `orientation`, and keep the handle.
3. If it does not exist, keep waiting. Do **not** clear the slot yet: the missile may simply not have loaded.
   After about 10 seconds assume it was destroyed and clear the slot.
4. If a handle exists but `isValid()` is false, clear the slot.

**Check:** attach a missile, save and quit, reload: the missile is still hanging from the hardpoint.

---

## Step 9: Launch

**Goal:** the missile leaves the hardpoint under its own power.

**Files:** `AbstractMissileHardpointBlockEntity`, `AbstractHardpointBlock`.

**Do:**
1. In the block entity:
   - `boolean launch(int slot)`, in this order:
     1. `slot.handle.remove()`
     2. `missile.ignite()`
     3. `missile.launchSpeed(getLaunchSpeed())`
     4. `slot.clear()`, then `setChanged()`
   - If `ignite()` returns `false` the missile is still released and just falls. Optionally show an action bar message.
   - `void fire()`: launch the first held slot.
   - `void requestFire()`: sets `fireRequested = true`. In `serverTick()`, if `fireRequested`, clear it and call `fire()`.
2. In `AbstractHardpointBlock`, add a test trigger: `useWithoutItem` with an empty hand calls `be.requestFire()`.
   Mark it `@Deprecated(forRemoval = true)`.

**Check:** attach a missile that has fuel, right click the hardpoint: the missile detaches, the motor lights, and it
flies away. Try one without fuel: it detaches and falls.

---

## Step 10: Redstone, ticking and breaking

**Goal:** the block behaves like a normal block.

**Files:** `AbstractHardpointBlock`.

**Do:**
1. `getTicker`: server side only, calls `be.serverTick()`.
2. `neighborChanged`: `powered = level.hasNeighborSignal(pos)`. On a rising edge (powered now, not before) call
   `be.requestFire()`. Keep `wasPowered` in the block entity.
3. `onRemove` when the block actually changes (`state.getBlock() != newState.getBlock()`): call `be.releaseAll()`.
4. `setPlacedBy`: store the placer as the owner if you want kill credit later.

**Check:** a redstone pulse fires the hardpoint. Breaking it releases the missile.

---

## Step 11: Automatic attach

**Goal:** bring a missile near and it snaps on by itself.

**Files:** `AbstractMissileHardpointBlockEntity.serverTick()`.

**Do:** for each empty slot, every 5 ticks:
1. `SableCompanion.INSTANCE.getAllIntersecting(level, box around the anchor)`.
2. For each sublevel, call `tryAttach`. The first success wins.

**Check:** carry a missile with the Physics Staff to under the hardpoint, release it, and it attaches by itself.
A missile pointing the wrong way, or too far away, does not.

---

## Step 12: Later

- radar control node integration: let it call `fire()`
- more slots, and other shapes: override the hooks in Step 6

---

## Not verified yet

- Whether `pos1` and `pos2` are taken as plot-space points exactly as described. The Javadoc says "a position in world
  space assumed to be inside the plot of the first sub-level (ex. a block position)". Test with a visible offset.
- The quaternion convention for `orientation`. Copy the sticker composition.
- How violently the constraint pulls when a missile is attached a block away. Keep the tolerances small at first.
- That `handle.remove()` is safe on a sublevel that is already being removed, for example after an explosion.
- How to build the `BoundingBox3dc` that `getAllIntersecting` takes.
- Whether the anchor `(0.5, -0.22, 0.5)` looks right. It comes from the Warium model, with the missile's centre of mass
  on its body axis.
