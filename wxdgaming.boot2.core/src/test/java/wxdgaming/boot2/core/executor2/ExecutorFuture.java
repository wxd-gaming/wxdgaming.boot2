package wxdgaming.boot2.core.executor2;

import java.util.concurrent.CompletableFuture;

/**
 * 执行回调,投递
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-21 19:31
 **/
public abstract class ExecutorFuture<T> extends CompletableFuture<T> implements Runnable {

    private final ExecutorContext executorContext;

    public ExecutorFuture() {
        this.executorContext = ExecutorContext.context();
    }

    @Override public boolean complete(T value) {
        if (this.isCancelled()) return false;
        if (this.isDone()) return false;
        if (this.isCompletedExceptionally()) return false;
        executorContext.execute(() -> super.complete(value));
        return true;
    }

    @Override public boolean completeExceptionally(Throwable ex) {
        if (this.isCancelled()) return false;
        if (this.isDone()) return false;
        if (this.isCompletedExceptionally()) return false;
        executorContext.execute(() -> super.completeExceptionally(ex));
        return true;
    }

}
