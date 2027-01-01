s/\b\(LAYERS\[slot\]\|layer\)\.translucent()/honeydusk.compat.Land.translucent(\1)/g
s/\blayer\.vertexFormat()/honeydusk.compat.Land.format(layer)/g
s/\bSectionMesh\.SectionDraw\b/honeydusk.compat.SectionDraw/g
s/\bmesh\.getSectionDraw(layer)/honeydusk.compat.Land.draw(mesh, layer)/g
s/\bdispatcher\.getRenderSectionSlice(mesh, layer)/honeydusk.compat.Land.slice(mesh, layer)/g
s/\bdispatcher\.lock();/honeydusk.compat.Land.lock(dispatcher);/g
s/\bdispatcher\.unlock();/honeydusk.compat.Land.unlock(dispatcher);/g
s/\bdispatcher\.uploadGlobalGeomBuffersToGPU();/honeydusk.compat.Land.upload(dispatcher);/g
