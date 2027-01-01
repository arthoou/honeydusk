package honeydusk.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

// 1.20.5 and later turn a normal with PoseStack.Pose.transformNormal; 1.20.1's own models and quads turn it by the normal
// matrix alone, as this does
public final class Poses {
    private Poses() {}

    public static Vector3f transformNormal(PoseStack.Pose pose, Vector3fc normal, Vector3f into) { return pose.normal().transform(normal, into); }

    public static Vector3f transformNormal(PoseStack.Pose pose, float x, float y, float z, Vector3f into) { return pose.normal().transform(x, y, z, into); }
}
