package code2;

import java.util.Map;

public interface Expression {
    double calculate(Map<String, Number> params);
}
