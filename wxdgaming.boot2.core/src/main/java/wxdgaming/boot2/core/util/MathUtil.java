package wxdgaming.boot2.core.util;

/**
 * 计算辅助
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-31 14:49
 **/
public class MathUtil {

    /** 饱和加法：溢出时不回绕，而是钳制到 int 边界 */
    public static long saturateAdd(int a, int b) {
        if (b > 0 && a > Integer.MAX_VALUE - b) return Integer.MAX_VALUE;
        if (b < 0 && a < Integer.MIN_VALUE - b) return Integer.MIN_VALUE;
        return a + b;
    }

    /** 饱和加法：溢出时不回绕，而是钳制到 long 边界 */
    public static long saturateAdd(long a, long b) {
        if (b > 0 && a > Long.MAX_VALUE - b) return Long.MAX_VALUE;
        if (b < 0 && a < Long.MIN_VALUE - b) return Long.MIN_VALUE;
        return a + b;
    }

}
