package executor5;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Slf4j
public class ScheduleTimingTest {

    @Test
    void testFixedRateTiming() throws InterruptedException {
        TaskExecutorService service = new TaskExecutorService(4);
        AtomicInteger count = new AtomicInteger(0);
        long startTime = System.currentTimeMillis();
        
        // 周期 500ms，任务耗时 800ms
        // 期望：
        // 0ms: 任务1开始
        // 800ms: 任务1结束，任务2立即开始 (因为已经过了 500ms)
        // 1600ms: 任务2结束，任务3立即开始 (因为已经过了 1000ms)
        // 目前实现（在 finally 调度）：
        // 0ms: 任务1开始
        // 800ms: 任务1结束，计算下一次延迟（此时下一次是 500ms，已过，delay=0），重新入队
        // 800ms+: 任务2开始
        // 1600ms+: 任务2结束...
        // 看起来 finally 实现对于 FixedRate 在单线程队列/繁忙情况下，只要计算正确，也能保证“赶进度”。
        
        service.scheduleAtFixedRate(() -> {
            int c = count.incrementAndGet();
            long now = System.currentTimeMillis() - startTime;
            log.info("Task {} started at {} ms", c, now);
            try {
                Thread.sleep(800);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }, 0, 500, TimeUnit.MILLISECONDS);
        
        Thread.sleep(3000);
        service.shutdown();
        
        // 3000ms 内，如果真正赶进度，应该能跑 3000/500 = 6 次 (0, 500, 1000, 1500, 2000, 2500)
        // 受限于 800ms 耗时，最多跑 3000/800 = 3.75 -> 4 次。
        log.info("Total executions: {}", count.get());
    }

    @Test
    void testFixedDelayTiming() throws InterruptedException {
        TaskExecutorService service = new TaskExecutorService(4);
        AtomicInteger count = new AtomicInteger(0);
        long startTime = System.currentTimeMillis();

        // 延迟 500ms，任务耗时 800ms
        // 期望：每次执行完歇 500ms
        // 0 - 800: Task 1
        // 800 - 1300: Sleep
        // 1300 - 2100: Task 2
        // 2100 - 2600: Sleep
        // 2600 - 3400: Task 3
        
        service.scheduleWithFixedDelay(() -> {
            int c = count.incrementAndGet();
            long now = System.currentTimeMillis() - startTime;
            log.info("FixedDelay Task {} started at {} ms", c, now);
            try {
                Thread.sleep(800);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }, 0, 500, TimeUnit.MILLISECONDS);

        Thread.sleep(3000);
        service.shutdown();
        log.info("Total FixedDelay executions: {}", count.get());
    }
}
