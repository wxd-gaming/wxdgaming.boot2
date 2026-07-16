package executor5;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * 支持逻辑时钟快进的调度器
 */
@Slf4j
public class LogicalScheduler {

    private static final DelayQueue<ScheduledTask> QUEUE = new DelayQueue<>();
    private static final Thread SCHEDULER_THREAD;
    private static volatile boolean running = true;

    private static final ScheduledTask AWAKE_TASK = new ScheduledTask(null, () -> {}, 0, 0, false) {
        @Override
        public long getDelay(TimeUnit unit) { return 0; }
    };

    static {
        SCHEDULER_THREAD = new Thread(LogicalScheduler::run, "logical-scheduler");
        SCHEDULER_THREAD.setDaemon(true);
        SCHEDULER_THREAD.start();
        LogicalClock.registerOffsetTask(() -> QUEUE.put(AWAKE_TASK));
    }

    private static void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                ScheduledTask task = QUEUE.take();
                if (task == AWAKE_TASK) continue;

                if (task.periodMs > 0 && task.fixedRate) {
                    /* 如果是周期性任务，且是 fixedRate，在执行当前任务之前，先调度下一次任务 */
                    long nextTriggerTime = task.triggerTime + task.periodMs;
                    ScheduledTask nextTask = new ScheduledTask(
                            task.executor, task.runnable,
                            nextTriggerTime, task.periodMs, task.fixedRate
                    );
                    QUEUE.put(nextTask);
                }

                if (task.runnable instanceof TaskWrapper && task.executor != null) {
                    ((TaskWrapper) task.runnable).setExecutor(task.executor);
                }
                task.run();
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                log.error("调度器运行异常", e);
            }
        }
    }

    /**
     * 获取全局实例
     */
    public static LogicalScheduler getInstance() {
        return Holder.INSTANCE;
    }

    private static class Holder {
        private static final LogicalScheduler INSTANCE = new LogicalScheduler();
    }

    private LogicalScheduler() {
    }

    public void schedule(Runnable task, long delay, TimeUnit unit) {
        schedule(null, task, delay, unit);
    }

    public void schedule(Executor executor, Runnable task, long delay, TimeUnit unit) {
        QUEUE.put(new ScheduledTask(executor, task, LogicalClock.now() + unit.toMillis(delay), 0, false));
    }

    public void scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        scheduleAtFixedRate(null, task, initialDelay, period, unit);
    }

    public void scheduleAtFixedRate(Executor executor, Runnable task, long initialDelay, long period, TimeUnit unit) {
        long firstTriggerTime = LogicalClock.now() + unit.toMillis(initialDelay);
        QUEUE.put(new ScheduledTask(executor, task, firstTriggerTime, unit.toMillis(period), true));
    }

    public void scheduleWithFixedDelay(Runnable task, long initialDelay, long delay, TimeUnit unit) {
        scheduleWithFixedDelay(null, task, initialDelay, delay, unit);
    }

    public void scheduleWithFixedDelay(Executor executor, Runnable task, long initialDelay, long delay, TimeUnit unit) {
        long firstTriggerTime = LogicalClock.now() + unit.toMillis(initialDelay);
        QUEUE.put(new ScheduledTask(executor, task, firstTriggerTime, unit.toMillis(delay), false));
    }

    public static void globalShutdown() {
        running = false;
        SCHEDULER_THREAD.interrupt();
    }

    private static class ScheduledTask implements Delayed, Runnable {
        private final Executor executor;
        private final Runnable runnable;
        private final long triggerTime;
        private final long periodMs;
        private final boolean fixedRate;

        public ScheduledTask(Executor executor, Runnable runnable, long triggerTime, long periodMs, boolean fixedRate) {
            this.executor = executor;
            this.runnable = runnable;
            this.triggerTime = triggerTime;
            this.periodMs = periodMs;
            this.fixedRate = fixedRate;
        }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(triggerTime - LogicalClock.now(), TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed o) {
            return Long.compare(this.triggerTime, ((ScheduledTask) o).triggerTime);
        }

        @Override
        public void run() {
            Runnable wrapper = () -> {
                try {
                    runnable.run();
                } finally {
                    if (periodMs > 0 && !fixedRate) {
                        /* fixed delay 任务应该是本次任务执行完成后添加 */
                        long nextTriggerTime = LogicalClock.now() + periodMs;
                        ScheduledTask nextTask = new ScheduledTask(
                                executor, runnable,
                                nextTriggerTime, periodMs, fixedRate
                        );
                        if (runnable instanceof TaskWrapper && executor != null) {
                            ((TaskWrapper) runnable).setExecutor(executor);
                        }
                        QUEUE.put(nextTask);
                    }
                }
            };
            if (executor != null) {
                executor.execute(wrapper);
            } else {
                wrapper.run();
            }
        }
    }
}
