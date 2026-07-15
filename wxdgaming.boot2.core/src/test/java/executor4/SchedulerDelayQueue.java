package executor4;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

/**
 * 延迟任务队列
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-07-15 14:24
 **/
@Slf4j
public class SchedulerDelayQueue {

    static final SchedulerDelayTask delayedTask = new SchedulerDelayTask(
            () -> log.debug("时间快进唤醒任务"),
            TimeUnit.MILLISECONDS,
            0
    );
    final DelayQueue<SchedulerDelayTask> queue = new DelayQueue<>();

    public SchedulerDelayQueue() {
        /*TODO 创建一个0延迟的任务这一步很关键*/
        LogicalClock.registerOffsetTask(() -> {
            /*TODO 当修改了时间戳，相当于时间快进，把0延迟的任务插入到堆顶，这里非常关键*/
            queue.put(delayedTask);
        });
    }

    public void put(Runnable runnable, TimeUnit timeUnit, int delay) {
        SchedulerDelayTask schedulerDelayTask = new SchedulerDelayTask(runnable, timeUnit, delay);
        queue.put(schedulerDelayTask);
    }

    public Runnable take() throws InterruptedException {
        SchedulerDelayTask take = queue.take();
        if (take == delayedTask) {
            take.runnable.run();
            return take();
        }
        return take.runnable;
    }

    public Runnable poll() {
        SchedulerDelayTask poll = queue.poll();
        if (poll == null) {
            return null;
        }
        if (poll == delayedTask) {
            poll.runnable.run();
            return poll();
        }
        return poll.runnable;
    }

    public Runnable peek() {
        SchedulerDelayTask peek = queue.peek();
        if (peek == null) {
            return null;
        }
        if (peek == delayedTask) {
            peek.runnable.run();
            return peek();
        }
        return peek.runnable;
    }

    private static class SchedulerDelayTask implements Delayed {

        private final Runnable runnable;
        private final long triggerTime;

        public SchedulerDelayTask(Runnable runnable, TimeUnit timeUnit, long delay) {
            this.runnable = runnable;
            this.triggerTime = LogicalClock.now() + timeUnit.toMillis(delay);
        }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(
                    triggerTime - LogicalClock.now(),
                    TimeUnit.MILLISECONDS
            );
        }

        @Override
        public int compareTo(Delayed o) {
            return Long.compare(this.triggerTime, ((SchedulerDelayTask) o).triggerTime);
        }

    }

}
