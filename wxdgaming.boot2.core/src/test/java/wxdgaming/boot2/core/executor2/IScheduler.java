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

    /**
     * 间隔延迟，就是在你上一次触发执行和下一次触发执行之间的延迟，不管你上一次是否已经完成
     *
     * @param task         任务
     * @param initialDelay 第一次执行延迟
     * @param period       间隔
     * @param unit         时间类型
     * @return 可取消
     */
    SchedulerCancel scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit);

    /**
     * 上一次任务执行完成后执行下一次任务，如果上一次任务执行卡住了不会执行第二次
     *
     * @param task         任务
     * @param initialDelay 初始化延迟
     * @param delay        延迟
     * @param unit         时间类型
     * @return 可取消
     */
    SchedulerCancel scheduleWithFixedDelay(Runnable task, long initialDelay, long delay, TimeUnit unit);
}
