package task;

import org.apache.commons.collections4.MultiValuedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 任务容器测试类
 *
 * <p>覆盖 TaskContainer#taskConditionCfgMap 的配置加载、rebuild 分组、trigger 条件匹配与进度累加</p>
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 15:00
 **/
public class TaskContainerTest {

    private TaskContainer taskContainer;

    @BeforeEach
    public void init() {
        taskContainer = new TaskContainer();
        /* 1. 生成测试配置：taskConditionCfgMap */
        initConfig();
        /* 2. 生成测试任务 */
        initTask();
    }

    /** 生成任务进度配置，模拟配置表加载 */
    private void initConfig() {
        Map<Integer, TaskCondition> cfgMap = taskContainer.getTaskConditionCfgMap();
        cfgMap.put(1001, cfg(1001, 1, 0, 0, 10));    // 击杀任意怪物 10 只
        cfgMap.put(1002, cfg(1002, 1, 100, 0, 5));   // 击杀指定怪物[100] 5 只
        cfgMap.put(1003, cfg(1003, 2, 2001, 0, 3));  // 通关副本[2001] 3 次
        cfgMap.put(1004, cfg(1004, 1, 100, 5, 2));   // 击杀怪物[100]且带buff[5] 2 只
        cfgMap.put(2001, cfg(2001, 3, 0, 0, 1));     // 每日登录 1 次
    }

    /** 快捷构造一条任务进度配置 */
    private TaskCondition cfg(int step, int k1, int k2, int k3, long maxValue) {
        TaskCondition taskCondition = new TaskCondition();
        taskCondition.setStep(step);
        taskCondition.setK1(k1);
        taskCondition.setK2(k2);
        taskCondition.setK3(k3);
        taskCondition.setMaxValue(maxValue);
        return taskCondition;
    }

    /** 生成测试任务 */
    private void initTask() {
        TaskInfo main1 = task(1, TaskType.MAIN.getType(), new int[][]{{1001, 0}});
        TaskInfo main2 = task(2, TaskType.MAIN.getType(), new int[][]{{1002, 0}});
        TaskInfo main3 = task(3, TaskType.MAIN.getType(), new int[][]{{1004, 0}});
        TaskInfo daily1 = task(4, TaskType.DAILY.getType(), new int[][]{{2001, 0}});

        taskContainer.getTaskMap().computeIfAbsent(TaskType.MAIN, k -> new HashMap<>()).put(main1.getTaskId(), main1);
        taskContainer.getTaskMap().computeIfAbsent(TaskType.MAIN, k -> new HashMap<>()).put(main2.getTaskId(), main2);
        taskContainer.getTaskMap().computeIfAbsent(TaskType.MAIN, k -> new HashMap<>()).put(main3.getTaskId(), main3);
        taskContainer.getTaskMap().computeIfAbsent(TaskType.DAILY, k -> new HashMap<>()).put(daily1.getTaskId(), daily1);
    }

    /** 快捷构造一个任务，stepValues 形如 {{step, 初始进度}, ...} */
    private TaskInfo task(int taskId, int taskType, int[][] stepValues) {
        TaskInfo taskInfo = new TaskInfo();
        taskInfo.setTaskId(taskId);
        taskInfo.setTaskType(taskType);
        for (int[] stepValue : stepValues) {
            taskInfo.getTaskStepMap().put(stepValue[0], (long) stepValue[1]);
        }
        return taskInfo;
    }

    /** 便捷取值：任务进度 */
    private Long stepValue(TaskInfo taskInfo, int step) {
        return taskInfo.getTaskStepMap().get(step);
    }

    /** 打印所有任务详情 */
    private void printTaskDetail(String title) {
        System.out.println("===== " + title + " =====");
        for (Map.Entry<TaskType, Map<Integer, TaskInfo>> entry : taskContainer.getTaskMap().entrySet()) {
            for (Map.Entry<Integer, TaskInfo> taskEntry : entry.getValue().entrySet()) {
                TaskInfo taskInfo = taskEntry.getValue();
                System.out.println("  taskId=" + taskInfo.getTaskId()
                        + ", type=" + entry.getKey()
                        + ", finish=" + taskInfo.isFinish()
                        + ", receive=" + taskInfo.isReceive()
                        + ", steps=" + taskInfo.getTaskStepMap());
            }
        }
        System.out.println("======================");
    }

    /* ==================== 测试用例 ==================== */

    /** rebuild 后 immutableTaskMap 按 k1 分组 */
    @Test
    public void rebuildGroupByK1() {
        taskContainer.rebuild();
        MultiValuedMap<Integer, TaskInfo> immutableTaskMap = taskContainer.getImmutableTaskMap();
        // k1=1(击杀) 分组中包含 主线1/主线2/主线3 三个未完成任务
        assertEquals(3, immutableTaskMap.get(1).size());
        // k1=3(登录) 分组中包含 日常任务1
        assertEquals(1, immutableTaskMap.get(3).size());
        // k1=2(副本) 没有对应任务
        assertTrue(immutableTaskMap.get(2).isEmpty());
    }

    /** 事件 k2=0 通配：命中所有 k2 配置的任务 */
    @Test
    public void triggerWildcardK2() {
        taskContainer.rebuild();
        // 击杀任意怪物 3 只（不指定怪物ID）
        printTaskDetail("trigger(1, 0, 0, 3) 之前");
        TaskTrigger.of(taskContainer, 1, 0, 0, 3);
        printTaskDetail("trigger(1, 0, 0, 3) 之后");

        TaskInfo main1 = taskContainer.getTaskMap().get(TaskType.MAIN).get(1);
        TaskInfo main2 = taskContainer.getTaskMap().get(TaskType.MAIN).get(2);
        TaskInfo main3 = taskContainer.getTaskMap().get(TaskType.MAIN).get(3);
        // 主线1 step1001(k2=0通配) +3
        assertEquals(3L, stepValue(main1, 1001));
        // 主线2 step1002(k2=100, 事件k2=0通配) +3
        assertEquals(3L, stepValue(main2, 1002));
        // 主线3 step1004(k2=100, k3=5, 事件k2=0通配) 命中，但进度被钳制到 maxValue=2
        assertEquals(2L, stepValue(main3, 1004));
    }

    /** 事件 k2 精确匹配：只命中 k2 一致或配置 k2=0 的任务 */
    @Test
    public void triggerMatchK2() {
        taskContainer.rebuild();
        // 击杀指定怪物[100] 2 只
        printTaskDetail("trigger(1, 100, 0, 2) 之前");
        TaskTrigger.of(taskContainer, 1, 100, 0, 2);
        printTaskDetail("trigger(1, 100, 0, 2) 之后");

        TaskInfo main1 = taskContainer.getTaskMap().get(TaskType.MAIN).get(1);
        TaskInfo main2 = taskContainer.getTaskMap().get(TaskType.MAIN).get(2);
        // 主线1 step1001(k2=0通配) +2
        assertEquals(2L, stepValue(main1, 1001));
        // 主线2 step1002(k2=100精确匹配) +2
        assertEquals(2L, stepValue(main2, 1002));
    }

    /** 事件 k2 不匹配：精确配置不被累加，通配配置照常累加 */
    @Test
    public void triggerNotMatchK2() {
        taskContainer.rebuild();
        // 击杀怪物[200]，不满足怪物100的要求
        printTaskDetail("trigger(1, 200, 0, 2) 之前");
        TaskTrigger.of(taskContainer, 1, 200, 0, 2);
        printTaskDetail("trigger(1, 200, 0, 2) 之后");

        TaskInfo main1 = taskContainer.getTaskMap().get(TaskType.MAIN).get(1);
        TaskInfo main2 = taskContainer.getTaskMap().get(TaskType.MAIN).get(2);
        // 主线1 step1001(k2=0通配) +2
        assertEquals(2L, stepValue(main1, 1001));
        // 主线2 step1002(k2=100 vs 200 不匹配) 不变
        assertEquals(0L, stepValue(main2, 1002));
    }

    /** 事件 k3 匹配：k3 精确匹配命中，k3 不同不累加，k3=0 通配 */
    @Test
    public void triggerK3Match() {
        taskContainer.rebuild();
        // 击杀怪物[100] 且带buff[5]
        printTaskDetail("trigger(1, 100, 5, 1) 之前");
        TaskTrigger.of(taskContainer, 1, 100, 5, 1);
        printTaskDetail("trigger(1, 100, 5, 1) 之后");

        TaskInfo main2 = taskContainer.getTaskMap().get(TaskType.MAIN).get(2);
        TaskInfo main3 = taskContainer.getTaskMap().get(TaskType.MAIN).get(3);
        // 主线2 step1002(k3=0通配) +1
        assertEquals(1L, stepValue(main2, 1002));
        // 主线3 step1004(k3=5精确匹配) +1
        assertEquals(1L, stepValue(main3, 1004));

        // 击杀怪物[100] 但带buff[6]：主线3 的 k3=5 不匹配
        printTaskDetail("trigger(1, 100, 6, 1) 之前");
        TaskTrigger.of(taskContainer, 1, 100, 6, 1);
        printTaskDetail("trigger(1, 100, 6, 1) 之后");
        assertEquals(1L, stepValue(main3, 1004));
    }

    /** 事件 k1 不匹配：整个分组不存在的任务不受影响 */
    @Test
    public void triggerNotMatchK1() {
        taskContainer.rebuild();
        // 触发副本通关事件，当前没有 k1=2 的未完成任务
        printTaskDetail("trigger(2, 2001, 0, 1) 之前");
        TaskTrigger.of(taskContainer, 2, 2001, 0, 1);
        printTaskDetail("trigger(2, 2001, 0, 1) 之后");

        for (Map<Integer, TaskInfo> infoMap : taskContainer.getTaskMap().values()) {
            for (TaskInfo taskInfo : infoMap.values()) {
                for (Long value : taskInfo.getTaskStepMap().values()) {
                    assertEquals(0L, value);
                }
            }
        }
    }

    /** 已完成任务被 rebuild 过滤，不再参与事件累加 */
    @Test
    public void rebuildFilterFinish() {
        TaskInfo main2 = taskContainer.getTaskMap().get(TaskType.MAIN).get(2);
        main2.setFinish(true);
        taskContainer.rebuild();

        MultiValuedMap<Integer, TaskInfo> immutableTaskMap = taskContainer.getImmutableTaskMap();
        // k1=1 分组只剩 主线1、主线3
        assertEquals(2, immutableTaskMap.get(1).size());

        printTaskDetail("trigger(1, 100, 0, 5) 之前");
        TaskTrigger.of(taskContainer, 1, 100, 0, 5);
        printTaskDetail("trigger(1, 100, 0, 5) 之后");
        // 已完成的主线2 进度不再累加
        assertEquals(0L, stepValue(main2, 1002));
    }

    /** 触发后进度达到配置目标，任务自动标记完成 */
    @Test
    public void triggerMarkFinish() {
        taskContainer.rebuild();
        TaskInfo main1 = taskContainer.getTaskMap().get(TaskType.MAIN).get(1);
        TaskInfo main3 = taskContainer.getTaskMap().get(TaskType.MAIN).get(3);
        // 主线3 只有 step1004(maxValue=2)，击杀怪物[100]带buff[5] 2 只即可完成
        TaskTrigger.of(taskContainer, 1, 100, 5, 2);
        printTaskDetail("trigger(1, 100, 5, 2) 之后");
        assertTrue(main3.isFinish());
        // 主线1 step1001(maxValue=10) 未达标，不完成
        assertTrue(!main1.isFinish());

        // 已完成任务在索引未 rebuild 时不再重复累加
        TaskTrigger.of(taskContainer, 1, 100, 5, 1);
        assertEquals(2L, stepValue(main3, 1004));
    }

    /** 多步骤任务：所有步骤都达标才标记完成 */
    @Test
    public void triggerMarkFinishMultiStep() {
        TaskInfo multi = task(5, TaskType.MAIN.getType(), new int[][]{{1001, 0}, {1002, 0}});
        taskContainer.getTaskMap().get(TaskType.MAIN).put(multi.getTaskId(), multi);
        taskContainer.rebuild();

        // 击杀怪物100 一次：step1001(通配)+1、step1002(精确)+1，均未达标
        TaskTrigger.of(taskContainer, 1, 100, 0, 1);
        assertTrue(!multi.isFinish());

        // 击杀怪物100 累计到 step1002 达标(5)，但 step1001 未达标(10)
        TaskTrigger.of(taskContainer, 1, 100, 0, 4);
        assertTrue(!multi.isFinish());

        // 继续击杀任意怪物，step1001 达标(10)，此时所有步骤达标
        TaskTrigger.of(taskContainer, 1, 0, 0, 5);
        printTaskDetail("多步骤任务完成 之后");
        assertTrue(multi.isFinish());
    }

    /** 进度钳制：累加不超过配置 maxValue，达到 maxValue 即标记完成，完成后不再累加 */
    @Test
    public void triggerProgressCapped() {
        taskContainer.rebuild();
        printTaskDetail("trigger(3, 0, 0, MAX_VALUE) 之前");
        TaskTrigger.of(taskContainer, 3, 0, 0, Long.MAX_VALUE);
        printTaskDetail("trigger(3, 0, 0, MAX_VALUE) 之后");

        TaskInfo daily1 = taskContainer.getTaskMap().get(TaskType.DAILY).get(4);
        // 日常1 step2001(maxValue=1) 进度被钳制到 1，并标记完成
        assertEquals(1L, stepValue(daily1, 2001));
        assertTrue(daily1.isFinish());

        // 已完成任务在索引未 rebuild 时不再重复累加
        TaskTrigger.of(taskContainer, 3, 0, 0, 1);
        printTaskDetail("trigger(3, 0, 0, 1) 之后");
        assertEquals(1L, stepValue(daily1, 2001));
    }

}
