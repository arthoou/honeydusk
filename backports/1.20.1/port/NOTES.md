# 1.20.1 port notes

Started 2027-01-01 from the finished 1.21.1 port (copied `1.21.1/` without build/run/neoforge).
The ChatGPT partial attempt is kept in `../1.20.1-chatgpt/` (not used).

Game sources for lookup (scratchpad, may vanish): `mc120/` (1.20.1) and `mc121/` (1.21.1) under the session scratchpad.
Regenerate with `./gradlew genSources` in `1.20.1/` or `1.21.1/` and unzip the `-sources.jar` from `.gradle/loom-cache`.

Build: Fabric Loom, Mojang mappings, release 17.
Forge 1.20.1 later: runtime uses SRG names, so mixins need a refmap (ForgeGradle 6 + MixinGradle, or Architectury Loom).

## Name map 1.21.1 -> 1.20.1

| 1.21.1 | 1.20.1 |
|---|---|
| SectionRenderDispatcher | ChunkRenderDispatcher |
| SectionRenderDispatcher.RenderSection | ChunkRenderDispatcher.RenderChunk (inner, non-static) |
| SectionRenderDispatcher.CompiledSection | ChunkRenderDispatcher.CompiledChunk |
| RenderSection.getCompiled() | RenderChunk.getCompiledChunk() |
| RenderSection$RebuildTask | ChunkRenderDispatcher$RenderChunk$RebuildTask |
| SectionCompiler.compile | RebuildTask.compile (private, inline) |
| SectionCompiler.Results | RebuildTask$CompileResults (renderedLayers: Map<RenderType, RenderedBuffer>) |
| MeshData | BufferBuilder.RenderedBuffer |
| MeshData.SortState | BufferBuilder.SortState |
| uploadSectionLayer(MeshData, VertexBuffer) | uploadChunkLayer(RenderedBuffer, VertexBuffer) |
| SectionBufferBuilderPack | ChunkBufferBuilderPack |
| SectionOcclusionGraph (update/runUpdates/addSectionsInFrustum) | LevelRenderer.setupRender / updateRenderChunks / applyFrustum |
| SectionOcclusionGraph$SectionToNodeMap.put | LevelRenderer$RenderInfoMap.put |
| LevelRenderer.visibleSections (RenderSection) | LevelRenderer.renderChunksInFrustum (RenderChunkInfo, .chunk) |
| ViewArea.sections / getRenderSectionAt | ViewArea.chunks / getRenderChunkAt |
| renderSectionLayer(RenderType,x,y,z,Matrix4f,Matrix4f) | renderChunkLayer(RenderType, PoseStack, x,y,z, Matrix4f proj) |
| VertexConsumer addVertex/setColor/setUv...(any order) | vertex().color().uv()...endVertex() in FORMAT ORDER |
| Tesselator.begin(..) -> build() MeshData | getBuilder().begin(..) -> end() RenderedBuffer |
| ResourceLocation.fromNamespaceAndPath/withDefaultNamespace/parse | new ResourceLocation(..) |
| DeltaTracker | float partialTick |
| DataComponents | ItemStack NBT |
| RenderSystem.getModelViewStack() Matrix4fStack | PoseStack (Honeydusk pushes the view itself where it reads it) |
| view in the model-view stack from "entities" on | view in the PoseStack handed to renderLevel/renderSky/renderChunkLayer |
| RenderSection.setCompiled (may refuse) | compiled.set inside the rebuild's handle() callback; CompileOrderMixin wraps it (compat/CompiledKeep) |
| visibleSections | compat/Visible.SECTIONS, a plain copy remade at applyFrustum |
| PlayerSkin | compat/PlayerSkin (texture + arm model) |
| DataComponents FOOD/MAP_ID/CONTAINER | compat/Food, MapItem.getMapId, BlockItem.getBlockEntityData |
| GUI sprite atlas (blitSprite) | compat/Gui cuts the four sprites from icons.png / generic_54.png |
| tickRateManager, getTimer | compat/Ticks (always 20 TPS, getFrameTime) |
| VertexConsumer (1.21 style) implemented | compat/VertexSink bridges the 1.20.1 interface |
| Math.clamp / List.reversed / getFirst (Java 21) | Mth.clamp / Lists.reverse / get(0) |

Tools: scratchpad tools/checkinject.py and checkredirect.py compare handler parameters and INVOKE targets with the 1.20.1 jar via javap.

## Progress

- [x] compiles (Java 21 syntax)
- [x] compiles (Java 17)
- [ ] mixins all apply (audit)
- [ ] shaders compile
- [ ] terrain renderer draws
- [ ] visuals compared against 1.21.1
- [ ] FPS measured
- [ ] Forge build

## Traps found in game (1.20.1, also true for 1.19.x / 1.18.x BufferBuilder)

- `RenderedBuffer.indexBuffer()` is never null: draws on the shared sequential indices get an empty slice. Decide by
  `drawState().sequentialIndex()` (as vanilla `VertexBuffer.uploadIndexBuffer` does). Checking `!= null` sent every
  immediate draw (HUD included) to the index ring with zero bytes: HUD missing or drawn in the world, black spikes.
  Fixed in StreamUploadMixin, Land.upload and Mesh.indexBuffer.
- `BufferBuilder.discard()` does not clear `building`; only `end()` (private `reset()`) does. A builder begun and left
  unfinished crashes the next `begin` ("Already building!"). 1.21 makes a new builder per build, so the code drops
  unfinished ones freely (NightSky with no star out yet). Builder/ByteBufferBuilder call `reset()` through
  BufferBuilderAccess.
- `GameRenderer.getFov` returns double (PhotoFovMixin).
- The world maker must wait for the loading overlay to go (`getOverlay() == null`), or the world opens before the
  shaders and entity renderers are loaded.
- Harness: `-Pcommands` takes `wait <s>`, `shot <name>` and `player <dx> <dy> <dz>` steps (tools in the scratchpad:
  shots.sh, scene.sh, diff.py, look.py).
