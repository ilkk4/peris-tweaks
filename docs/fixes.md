# Fixes

One section per fix: what players see, why it happens, what the patch changes, and how to
tell it worked. Newest first.

## Copycats garble textures from some resource packs

**Mods:** Create 6.0.10, Copycats+ 3.0.11 · **Since:** 0.2.0 ·
**Patches:** `mixin/create/copycat/BakedModelHelperMixin`, `mixin/copycats/QuadUVUpdateMixin`
(shared math in `copycat/PartialTexture`)

**Symptom.** With Alacrity, copycats of cobblestone, stone bricks, logs, copper, sandstone and many
more show squashed, repeated or streaked texture, some of it from neighbouring textures. Planks,
bricks and casings look right. Create's own copycat panel and step do it too.

**Cause.** A copycat cuts the copied block's faces to its own shape and moves the texture
coordinates along. `BakedModelHelper.cropAndMove` works out how much texture a face shows per block
and rounds it to a whole number. Vanilla faces show exactly one texture, so that is right for them.
Alacrity draws many blocks from a larger picture: each face shows a half or a quarter of it (369
of its blocks). A half rounds up to 1, so a cut face squeezes in twice as much; a quarter rounds to
0, which Create takes for a rotated face. Copycats+ has the same rounding in
`QuadUVUpdate.updateUV`, for the sides of slopes.

**Fix.** At the head of both methods: when a face doesn't show a whole number of textures, move its
texture coordinates by the exact amount, taken from its own corners (which covers mirrored and
rotated faces as well). All other faces, and anything that isn't a rectangle, go through the
original code. This only runs when a chunk is built.

**Check.** `gradlew runShots -Plabel=now -Ppictures` with Alacrity in `run-shots/resourcepacks`:
every copycat matches the full block at the end of its row.

## Copycats have a seam through the middle

**Mods:** Create 6.0.10, Copycats+ 3.0.11 · **Since:** 0.2.0 ·
**Patches:** `mixin/create/copycat/CopycatPieceMixin`, `SpriteContentsMixin`,
`mixin/copycats/CopycatRenderContextMixin`, `CopycatSlopeModelCoreMixin`, `CopycatStairsModelCoreMixin`
(shared code in `copycat/Frames`, `copycat/SimpleModels`)

**Symptom.** Bricks, planks, cobblestone and the like are cut off halfway: a thin row of bricks
across the middle of a slope, half stones in the middle of a slab, step, beam or panel.

**Cause.** On purpose: every shape is put together from pieces of opposite ends of the texture, so
that a casing keeps its frame all around. Where the pieces meet, the texture jumps. A slope is 22.6
pixels long, and takes 11.3 from either end of the 16 there are.

**Fix.** Look whether the part of the texture that a face shows has a frame at all (`Frames`: the
edge stands out from the inside on all four sides). With a frame nothing changes. Without one:
- pieces that are only cut and moved are cut from the place where they end up, so the texture runs
  through as on the full block, and on to the copycat next to it;
- slopes and stairs use Copycats+'s own simple model (its `useEnhancedModels = false`), which
  stretches the texture over the slope: 1.4 times for the 45 degree one.

The answer is measured once per texture part and kept on the sprite until resources reload. Cogwheel
teeth and discs are turned into place, so they stay as they were, and framed textures keep their
join in the middle.

**Check.** The `ramps` and `shapes` pictures of `gradlew runShots -Plabel=now -Ppictures`.

## Copycat slopes slow you down

**Mod:** Copycats+ 3.0.11 · **Since:** 0.2.0 · **Patch:** `mixin/copycats/EntityMixin`

**Symptom.** Walking or sprinting up a copycat slope is slow and feels like pushing against a wall.

**Cause.** A slope's collision shape is 8 small steps, 2 pixels deep each. Minecraft climbs at most
one step per tick and drops the rest of the move, so nobody gets up faster than 2 pixels a tick:
2.5 blocks per second, whether walking (4.3 on flat ground) or sprinting (5.6). The move also counts
as hitting a wall. Finer steps would make it slower still.

**Fix.** `EntityMixin` (return of `collide`): when a move stepped up, was cut short and has a slope
or slope layer right ahead, the rest of the move is tried again from there. Everything else is left
alone, and the check costs nothing unless something steps up. The shape itself is unchanged.
Slopes on Sable's moving structures use Sable's own collision and are not covered. On a server, both
sides need the fix.

**Check.** `gradlew runShots -Plabel=now` prints a `WALK` line per tick (lane, tick, z, height, on
ground, bumped, sprinting) for slopes, half-steep slope layers, stairs and flat ground.

| Up, blocks per second | Before | After | Vanilla stairs |
|---|---|---|---|
| Walking | 2.5 | 4.3 | 4.3 |
| Sprinting | 2.5 | 5.6 | 5.6 |

## Create elevators sink to Y 0

**Mod:** Create 6.0.10 · **Since:** 0.1.0 ·
**Patches:** `mixin/create/elevator/ElevatorContactBlockEntityMixin`, `ElevatorContraptionMixin`

**Symptom.** An elevator's rope runs down through solid rock and the cab is buried far below,
at the height where its contact would sit at Y 0. The floor displays still show the last real
floor. Calling that floor does nothing; calling any other floor brings the cab back.

**Cause.** The elevator column's target floor is not saved by itself. Every elevator contact in
the column saves it as `ColumnTarget`, and the column takes it back from them on load. Create
gets this wrong in two places in `ElevatorContactBlockEntity`:

1. `read()` parks the loaded target in `yTargetFromNBT` until `initialize()`, which runs on the
   contact's first tick. `write()` only writes the target from the live column. So when a chunk
   is loaded and saved again without ticking (the border ring past simulation distance, or a
   quick load and unload while flying past), every contact in it loses the target.
2. On the next load the column has no target. That alone is harmless, because the elevator holds
   still. But when the pulley re-attaches it marks the contacts changed, and `write()` saves
   `getTargetedYLevel()` without checking `isTargetAvailable()`. The unset value is 0.
3. On the load after that, every contact restores target Y 0. That is inside the elevator's
   range, and elevators ignore block collisions while moving, so the cab drives down through
   the ground to it.

Calling the floor shown on the displays does nothing because that contact still has
`CALLING=true` in its block state, and a redstone call is ignored while it is set.

**Fix.**
- `ElevatorContactBlockEntityMixin` (tail of `write`): a contact that hasn't ticked yet writes
  back the target it loaded, and a column without a target writes none. No more phantom 0.
- `ElevatorContraptionMixin` (head of `getCurrentTargetY`): heals worlds saved before the fix.
  When the column's target has no contact of this column (same X/Z and facing; since 0.1.1),
  it calls the elevator to the contact nearest the cab, the same as a redstone call there.
  A real floor at Y 0 is left alone: only a target without a contact is repaired. Each target is checked once (cached Y), so the
  steady per-tick cost is one int compare. It skips unloaded targets and contacts that haven't
  ticked in yet.

**Check.** The log shows `Elevator at ... targeted Y 0, which has no contact; calling it to the
floor at ...` once per healed elevator, and the cab rises to its lowest floor.
