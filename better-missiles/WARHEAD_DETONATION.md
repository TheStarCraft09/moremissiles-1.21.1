# Warhead detonation: build manual

Goal: the warhead explodes its stored CBC shell at the missile's world position.
Work top to bottom. Every build ends with a check. Do not start the next build until the check passes.
Server side only. Source of the method names: the CBC 5.11.7 jar and Sable Companion 1.6.0 (checked with `javap`). Nothing has run in game yet.

Files you edit (all under `src/main/java/dev/lumareth/moremissiles/`):

| Tag | File |
| --- | --- |
| **H** | `compat/cbc/CbcDetonateHandle.java` |
| **D** | `compat/cbc/WarheadDetonator.java` |
| **E** | `block/entity/MissileWarheadBlockEntity.java` |
| **B** | `block/block/MissileWarhead.java` |

Already done for you: `CreateBetterMissiles` calls `CbcDetonateHandle.resolve()` on `FMLCommonSetupEvent`, and `data/more_missiles/tags/item/warhead_eligible.json` exists.

---

## Parts bag (imports)

| Part | Import |
| --- | --- |
| Fuzed shell entity | `rbasamoyai.createbigcannons.munitions.big_cannon.FuzedBigCannonProjectile` |
| Shell block | `rbasamoyai.createbigcannons.munitions.big_cannon.ProjectileBlock` |
| Entity returned by `getProjectile` | `rbasamoyai.createbigcannons.munitions.big_cannon.AbstractBigCannonProjectile` |
| Sable entry point | `dev.ryanhcode.sable.companion.SableCompanion` |
| Sublevel handle | `dev.ryanhcode.sable.companion.SubLevelAccess` |
| Sublevel pose | `dev.ryanhcode.sable.companion.math.Pose3dc` |
| Position interface | `net.minecraft.core.Position` |
| Vectors | `net.minecraft.world.phys.Vec3` |
| Block item | `net.minecraft.world.item.BlockItem` |
| Vanilla items | `net.minecraft.world.item.Items` |
| Reflection | `java.lang.invoke.MethodHandle`, `MethodHandles`, `MethodType` |

---

## Build 1: resolve the method handle (H, `resolve()`)

Needs: `MethodHandles`, `MethodType`, `FuzedBigCannonProjectile`, `Position`.

1. Open a `try` block.
2. `Lookup lookup = MethodHandles.privateLookupIn(FuzedBigCannonProjectile.class, MethodHandles.lookup());`
3. `detonate = lookup.findVirtual(FuzedBigCannonProjectile.class, "detonate", MethodType.methodType(void.class, Position.class));`
4. `catch (Throwable t)`: `CreateBetterMissiles.LOGGER.error("CBC detonate(Position) not found, using countdown fallback", t);` and leave `detonate` as `null`.

Plan B, only if step 2 throws an `InaccessibleObjectException` or `IllegalAccessException`:
`Method m = FuzedBigCannonProjectile.class.getDeclaredMethod("detonate", Position.class); m.setAccessible(true); detonate = MethodHandles.lookup().unreflect(m);`

Check: start the game. No error in the log. `CbcDetonateHandle.isAvailable()` is `true`.

## Build 2: call the handle (H, `detonate(projectile, at)`)

1. `try { detonate.invoke(projectile, at); return true; }`
2. `catch (Throwable t) { log once; return false; }`

Use a `private static boolean logged` so a broken handle does not spam the console every missile.

Check: compiles. Used for real in Build 6.

---

## Build 3: shell item to projectile (D, top of `detonate(...)`)

Needs: `BlockItem`, `ProjectileBlock`, `FuzedBigCannonProjectile`.

1. `if (!(shell.getItem() instanceof BlockItem bi)) return false;`
2. `if (!(bi.getBlock() instanceof ProjectileBlock<?> block)) return false;`
3. `AbstractBigCannonProjectile raw = block.getProjectile(level, shell);`
4. `if (!(raw instanceof FuzedBigCannonProjectile projectile)) return false;`
   Solid shot, AP shot, mortar stone and traffic cones stop here.
5. `if (fuze != null && !fuze.isEmpty()) projectile.setFuze(fuze);`
6. Never call `level.addFreshEntity(projectile)` on this route.

Check: a debug log after step 4 prints the projectile class for an HE shell and returns `false` for solid shot.

## Build 4: sublevel position to world position (D)

Needs: `SableCompanion`, `Vec3`.

1. `Vec3 world = SableCompanion.INSTANCE.projectOutOfSubLevel(level, Vec3.atCenterOf(pos));`
2. No branch needed. A block outside any sublevel comes back unchanged.

Check: log `pos` and `world` for a missile inside a sublevel. They must differ a lot. For a block placed in the normal world they must be equal.

## Build 5: world direction (D, private helper)

Add `private static Vec3 directionInWorld(ServerLevel level, BlockPos pos, Direction facing)`.

1. `Vec3 local = Vec3.atLowerCornerOf(facing.getNormal());`
2. `SubLevelAccess sub = SableCompanion.INSTANCE.getContaining(level, pos);`
3. `if (sub == null) return local;`
4. `return sub.logicalPose().transformNormal(local);`

Get `facing` with `state.getValue(MissilePartBlock.FACING)`. Pass it into `detonate(...)` as one more parameter, or read the block state from `level.getBlockState(pos)` inside `detonate`.

Skip this build for the first test and use `new Vec3(0, 1, 0)` in Build 6.

Check: log the result for a missile pointing in a known direction.

## Build 6: place it and detonate (D, bottom of `detonate(...)`)

1. `projectile.setPos(world);`
2. `projectile.setOrientation(direction);`
3. `if (owner != null) projectile.setOwner(owner);`
4. `if (CbcDetonateHandle.isAvailable()) return CbcDetonateHandle.detonate(projectile, world);`
5. `return detonateByCountdown(level, projectile);`

Check: an HE shell in a warhead explodes at the missile, not at plot coordinates.

## Build 7: countdown fallback (D, private helper)

Add `private static boolean detonateByCountdown(ServerLevel level, FuzedBigCannonProjectile projectile)`.

1. `projectile.setDeltaMovement(Vec3.ZERO);`
2. `projectile.setExplosionCountdown(0);`
3. `level.addFreshEntity(projectile);`
4. `return true;`

It explodes one tick late and the entity exists for that tick.

Check: force `resolve()` to throw (rename `"detonate"` to `"detonateX"`). The log names the problem and the shell still explodes one tick later. Undo the rename.

---

## Build 8: the warhead block entity (E, `detonate()`)

1. `if (!(level instanceof ServerLevel serverLevel) || payload.isEmpty()) return false;`
2. `if (payload.is(Items.TNT)) { ...your TNT logic (fuse 0)...; setPayload(ItemStack.EMPTY); return true; }`
3. `boolean ok = WarheadDetonator.detonate(serverLevel, worldPosition, payload, null, null);`
4. `if (ok) setPayload(ItemStack.EMPTY);`
5. `return ok;`

`setPayload(ItemStack.EMPTY)` is safe: `copyWithCount` on an empty stack returns `EMPTY`.
Dispose of the missile sublevel in the caller after `detonate()` returns `true`, so the block entity does not remove itself while it is still running.

Check: temporary test only. Call `detonate()` from the Guidance Computer's shift-right-click with an HE shell inserted. Remove the test call afterwards.

## Build 9: put shells into the warhead (B, `useItemOn`)

Needs: `ModItemTags.WARHEAD_ELIGIBLE` (create it, see below).

1. Create `ModItemTags` next to `block/ModBlockTags.java`. Same pattern, but with `Registries.ITEM` and `TagKey<Item>`, id `warhead_eligible`.
2. Override `useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)` returning `ItemInteractionResult`.
3. `if (!held.is(ModItemTags.WARHEAD_ELIGIBLE)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;`
4. `if (level.isClientSide) return ItemInteractionResult.SUCCESS;`
5. `if (level.getBlockEntity(pos) instanceof MissileWarheadBlockEntity be) {`
   `ItemStack old = be.setPayload(held);`
   `if (!player.isCreative()) held.shrink(1);`
   `if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);`
   `}`
6. `return ItemInteractionResult.SUCCESS;`

Also add `onRemove` to drop the payload when the block is broken (not in this manual, not checked).

Check: right-click TNT and an HE shell onto the warhead. The second swaps in and the TNT comes back to you.

---

## Final test run

- [ ] Log shows the handle resolved at startup.
- [ ] HE shell explodes at the missile's world position, inside a sublevel.
- [ ] Same shell in a warhead outside any sublevel explodes in the right place.
- [ ] AP, shrapnel, smoke, fluid shells each show their own effect.
- [ ] Solid shot is rejected with no crash and the payload is kept.
- [ ] Empty warhead does nothing and logs nothing.
- [ ] No leftover projectile entity after the explosion.
- [ ] Dedicated server behaves like singleplayer.
- [ ] CBC's damage restriction config still limits block damage.
- [ ] Forced lookup failure uses the fallback and logs the problem once.

## Not verified

- `MethodHandles.privateLookupIn` on a CBC class under NeoForge's module setup.
- How each shell type uses the projectile's owner.
- What CBC's fuze block-side hooks (`onBlockTick`, `onBlockImpact`, `onRedstoneSignal`) return. Read `FuzeItem` before mapping impact, inertia, delayed and proximity.
- Everything above in an actual game run.
