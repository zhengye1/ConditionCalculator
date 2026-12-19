import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 放铳条件的役满名称应按和牌方（被放铳的人）是否亲家判断。
 * 场景：WRC-R，北亲，东家视角，目标前3，四家同为25000。
 */
public class DealInLabelTest {

    @Test
    void dealInToDealerShowsYakumanName() {
        Double[] starting = {80.0, 0.0, 0.0, 0.0};
        Integer[] score = {25000, 25000, 25000, 25000};
        String out = ConditionCalculation.calculateCondition(starting, score, 0, 0, 0, 3, new WRCRRule(),
                new String[]{"东", "南", "西", "北"}, false, 3);
        assertTrue(out.contains("对北放铳\t役满以下\n"), out);
        assertFalse(out.contains("对北放铳\t48000"), out);
    }
}
