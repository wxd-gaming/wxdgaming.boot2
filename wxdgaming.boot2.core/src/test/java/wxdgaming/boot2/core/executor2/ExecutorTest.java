package wxdgaming.boot2.core.executor2;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import wxdgaming.boot2.core.util.RandomUtils;

import java.util.concurrent.Executor;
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
        Player 张3 = new Player("张3", p1);
        Player 李4 = new Player("李4", p2);
        Player 王5 = new Player("王5", p2);
        张3.execute(new ReqGiftOfFlowersHandler(张3, 李4, 1));
        张3.execute(new ReqGiftOfFlowersHandler(张3, 王5, 2));
        张3.execute(new ReqGiftOfFlowersHandler(张3, 王5, 3));
        张3.execute(new ReqGiftOfFlowersHandler(张3, 王5, 4));

        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(1));
    }

    public class Player {
        private String name;
        private Executor executor;

        public Player(String name, Executor executor) {
            this.name = name;
            this.executor = executor;
        }

        public void execute(Runnable task) {
            this.executor.execute(task);
        }

        public DeliverTaskFuture submit(Runnable runnable) {
            return new DeliverTaskFuture(runnable, executor);
        }

        @Override public String toString() {
            return "Player{" + "name='" + name + '\'' + '}';
        }
    }

    public class ReqGiftOfFlowersHandler implements Runnable {

        private final Player player;
        private final Player targetPlayer;
        private final int count;

        public ReqGiftOfFlowersHandler(Player player, Player targetPlayer, int count) {
            this.player = player;
            this.targetPlayer = targetPlayer;
            this.count = count;
        }

        @Override
        public void run() {
            log.info("赠送鲜花，先扣除鲜花：{}, {}, 批次:{}, {}", player, targetPlayer, count, ExecutorContext.context().queueName());
            targetPlayer
                    .submit(() -> {
                        log.info("赠送鲜花：{}, {}, 批次:{}, {}", player, targetPlayer, count, ExecutorContext.context().queueName());
                        if (RandomUtils.randomBoolean()) {
                            throw new RuntimeException("模拟失败");
                        }
                    })
                    .thenAccept((o) -> {
                        log.info("鲜花赠送投递完成：{}, {}, 批次:{}, {}", player, targetPlayer, count, ExecutorContext.context().queueName());
                    }).exceptionally((throwable) -> {
                        log.error("投递鲜花失败归还鲜花：{}, {}, 批次:{}, {}", player, targetPlayer, count, ExecutorContext.context().queueName());
                        return null;
                    });
        }

    }

}
