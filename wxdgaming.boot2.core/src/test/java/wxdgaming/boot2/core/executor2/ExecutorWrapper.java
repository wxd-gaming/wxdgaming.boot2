package wxdgaming.boot2.core.executor2;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.Executor;

/**
 * 执行器包装
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-06-04 20:51
 **/
@Slf4j
record ExecutorWrapper(Executor executor, Runnable task) implements Runnable {

    @Override
    public void run() {
        try {
            ExecutorContext.setExecutor(executor);
            this.task.run();
        } catch (Throwable t) {
            try {
                log.error("执行异常:{}", task, t);
            } catch (Throwable ignore) {/*如果oom再次触发异常这里忽略就好*/}
        } finally {
            ExecutorContext.clean();
        }
    }

}
