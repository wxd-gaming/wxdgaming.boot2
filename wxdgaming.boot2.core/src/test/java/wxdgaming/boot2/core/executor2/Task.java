package wxdgaming.boot2.core.executor2;

import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.core.executor.StackUtils;

/**
 * 任务
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 13:57
 **/
@Slf4j
public abstract class Task implements Runnable {

    protected String stack;

    public Task() {
        this.initStackTrace(1, 1);
    }

    public Task(boolean initStack) {
        if (initStack) {
            this.initStackTrace(1, 1);
        }
    }

    /** 自行构建当前队列初始化位置 */
    public void initStackTrace(int initSkip, int skip) {
        stack = StackUtils.stack(initSkip, skip);
    }

    @Override public void run() {
        try {
            this.onTask();
        } catch (Throwable t) {
            log.error("执行异常:{}", this, t);
        }
    }

    public abstract void onTask() throws Exception;

    @Override public String toString() {
        return "Task{stack='%s'}".formatted(stack);
    }

}
