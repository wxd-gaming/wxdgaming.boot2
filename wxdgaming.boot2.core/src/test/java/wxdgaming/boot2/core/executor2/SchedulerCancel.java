package wxdgaming.boot2.core.executor2;

import java.util.concurrent.atomic.AtomicBoolean;

public abstract class SchedulerCancel {

    private final AtomicBoolean cancel = new AtomicBoolean(false);

    public boolean isCancel() {
        return cancel.get();
    }

    public void cancel() {
        this.cancel.set(true);
    }
}
