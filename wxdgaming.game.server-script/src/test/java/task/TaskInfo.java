package task;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.LinkedHashMap;

/**
 * 任务
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 13:24
 **/
@Getter
@Setter
@ToString
public class TaskInfo {

    private int taskId;
    private int taskType;
    private LinkedHashMap<Integer, Long> taskStepMap = new LinkedHashMap<>();
    private boolean finish;
    private boolean receive;

}
