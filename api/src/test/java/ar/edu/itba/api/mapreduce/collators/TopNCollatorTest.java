package ar.edu.itba.api.mapreduce.collators;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

public class TopNCollatorTest {

    @Test
    public void cutsATieAtThePrintedValueAlphabetically() {
        // Cactus and Livistrona australis are both 48.00; only one fits in the top 4
        Map<String, Double> averages = new LinkedHashMap<>();
        averages.put("Livistrona australis", 48.0);
        averages.put("Pinus pinaster", 49.0);
        averages.put("Cactus", 48.0);
        averages.put("Phytolacca dioica", 55.48809523809524);
        averages.put("Melia azedarach", 55.48100671140939);
        averages.put("Populus nigra", 47.5);

        Map<String, Double> top = new TopNCollator(4).collate(averages.entrySet());

        Assert.assertEquals(new HashSet<>(Arrays.asList("Phytolacca dioica", "Melia azedarach", "Pinus pinaster", "Cactus")),
                top.keySet());
        Assert.assertEquals(48.0, top.get("Cactus"), 0.0);
    }

    @Test
    public void cutsByTheTruncatedValue() {
        // 48.009 and 48.001 both print 48.00, so the alphabetical order decides, not the raw average
        Map<String, Double> averages = new LinkedHashMap<>();
        averages.put("Zelkova serrata", 48.009);
        averages.put("Acer negundo", 48.001);

        Assert.assertEquals(new HashSet<>(Arrays.asList("Acer negundo")),
                new TopNCollator(1).collate(averages.entrySet()).keySet());
    }

    @Test
    public void keepsEverythingWhenNIsLarger() {
        Map<String, Double> averages = new LinkedHashMap<>();
        averages.put("Cactus", 48.0);
        averages.put("Pinus pinaster", 49.0);

        Assert.assertEquals(2, new TopNCollator(10).collate(averages.entrySet()).size());
    }
}
