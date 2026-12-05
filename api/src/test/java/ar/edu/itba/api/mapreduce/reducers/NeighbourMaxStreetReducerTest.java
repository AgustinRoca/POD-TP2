package ar.edu.itba.api.mapreduce.reducers;

import com.hazelcast.map.impl.MapEntrySimple;
import com.hazelcast.mapreduce.Reducer;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

// The reducer on its own, fed several combiner chunks for one neighbourhood (one street -> count map per chunk)
public class NeighbourMaxStreetReducerTest {

    @SafeVarargs
    private static MapEntrySimple<String, Long> reduce(Map<String, Long>... chunks) {
        Reducer<Map<String, Long>, MapEntrySimple<String, Long>> reducer =
                new NeighbourMaxStreetReducerFactory().newReducer("11");
        reducer.beginReduce();
        for (Map<String, Long> chunk : chunks) {
            reducer.reduce(chunk);
        }
        return reducer.finalizeReduce();
    }

    private static Map<String, Long> chunk(Object... streetsAndCounts) {
        Map<String, Long> map = new HashMap<>();
        for (int i = 0; i < streetsAndCounts.length; i += 2) {
            map.put((String) streetsAndCounts[i], ((Number) streetsAndCounts[i + 1]).longValue());
        }
        return map;
    }

    @Test
    public void addsUpTheCountsOfEveryChunk() {
        // B has the largest count inside a single chunk, A the most trees overall
        MapEntrySimple<String, Long> max = reduce(chunk("A", 900, "B", 100), chunk("B", 1000), chunk("A", 900, "C", 50));
        Assert.assertEquals("A", max.getKey());
        Assert.assertEquals(1800L, max.getValue().longValue());
    }

    @Test
    public void severalStreetsSpreadOverManyChunks() {
        // Like comuna 11: a street with a burst in one chunk loses to one with a few trees in every chunk
        Map<String, Long>[] chunks = new Map[10];
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = chunk("Lamarca Emilio", 30, "Pareja", 10 + i, "Cuenca", 5);
        }
        chunks[3].put("Concordia", 46L);
        MapEntrySimple<String, Long> max = reduce(chunks);
        Assert.assertEquals("Lamarca Emilio", max.getKey());
        Assert.assertEquals(300L, max.getValue().longValue());
    }

    @Test
    public void aTieGoesToTheAlphabeticallyFirstStreet() {
        // Zapiola, Melo and Arcos all end up with 5 trees, each reaching it in a different chunk
        MapEntrySimple<String, Long> max = reduce(chunk("Zapiola", 5, "Melo", 3), chunk("Melo", 2, "Arcos", 1), chunk("Arcos", 4));
        Assert.assertEquals("Arcos", max.getKey());
        Assert.assertEquals(5L, max.getValue().longValue());
    }

    @Test
    public void aSingleChunkWithASingleStreet() {
        MapEntrySimple<String, Long> max = reduce(chunk("Montiel", 1));
        Assert.assertEquals("Montiel", max.getKey());
        Assert.assertEquals(1L, max.getValue().longValue());
    }
}
