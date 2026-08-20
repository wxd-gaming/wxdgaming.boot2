package wxdgaming.boot2.core.executor2;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 驱动执行器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 15:21
 **/
public class ExecutorQueueDriver {

    private final ExecutorDriver executorDriver;
    private final ConcurrentHashMap<String, ExecutorQueue> queues = new ConcurrentHashMap<>();

    public ExecutorQueueDriver(String name, int threadSize, int queueSize) {
        executorDriver = new ExecutorDriver(name, threadSize, queueSize);
    }

    public void execute(String name, Runnable command) {
        ExecutorQueue executorQueue = queues.computeIfAbsent(
                name,
                k -> new ExecutorQueue(name, executorDriver).setMaxQueueSize(executorDriver.getQueueSize())
        );
        executorQueue.execute(command);
    }

}
