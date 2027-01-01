package honeydusk.compat;

import honeydusk.render.LandPace;
import net.minecraft.network.protocol.Packet;

// 1.21.1 hands a packet to the render thread as a plain task, which keeps the packet it reads
public record WaitingTask(Runnable task, Packet<?> packet) implements Runnable, LandPace.Waiting {
    @Override public void run() { task.run(); }

    @Override public Packet<?> honeydusk$packet() { return packet; }
}
