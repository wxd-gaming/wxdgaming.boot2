package executor5;

import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.core.executor.StackUtils;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 核心任务执行服务
 */
@Slf4j
public class TaskExecutorService {

    private static final Map<Thread, TaskWrapper> RUNNING_TASKS = new ConcurrentHashMap<>();
    private static final Thread GLOBAL_MONITOR_THREAD;
    private static volatile boolean monitorRunning = true;

    static {
        GLOBAL_MONITOR_THREAD = new Thread(TaskExecutorService::monitor, "task-monitor");
        GLOBAL_MONITOR_THREAD.setDaemon(true);
        GLOBAL_MONITOR_THREAD.start();
    }

    private final ScheduledThreadPoolExecutor poolExecutor;
    private final ConcurrentHashMap<String, ExecutorDriver> drivers = new ConcurrentHashMap<>();
    private final LogicalScheduler scheduler;

    public TaskExecutorService(int coreSize) {
        this.poolExecutor = new ScheduledThreadPoolExecutor(coreSize, new ThreadFactory() {
            private final AtomicInteger count = new AtomicInteger(1);
            @Override
            public Thread newThread(Runnable r) {
                return new Thread(r, "task-pool-" + count.getAndIncrement());
            }
        });
        this.scheduler = LogicalScheduler.getInstance();
    }

    /**
     * 记录正在执行的任务（由 TaskWrapper 调用）
     */
    public static void recordTask(Thread thread, TaskWrapper task) {
        RUNNING_TASKS.put(thread, task);
    }

    /**
     * 移除已完成的任务（由 TaskWrapper 调用）
     */
    public static void removeTask(Thread thread) {
        RUNNING_TASKS.remove(thread);
    }

    public static Executor currentExecutor() {
        TaskWrapper taskWrapper = RUNNING_TASKS.get(Thread.currentThread());
        if (taskWrapper != null) {
            return taskWrapper.getExecutor();
        }
        return null;
    }

    public static String currentExecutorName() {
        Executor executor = currentExecutor();
        if (executor != null) {
            return executor.toString();
        }
        return Thread.currentThread().getName();
    }

    /**
     * 执行任务
     * @param queueName 队列名，如果为 null 则随机线程执行
     * @param task 任务
     */
    public void execute(String queueName, Runnable task) {
        if (queueName == null || queueName.isEmpty()) {
            poolExecutor.execute(new TaskWrapper(poolExecutor, task));
        } else {
            ExecutorDriver driver = drivers.computeIfAbsent(queueName, k -> new ExecutorDriver(k, poolExecutor));
            driver.execute(new TaskWrapper(driver, task));
        }
    }

    public void schedule(Runnable task, long delay, TimeUnit unit) {
        schedule(null, task, delay, unit);
    }

    public void schedule(String queueName, Runnable task, long delay, TimeUnit unit) {
        Executor executor = getExecutor(queueName);
        scheduler.schedule(executor, new TaskWrapper(executor, task), delay, unit);
    }

    public void scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        scheduleAtFixedRate(null, task, initialDelay, period, unit);
    }

    public void scheduleAtFixedRate(String queueName, Runnable task, long initialDelay, long period, TimeUnit unit) {
        Executor executor = getExecutor(queueName);
        scheduler.scheduleAtFixedRate(executor, new TaskWrapper(executor, task), initialDelay, period, unit);
    }

    public void scheduleWithFixedDelay(Runnable task, long initialDelay, long delay, TimeUnit unit) {
        scheduleWithFixedDelay(null, task, initialDelay, delay, unit);
    }

    public void scheduleWithFixedDelay(String queueName, Runnable task, long initialDelay, long delay, TimeUnit unit) {
        Executor executor = getExecutor(queueName);
        scheduler.scheduleWithFixedDelay(executor, new TaskWrapper(executor, task), initialDelay, delay, unit);
    }

    private Executor getExecutor(String queueName) {
        if (queueName == null || queueName.isEmpty()) {
            return poolExecutor;
        }
        return drivers.computeIfAbsent(queueName, k -> new ExecutorDriver(k, poolExecutor));
    }

    private static void monitor() {
        while (monitorRunning) {
            try {
                Thread.sleep(5000);
                long now = System.currentTimeMillis();
                for (Map.Entry<Thread, TaskWrapper> entry : RUNNING_TASKS.entrySet()) {
                    Thread thread = entry.getKey();
                    TaskWrapper task = entry.getValue();
                    long duration = now - task.getStartTime();
                    if (duration > 20000) {
                        log.error("任务执行超时(已持续 {} ms): {}, 线程堆栈:{}",
                                duration, task, StackUtils.stack(thread.getStackTrace()));
                    }
                }
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                log.error("监控线程异常", e);
            }
        }
    }

    public void shutdown() {
        poolExecutor.shutdown();
    }
}
