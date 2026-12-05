package ar.edu.itba.client.utils;

import ar.edu.itba.api.queryResults.Query3Result;
import ar.edu.itba.api.utils.DecimalUtils;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.util.Collection;

public class Query3Writer extends QueryWriter {
    private static final String[] HEADERS = {"NOMBRE_CIENTIFICO", "PROMEDIO_DIAMETRO"};

    private final CSVPrinter printer;

    public Query3Writer(String outPath) throws IOException {
        this.printer = this.getPrinter(outPath, 3);
    }

    public void write(Collection<Query3Result> results) throws IOException {
        for (Query3Result result : results) {
            // Truncated to 2 decimals, the same value the results are sorted by
            this.printer.printRecord(result.getSpecies(), DecimalUtils.format(result.getDiameterAverage()));
        }
        this.printer.flush();
    }

    protected final String[] getHeaders() {
        return HEADERS;
    }
}
