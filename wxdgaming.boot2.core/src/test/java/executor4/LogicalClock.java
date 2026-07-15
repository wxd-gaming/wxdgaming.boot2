package executor4;

import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 可控时钟
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-07-15 13:44
 **/
public class LogicalClock {

    private static long offset = 0;
    private static final List<Runnable> offsetTasks = new java.util.concurrent.CopyOnWriteArrayList<>();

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
            offsetTask.run();
        }
    }

}
