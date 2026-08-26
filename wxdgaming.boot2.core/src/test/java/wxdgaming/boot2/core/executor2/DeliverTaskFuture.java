package wxdgaming.boot2.core.executor2;

import java.util.concurrent.Executor;

/**
 * 投递任务
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-26 10:15
 **/
public class DeliverTaskFuture extends ExecutorFuture<Void> {

    private final Runnable proxyRunnable;

    public DeliverTaskFuture(Runnable proxyRunnable, Executor executor) {
        this.proxyRunnable = proxyRunnable;
        executor.execute(this);
    }

    @Override public void run() {
        try {
            proxyRunnable.run();
            this.complete(null);
        } catch (Throwable throwable) {
            this.completeExceptionally(throwable);
        }
    }

}
