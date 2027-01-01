# Honeydusk backports: performance

Every number is frames per second on the same card (Radeon, Mesa), hidden window, 854x480, render distance from the test
`options.txt`. Same world and spot (`tp @p -3.5 64 -84.5 -110 5`), noon, clear weather, peaceful. Each run waits 30 s in
the world and then averages 20 s. Each value is the average of 3 runs. **Vanilla** means the game with no mod at all; every
other row is Honeydusk on that preset. The AFK frame cap is turned off (`inactivityFpsLimit:"minimized"`): left on, it
drops the game to 30 fps after a minute without input and ruins the measurement.

## 1.21.11 (Fabric jar; NeoForge and Forge share the same code)

| Preset   | 26.2 + original Honeydusk | vs vanilla 26.2 | 1.21.11 + port | vs vanilla 1.21.11 |
|----------|------:|------:|------:|------:|
| Vanilla  | 283.5 | —     | 241.2 | —          |
| Speed    | 299.5 | +5.6% | 373.4 | **+54.8%** |
| Balanced | 299.3 | +5.6% | 308.3 | **+27.8%** |
| Pretty   | 288.8 | +1.9% | 312.4 | **+29.5%** |
| Cinema   | 217.7 | −23%  | 216.7 | −10%       |

Cinema turns on the heaviest effects (sun shadows, depth of field, morning mist, cloud shadows). Even the original pays
for them; the port pays less.

Where the 1.21.11 gain comes from:
- Shared terrain buffers (the 26.x "uber" buffers, rebuilt for 1.21.11): sections are drawn from a few large buffers with
  a base vertex, not one buffer each. Measured in the same session against the game's own terrain path: about +75% on
  Speed.
- A streaming ring for immediate draws (entities, items, block entities). 1.21.11 rewrites one buffer per vertex format
  for every draw, and the driver waits on the card each time: 74% of the render thread's native time was in
  `glNamedBufferSubData`. The ring uses persistently mapped buffers with a fence per frame. Measured in the same session,
  on against off: +22% on average, up to +45% with mobs on screen.
- Multi-draw of a section's runs: neutral on this card (−0.6%, within noise). Kept, because it cuts GL calls when the
  CPU is the limit.

## 1.21.1 (Fabric jar; NeoForge shares the same code)

Same method and spot, in a world made with the same seed as the 1.21.11 test world (`7076202507820610409`). "Before" is
the first working build, "after" is the build with the optimizations below.

| Preset   | 1.21.1 + port, before | after | vs vanilla 1.21.1 |
|----------|------:|------:|------:|
| Vanilla  | 249.7 | 246.7 | —          |
| Speed    | 382.3 | 384.3 | **+55.8%** |
| Balanced | 355.3 | 378.3 | **+53.3%** |
| Pretty   | 315.0 | 332.3 | **+34.7%** |
| Cinema   | 234.3 | 247.7 | +0.4%      |

Where the 1.21.1 gain comes from:
- The same shared terrain buffers as 1.21.11. 1.21.1 keeps each section in buffers of its own and draws a layer at a
  time; the port gathers the frame's land once and draws each layer from a few shared buffers with a base vertex, the
  runs of a section in one multi-draw. A mesh that gives way, or that was built and never shown, frees its space on the
  render thread (1.21.1 has no close queue for meshes).
- A streaming ring for immediate draws (creatures, items, particles, screens), in place of a `glBufferData` per draw:
  persistently mapped, coherent, a fence per frame. Measured in the same session, on against off: +1.9% on Speed,
  +4.3% on Pretty. 1.21.1's orphaning `glBufferData` stalls less than 1.21.11's sub-data writes, so the gain is smaller.
- No fence in the middle of the frame: the clouds made one every frame to know when a buffer could be written again,
  and creating it made the driver send off all the work so far (37% of the render thread's native time on Pretty). A
  buffer now remembers the frame it was drawn in, and one fence per frame, made after the frame, tells when the card is
  past it.
- Buffer writes no longer ask the driver which buffer was bound before (`glGetIntegerv`), which made it stop and answer.
- The cache of chunk copies that 1.21.1 makes every frame to build sections from is kept and emptied instead (small).

On this card, at these settings, about a third of the render thread's time is now spent waiting on the card in
`glfwSwapBuffers`, so the rest of the gain has to come from the card's side.

Visuals: each optimization was checked frame against frame in the same scene (mobs, an item, shadows), from a fresh copy
of the world each time. The only differences are the ones that move with time: grass and leaves in the wind, drifting
clouds, a spinning item. They are smaller than between two runs of the same build.

## 1.20.1 (Fabric jar; Forge shares the same code)

Same method and spot, in a world made with the same seed as the other test worlds (`7076202507820610409`). 1.20.1 has
no AFK frame cap, so nothing had to be turned off.

| Preset   | 1.20.1 + port | vs vanilla 1.20.1 |
|----------|------:|------:|
| Vanilla  | 270.8 | —          |
| Speed    | 447.8 | **+65.4%** |
| Balanced | 433.4 | **+60.1%** |
| Pretty   | 376.1 | **+38.9%** |
| Cinema   | 261.3 | −3.5%      |

The three runs, in frames per second: vanilla 267.1, 278.4, 266.9; Speed 436.9, 461.2, 445.4; Balanced 438.8, 429.2,
432.4; Pretty 366.4, 384.1, 377.9; Cinema 265.9, 259.8, 258.2.

1.20.1 gets the same work as 1.21.1: the shared terrain buffers, the streaming ring for immediate draws, one fence per
frame and no driver queries in buffer writes. 1.20.1 draws the land a layer at a time from a buffer per section, as
1.21.1 does, so the gain is of the same kind, and a little larger because vanilla 1.20.1 has less in each frame to
begin with.

Creature poses kept between frames: 1.20.1 puts the view's turn into the pose of each creature, where 1.21 keeps it in
the model view. A kept pose is stored without the turn and given the turn of the frame it is drawn in, so turning the
camera or switching to third person (F5) never shows a creature in last frame's place.

## 1.21.11 visuals

Visuals: compared side by side with the original 26.2 in the same world and spot. With Honeydusk off they are identical
(≤1/255). Pretty differs by about 2/255 on average, frame against frame. Balanced at night, Speed at noon, Cinema, cloud
shadows and the Nether match. The remaining differences are random by nature: rain, lightning, End flashes, the
first-person hand skin.
