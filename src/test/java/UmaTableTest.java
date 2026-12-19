import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 同分平分马点的 pattern 表必须等于基础马点（"1111"）对应顺位的平均值。
 * pattern 第 r 位数字 = 顺位 r 的人数，例如 "1201" = 1位1人、2位2人、4位1人。
 */
public class UmaTableTest {
    private static final double EPS = 1e-9;

    @Test
    void umaTablesAreSplitAverages() {
        for (Rule rule : List.of(new WRCRule(), new WRCRRule())) {
            double[] base = rule.getUma("1111");
            for (Map.Entry<String, double[]> e : rule.patterns.entrySet()) {
                String pattern = e.getKey();
                double[] uma = e.getValue();
                for (int r = 0; r < pattern.length(); r++) {
                    int k = pattern.charAt(r) - '0';
                    if (k == 0) continue;
                    double sum = 0;
                    for (int j = r; j < r + k; j++) sum += base[j];
                    double mean = sum / k;
                    for (int j = r; j < r + k; j++) {
                        assertEquals(mean, uma[j], EPS,
                                rule.getClass().getSimpleName() + " pattern " + pattern + " 位置 " + j);
                    }
                }
            }
        }
    }

    @Test
    void wrcr2020IsSplitEvenly() {
        assertArrayEquals(new double[]{20, 20, -20, -20}, new WRCRRule().getUma("2020"), EPS);
    }
}
