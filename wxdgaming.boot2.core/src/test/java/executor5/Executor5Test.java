package executor5;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Slf4j
public class Executor5Test {

    private TaskExecutorService service;

    @BeforeEach
    void setUp() {
        service = new TaskExecutorService(4);
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
    }

    @Test
    void testQueueExecution() throws InterruptedException {
        log.info("测试队列串行执行...");
        AtomicInteger counter = new AtomicInteger(0);
        String queueName = "abc";
        
        for (int i = 0; i < 5; i++) {
            final int index = i;
            service.execute(queueName, () -> {
                log.info("执行任务 {}", index);
                assertEquals(index, counter.getAndIncrement(), "任务执行顺序错误");
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            });
        }
        
        Thread.sleep(1000);
        assertEquals(5, counter.get());
    }

    @Test
    void testCostStatistics() throws InterruptedException {
        log.info("测试耗时统计日志 (应看到 warn 日志)...");
        service.execute(null, () -> {
            try {
                Thread.sleep(50); // > 30ms
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });
        Thread.sleep(200);
    }

    @Test
    void testMonitorStuckTask() throws InterruptedException {
        log.info("测试监控卡死任务 (约20秒后应看到 error 日志)...");
        service.execute(null, () -> {
            log.info("开始执行卡死任务...");
            try {
                Thread.sleep(25000); // > 20s
            } catch (InterruptedException e) {
                log.info("卡死任务被中断");
            }
        });
        
        // 监控线程每5秒检查一次，20秒后报警。我们等26秒。
        // 为了节省测试时间，可以考虑在生产环境中降低报警阈值进行测试，
        // 但这里为了严格符合需求，模拟25秒。
        Thread.sleep(26000);
    }

    @Test
    void testLogicalClockFastForward() throws InterruptedException {
        log.info("测试逻辑时钟快进...");
        AtomicInteger triggerCount = new AtomicInteger(0);
        
        service.schedule(() -> {
            log.info("延迟任务触发");
            triggerCount.incrementAndGet();
        }, 1, TimeUnit.HOURS); // 延迟1小时
        
        Thread.sleep(500);
        assertEquals(0, triggerCount.get());
        
        log.info("时钟快进 1.1 小时...");
        LogicalClock.addOffset(TimeUnit.HOURS.toMillis(1) + TimeUnit.MINUTES.toMillis(6));
        
        Thread.sleep(1000);
        assertEquals(1, triggerCount.get());
    }

    @Test
    void testQueueScheduledTask() throws InterruptedException {
        log.info("测试队列延迟任务...");
        AtomicInteger counter = new AtomicInteger(0);
        String queueName = "queue-delay";

        for (int i = 0; i < 3; i++) {
            final int index = i;
            // 按照 300, 200, 100 ms 延迟提交任务，如果不是队列串行，顺序会乱
            // 但即使是队列串行，如果执行时间没重叠，顺序也可能取决于触发时间
            // 这里的关键是验证它们确实在指定的队列驱动器中执行
            service.schedule(queueName, () -> {
                log.info("执行队列延迟任务 {}, 线程: {}", index, Thread.currentThread().getName());
                counter.incrementAndGet();
            }, (3 - i) * 100, TimeUnit.MILLISECONDS);
        }

        Thread.sleep(1000);
        assertEquals(3, counter.get());
    }

    @Test
    void testQueueFixedRateTask() throws InterruptedException {
        log.info("测试队列定时任务...");
        AtomicInteger counter = new AtomicInteger(0);
        String queueName = "queue-rate";

        service.scheduleAtFixedRate(queueName, () -> {
            int count = counter.incrementAndGet();
            log.info("执行队列定时任务 count={}, 线程: {}", count, Thread.currentThread().getName());
        }, 0, 200, TimeUnit.MILLISECONDS);

        Thread.sleep(700); // 应该执行 4 次 (0, 200, 400, 600)
        assertEquals(4, counter.get());
    }
}
