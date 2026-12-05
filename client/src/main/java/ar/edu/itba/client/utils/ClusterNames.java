package ar.edu.itba.client.utils;

// Distributed objects the client loads its data into. The client empties them before loading and destroys them,
// together with its query's job tracker, when it ends; nothing else in the cluster is touched.
public abstract class ClusterNames {
    public static final String TREE_LIST = "tree-list";
    public static final String POPULATIONS_MAP = "populations-map";
}
