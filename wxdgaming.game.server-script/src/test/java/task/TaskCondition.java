package task;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 任务进度
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 13:35
 **/
@Getter
@Setter
@ToString
public class TaskCondition {
    private int step;
    private int k1;
    private int k2;
    private int k3;
    private long maxValue;

    public TaskCondition() {
    }

    public TaskCondition(int k1, int k2, int k3) {
        this.k1 = k1;
        this.k2 = k2;
        this.k3 = k3;
    }

    public boolean checkEquals(TaskCondition that) {
        if (getK1() != that.getK1())
            return false;
        if (this.getK2() != 0 && that.getK2() != 0 && this.getK2() != that.getK2())
            return false;
        if (this.getK3() != 0 && that.getK3() != 0 && this.getK3() != that.getK3())
            return false;
        return true;
    }

    @Override public final boolean equals(Object o) {
        if (!(o instanceof TaskCondition that)) return false;

        return getK1() == that.getK1() && getK2() == that.getK2() && getK3() == that.getK3();
    }

    @Override public int hashCode() {
        int result = getK1();
        result = 31 * result + getK2();
        result = 31 * result + getK3();
        return result;
    }
}
