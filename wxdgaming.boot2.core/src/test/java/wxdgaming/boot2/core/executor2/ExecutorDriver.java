package wxdgaming.boot2.core.executor2;

import lombok.Getter;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 驱动器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 14:22
 **/
@Getter
public class ExecutorDriver implements Executor {

    private final ExecutorService executorService;
    private final String name;
    private final int threadSize;
    private final int queueSize;

    public ExecutorDriver(String name, int threadSize, int queueSize) {
        this.name = name;
        this.threadSize = threadSize;
        this.queueSize = queueSize;
        executorService = new ThreadPoolExecutor(
                threadSize, threadSize,
                0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueSize),
                new DefaultThreadFactory(name));
    }

    @Override public void execute(Runnable command) {
        /*包装一次避免传入的执行没有捕获异常，异常被吞没*/
        if (!(command instanceof ExecutorWrapper)) {
            command = new ExecutorWrapper(this, command);
        }
        executorService.execute(command);
    }

    private static class DefaultThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;


        DefaultThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, namePrefix + threadNumber.getAndIncrement());
            if (t.isDaemon())
                t.setDaemon(false);
            if (t.getPriority() != Thread.NORM_PRIORITY)
                t.setPriority(Thread.NORM_PRIORITY);
            return t;
        }
    }

    @Override public String toString() {
        return "ExecutorDriver{" +
                "name='" + name + '\'' +
                ", threadSize=" + threadSize +
                ", queueSize=" + queueSize +
                '}';
    }
}
