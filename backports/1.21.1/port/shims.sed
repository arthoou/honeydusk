s/import net\.minecraft\.util\.LightCoordsUtil;/import honeydusk.compat.LightCoordsUtil;/
s/net\.minecraft\.client\.renderer\.LevelRenderer\.getLightCoords(/honeydusk.compat.LightCoordsUtil.getLightCoords(/g
s/\bnet\.minecraft\.util\.LightCoordsUtil\b/honeydusk.compat.LightCoordsUtil/g
s/\bChunkPos\.pack(/ChunkPos.asLong(/g
s/chunkPosition()\.x()/chunkPosition().x/g
s/chunkPosition()\.z()/chunkPosition().z/g
s/getPos()\.x()/getPos().x/g
s/getPos()\.z()/getPos().z/g
s/\.sendSystemMessage(\(.*\));$/.displayClientMessage(\1, false);/
s/\bminecraft\.resizeGui()/minecraft.resizeDisplay()/g
s/\bgame\.resizeGui()/game.resizeDisplay()/g
s/gameRenderer\.lightmap()/gameRenderer.lightTexture().getTextureView()/g
s/\bFramerateLimiter\.limitDisplayFPS(/com.mojang.blaze3d.systems.RenderSystem.limitDisplayFPS(/g
s/^import net\.minecraft\.client\.FramerateLimiter;$//
s/\bimport net\.minecraft\.world\.level\.BlockAndLightGetter;/import net.minecraft.world.level.BlockAndTintGetter;/
s/\bBlockAndLightGetter\b/BlockAndTintGetter/g
s/\.addGuiElement(/.submitGuiElement(/g
s/\.pickParticleMaterial(\([^)]*\))/.pickParticleIcon(\1)/g
s/getModelManager()\.getBlockStateModelSet()\.getParticleMaterial(state)\.sprite()/getModelManager().getBlockModelShaper().getParticleIcon(state)/g
s/import net\.minecraft\.client\.renderer\.block\.dispatch\.BlockStateModelPart;/import net.minecraft.client.renderer.block.model.BlockModelPart;/
s/\bBlockStateModelPart\b/BlockModelPart/g
s/\.materialInfo()\.lightEmission()/.lightEmission()/g
