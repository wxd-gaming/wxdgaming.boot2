package task;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MultiValuedMap;
import org.apache.commons.collections4.multimap.HashSetValuedHashMap;
import wxdgaming.boot2.core.util.MathUtil;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 任务容器
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 11:51
 **/
@Slf4j
@Getter
public class TaskContainer {

    /** 任务进度配置 */
    private final Map<Integer, TaskCondition> taskConditionCfgMap = new HashMap<>();

    private final Map<TaskType, Map<Integer, TaskInfo>> taskMap = new HashMap<>();

    private transient MultiValuedMap<Integer, TaskInfo> immutableTaskMap = new HashSetValuedHashMap<>();

    public void rebuild() {
        MultiValuedMap<Integer, TaskInfo> tempImmutableTaskMap = new HashSetValuedHashMap<>();
        for (Map<Integer, TaskInfo> infoMap : taskMap.values()) {
            for (TaskInfo taskInfo : infoMap.values()) {
                if (taskInfo.isFinish()) continue;
                for (Integer step : taskInfo.getTaskStepMap().keySet()) {
                    TaskCondition taskConditionCfg = taskConditionCfgMap.get(step);
                    if (taskConditionCfg == null) {
                        log.error("任务进度配置不存在，任务id:{}，步骤id:{}", taskInfo.getTaskId(), step);
                        continue;
                    }
                    /*重新构建一下任务条件*/
                    tempImmutableTaskMap.put(taskConditionCfg.getK1(), taskInfo);
                }
            }
        }
        immutableTaskMap = tempImmutableTaskMap;
    }



}
