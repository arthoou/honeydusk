package honeydusk.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.joml.Vector3f;

// A buffer that takes a whole face with its corners, the way VertexConsumer.putBakedQuad does from 26.1 on.
public interface QuadSink {
    void honeydusk$putBakedQuad(PoseStack.Pose pose, BakedQuad quad, QuadInstance instance);

    static void put(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, QuadInstance instance) {
        if (consumer instanceof QuadSink sink) sink.honeydusk$putBakedQuad(pose, quad, instance);
        else plain(consumer, pose, quad, instance);
    }

    // the way of the game, vertex by vertex
    static void plain(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, QuadInstance instance) {
        var normal = honeydusk.compat.Poses.transformNormal(pose, honeydusk.compat.Quads.unit(quad), new Vector3f());
        var matrix = pose.pose();
        int emission = honeydusk.compat.Quads.emission(quad);
        var place = new Vector3f();
        for (int vertex = 0; vertex < 4; vertex++) {
            matrix.transformPosition(honeydusk.compat.Quads.position(quad, vertex), place);
            long uv = honeydusk.compat.Quads.packedUV(quad, vertex);
            VertexSink.add(consumer, place.x(), place.y(), place.z(), instance.getColor(vertex), honeydusk.compat.Quads.unpackU(uv), honeydusk.compat.Quads.unpackV(uv), instance.overlayCoords(),
                    instance.getLightCoordsWithEmission(vertex, emission), normal.x(), normal.y(), normal.z());
        }
    }
}
