import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 危险区间（别家互相放铳会令自己丢晋级资格的点数）测试。
 * 场景：WRC-R，北亲 All Last，东家视角，目标1位。
 */
public class DangerRangeTest {
    private static final Double[] STARTING = {135.4, 88.0, 102.3, 30.0};
    private static final Integer[] SCORE = {34800, 22100, 33600, 29500};
    private static final String[] NAMES = {"东", "南", "西", "北"};
    private static final int DEALER = 3;

    private static String danger(boolean kiriage) {
        return ConditionCalculation.calcDangerByOthersDealIn(
                STARTING, SCORE, 0, 0, 0, 1, new WRCRRule(), NAMES, kiriage, DEALER);
    }

    @Test
    void dangerRangeAlignedWithKiriage() {
        String out = danger(true);
        assertTrue(out.contains("南点西\t16000以上会丢晋级资格\n"), out);
        assertTrue(out.contains("南点北\t2倍役满以上会丢晋级资格\n"), out);
        assertFalse(out.contains("南点西\t12000"), out);
    }

    @Test
    void dangerRangeAlignedWithoutKiriage() {
        String out = danger(false);
        assertTrue(out.contains("南点西\t16000以上会丢晋级资格\n"), out);
        assertTrue(out.contains("南点北\t2倍役满以上会丢晋级资格\n"), out);
    }

    private static String print(List<Integer> list, int start, int end) {
        StringBuilder sb = new StringBuilder();
        ConditionCalculation.printDealInDangerRange(sb, list, start, end, false, "A", "B");
        return sb.toString();
    }

    @Test
    void printDangerRangeFormats() {
        List<Integer> list = List.of(1000, 2000, 3000, 4000);
        assertEquals("A点B\t2000会丢晋级资格\n", print(list, 1, 1));            // 中间单独一格
        assertEquals("A点B\t3000以上会丢晋级资格\n", print(list, 2, 3));        // 到最后一格
        assertEquals("A点B\t2000以下会丢晋级资格\n", print(list, 0, 1));        // 从第一格开始
        assertEquals("A点B\t2000以上3000以下会丢晋级资格\n", print(list, 1, 2));
    }
}
