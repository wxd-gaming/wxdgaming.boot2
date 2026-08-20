package wxdgaming.boot2.core.executor2;

import executor4.LogicalClock;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.core.executor.CronExpressionUtil;
import wxdgaming.boot2.core.timer.MyClock;

import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * 支持逻辑时钟快进的调度器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 15:31
 */
@Slf4j
public class ExecutorScheduler implements IScheduler {

    static final Thread THREAD;
    static final DelayQueue<SchedulerTask> delayQueue = new DelayQueue<>();
    static final SchedulerTask zeroTask = new SchedulerTask(null, () -> {}, 0, TimeUnit.MICROSECONDS);

    static {
        THREAD = new Thread(
                () -> {
                    while (!Thread.currentThread().isInterrupted()) {
                        try {
                            SchedulerTask task = delayQueue.take();
                            if (task == zeroTask) continue;
                            if (task.executorScheduler.cancel) continue;
                            if (task.isCancel()) continue;
                            task.run();
                        } catch (InterruptedException e) {
                            break;
                        } catch (Throwable throwable) {
                            log.error("延迟队列调度异常", throwable);
                        }
                    }
                },
                "Scheduler"
        );
        THREAD.setDaemon(true);
        THREAD.start();
    }


    final Executor executor;
    volatile boolean cancel = false;

    public ExecutorScheduler(Executor executor) {
        this.executor = executor;
    }

    @Override public SchedulerCancel corn(Runnable task, String corn) {
        long delay = CronExpressionUtil.nextMillis(corn);
        delay = delay - MyClock.millis();
        CornScheduleTask cornScheduleTask = new CornScheduleTask(this, task, corn, delay, TimeUnit.MILLISECONDS);
        delayQueue.add(cornScheduleTask);
        return cornScheduleTask;
    }

    @Override public SchedulerCancel schedule(Runnable task, long delay, TimeUnit unit) {
        SchedulerTask schedulerTask = new SchedulerTask(this, task, delay, unit);
        delayQueue.add(schedulerTask);
        return schedulerTask;
    }

    /** 固定延迟 period 假设上一次执行没有完成也会触发第二次 */
    @Override public SchedulerCancel scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        ScheduleAtFixedRateTask scheduleAtFixedRateTask = new ScheduleAtFixedRateTask(this, task, initialDelay, period, unit);
        delayQueue.add(scheduleAtFixedRateTask);
        return scheduleAtFixedRateTask;
    }

    /** 在上一次执行和下一次执行之间延迟 delay ，假设 delay=1s 而任务要执行2s，那么第二次执行是在当前任务执行完成后延迟1s，总共就是3s */
    @Override public SchedulerCancel scheduleWithFixedDelay(Runnable task, long initialDelay, long delay, TimeUnit unit) {
        ScheduleWithFixedDelayRateTask scheduleWithFixedDelayRateTask = new ScheduleWithFixedDelayRateTask(this, task, initialDelay, delay, unit);
        delayQueue.add(scheduleWithFixedDelayRateTask);
        return scheduleWithFixedDelayRateTask;
    }

    static class SchedulerTask extends SchedulerCancel implements Delayed, Runnable {

        final ExecutorScheduler executorScheduler;
        final Runnable task;
        final TimeUnit unit;
        long triggerTime;


        public SchedulerTask(ExecutorScheduler executorScheduler, Runnable task, long delay, TimeUnit unit) {
            this.executorScheduler = executorScheduler;
            this.task = task;
            this.unit = unit;
            this.triggerTime = MyClock.millis() + unit.toMillis(delay);
        }

        @Override public long getDelay(TimeUnit unit) {
            return unit.convert(
                    triggerTime - LogicalClock.now(),
                    TimeUnit.MILLISECONDS
            );
        }

        @Override public int compareTo(Delayed o) {
            return Long.compare(this.triggerTime, ((SchedulerTask) o).triggerTime);
        }

        @Override public void run() {
            this.executorScheduler.executor.execute(task);
        }

    }

    static class ScheduleAtFixedRateTask extends SchedulerTask {

        final long period;

        public ScheduleAtFixedRateTask(ExecutorScheduler executorScheduler, Runnable task, long initialDelay, long period, TimeUnit unit) {
            super(executorScheduler, task, initialDelay, unit);
            this.period = period;
        }

        void triggerNext() {
            this.triggerTime = MyClock.millis() + unit.toMillis(period);
            delayQueue.add(this);
        }

        @Override public void run() {
            triggerNext();
            super.run();
        }

    }

    static class ScheduleWithFixedDelayRateTask extends SchedulerTask {

        final long period;
        final ScheduleWithFixedDelayRateTaskWrapper wrapper;

        public ScheduleWithFixedDelayRateTask(ExecutorScheduler executorScheduler, Runnable task, long initialDelay, long period, TimeUnit unit) {
            super(executorScheduler, task, initialDelay, unit);
            this.period = period;
            wrapper = new ScheduleWithFixedDelayRateTaskWrapper(task, this);
        }

        void triggerNext() {
            this.triggerTime = MyClock.millis() + unit.toMillis(period);
            delayQueue.add(this);
        }

        @Override public void run() {
            this.executorScheduler.executor.execute(wrapper);
        }

    }

    static class ScheduleWithFixedDelayRateTaskWrapper implements Runnable {

        final Runnable task;
        final ScheduleWithFixedDelayRateTask after;

        public ScheduleWithFixedDelayRateTaskWrapper(Runnable task, ScheduleWithFixedDelayRateTask after) {
            this.task = task;
            this.after = after;
        }

        @Override public void run() {
            try {
                task.run();
            } finally {
                after.triggerNext();
            }
        }
    }

    static class CornScheduleTask extends ScheduleAtFixedRateTask {

        private final String corn;

        public CornScheduleTask(ExecutorScheduler executorScheduler, Runnable task, String corn, long delay, TimeUnit unit) {
            super(executorScheduler, task, delay, delay, unit);
            this.corn = corn;
        }

        @Override void triggerNext() {
            this.triggerTime = CronExpressionUtil.nextMillis(corn);
            delayQueue.add(this);
        }

    }

}
