package wxdgaming.boot2.core.executor2;

import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.core.executor.StackUtils;

import java.util.ArrayDeque;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 队列驱动
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 13:55
 **/
@Slf4j
@Accessors(chain = true)
public class ExecutorQueue implements Executor, Runnable {

    private final String name;
    private final Executor parentExecutor;
    private final ReentrantLock reentrantLock = new ReentrantLock();
    private final ArrayDeque<Runnable> queue = new ArrayDeque<>(128);
    private boolean processing = false;
    /** 队列获得cpu之后批量执行的数量， */
    @Setter private int batchSize = 1;
    @Setter private int maxQueueSize = 5000;
    @Setter private int printQueueSize = 500;

    public ExecutorQueue(String name, Executor parentExecutor) {
        this.name = name;
        this.parentExecutor = parentExecutor;
    }

    public ExecutorQueue(String name, Executor parentExecutor, int maxQueueSize, int printQueueSize) {
        this.name = name;
        this.parentExecutor = parentExecutor;
        this.maxQueueSize = maxQueueSize;
        this.printQueueSize = printQueueSize;
    }

    @Override
    public void execute(Runnable command) {
        reentrantLock.lock();
        try {
            int size = queue.size();
            if (size > printQueueSize) {
                log.info("队列长度[{}]>[{}], {}, stack:{}", size, printQueueSize, command, StackUtils.stack());
            }

            if (size >= maxQueueSize) {
                throw new IllegalArgumentException("超过最大队列");
            }

            queue.offer(command);
            if (!processing) {
                processing = true;
                tryProcess();
            }
        } finally {
            reentrantLock.unlock();
        }
    }

    private void tryProcess() {
        try {
            parentExecutor.execute(this);
        } catch (Exception e) {
            processing = false;
            log.error("驱动器 {} 调度异常", name, e);
        }
    }

    @Override
    public void run() {
        for (int i = 0; i < batchSize; i++) {
            Runnable task;
            reentrantLock.lock();
            try {
                task = queue.poll();
            } finally {
                reentrantLock.unlock();
            }
            try {
                if (task != null) {
                    ExecutorContext.setExecutor(this);
                    task.run();
                }
            } catch (Throwable t) {
                log.error("驱动器 {} 执行任务 {} 异常", name, task, t);
            } finally {
                ExecutorContext.clean();
                reentrantLock.lock();
                try {
                    if (!queue.isEmpty()) {
                        processing = true;
                        tryProcess();
                    } else {
                        processing = false;
                    }
                } finally {
                    reentrantLock.unlock();
                }
            }
        }
    }

    public int size() {
        return queue.size();
    }

    @Override public String toString() {
        return "QueueDriver{" + parentExecutor + ", name='" + name + '\'' + '}';
    }
}
