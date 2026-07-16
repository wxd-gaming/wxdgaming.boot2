package executor5;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

@Slf4j
public class CurrentExecutorTest {

    @Test
    void testCurrentExecutor() throws InterruptedException {
        TaskExecutorService service = new TaskExecutorService(2);
        String queueName = "test-queue";
        
        service.execute(queueName, () -> {
            String name = TaskExecutorService.currentExecutorName();
            log.info("当前执行器名称: {}", name);
            assertTrue(name.contains("ExecutorDriver"), "名称应包含 ExecutorDriver");
            assertTrue(name.contains(queueName), "名称应包含队列名 " + queueName);
        });

        service.execute(null, () -> {
            String name = TaskExecutorService.currentExecutorName();
            log.info("当前执行器名称 (无队列): {}", name);
            assertTrue(name.contains("ScheduledThreadPoolExecutor"), "名称应包含 ScheduledThreadPoolExecutor");
        });

        Thread.sleep(1000);
        service.shutdown();
    }
}
