package honeydusk.gpu;

import org.lwjgl.opengl.GL32;

final class GlFence implements GpuFence {
    private long handle = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);

    @Override
    public boolean awaitCompletion(long nanoseconds) {
        if (handle == 0L) return true;
        int result = GL32.glClientWaitSync(handle, GL32.GL_SYNC_FLUSH_COMMANDS_BIT, nanoseconds);
        if (result == GL32.GL_TIMEOUT_EXPIRED) return false;
        if (result == GL32.GL_WAIT_FAILED) throw new IllegalStateException("waiting on a fence failed");
        close();
        return true;
    }

    @Override
    public void close() {
        if (handle != 0L) GL32.glDeleteSync(handle);
        handle = 0L;
    }
}
