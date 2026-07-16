package executor5;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 可控逻辑时钟
 */
public class LogicalClock {

    private static long offset = 0;
    private static final List<Runnable> offsetTasks = new CopyOnWriteArrayList<>();

    private LogicalClock() {
    }

    public static long now() {
        return System.currentTimeMillis() + offset;
    }

    public static void registerOffsetTask(Runnable task) {
        offsetTasks.add(task);
    }

    public static void unregisterOffsetTask(Runnable task) {
        offsetTasks.remove(task);
    }

    public static void setOffset(long offset) {
        LogicalClock.offset = offset;
        for (Runnable offsetTask : offsetTasks) {
            try {
                offsetTask.run();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static void addOffset(long add) {
        setOffset(offset + add);
    }

    public static long getOffset() {
        return offset;
    }
}
