package wxdgaming.boot2.core.format.string;

import org.apache.commons.lang3.StringUtils;
import wxdgaming.boot2.core.json.FastJsonUtil;

import java.util.function.Function;

public class String2StringArray {

    public static final String[] EMPTY = new String[0];

    public static final Function<String, String[]> parse = new Function<String, String[]>() {
        @Override
        public String[] apply(String trim) {
            String[] arrays;
            trim = trim.replace('|', ',');
            if (StringUtils.isNotBlank(trim)) {
                if (trim.startsWith("[") && trim.endsWith("]")) {
                    arrays = FastJsonUtil.parse(trim, String[].class);
                } else {
                    arrays = trim.split("[，,|]");
                }
            } else {
                arrays = EMPTY;
            }
            return arrays;
        }
    };

}
