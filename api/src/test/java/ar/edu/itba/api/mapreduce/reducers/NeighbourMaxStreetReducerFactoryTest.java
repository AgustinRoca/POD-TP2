package ar.edu.itba.api.mapreduce.reducers;

import ar.edu.itba.api.City;
import ar.edu.itba.api.Tree;
import ar.edu.itba.api.mapreduce.combiners.StreetCountCombinerFactory;
import ar.edu.itba.api.mapreduce.mappers.StreetCountMapper;
import com.hazelcast.client.HazelcastClient;
import com.hazelcast.config.Config;
import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.IList;
import com.hazelcast.map.impl.MapEntrySimple;
import com.hazelcast.mapreduce.Job;
import com.hazelcast.mapreduce.JobCompletableFuture;
import com.hazelcast.mapreduce.JobTracker;
import com.hazelcast.mapreduce.KeyValueSource;
import junit.framework.Assert;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class NeighbourMaxStreetReducerFactoryTest {
    private Collection<Tree> treesCollection = new ArrayList<Tree>();
    private HazelcastInstance hazelcast;
    private HazelcastInstance hazelcastClient;
    private JobTracker jobTracker;
    private IList<Tree> iTreeList;


    @Before
    public void initialize() {
        Config serverConfig = new Config();

        hazelcast = Hazelcast.newHazelcastInstance(serverConfig);
        hazelcastClient = HazelcastClient.newHazelcastClient();
        jobTracker = hazelcastClient.getJobTracker("trees-per-person");
        iTreeList = hazelcastClient.getList("tree-list");
        treesCollection.add(new Tree(City.CABA,"sp1","n1","st1",13.0));
        treesCollection.add(new Tree(City.CABA,"sp2","n2","st1",17.0));
        treesCollection.add(new Tree(City.CABA,"sp3","n1","st1",11.0));
        treesCollection.add(new Tree(City.CABA,"sp2","n3","st1",27.0));
        treesCollection.add(new Tree(City.CABA,"sp1","n1","st1",22.0));
        treesCollection.add(new Tree(City.CABA,"sp1","n4","st1",24.0));
        treesCollection.add(new Tree(City.CABA,"sp3","n1","st1",15.0));
        treesCollection.add(new Tree(City.CABA,"sp3","n5","st1",21.0));
        treesCollection.add(new Tree(City.CABA,"sp2","n3","st1",19.0));
        treesCollection.add(new Tree(City.CABA,"sp1","n2","st1",29.0));
    }

    @After
    public void shutdown() {
        hazelcast.shutdown();
        hazelcastClient.shutdown();
    }

    @Test
    public void getTotalQtyOfTreesByStreetOfEachNeighbourhood() throws ExecutionException, InterruptedException {
        iTreeList.addAll(this.treesCollection);
        final KeyValueSource<String, Tree> source = KeyValueSource.fromList(iTreeList);
        final Job<String, Tree> job = jobTracker.newJob(source);
        JobCompletableFuture<Map<String, MapEntrySimple<String, Long>>> result = job.mapper(new StreetCountMapper())
                .combiner(new StreetCountCombinerFactory())
                .reducer(new NeighbourMaxStreetReducerFactory()).submit();
        Map<String, MapEntrySimple<String, Long>> ans = result.get();
        Assert.assertEquals(ans.get("n1").getKey(),"st1");
        Assert.assertEquals(ans.get("n1").getValue().intValue(),4);
        Assert.assertEquals(ans.get("n2").getKey(),"st1");
        Assert.assertEquals(ans.get("n2").getValue().intValue(),2);
        Assert.assertEquals(ans.get("n3").getKey(),"st1");
        Assert.assertEquals(ans.get("n3").getValue().intValue(),2);
        Assert.assertEquals(ans.get("n4").getKey(),"st1");
        Assert.assertEquals(ans.get("n4").getValue().intValue(),1);
        Assert.assertEquals(ans.get("n5").getKey(),"st1");
        Assert.assertEquals(ans.get("n5").getValue().intValue(),1);

    }

    private static void addTrees(List<Tree> trees, String neighbourhood, String street, int quantity) {
        for (int i = 0; i < quantity; i++) {
            trees.add(new Tree(City.CABA, "sp1", neighbourhood, street, 20.0));
        }
    }

    // 3500 trees, so the combiners send several chunks of 1000. In n1, B has the biggest count inside one chunk
    // (1000) but A has the most trees (1800); n2 ends in a tie that goes to the alphabetically first street.
    @Test
    public void addsUpTheStreetCountsOfEveryChunk() throws ExecutionException, InterruptedException {
        List<Tree> trees = new ArrayList<Tree>();
        addTrees(trees, "n1", "A", 900);
        addTrees(trees, "n1", "B", 1100);
        addTrees(trees, "n1", "A", 900);
        addTrees(trees, "n2", "D", 100);
        addTrees(trees, "n2", "C", 300);
        addTrees(trees, "n2", "D", 200);
        iTreeList.addAll(trees);
        final KeyValueSource<String, Tree> source = KeyValueSource.fromList(iTreeList);
        final Job<String, Tree> job = jobTracker.newJob(source);
        JobCompletableFuture<Map<String, MapEntrySimple<String, Long>>> result = job.mapper(new StreetCountMapper())
                .combiner(new StreetCountCombinerFactory())
                .reducer(new NeighbourMaxStreetReducerFactory()).submit();
        Map<String, MapEntrySimple<String, Long>> ans = result.get();
        Assert.assertEquals("A", ans.get("n1").getKey());
        Assert.assertEquals(1800, ans.get("n1").getValue().intValue());
        Assert.assertEquals("C", ans.get("n2").getKey());
        Assert.assertEquals(300, ans.get("n2").getValue().intValue());
    }
}
