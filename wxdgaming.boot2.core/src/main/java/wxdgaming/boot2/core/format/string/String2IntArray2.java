package wxdgaming.boot2.core.format.string;

import org.apache.commons.lang3.StringUtils;
import wxdgaming.boot2.core.json.FastJsonUtil;

import java.util.function.Function;

public class String2IntArray2 {

    public static final int[][] EMPTY = new int[0][];

    public static final Function<String, int[][]> parse = new Function<String, int[][]>() {

        @Override
        public int[][] apply(String trim) {
            int[][] arrays;
            trim = trim.replace('|', ',');
            if (StringUtils.isNotBlank(trim)) {
                if (trim.startsWith("[") && trim.endsWith("]")) {
                    arrays = FastJsonUtil.parse(trim, int[][].class);
                } else {
                    String[] split = trim.split(";");
                    arrays = new int[split.length][];
                    for (int i = 0; i < split.length; i++) {
                        int[] ints = String2IntArray.parse.apply(split[i]);
                        arrays[i] = ints;
                    }
                }
            } else {
                arrays = EMPTY;
            }
            return arrays;
        }
    };

}
