package honeydusk.compat.state;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

// where the camera of the frame stands and how it is turned, as 1.21.9 and later keep it
public class CameraRenderState {
    public BlockPos blockPos = BlockPos.ZERO;
    public Vec3 pos = Vec3.ZERO;
    public boolean initialized;
    public Vec3 entityPos = Vec3.ZERO;
    public Quaternionf orientation = new Quaternionf();
}
