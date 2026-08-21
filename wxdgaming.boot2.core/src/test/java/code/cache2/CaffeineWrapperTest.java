package code.cache2;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * s
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-21 10:57
 **/
@Slf4j
public class CaffeineWrapperTest {

    @Test
    public void shouldLoadValuesByKey() {
        CaffeineWrapper<Long, String> caffeineWrapper = CaffeineWrapper.<Long, String>builder()
                .loader((k) -> {
                    if (k == 1L) {
                        return String.valueOf(System.nanoTime());
                    }
                    return null;
                })
                .expireAfterWrite(Duration.ofSeconds(5))
                .build();

        assertNull(caffeineWrapper.getIfPresent(1L));

        String value = caffeineWrapper.get(1L);
        assertEquals(value, caffeineWrapper.getIfPresent(1L));
        assertNull(caffeineWrapper.get(2L));
    }

    @Test
    public void shouldSupportMultiThreadForTenThousandEntries() throws Exception {
        assertConcurrentLoading(10_000);
    }

    @Test
    public void shouldSupportMultiThreadForHundredThousandEntries() throws Exception {
        assertConcurrentLoading(100_000);
    }

    private void assertConcurrentLoading(int dataSize) throws Exception {
        AtomicInteger loadCounter = new AtomicInteger();
        CaffeineWrapper<Integer, String> caffeineWrapper = CaffeineWrapper.<Integer, String>builder()
                .loader(key -> {
                    loadCounter.incrementAndGet();
                    return "value-" + key;
                })
                .expireAfterWrite(Duration.ofMinutes(1))
                .notScheduler(true)
                .build();

        int threadCount = Math.max(4, Runtime.getRuntime().availableProcessors());
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        int chunkSize = (dataSize + threadCount - 1) / threadCount;
        try {
            for (int threadIndex = 0; threadIndex < threadCount; threadIndex++) {
                int startInclusive = threadIndex * chunkSize;
                int endExclusive = Math.min(dataSize, startInclusive + chunkSize);
                if (startInclusive >= endExclusive) {
                    break;
                }
                futures.add(executorService.submit(() -> {
                    startLatch.await();
                    for (int key = startInclusive; key < endExclusive; key++) {
                        String value = caffeineWrapper.get(key);
                        assertEquals("value-" + key, value);
                        assertEquals(value, caffeineWrapper.getIfPresent(key));
                    }
                    return null;
                }));
            }

            startLatch.countDown();

            for (Future<?> future : futures) {
                future.get(2, TimeUnit.MINUTES);
            }
        } finally {
            executorService.shutdownNow();
            executorService.awaitTermination(10, TimeUnit.SECONDS);
        }

        assertEquals(dataSize, loadCounter.get());
        assertEquals(dataSize, caffeineWrapper.asMap().size());
    }

    @Test
    public void testNull() {
        CaffeineWrapper<Integer, String> caffeineWrapper = CaffeineWrapper.<Integer, String>builder()
                .loader(key -> {
                    log.info("loading....");
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(100));
                    return null;
                })
                .removalListener((key, value, cause) -> {
                    log.info("removalListener....");
                })
                .expireAfterWrite(Duration.ofMinutes(1))
                .notScheduler(true)
                .build();

        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(7));
        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        Thread.ofPlatform().start(() -> System.out.println(caffeineWrapper.get(1)));
        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(3));
    }

}
