package ar.edu.itba.api.mapreduce.reducers;

import com.hazelcast.mapreduce.Reducer;
import org.junit.Assert;
import org.junit.Test;

// The reducer on its own, with diameters that have decimals, as Vancouver's do
public class AverageReducerTest {

    private static double average(double... diameters) {
        Reducer<Double, Double> reducer = new AverageReducerFactory().newReducer("LEYLAND CYPRESS");
        reducer.beginReduce();
        for (double diameter : diameters) {
            reducer.reduce(diameter);
        }
        return reducer.finalizeReduce();
    }

    @Test
    public void keepsTheDecimalsOfEveryDiameter() {
        Assert.assertEquals(37.25, average(37.5, 37.25, 37.0, 37.25), 0.0);
    }

    @Test
    public void averagesDiametersBelowOne() {
        Assert.assertEquals(0.5, average(0.5, 0.25, 0.75), 0.0);
    }

    @Test
    public void averagesWholeDiameters() {
        Assert.assertEquals(15.666666666666666, average(11, 15, 21), 1e-12);
    }
}
