s/net\.minecraft\.client\.renderer\.chunk\.SectionRenderDispatcher\.RenderSection/net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk/g
s/net\.minecraft\.client\.renderer\.chunk\.SectionRenderDispatcher\.CompiledSection/net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk/g
s/net\/minecraft\/client\/renderer\/chunk\/SectionRenderDispatcher\$RenderSection\$RebuildTask/net\/minecraft\/client\/renderer\/chunk\/ChunkRenderDispatcher$RenderChunk$RebuildTask/g
s/net\/minecraft\/client\/renderer\/chunk\/SectionRenderDispatcher\$RenderSection/net\/minecraft\/client\/renderer\/chunk\/ChunkRenderDispatcher$RenderChunk/g
s/net\/minecraft\/client\/renderer\/chunk\/SectionRenderDispatcher\$CompiledSection/net\/minecraft\/client\/renderer\/chunk\/ChunkRenderDispatcher$CompiledChunk/g
s/net\/minecraft\/client\/renderer\/chunk\/SectionRenderDispatcher/net\/minecraft\/client\/renderer\/chunk\/ChunkRenderDispatcher/g
s/SectionRenderDispatcher\$RenderSection\$RebuildTask/ChunkRenderDispatcher$RenderChunk$RebuildTask/g
s/SectionRenderDispatcher\$RenderSection\$ResortTransparencyTask/ChunkRenderDispatcher$RenderChunk$ResortTransparencyTask/g
s/SectionRenderDispatcher\.RenderSection/ChunkRenderDispatcher.RenderChunk/g
s/SectionRenderDispatcher\.CompiledSection/ChunkRenderDispatcher.CompiledChunk/g
s/SectionRenderDispatcher/ChunkRenderDispatcher/g
s/\bRenderSection\b/RenderChunk/g
s/\bCompiledSection\b/CompiledChunk/g
s/\.getCompiled()/.getCompiledChunk()/g
s/getCompiled()L/getCompiledChunk()L/g
s/MeshData\.SortState/BufferBuilder.SortState/g
s/ResourceLocation\.fromNamespaceAndPath(/new ResourceLocation(/g
s/ResourceLocation\.withDefaultNamespace(/new ResourceLocation(/g
s/ResourceLocation\.parse(/new ResourceLocation(/g
s/getRenderSectionAt/getRenderChunkAt/g
s/net\.minecraft\.client\.renderer\.chunk\.SectionCompiler\.Results/net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults/g
s/SectionCompiler\.Results/ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults/g
s/net\.minecraft\.client\.renderer\.SectionBufferBuilderPack/net.minecraft.client.renderer.ChunkBufferBuilderPack/g
s/\bSectionBufferBuilderPack\b/ChunkBufferBuilderPack/g
s/net\.minecraft\.world\.level\.chunk\.status\.ChunkStatus/net.minecraft.world.level.chunk.ChunkStatus/g
s/net\.minecraft\.client\.gui\.screens\.options\./net.minecraft.client.gui.screens./g
