package ar.edu.itba.client.queries;

import ar.edu.itba.api.Tree;
import ar.edu.itba.api.queryResults.Query3Result;
import ar.edu.itba.api.mapreduce.collators.TopNCollator;
import ar.edu.itba.api.mapreduce.mappers.SpeciesDiameterMapper;
import ar.edu.itba.api.mapreduce.reducers.AverageReducerFactory;
import ar.edu.itba.client.utils.ClusterNames;
import com.hazelcast.client.HazelcastClient;
import com.hazelcast.client.config.ClientConfig;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.ICompletableFuture;
import com.hazelcast.core.IList;
import com.hazelcast.mapreduce.Job;
import com.hazelcast.mapreduce.JobTracker;
import com.hazelcast.mapreduce.KeyValueSource;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class Query3 {
    public static final String JOB_TRACKER = "biggest-tree-species";

    private final ICompletableFuture<Map<String, Double>> result;

    public Query3 (HazelcastInstance hz, long qtyToShow) {
        JobTracker jobTracker = hz.getJobTracker(JOB_TRACKER);
        final IList<Tree> trees = hz.getList(ClusterNames.TREE_LIST);
        final KeyValueSource<String, Tree> source = KeyValueSource.fromList(trees);

        final Job<String, Tree> job = jobTracker.newJob(source);
        result = job
                .mapper(new SpeciesDiameterMapper())
                .reducer(new AverageReducerFactory())
                .submit(new TopNCollator(qtyToShow));
    }

    public List<Query3Result> getResult() throws ExecutionException, InterruptedException {
        // Wait and retrieve the result
        Map<String, Double> ans = result.get();

        List<Query3Result> list = Query3Result.listFrom(ans);
        Collections.sort(list);
        return list;
    }
}
