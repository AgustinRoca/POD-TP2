package ar.edu.itba.client.utils;

import ar.edu.itba.api.Tree;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class CSVParserTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    // Writes the file byte by byte: strings as ASCII, integers as single raw bytes
    private File write(String name, Object... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Object part : parts) {
            if (part instanceof String) {
                out.write(((String) part).getBytes(StandardCharsets.US_ASCII));
            } else {
                out.write((Integer) part);
            }
        }
        File file = new File(folder.getRoot(), name);
        Files.write(file.toPath(), out.toByteArray());
        return file;
    }

    // arbolesBUE.csv is Windows-1252: 0xFA is 'ú' and 0x92 the apostrophe in "Populus nigra `’Italica’".
    // Read as UTF-8 (the platform charset on Linux) both would turn into U+FFFD.
    @Test
    public void readsBuenosAiresFilesAsWindows1252() throws IOException {
        File file = write("arbolesBUE.csv",
                "nro_registro;comuna;calle_nombre;nombre_cientifico;diametro_altura_pecho;altura_arbol\r\n",
                "1;10;Gualeguaych", 0xFA, ";Populus nigra `", 0x92, "Italica", 0x92, ";31;\r\n",
                "2;3;Rinc", 0xFA, "n;Fraxinus pennsylvanica;142;10\r\n");

        CABACSVParser parser = new CABACSVParser();
        parser.parseTrees(file.getPath());
        List<Tree> trees = new ArrayList<>(parser.getTrees());

        Assert.assertEquals(2, trees.size());
        Assert.assertEquals("10", trees.get(0).getNeighbourhood());
        Assert.assertEquals("Gualeguaychú", trees.get(0).getStreet());
        Assert.assertEquals("Populus nigra `’Italica’", trees.get(0).getSpecies());
        Assert.assertEquals(31.0, trees.get(0).getDiameter(), 0.0);
        Assert.assertEquals("Rincún", trees.get(1).getStreet());
    }

    @Test
    public void readsVancouverFiles() throws IOException {
        File trees = write("arbolesVAN.csv",
                "TREE_ID;STD_STREET;COMMON_NAME;NEIGHBOURHOOD_NAME;DIAMETER;Geom\r\n",
                "20666;W 19TH AV;PISSARD PLUM;ARBUTUS-RIDGE;20.25;\"{\"\"type\"\": \"\"Point\"\"}\"\r\n");
        File neighbourhoods = write("barriosVAN.csv", "nombre;habitantes\r\n", "ARBUTUS-RIDGE;15295\r\n");

        VancouverCSVParser parser = new VancouverCSVParser();
        parser.parseTrees(trees.getPath());
        parser.parseCities(neighbourhoods.getPath());

        Tree tree = parser.getTrees().iterator().next();
        Assert.assertEquals("PISSARD PLUM", tree.getSpecies());
        Assert.assertEquals("ARBUTUS-RIDGE", tree.getNeighbourhood());
        Assert.assertEquals("W 19TH AV", tree.getStreet());
        Assert.assertEquals(20.25, tree.getDiameter(), 0.0);
        Assert.assertEquals(Long.valueOf(15295), parser.getPopulation().get("ARBUTUS-RIDGE"));
    }

    // -DinPath is a directory on disk, not a place in the classpath
    @Test
    public void readsFromTheFilesystem() throws IOException {
        File neighbourhoods = write("barriosBUE.csv", "nombre;habitantes\r\n", "2;149607\r\n", "14;227003\r\n");

        CABACSVParser parser = new CABACSVParser();
        parser.parseCities(neighbourhoods.getAbsolutePath());

        Assert.assertEquals(2, parser.getPopulation().size());
        Assert.assertEquals(Long.valueOf(227003), parser.getPopulation().get("14"));
    }

    @Test(expected = IOException.class)
    public void aMissingFileIsAnIOException() throws IOException {
        new CABACSVParser().parseTrees(new File(folder.getRoot(), "arbolesBUE.csv").getPath());
    }
}
