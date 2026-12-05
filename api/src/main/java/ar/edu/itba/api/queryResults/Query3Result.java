package ar.edu.itba.api.queryResults;

import ar.edu.itba.api.utils.DecimalUtils;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class Query3Result implements Comparable<Query3Result>{
    private final String species;
    private final double diameterAverage;

    public Query3Result(String species, double diameterAverage) {
        this.species = species;
        this.diameterAverage = diameterAverage;
    }

    public String getSpecies() {
        return species;
    }

    public double getDiameterAverage() {
        return diameterAverage;
    }

    public static List<Query3Result> listFrom(Map<String, Double> map){
        List<Query3Result> list = new LinkedList<>();
        for (String species: map.keySet()){
            list.add(new Query3Result(species, map.get(species)));
        }
        return list;
    }

    // Average diameter descending, then species ascending. The average is compared truncated to 2 decimals,
    // as it is printed, so species that print the same value come out alphabetically
    @Override
    public int compareTo(Query3Result o) {
        int r = DecimalUtils.truncate(o.diameterAverage).compareTo(DecimalUtils.truncate(diameterAverage));
        return r != 0 ? r : species.compareTo(o.species);
    }
}
