package executor5;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 驱动器，负责特定队列任务的串行执行
 */
@Slf4j
public class ExecutorDriver implements Executor, Runnable {

    private final String name;
    private final Executor parentExecutor;
    private final ConcurrentLinkedQueue<Runnable> queue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean processing = new AtomicBoolean(false);

    public ExecutorDriver(String name, Executor parentExecutor) {
        this.name = name;
        this.parentExecutor = parentExecutor;
    }

    @Override
    public void execute(Runnable command) {
        queue.offer(command);
        tryProcess();
    }

    private void tryProcess() {
        if (processing.compareAndSet(false, true)) {
            try {
                parentExecutor.execute(this);
            } catch (Exception e) {
                processing.set(false);
                log.error("驱动器 {} 调度异常", name, e);
            }
        }
    }

    @Override
    public void run() {
        Runnable task = queue.poll();
        if (task != null) {
            try {
                task.run();
            } catch (Throwable t) {
                log.error("驱动器 {} 执行任务异常", name, t);
            } finally {
                processing.set(false);
                if (!queue.isEmpty()) {
                    tryProcess();
                }
            }
        } else {
            processing.set(false);
        }
    }

    @Override
    public String toString() {
        return "ExecutorDriver{" +
                "name='" + name + '\'' +
                '}';
    }
}
