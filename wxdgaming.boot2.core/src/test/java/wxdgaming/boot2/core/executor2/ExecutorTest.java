package wxdgaming.boot2.core.executor2;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import wxdgaming.boot2.core.util.RandomUtils;

import java.util.concurrent.CompletableFuture;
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
    private static ExecutorQueue p1;
    private static ExecutorQueue p2;

    @BeforeAll
    public static void init() {
        executorDriver = new ExecutorDriver("test", 10, 10000);
        p1 = new ExecutorQueue("p1", executorDriver);
        p2 = new ExecutorQueue("p2", executorDriver);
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
        for (int i = 0; i < 1; i++) {
            int fi = i;
            p1.execute(new Task() {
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

        p1.execute(new ReqGiftOfFlowersHandler("张3", "李四", 1));
        p1.execute(new ReqGiftOfFlowersHandler("张3", "王五", 1));

        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(1));
    }

    public class ReqGiftOfFlowersHandler implements Runnable {

        private final Object player;
        private final Object targetPlayer;
        private final int count;

        public ReqGiftOfFlowersHandler(Object player, Object targetPlayer, int count) {
            this.player = player;
            this.targetPlayer = targetPlayer;
            this.count = count;
        }

        @Override
        public void run() {
            log.info("赠送鲜花，先扣除鲜花：{}, {}, {}", player, targetPlayer, ExecutorContext.context().queueName());
            new DeliverTaskFuture(
                    () -> {
                        if (RandomUtils.randomBoolean()) {
                            log.info("赠送鲜花：{}, {}, {}", player, targetPlayer, ExecutorContext.context().queueName());
                        } else {
                            throw new RuntimeException("模拟失败");
                        }
                    },
                    p2
            )
                    .thenAccept((o) -> {
                        log.info("鲜花赠送投递完成：{}, {}, {}", player, targetPlayer, ExecutorContext.context().queueName());
                    }).exceptionally((throwable) -> {
                        log.error("投递鲜花失败归还鲜花：{}, {}, {}", player, targetPlayer, ExecutorContext.context().queueName());
                        return null;
                    });
        }

    }

}
