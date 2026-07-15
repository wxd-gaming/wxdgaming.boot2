package executor4;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;

import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * 简单的定时器调度器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-07-15 19:10
 **/
@Slf4j
public class SimpleScheduler {

    private final SchedulerDelayQueue delayQueue = new SchedulerDelayQueue();
    private final Executor defaultExecutor;
    private final Thread thread;
    private volatile boolean running = true;

    public SimpleScheduler() {
        this(null, "SimpleScheduler");
    }

    public SimpleScheduler(Executor defaultExecutor) {
        this(defaultExecutor, "SimpleScheduler");
    }

    public SimpleScheduler(Executor defaultExecutor, String name) {
        this.defaultExecutor = defaultExecutor;
        this.thread = new Thread(this::run, name);
        this.thread.start();
    }

    private void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                Task task = delayQueue.takeTask();
                if (task != null) {
                    Executor taskExecutor = task.executor != null ? task.executor : defaultExecutor;
                    if (taskExecutor != null) {
                        taskExecutor.execute(task.runnable);
                    } else {
                        log.error("未找到可执行的 Executor, task: {}", task.runnable);
                    }
                }
            } catch (InterruptedException e) {
                break;
            } catch (Throwable throwable) {
                log.error("延迟队列调度异常", throwable);
            }
        }
    }

    public void shutdown() {
        running = false;
        thread.interrupt();
    }

    /** 延迟执行一次 */
    public void schedule(Runnable task, long delay, TimeUnit unit) {
        schedule(null, task, delay, unit);
    }

    /** 延迟执行一次 */
    public void schedule(Executor executor, Runnable task, long delay, TimeUnit unit) {
        delayQueue.put(executor, task, unit, delay);
    }

    /** 不管上次是否执行完成，都会执行下一次 (固定频率) */
    public void scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        scheduleAtFixedRate(null, task, initialDelay, period, unit);
    }

    /** 不管上次是否执行完成，都会执行下一次 (固定频率) */
    public void scheduleAtFixedRate(Executor executor, Runnable task, long initialDelay, long period, TimeUnit unit) {
        long periodMs = unit.toMillis(period);
        FixedRateTask fixedRateTask = new FixedRateTask(executor, task, periodMs);
        delayQueue.put(executor, fixedRateTask, unit, initialDelay);
    }

    /** 上一次执行结束，开始计时延迟执行 (固定延迟) */
    public void scheduleWithFixedDelay(Runnable task, long initialDelay, long delay, TimeUnit unit) {
        scheduleWithFixedDelay(null, task, initialDelay, delay, unit);
    }

    /** 上一次执行结束，开始计时延迟执行 (固定延迟) */
    public void scheduleWithFixedDelay(Executor executor, Runnable task, long initialDelay, long delay, TimeUnit unit) {
        long delayMs = unit.toMillis(delay);
        FixedDelayTask fixedDelayTask = new FixedDelayTask(executor, task, delayMs);
        delayQueue.put(executor, fixedDelayTask, unit, initialDelay);
    }

    /** 任务封装 */
    public static class Task {
        final Executor executor;
        final Runnable runnable;

        public Task(Executor executor, Runnable runnable) {
            this.executor = executor;
            this.runnable = runnable;
        }
    }

    /** 固定频率任务 */
    private class FixedRateTask implements Runnable {
        private final Executor executor;
        private final Runnable task;
        private final long periodMs;
        private long nextTriggerTime;

        public FixedRateTask(Executor executor, Runnable task, long periodMs) {
            this.executor = executor;
            this.task = task;
            this.periodMs = periodMs;
        }

        @Override
        public void run() {
            if (!running) return;

            // 计算下一次触发时间 (基于绝对时间，减少漂移)
            if (nextTriggerTime == 0) {
                nextTriggerTime = LogicalClock.now();
            }
            nextTriggerTime += periodMs;

            // 放入下一次任务 (在执行当前任务之前)
            long delay = Math.max(0, nextTriggerTime - LogicalClock.now());
            delayQueue.put(executor, this, TimeUnit.MILLISECONDS, delay);

            try {
                task.run();
            } catch (Throwable throwable) {
                log.error("任务执行异常", throwable);
            }
        }
    }

    /** 固定延迟任务 */
    private class FixedDelayTask implements Runnable {
        private final Executor executor;
        private final Runnable task;
        private final long delayMs;

        public FixedDelayTask(Executor executor, Runnable task, long delayMs) {
            this.executor = executor;
            this.task = task;
            this.delayMs = delayMs;
        }

        @Override
        public void run() {
            if (!running) return;
            try {
                task.run();
            } catch (Throwable throwable) {
                log.error("任务执行异常", throwable);
            } finally {
                // 执行完成后再计算下一次延迟
                delayQueue.put(executor, this, TimeUnit.MILLISECONDS, delayMs);
            }
        }
    }
}
