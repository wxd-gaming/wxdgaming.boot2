package wxdgaming.boot2.core.executor2;

import java.util.concurrent.TimeUnit;

/**
 * 定时器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 21:13
 */
public interface IScheduler {

    /**
     * 基于 corn 表达式的定时器任务
     *
     * @param task 任务
     * @param corn corn 表达式
     * @return 返回可以取消的
     */
    SchedulerCancel corn(Runnable task, String corn);

    /**
     * 延迟任务
     *
     * @param task  任务
     * @param delay 延迟时间
     * @param unit  延迟时间类型
     * @return 返回可以取消的
     */
    SchedulerCancel schedule(Runnable task, long delay, TimeUnit unit);

    SchedulerCancel scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit);

    SchedulerCancel scheduleWithFixedDelay(Runnable task, long initialDelay, long delay, TimeUnit unit);
}
