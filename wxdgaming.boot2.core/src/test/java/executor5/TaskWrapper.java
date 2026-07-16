package executor5;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.core.executor.StackUtils;
import wxdgaming.boot2.core.runtime.RunTimeCost;

import java.util.concurrent.Executor;

/**
 * 任务包装器，支持堆栈记录、耗时统计和监控
 */
@Slf4j
@Getter
public class TaskWrapper implements Runnable {

    private final Runnable task;
    private final String stack;
    private final long createTime;
    private long startTime;
    private Executor executor;

    public TaskWrapper(Runnable task) {
        this(null, task);
    }

    public TaskWrapper(Executor executor, Runnable task) {
        this.executor = executor;
        this.task = task;
        /* 记录创建时的堆栈，跳过 Thread.getStackTrace, StackUtils.stack0, StackUtils.stack 和当前构造函数 */
        this.stack = StackUtils.stack(1, 1);
        this.createTime = System.currentTimeMillis();
    }

    public void setExecutor(Executor executor) {
        this.executor = executor;
    }

    @Override
    public void run() {
        this.startTime = System.currentTimeMillis();
        long startNano = System.nanoTime();
        TaskExecutorService.recordTask(Thread.currentThread(), this);
        try {
            task.run();
        } catch (Throwable t) {
            log.error("任务执行异常: {}", this, t);
        } finally {
            TaskExecutorService.removeTask(Thread.currentThread());
            long costMs = RunTimeCost.costMs(startNano);
            if (costMs > 30) {
                log.warn("任务执行耗时过长: {} ms, 任务内容: {}", costMs, this);
            }
        }
    }

    @Override
    public String toString() {
        return "TaskWrapper{" +
                "stack='" + stack + '\'' +
                ", task=" + task +
                '}';
    }
}
