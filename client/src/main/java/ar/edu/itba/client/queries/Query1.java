package ar.edu.itba.client.queries;

import ar.edu.itba.api.Tree;
import ar.edu.itba.api.queryResults.Query1Result;
import ar.edu.itba.api.mapreduce.collators.TreesPerPersonCollator;
import ar.edu.itba.api.mapreduce.combiners.StringCountCombinerFactory;
import ar.edu.itba.api.mapreduce.mappers.NeighbourCountMapper;
import ar.edu.itba.api.mapreduce.reducers.NeighbourCountReducerFactory;
import ar.edu.itba.client.utils.ClusterNames;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.ICompletableFuture;
import com.hazelcast.core.IList;
import com.hazelcast.core.IMap;
import com.hazelcast.mapreduce.Job;
import com.hazelcast.mapreduce.JobTracker;
import com.hazelcast.mapreduce.KeyValueSource;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class Query1 {
    public static final String JOB_TRACKER = "trees-per-person";

    private final ICompletableFuture<Map<String, Double>> result;

    public Query1(HazelcastInstance hz) {
        JobTracker jobTracker = hz.getJobTracker(JOB_TRACKER);
        final IMap<String, Long> populations = hz.getMap(ClusterNames.POPULATIONS_MAP);
        final IList<Tree> trees = hz.getList(ClusterNames.TREE_LIST);
        final KeyValueSource<String, Tree> source = KeyValueSource.fromList(trees);

        final Job<String, Tree> job = jobTracker.newJob(source);
        result = job
                .mapper(new NeighbourCountMapper())
                .combiner(new StringCountCombinerFactory())
                .reducer(new NeighbourCountReducerFactory())
                .submit(new TreesPerPersonCollator(populations));
    }

    public List<Query1Result> getResult() throws ExecutionException, InterruptedException {
        // Wait and retrieve the result
        Map<String, Double> ans = result.get();

        List<Query1Result> list = Query1Result.listFrom(ans);
        Collections.sort(list);
        return list;
    }
}
