package ar.edu.itba.client.utils;

import ar.edu.itba.api.queryResults.Query1Result;
import ar.edu.itba.api.queryResults.Query2Result;
import ar.edu.itba.api.queryResults.Query3Result;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// The writers print the value the results are sorted by (truncated to 2 decimals), in UTF-8
public class QueryWritersTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private String read(String name) throws IOException {
        byte[] bytes = Files.readAllBytes(new File(folder.getRoot(), name).toPath());
        return new String(bytes, StandardCharsets.UTF_8);
    }

    @Test
    public void query1PrintsTheTruncatedValueItSortsBy() throws IOException {
        List<Query1Result> results = new ArrayList<>(Arrays.asList(
                new Query1Result("KITSILANO", 0.189383),
                new Query1Result("MOUNT PLEASANT", 0.193537),
                new Query1Result("GRANDVIEW-WOODLAND", 0.229923),
                new Query1Result("SUNSET", 0.231288),
                new Query1Result("KERRISDALE", 0.4960286225402504)));
        Collections.sort(results);

        new Query1Writer(folder.getRoot().getPath()).write(results);

        // Rounding would print GRANDVIEW-WOODLAND 0.23 below SUNSET 0.23 and KERRISDALE 0.50
        Assert.assertEquals("BARRIO;ARBOLES_POR_HABITANTE\n"
                + "KERRISDALE;0.49\n"
                + "SUNSET;0.23\n"
                + "GRANDVIEW-WOODLAND;0.22\n"
                + "MOUNT PLEASANT;0.19\n"
                + "KITSILANO;0.18\n", read("query1.csv"));
    }

    @Test
    public void query3PrintsTheTruncatedValueItSortsBy() throws IOException {
        List<Query3Result> results = new ArrayList<>(Arrays.asList(
                new Query3Result("Populus nigra `’Italica’", 31.5),
                new Query3Result("AMERICAN CHESTNUT", 33.857142857142854),
                new Query3Result("Phytolacca dioica", 55.48809523809524),
                new Query3Result("LEYLAND CYPRESS", 37.25),
                new Query3Result("Melia azedarach", 55.48100671140939)));
        Collections.sort(results);

        new Query3Writer(folder.getRoot().getPath()).write(results);

        // Rounding would print Phytolacca dioica 55.49 below Melia azedarach 55.48, and AMERICAN CHESTNUT 33.86
        Assert.assertEquals("NOMBRE_CIENTIFICO;PROMEDIO_DIAMETRO\n"
                + "Melia azedarach;55.48\n"
                + "Phytolacca dioica;55.48\n"
                + "LEYLAND CYPRESS;37.25\n"
                + "AMERICAN CHESTNUT;33.85\n"
                + "Populus nigra `’Italica’;31.50\n", read("query3.csv"));
    }

    @Test
    public void writesUtf8() throws IOException {
        List<Query2Result> results = Collections.singletonList(new Query2Result("10", "Gualeguaychú", 957));

        new Query2Writer(folder.getRoot().getPath()).write(results);

        byte[] expected = "BARRIO;CALLE_CON_MAS_ARBOLES;ARBOLES\n10;Gualeguaychú;957\n".getBytes(StandardCharsets.UTF_8);
        Assert.assertArrayEquals(expected, Files.readAllBytes(new File(folder.getRoot(), "query2.csv").toPath()));
    }
}
