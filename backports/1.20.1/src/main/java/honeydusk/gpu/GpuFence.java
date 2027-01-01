package honeydusk.gpu;

public interface GpuFence extends AutoCloseable {
    @Override void close();

    // true once the card has passed the point the fence was set at; waits at most this many nanoseconds
    boolean awaitCompletion(long nanoseconds);
}
