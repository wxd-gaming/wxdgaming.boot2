package executor4;

import java.util.concurrent.DelayQueue;

/**
 * 延迟
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-07-15 13:42
 **/
public class LogicalDelayQueueScheduler {

    final LogicalDelayedTask delayedTask;

    private final DelayQueue<LogicalDelayedTask> queue = new DelayQueue<>();
    private final Thread worker;

    public LogicalDelayQueueScheduler() {
        this.worker = new Thread(this::run);
        this.worker.start();
        /*TODO 创建一个0延迟的任务这一步很关键*/
        delayedTask = new LogicalDelayedTask(() -> {System.out.println("触发任务");}, 0);
        LogicalClock.registerOffsetTask(() -> {
            /*TODO 当修改了时间戳，相当于时间快进，把0延迟的任务插入到堆顶，这里非常关键*/
            queue.put(delayedTask);
        });
    }

    public void schedule(Runnable task, long delayMs) {
        queue.put(new LogicalDelayedTask(task, delayMs));
    }

    private void run() {
        try {
            while (!Thread.interrupted()) {
                queue.take().run();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
