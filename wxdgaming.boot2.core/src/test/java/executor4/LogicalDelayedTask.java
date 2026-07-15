package executor4;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

/**
 * 支持快进的延迟任务
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-07-15 13:43
 **/
public class LogicalDelayedTask implements Delayed {

    private final long triggerTime;
    private final Runnable task;

    public LogicalDelayedTask(Runnable task, long delayMs) {
        this.triggerTime = LogicalClock.now() + delayMs;
        this.task = task;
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
        return Long.compare(this.triggerTime, ((LogicalDelayedTask) o).triggerTime);
    }

    public void run() {
        task.run();
    }
}
