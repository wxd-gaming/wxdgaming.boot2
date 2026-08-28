package bag;

import lombok.Getter;
import org.slf4j.helpers.MessageFormatter;

/**
 * 操作原因
 * <p> 添加/扣除道具时的操作原因记录，便于追踪获得道具和扣除道具的来源
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-27 17:41
 **/
@Getter
public class Reason {

    /** 未知原因 */
    public static final Reason UNKNOWN = of("未知原因");

    private final String msg;

    public Reason(String msg) {
        this.msg = msg;
    }

    /**
     * 带占位符的原因, 如: Reason.of("任务完成奖励, taskId:{}", taskId)
     *
     * @param msg  原因描述, 支持 {} 占位符
     * @param args 占位符参数
     */
    public static Reason of(String msg, Object... args) {
        if (args == null || args.length == 0) {
            return new Reason(msg);
        }
        return new Reason(MessageFormatter.basicArrayFormat(msg, args));
    }

    @Override public String toString() {
        return msg;
    }
}
