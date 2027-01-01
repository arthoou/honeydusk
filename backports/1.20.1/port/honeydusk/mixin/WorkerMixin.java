package honeydusk.mixin;

import honeydusk.Workers;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import org.spongepowered.asm.mixin.Mixin;

// the game's workers stand back from the render thread; 1.21.1's worker has no start of its own to hook, so it is given one
@Mixin(targets = "net.minecraft.Util$2")
abstract class WorkerMixin extends ForkJoinWorkerThread {
    protected WorkerMixin(ForkJoinPool pool) { super(pool); }

    @Override
    protected void onStart() {
        super.onStart();
        Workers.stepBack();
    }
}
