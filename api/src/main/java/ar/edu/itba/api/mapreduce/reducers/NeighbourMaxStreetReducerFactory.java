package ar.edu.itba.api.mapreduce.reducers;

import com.hazelcast.map.impl.MapEntrySimple;
import com.hazelcast.mapreduce.Reducer;
import com.hazelcast.mapreduce.ReducerFactory;

import java.util.HashMap;
import java.util.Map;

public class NeighbourMaxStreetReducerFactory implements ReducerFactory<String, Map<String, Long>, MapEntrySimple<String, Long>> {

    @Override
    public Reducer<Map<String, Long>, MapEntrySimple<String, Long>> newReducer(String key) {
        return new NeighbourMaxStreetReducerFactory.NeighbourMaxReducer();
    }

    private class NeighbourMaxReducer extends Reducer<Map<String, Long>, MapEntrySimple<String, Long>>{
        private Map<String, Long> streetCounts = new HashMap<>();

        @Override
        public void beginReduce() {
            streetCounts = new HashMap<>();
        }

        // Each value is the street -> count map of one combiner chunk, so the trees of a street can be spread over
        // several maps: add them all up before looking for the maximum
        @Override
        public void reduce(Map<String, Long> map) {
            for(Map.Entry<String, Long> entry : map.entrySet()){
                streetCounts.merge(entry.getKey(), entry.getValue(), Long::sum);
            }
        }

        // Street with the most trees; on a tie, the alphabetically first one
        @Override
        public MapEntrySimple<String, Long> finalizeReduce() {
            String maxStreet = null;
            long maxCount = 0;
            for(Map.Entry<String, Long> entry : streetCounts.entrySet()){
                long count = entry.getValue();
                if(maxStreet == null || count > maxCount || (count == maxCount && entry.getKey().compareTo(maxStreet) < 0)){
                    maxStreet = entry.getKey();
                    maxCount = count;
                }
            }
            return new MapEntrySimple<>(maxStreet, maxCount);
        }
    }
}
