package ar.edu.itba.api.queryResults;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Queries 1 and 3 sort by the value truncated to 2 decimals, descending, then by name
public class QueryResultOrderTest {

    @Test
    public void query1TiesAtThePrintedValueGoAlphabetically() {
        List<Query1Result> results = new ArrayList<>(Arrays.asList(
                new Query1Result("STRATHCONA", 0.218435),
                new Query1Result("KENSINGTON-CEDAR COTTAGE", 0.222747),
                new Query1Result("GRANDVIEW-WOODLAND", 0.229923),
                new Query1Result("SUNSET", 0.231288)));
        Collections.sort(results);

        List<String> names = new ArrayList<>();
        for (Query1Result result : results) {
            names.add(result.getNeighbourhood());
        }
        // GRANDVIEW-WOODLAND and KENSINGTON-CEDAR COTTAGE are both 0.22
        Assert.assertEquals(Arrays.asList("SUNSET", "GRANDVIEW-WOODLAND", "KENSINGTON-CEDAR COTTAGE", "STRATHCONA"), names);
    }

    @Test
    public void query1ValuesWithTwoDecimalsAreNotCutShort() {
        // (long) (0.29 * 100) is 28, which made 0.29 tie with 0.2899
        List<Query1Result> results = new ArrayList<>(Arrays.asList(
                new Query1Result("A", 0.2899),
                new Query1Result("B", 0.29)));
        Collections.sort(results);
        Assert.assertEquals("B", results.get(0).getNeighbourhood());
    }

    @Test
    public void query3TiesAtThePrintedValueGoAlphabetically() {
        List<Query3Result> results = new ArrayList<>(Arrays.asList(
                new Query3Result("Vitis vinifera", 55.0),
                new Query3Result("Phytolacca dioica", 55.48809523809524),
                new Query3Result("Melia azedarach", 55.48100671140939),
                new Query3Result("Ficus macrophylla", 56.9)));
        Collections.sort(results);

        List<String> species = new ArrayList<>();
        for (Query3Result result : results) {
            species.add(result.getSpecies());
        }
        // Melia azedarach and Phytolacca dioica are both 55.48
        Assert.assertEquals(Arrays.asList("Ficus macrophylla", "Melia azedarach", "Phytolacca dioica", "Vitis vinifera"), species);
    }
}
