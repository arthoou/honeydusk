s/\bGuiGraphicsExtractor\b/GuiGraphics/g
s/\bPlayerFaceExtractor\.extractRenderState(/PlayerFaceRenderer.draw(/g
s/\bPlayerFaceExtractor\b/PlayerFaceRenderer/g
s/public void extractRenderState(GuiGraphics /public void render(GuiGraphics /
s/super\.extractRenderState(graphics/super.render(graphics/
s/public void extractBackground(GuiGraphics /public void renderBackground(GuiGraphics /
s/super\.extractBackground(graphics/super.renderBackground(graphics/
s/public void extractImage(Font /public void renderImage(Font /
s/public void extractText(GuiGraphics /public void renderText(GuiGraphics /
s/void extractWidgetRenderState(GuiGraphics /void renderWidget(GuiGraphics /
s/void extractContents(GuiGraphics /void renderContents(GuiGraphics /
s/\(graphics\|guiGraphics\)\.text(/\1.drawString(/g
s/\(graphics\|guiGraphics\)\.centeredText(/\1.drawCenteredString(/g
s/\(graphics\|guiGraphics\)\.textWithWordWrap(/\1.drawWordWrap(/g
s/\(graphics\|guiGraphics\)\.textWithBackdrop(/\1.drawStringWithBackdrop(/g
s/\(graphics\|guiGraphics\)\.horizontalLine(/\1.hLine(/g
s/\(graphics\|guiGraphics\)\.verticalLine(/\1.vLine(/g
s/\(graphics\|guiGraphics\)\.item(/\1.renderItem(/g
s/\(graphics\|guiGraphics\)\.fakeItem(/\1.renderFakeItem(/g
s/\(graphics\|guiGraphics\)\.itemDecorations(/\1.renderItemDecorations(/g
s/\(graphics\|guiGraphics\)\.outline(/\1.renderOutline(/g
s/\(graphics\|guiGraphics\)\.tooltip(/\1.renderTooltip(/g
s/\(graphics\|guiGraphics\)\.skin(/\1.submitSkinRenderState(/g
s/\(graphics\|guiGraphics\)\.map(/\1.submitMapRenderState(/g
s/\(graphics\|guiGraphics\)\.entity(/\1.submitEntityRenderState(/g
