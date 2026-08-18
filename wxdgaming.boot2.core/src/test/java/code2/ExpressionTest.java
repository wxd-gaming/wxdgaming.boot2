package code2;

import com.google.common.base.Supplier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.RepeatedTest;
import wxdgaming.boot2.core.loader.ClassInfo;
import wxdgaming.boot2.core.loader.JavaCoderCompile;
import wxdgaming.boot2.core.util.RandomUtils;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExpressionTest {

    public static final AtomicLong atomicLong = new AtomicLong();

    public class E1 implements Expression {
        @Override
        public double calculate(Map<String, Number> params) {
            return 0;
        }
    }

    static String hpFormula = """
            #max(#floor(#baseHP * (1 + #hpRatio) * (1 + (#level - 1) * 0.08) * #buffMult) - #dmg, #minHP)""";

    static Expression expression = null;


    public int i1() {
        return RandomUtils.random(1, 1000);
    }

    public static void parseFormula() throws Exception {
        Map<String, String> functionMapping = Map.of(
                "max", "Math.max",
                "min", "Math.min",
                "floor", "Math.floor",
                "ceil", "Math.ceil",
                "round", "Math.round"
        );
        Pattern pattern = Pattern.compile("#([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = pattern.matcher(hpFormula);

        List<String> list = new ArrayList<>();
        while (matcher.find()) {
            list.add(matcher.group(1));
        }
        String temp = hpFormula;
        for (String formula : list) {
            String string = functionMapping.get(formula);
            if (string != null) {
                temp = temp.replace("#" + formula, string);
            } else {
                temp = temp.replace("#" + formula, """
                        params.get("%s").doubleValue()""".formatted(formula));
            }
        }

        String classBody = """
                    import %s;
                    import java.util.Map;
                
                    public class E%s implements Expression {
                        @Override
                        public double calculate(Map<String, Number> params) {
                            return %s;
                        }
                    }
                """.formatted(Expression.class.getName(), atomicLong.incrementAndGet(), temp);

        System.out.println(classBody);

        JavaCoderCompile javaCoderCompile = new JavaCoderCompile();
        javaCoderCompile.parentClassLoader(ExpressionTest.class.getClassLoader());
        javaCoderCompile.compilerCode(classBody);
        Collection<ClassInfo> allClass = javaCoderCompile.toAllClass();
        expression = allClass.iterator().next().newInstance();
    }


    Supplier<Integer> integerCopier;

    @BeforeAll
    public static void before() throws Exception {
        parseFormula();
    }

    @RepeatedTest(10)
    public void t1() throws Exception {
        double calculate = 0;
        for (int i = 0; i < 10000; i++) {
            Map<String, Number> ctx3 = new HashMap<>();
            ctx3.put("baseHP", 100.0);
            ctx3.put("hpRatio", 0.0);
            ctx3.put("level", 1);
            ctx3.put("buffMult", 1.0);
            ctx3.put("dmg", 0.0);
            ctx3.put("minHP", 0.0);
            calculate = expression.calculate(ctx3);
        }
        System.out.println(calculate);
    }


    @RepeatedTest(10)
    public void t2() throws Exception {
        Object invoke = null;
        for (int i = 0; i < 10000; i++) {
            invoke = integerCopier.get();
        }
        System.out.println(invoke);
    }

}
