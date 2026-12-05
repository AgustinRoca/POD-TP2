package ar.edu.itba.client.utils;

import ar.edu.itba.api.queryResults.Query1Result;
import ar.edu.itba.api.utils.DecimalUtils;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.util.Collection;

public class Query1Writer extends QueryWriter {
    private static final String[] HEADERS = {"BARRIO", "ARBOLES_POR_HABITANTE"};

    private final CSVPrinter printer;

    public Query1Writer(String outPath) throws IOException {
        this.printer = this.getPrinter(outPath, 1);
    }

    public void write(Collection<Query1Result> results) throws IOException {
        for (Query1Result result : results) {
            // Truncated to 2 decimals, the same value the results are sorted by
            String treesPerPerson = DecimalUtils.format(result.getTreesPerPerson());
            System.out.println(result.getNeighbourhood() + ": " + treesPerPerson);
            this.printer.printRecord(result.getNeighbourhood(), treesPerPerson);
        }
        this.printer.flush();
    }

    protected final String[] getHeaders() {
        return HEADERS;
    }
}
