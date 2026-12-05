package ar.edu.itba.api.mapreduce.collators;

import ar.edu.itba.api.queryResults.Query3Result;
import com.hazelcast.mapreduce.Collator;

import java.util.*;

public class TopNCollator implements Collator<Map.Entry<String, Double>, Map<String, Double>> {
    long qtyToShow;

    public TopNCollator(long qtyToShow) {
        this.qtyToShow = qtyToShow;
    }

    // Sorts in the output order (truncated average descending, then species) before keeping the first n,
    // so a tie at the printed value is cut alphabetically
    @Override
    public Map<String, Double> collate(Iterable<Map.Entry<String, Double>> iterable) {
        List<Query3Result> list = new ArrayList<>();
        for (Map.Entry<String, Double> entry : iterable){
            list.add(new Query3Result(entry.getKey(), entry.getValue()));
        }
        Collections.sort(list);

        Map<String, Double> map = new HashMap<>();
        for (int i = 0; i < qtyToShow && i < list.size(); i++){
            map.put(list.get(i).getSpecies(), list.get(i).getDiameterAverage());
        }
        return map;
    }
}
