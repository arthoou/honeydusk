package honeydusk.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

// What a creature's renderer hands in, taken by Honeydusk instead of being drawn: everything is dropped unless a subclass
// keeps it. A class of its own, not a proxy that answers by method name: the game's own jar does not keep those names.
public abstract class Shapes implements SubmitNodeCollector {
    @Override public OrderedSubmitNodeCollector order(int order) { return this; }

    @Override public void submitShadow(PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) {}

    @Override public void submitNameTag(PoseStack pose, Vec3 at, int offset, Component name, boolean seen, int light, double distance, CameraRenderState camera) {}

    @Override public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color, int background, int outline) {}

    @Override public void submitFlame(PoseStack pose, EntityRenderState state, Quaternionf turn) {}

    @Override public void submitLeash(PoseStack pose, EntityRenderState.LeashState leash) {}

    @Override
    public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int color, TextureAtlasSprite sprite, int outline,
                                ModelFeatureRenderer.CrumblingOverlay breaking) {}

    @Override
    public void submitModelPart(ModelPart part, PoseStack pose, RenderType type, int light, int overlay, TextureAtlasSprite sprite, boolean sheen, boolean foil, int color,
                                ModelFeatureRenderer.CrumblingOverlay breaking, int outline) {}

    @Override public void submitBlock(PoseStack pose, BlockState state, int light, int overlay, int outline) {}

    @Override public void submitMovingBlock(PoseStack pose, MovingBlockRenderState state) {}

    @Override public void submitBlockModel(PoseStack pose, RenderType type, BlockStateModel model, float red, float green, float blue, int light, int overlay, int outline) {}

    @Override
    public void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, List<BakedQuad> quads, RenderType type,
                           ItemStackRenderState.FoilType foil) {}

    @Override public void submitCustomGeometry(PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry) {}

    @Override public void submitParticleGroup(SubmitNodeCollector.ParticleGroupRenderer group) {}
}
