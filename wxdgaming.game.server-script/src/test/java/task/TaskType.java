package task;

import lombok.Getter;
import wxdgaming.boot2.core.collection.MapOf;
import wxdgaming.boot2.core.util.AssertUtil;

import java.util.Map;

/**
 * 任务类型
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 11:46
 **/
@Getter
public enum TaskType {
    MAIN(1, "主线任务"),
    DAILY(2, "日常任务"),
    ACTIVITY(3, "活动任务"),
    ;

    private static final Map<Integer, TaskType> TYPE_MAP = MapOf.ofMap(TaskType::getType, TaskType.values());

    public static TaskType of(int type) {
        TaskType taskType = TYPE_MAP.get(type);
        AssertUtil.isNull(taskType, "任务类型不存在, type=" + type);
        return taskType;
    }

    private final int type;
    private final String desc;

    TaskType(int type, String desc) {
        this.type = type;
        this.desc = desc;
    }

}
