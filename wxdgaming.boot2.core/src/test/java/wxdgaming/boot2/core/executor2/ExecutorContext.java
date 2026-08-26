package wxdgaming.boot2.core.executor2;

import lombok.Getter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * 当前执行器上下文
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 14:15
 **/
@Getter
public class ExecutorContext {

    protected static final ConcurrentHashMap<Thread, Executor> EXECUTOR_CONCURRENT_HASH_MAP = new ConcurrentHashMap<>();

    public static ExecutorContext context() {
        Thread currentThread = Thread.currentThread();
        Executor executor = EXECUTOR_CONCURRENT_HASH_MAP.get(currentThread);
        return new ExecutorContext(executor, currentThread);
    }

    protected static Executor getExecutor() {
        return EXECUTOR_CONCURRENT_HASH_MAP.get(Thread.currentThread());
    }

    protected static void setExecutor(Executor executor) {
        EXECUTOR_CONCURRENT_HASH_MAP.put(Thread.currentThread(), executor);
    }

    protected static void clean() {
        EXECUTOR_CONCURRENT_HASH_MAP.remove(Thread.currentThread());
    }

    private final Executor executor;
    private final Thread thread;

    public ExecutorContext(Executor executor, Thread thread) {
        this.executor = executor;
        this.thread = thread;
    }

    public void execute(Runnable runnable) {
        executor.execute(runnable);
    }

    public String queueName() {
        if (executor instanceof ExecutorQueue queue) {
            return queue.toString();
        }
        return null;
    }

    @Override public String toString() {
        return "ExecutorContext{" + executor + ", " + thread + '}';
    }
}
