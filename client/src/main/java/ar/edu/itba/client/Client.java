package ar.edu.itba.client;

import ar.edu.itba.api.Tree;
import ar.edu.itba.api.queryResults.*;
import ar.edu.itba.api.utils.CommandUtils;
import ar.edu.itba.client.queries.*;
import ar.edu.itba.client.utils.*;
import com.hazelcast.client.HazelcastClient;
import com.hazelcast.client.config.ClientConfig;
import com.hazelcast.client.config.ClientNetworkConfig;
import com.hazelcast.config.GroupConfig;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.IList;
import com.hazelcast.core.IMap;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.ParseException;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.layout.PatternLayout;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;

import static ar.edu.itba.api.utils.CommandUtils.JAVA_OPT;
import static ar.edu.itba.client.utils.CSVUtils.CSV_EXTENSION;

public class Client {
    private static Logger logger;

    //all the option/parameters/properties
    private static final String QUERY_OPT = "query";
    private static final String CITY_OPT = "city";
    private static final String NODES_ADDRS_OPT = "addresses";
    private static final String IN_PATH_OPT = "inPath";
    private static final String OUT_PATH_OPT = "outPath";
    private static final String MIN_OPT = "min";
    private static final String N_OPT = "n";
    private static final String NAME_OPT = "name";

    private static final String CABA_CITY = "BUE";
    private static final String VANCOUVER_CITY = "VAN";

    private static final String TREES_FILENAME = "arboles";
    private static final String CITIES_FILENAME = "barrios";

    private static final String TIME_FILENAME = "time";
    private static final String TXT_EXTENSION = "txt";

    // Job tracker of each query, by query number - 1
    private static final String[] JOB_TRACKERS = {
            Query1.JOB_TRACKER, Query2.JOB_TRACKER, Query3.JOB_TRACKER, Query4.JOB_TRACKER, Query5.JOB_TRACKER
    };

    private static final String USAGE = "Usage: queryN -Dcity=BUE|VAN -Daddresses='xx.xx.xx.xx:XXXX;yy.yy.yy.yy:YYYY'"
            + " -DinPath=directory -DoutPath=directory, plus -Dmin=n for queries 2 and 4, -Dn=n for query 3"
            + " and -Dname=species for query 4";

    public static void main(String[] args) throws IOException, ExecutionException, InterruptedException {

        //get properties from command line, checking them all before connecting
        Properties props;
        try {
            props = parseCommandLine(args);
        } catch (ParseException | IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println(USAGE);
            System.exit(1);
            return;
        }
        int query = Integer.parseInt(props.getProperty(QUERY_OPT));

        createLogger(FileUtils.formatFilePath(props.getProperty(OUT_PATH_OPT), TIME_FILENAME + props.getProperty(QUERY_OPT), TXT_EXTENSION));
        logger.info("Start");

        //get addresses
        String[] clientAddresses = props.getProperty(NODES_ADDRS_OPT).split(";");

        HazelcastInstance hz = connect(clientAddresses);
        // Whatever happens from here on, remove this client's objects and shut the client down
        try {
            logger.info("Inicio de lectura de archivos");
            loadFiles(props, hz);
            logger.info("Fin de lectura de archivos");

            logger.info("Inicio map/reduce");
            runQuery(props, hz);
            logger.info("Fin map/reduce");
        } finally {
            disconnect(hz, query);
        }
    }

    private static void runQuery(Properties props, HazelcastInstance hz) throws InterruptedException, ExecutionException, IOException {
        int query = Integer.parseInt(props.getProperty(QUERY_OPT));
        String outPath = props.getProperty(OUT_PATH_OPT);

        switch (query) {
            case 1:
                Query1 query1 = new Query1(hz);
                List<Query1Result> results1 = query1.getResult();
                Query1Writer query1Writer = new Query1Writer(outPath);
                query1Writer.write(results1);
                break;
            case 2:
                Query2 query2 = new Query2(hz, Long.parseLong(props.getProperty(MIN_OPT)));
                List<Query2Result> results2 = query2.getResult();
                Query2Writer query2Writer = new Query2Writer(outPath);
                query2Writer.write(results2);
                break;
            case 3:
                Query3 query3 = new Query3(hz, Long.parseLong(props.getProperty(N_OPT)));
                List<Query3Result> results3 = query3.getResult();
                Query3Writer query3Writer = new Query3Writer(outPath);
                query3Writer.write(results3);
                break;
            case 4:
                Query4 query4 = new Query4(hz, props.getProperty(NAME_OPT), Long.parseLong(props.getProperty(MIN_OPT)));
                List<Query4Result> results4 = query4.getResult();
                Query4Writer query4Writer = new Query4Writer(outPath);
                query4Writer.write(results4);
                break;
            case 5:
                Query5 query5 = new Query5(hz);
                List<Query5Result> results5 = query5.getResult();
                Query5Writer query5Writer = new Query5Writer(outPath);
                query5Writer.write(results5);
                break;
        }
    }

    private static void loadFiles(Properties props, HazelcastInstance hz) throws IOException {
        String city = props.getProperty(CITY_OPT);
        CSVParser csvParser;
        if (city.equals(CABA_CITY)) {
            csvParser = new CABACSVParser();
        } else if (city.equals(VANCOUVER_CITY)) {
            csvParser = new VancouverCSVParser();
        } else {
            throw new IllegalArgumentException("Supplied city value is unsupported: " + city);
        }
        csvParser.parseTrees(FileUtils.formatFilePath(props.getProperty(IN_PATH_OPT), TREES_FILENAME + city, CSV_EXTENSION));

        //load tree list provided above, emptying first whatever a run that failed may have left in it
        IList<Tree> iTreeList = hz.getList(ClusterNames.TREE_LIST);
        iTreeList.clear();
        iTreeList.addAll(csvParser.getTrees());

        //if query1 add the population map
        if(props.getProperty(QUERY_OPT).equals("1")){
            csvParser.parseCities(FileUtils.formatFilePath(props.getProperty(IN_PATH_OPT), CITIES_FILENAME + city, CSV_EXTENSION));

            IMap<String, Long> populationsIMap = hz.getMap(ClusterNames.POPULATIONS_MAP);
            populationsIMap.clear();
            populationsIMap.putAll(csvParser.getPopulation());
        }
    }

    private static HazelcastInstance connect(String[] clientAddresses) {
        // Config and get hazelcast instance
        logger.info("tp2hazelcast Client Starting ...");
        ClientConfig cfg = new ClientConfig();
        GroupConfig groupConfig = cfg.getGroupConfig();
        groupConfig.setName("tp2-g5");
        groupConfig.setPassword("angi"); //AgusNicoGuidoIgnacio --> ANGI
        ClientNetworkConfig clientNetworkConfig = cfg.getNetworkConfig();
        for (String addr : clientAddresses) {
            if(addr.charAt(0) == '\''){
                addr = addr.substring(1);
            }
            if(addr.charAt(addr.length() - 1) == '\''){
                addr = addr.substring(0, addr.length() - 1);
            }
            System.out.println(addr);
            clientNetworkConfig.addAddress(addr);
        }

        return HazelcastClient.newHazelcastClient(cfg);
    }

    // Destroys only this client's objects (the tree list, the populations map and the query's job tracker), not
    // the rest of the cluster's, and always shuts the client down
    private static void disconnect(HazelcastInstance hz, int query) {
        try {
            hz.getList(ClusterNames.TREE_LIST).destroy();
            if (query == 1) {
                hz.getMap(ClusterNames.POPULATIONS_MAP).destroy();
            }
            hz.getJobTracker(JOB_TRACKERS[query - 1]).destroy();
        } catch (RuntimeException e) {
            System.err.println("Could not remove the client's objects from the cluster: " + e.getMessage());
        } finally {
            // disconnect from cluster
            hz.shutdown();
        }
    }

    //TODO: check this vs System.getProperty("property name");
    private static Properties parseCommandLine(String[] args) throws ParseException {
        // Every parameter is a -Dkey=value pair of the same Commons CLI option "D", so Commons CLI can't tell which
        // ones are missing: validateProperties checks them
        Option propertiesOption = new Option(JAVA_OPT, "query parameters, as -Dkey=value");

        //return the properties given
        Properties properties = CommandUtils.parseCommandLine(args, propertiesOption);
        validateProperties(properties);
        return properties;
    }

    // Checks the parameters every query needs and the ones of the chosen query, and that the input files are there.
    // Throws IllegalArgumentException with a message for the user.
    static void validateProperties(Properties props) {
        for (String option : new String[]{QUERY_OPT, CITY_OPT, NODES_ADDRS_OPT, IN_PATH_OPT, OUT_PATH_OPT}) {
            requireOption(props, option);
        }

        String queryValue = props.getProperty(QUERY_OPT);
        if (!queryValue.matches("[1-5]")) {
            throw new IllegalArgumentException("-Dquery must be 1, 2, 3, 4 or 5, not '" + queryValue + "'");
        }
        int query = Integer.parseInt(queryValue);

        String city = props.getProperty(CITY_OPT);
        if (!city.equals(CABA_CITY) && !city.equals(VANCOUVER_CITY)) {
            throw new IllegalArgumentException("-D" + CITY_OPT + " must be " + CABA_CITY + " or " + VANCOUVER_CITY + ", not '" + city + "'");
        }
        if (props.getProperty(NODES_ADDRS_OPT).trim().isEmpty()) {
            throw new IllegalArgumentException("-D" + NODES_ADDRS_OPT + " is empty");
        }

        if (query == 2 || query == 4) {
            requireNonNegativeNumber(props, MIN_OPT);
        }
        if (query == 3) {
            requireNonNegativeNumber(props, N_OPT);
        }
        if (query == 4 && requireOption(props, NAME_OPT).isEmpty()) {
            throw new IllegalArgumentException("-D" + NAME_OPT + " is empty");
        }

        String inPath = props.getProperty(IN_PATH_OPT);
        requireFile(FileUtils.formatFilePath(inPath, TREES_FILENAME + city, CSV_EXTENSION));
        if (query == 1) {
            requireFile(FileUtils.formatFilePath(inPath, CITIES_FILENAME + city, CSV_EXTENSION));
        }
    }

    private static String requireOption(Properties props, String option) {
        String value = props.getProperty(option);
        if (value == null) {
            throw new IllegalArgumentException("missing -D" + option);
        }
        return value;
    }

    private static void requireNonNegativeNumber(Properties props, String option) {
        String value = requireOption(props, option);
        try {
            if (Long.parseLong(value) >= 0) {
                return;
            }
        } catch (NumberFormatException e) {
            // reported below
        }
        throw new IllegalArgumentException("-D" + option + " must be a non-negative integer, not '" + value + "'");
    }

    private static void requireFile(String filepath) {
        Path path = Paths.get(filepath);
        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("input file " + path.toAbsolutePath()
                    + " not found: -D" + IN_PATH_OPT + " must be the directory with the CSV files");
        }
    }

    private static void createLogger(String logFilePath) {
        final LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
        final Configuration config = ctx.getConfiguration();
        Layout layout = PatternLayout.createLayout(PatternLayout.SIMPLE_CONVERSION_PATTERN, null, config,
                null,null, false, false, null, null);
        Appender appender = FileAppender.createAppender(logFilePath, "false", "false", "File", "true",
                "false", "false", "4000", layout, null, "false", null, config);
        appender.start();
        config.addAppender(appender);
        AppenderRef ref = AppenderRef.createAppenderRef("File", null, null);
        AppenderRef[] refs = new AppenderRef[] {ref};
        LoggerConfig loggerConfig = LoggerConfig.createLogger(false, Level.INFO, "Client",
                "true", refs, null, config, null );
        loggerConfig.addAppender(appender, null, null);
        config.addLogger("Client", loggerConfig);
        ctx.updateLoggers();
        logger = ctx.getLogger("Client");
    }
}
