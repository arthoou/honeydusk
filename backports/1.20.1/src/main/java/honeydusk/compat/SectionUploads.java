package honeydusk.compat;

import java.util.concurrent.CompletableFuture;

public interface SectionUploads {
    // runs the upload on the render thread with the game's own, or what is left to do in its place once the dispatcher is closed
    CompletableFuture<Void> honeydusk$later(Runnable upload, Runnable instead);
}
