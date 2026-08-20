package wxdgaming.boot2.core.executor2;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

/**
 * 执行器测试
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-20 14:50
 **/
@Slf4j
public class ExecutorTest {

    private static ExecutorDriver executorDriver;

    @BeforeAll
    public static void init() {
        executorDriver = new ExecutorDriver("test", 10, 10000);
    }


    @RepeatedTest(10)
    public void t3000() {
        for (int i = 0; i < 3000; i++) {
            int fi = i;
            executorDriver.execute(new Task() {
                @Override public void onTask() throws Exception {
                    log.info("{}, {}, {}", ExecutorContext.context().toString(), this, fi);
                }
            });
        }
    }

    @RepeatedTest(10)
    public void q300() {
        ExecutorQueue executorQueue = new ExecutorQueue("q1", executorDriver);
        for (int i = 0; i < 1; i++) {
            int fi = i;
            executorQueue.execute(new Task() {
                @Override public void onTask() throws Exception {
                    ExecutorContext context = ExecutorContext.context();
                    log.info("{}, {}, {}", context, this, fi);
                }
            });
        }
    }

    @Test
    public void s1() {
        log.info("记录一下");
        ExecutorScheduler executorScheduler = new ExecutorScheduler(executorDriver);
        executorScheduler.schedule(() -> {log.info("我是2秒后");}, 2, TimeUnit.SECONDS);

        executorScheduler.scheduleAtFixedRate(() -> {
            log.info("1-2我是执行间隔2s");
            LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(2));
        }, 2, 2, TimeUnit.SECONDS);

        executorScheduler.scheduleWithFixedDelay(() -> {
            log.info("2-2我是固定延迟2s");
            LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(3));
        }, 2, 2, TimeUnit.SECONDS);

        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(30));
    }

    @Test
    public void corn1() {
        log.info("记录一下");
        ExecutorScheduler executorScheduler = new ExecutorScheduler(executorDriver);
        executorScheduler.corn(() -> {log.info("sss");}, "0/10 * * * * ?");
        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(30));
    }


    @Test
    public void call() {

        ExecutorQueue q1 = new ExecutorQueue("q1", executorDriver);
        ExecutorQueue q2 = new ExecutorQueue("q2", executorDriver);

        q1.execute(new Task() {
            @Override public void onTask() throws Exception {

            }
        });

    }

}
