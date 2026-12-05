package ar.edu.itba.client.utils;

import ar.edu.itba.api.City;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class VancouverCSVParser extends CSVParser {
    // The Vancouver files are plain ASCII, so UTF-8 reads them as they are
    private static final Charset CHARSET = StandardCharsets.UTF_8;
    private static final Map<TreeHeaders, String> treeHeaders = new HashMap<>();
    private static final Map<CityHeaders, String> cityHeaders = new HashMap<>();
    static {
        {
            treeHeaders.put(TreeHeaders.CITY, "NEIGHBOURHOOD_NAME");
            treeHeaders.put(TreeHeaders.STREET, "STD_STREET");
            treeHeaders.put(TreeHeaders.SCIENTIFIC_NAME, "COMMON_NAME");
            treeHeaders.put(TreeHeaders.DIAMETER, "DIAMETER");

            cityHeaders.put(CityHeaders.NAME, "nombre");
            cityHeaders.put(CityHeaders.POPULATION, "habitantes");
        }
    }

    public VancouverCSVParser() {
        super(CHARSET);
    }

    @Override
    public void parseTrees(String filepath) throws IOException {
        super.parseTrees(filepath, City.VANCOUVER, treeHeaders);
    }

    @Override
    public void parseCities(String filepath) throws IOException {
        super.parseCities(filepath, cityHeaders);
    }
}
