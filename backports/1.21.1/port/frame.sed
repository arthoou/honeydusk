s/\(Minecraft\.getInstance()\|game\)\.gameRenderer\.getGameRenderState()/honeydusk.compat.GameRenderState.get()/g
s/\bcamera\.fogData\.color\b/honeydusk.compat.GameRenderState.color(camera.fogData)/g
s/\bfog\.color\b/honeydusk.compat.GameRenderState.color(fog)/g
s/RenderSystem\.getDevice()\.isZZeroToOne()/false/g
