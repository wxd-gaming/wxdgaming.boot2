package task;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import wxdgaming.boot2.core.util.MathUtil;

import java.util.*;

/**
 * 触发任务计数
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 16:46
 **/
@Slf4j
@Getter
public class TaskTrigger {

    public static TaskTrigger of(TaskContainer taskContainer, int k1, int k2, int k3, long value) {
        return new TaskTrigger(taskContainer, k1, k2, k3, value);
    }

    private final TaskContainer taskContainer;
    private final TaskCondition taskCondition;
    private final long value;
    private final List<TaskInfo> changedTaskList = new ArrayList<>();

    public TaskTrigger(TaskContainer taskContainer, int k1, int k2, int k3, long value) {
        this.taskContainer = taskContainer;
        this.value = value;
        this.taskCondition = new TaskCondition(k1, k2, k3);
        trigger();
    }

    private void trigger() {
        Collection<TaskInfo> taskInfos = taskContainer.getImmutableTaskMap().get(taskCondition.getK1());
        for (TaskInfo taskInfo : taskInfos) {
            /*索引未及时 rebuild 时，跳过已完成任务*/
            if (taskInfo.isFinish()) continue;
            LinkedHashMap<Integer, Long> taskStepMap = taskInfo.getTaskStepMap();
            boolean changed = false;
            for (Map.Entry<Integer, Long> entry : taskStepMap.entrySet()) {
                TaskCondition taskConditionCfg = taskContainer.getTaskConditionCfgMap().get(entry.getKey());
                if (taskConditionCfg == null) {
                    log.error("任务进度配置不存在，任务id:{}，步骤id:{}", taskInfo.getTaskId(), entry.getKey());
                    continue;
                }
                if (taskConditionCfg.checkEquals(taskCondition)) {
                    if (entry.getValue() < taskConditionCfg.getMaxValue()) {
                        entry.setValue(Math.min(MathUtil.saturateAdd(entry.getValue(), value), taskConditionCfg.getMaxValue()));
                        changed = true;
                    }
                }
            }
            /*累加后顺带检查当前任务是否可以完成，标记完成*/
            if (changed) {
                if (checkFinish(taskInfo)) {
                    taskInfo.setFinish(true);
                }
                changedTaskList.add(taskInfo);
            }
        }

    }

    /** 检查任务所有步骤进度是否都达到配置目标进度 */
    private boolean checkFinish(TaskInfo taskInfo) {
        for (Map.Entry<Integer, Long> entry : taskInfo.getTaskStepMap().entrySet()) {
            TaskCondition taskConditionCfg = taskContainer.getTaskConditionCfgMap().get(entry.getKey());
            if (taskConditionCfg == null) {
                log.error("任务进度配置不存在，任务id:{}，步骤id:{}", taskInfo.getTaskId(), entry.getKey());
                continue;
            }
            if (entry.getValue() < taskConditionCfg.getMaxValue()) {
                return false;
            }
        }
        return true;
    }
}
