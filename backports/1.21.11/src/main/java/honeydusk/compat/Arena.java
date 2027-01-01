package honeydusk.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Big shared buffers for the meshes of one layer of the land, as the game has them from 26.1 on: a mesh takes a stretch of a heap
// and keeps it until it is dropped. A full heap is never grown, another is made beside it, so the stretches handed out stay put.
public final class Arena<K> {
    // an emptied heap waits this long for the land that comes next before it is given back
    private static final long KEPT_NANOS = 30_000_000_000L;

    public record Allocation(GpuBuffer buffer, long offset, long size) {}

    private static final class Heap {
        final GpuBuffer buffer;
        // free stretches by where they begin
        final TreeMap<Long, Long> free = new TreeMap<>();
        long used;
        long emptySince;

        Heap(GpuBuffer buffer) {
            this.buffer = buffer;
            free.put(0L, buffer.size());
        }

        long take(long size, long align) {
            for (var stretch : free.entrySet()) {
                long start = stretch.getKey(), length = stretch.getValue();
                long at = (start + align - 1) / align * align, end = at + size;
                if (end > start + length) continue;
                free.remove(start);
                if (at > start) free.put(start, at - start);
                if (end < start + length) free.put(end, start + length - end);
                used += size;
                emptySince = 0L;
                return at;
            }
            return -1L;
        }

        void give(long at, long size) {
            long start = at, end = at + size;
            var before = free.floorEntry(at);
            if (before != null && before.getKey() + before.getValue() == at) {
                start = before.getKey();
                free.remove(before.getKey());
            }
            var after = free.get(end);
            if (after != null) {
                free.remove(end);
                end += after;
            }
            free.put(start, end - start);
            used -= size;
            if (used == 0L) emptySince = System.nanoTime();
        }
    }

    private final String name;
    private final int usage;
    private final List<Heap> heaps = new ArrayList<>();
    private final Map<K, Allocation> taken = new IdentityHashMap<>();
    private final Map<K, Heap> takenFrom = new IdentityHashMap<>();
    private final long step;

    public Arena(String name, int usage, long step) {
        this.name = name;
        this.step = step;
        this.usage = usage | GpuBuffer.USAGE_COPY_DST;
    }

    public Allocation get(K key) { return taken.get(key); }

    // writes the data for this key, in its old stretch when it still fits there
    public Allocation put(K key, ByteBuffer data, long align) {
        long size = data.remaining();
        var old = taken.get(key);
        if (old != null && old.size() == size) {
            write(old, data);
            return old;
        }
        remove(key);
        if (size == 0) return null;
        Heap into = null;
        long at = -1L;
        for (var heap : heaps) {
            at = heap.take(size, align);
            if (at >= 0) {
                into = heap;
                break;
            }
        }
        if (into == null) {
            long whole = Math.max(step, size * 2L);
            var buffer = RenderSystem.getDevice().createBuffer(() -> name + " " + heaps.size(), usage, whole);
            into = new Heap(buffer);
            heaps.add(into);
            at = into.take(size, align);
        }
        var made = new Allocation(into.buffer, at, size);
        taken.put(key, made);
        takenFrom.put(key, into);
        write(made, data);
        return made;
    }

    private static void write(Allocation allocation, ByteBuffer data) {
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(allocation.buffer().slice(allocation.offset(), allocation.size()), data);
    }

    public void remove(K key) {
        var old = taken.remove(key);
        if (old == null) return;
        takenFrom.remove(key).give(old.offset(), old.size());
    }

    // gives back heaps that have stood empty for a while, keeping at least one
    public void tidy() {
        long now = System.nanoTime();
        for (int each = heaps.size() - 1; each >= 0 && heaps.size() > 1; each--) {
            var heap = heaps.get(each);
            if (heap.used == 0L && heap.emptySince != 0L && now - heap.emptySince > KEPT_NANOS) {
                heap.buffer.close();
                heaps.remove(each);
            }
        }
    }

    public void close() {
        for (var heap : heaps) heap.buffer.close();
        heaps.clear();
        taken.clear();
        takenFrom.clear();
    }
}
