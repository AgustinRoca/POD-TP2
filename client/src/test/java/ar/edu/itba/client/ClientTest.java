package ar.edu.itba.client;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.util.Properties;

// The -D options are checked before connecting to the cluster
public class ClientTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Before
    public void createInputFiles() throws IOException {
        folder.newFile("arbolesBUE.csv");
        folder.newFile("barriosBUE.csv");
    }

    // A valid set of options for the query, with the given changes: key, value (null removes the option), ...
    private Properties options(String query, String... changes) {
        Properties props = new Properties();
        props.setProperty("query", query);
        props.setProperty("city", "BUE");
        props.setProperty("addresses", "127.0.0.1:5701");
        props.setProperty("inPath", folder.getRoot().getPath());
        props.setProperty("outPath", folder.getRoot().getPath());
        props.setProperty("min", "10");
        props.setProperty("n", "5");
        props.setProperty("name", "Fraxinus pennsylvanica");
        for (int i = 0; i < changes.length; i += 2) {
            if (changes[i + 1] == null) {
                props.remove(changes[i]);
            } else {
                props.setProperty(changes[i], changes[i + 1]);
            }
        }
        return props;
    }

    private static void assertRejected(Properties props, String expectedInMessage) {
        try {
            Client.validateProperties(props);
            Assert.fail("expected an error mentioning " + expectedInMessage);
        } catch (IllegalArgumentException e) {
            Assert.assertTrue(e.getMessage(), e.getMessage().contains(expectedInMessage));
        }
    }

    @Test
    public void acceptsEveryQueryWithItsOptions() {
        for (String query : new String[]{"1", "2", "3", "4", "5"}) {
            Client.validateProperties(options(query));
        }
    }

    @Test
    public void queriesOnlyNeedTheirOwnOptions() {
        Client.validateProperties(options("1", "min", null, "n", null, "name", null));
        Client.validateProperties(options("3", "min", null, "name", null));
    }

    @Test
    public void rejectsMissingCommonOptions() {
        for (String option : new String[]{"city", "addresses", "inPath", "outPath"}) {
            assertRejected(options("5", option, null), "-D" + option);
        }
    }

    @Test
    public void rejectsWrongValues() {
        assertRejected(options("6"), "-Dquery");
        assertRejected(options("1", "city", "CABA"), "-Dcity");
        assertRejected(options("1", "addresses", " "), "-Daddresses");
    }

    @Test
    public void rejectsMissingOrWrongQueryOptions() {
        assertRejected(options("2", "min", null), "-Dmin");
        assertRejected(options("4", "min", "ten"), "-Dmin");
        assertRejected(options("3", "n", null), "-Dn");
        assertRejected(options("3", "n", "-1"), "-Dn");
        assertRejected(options("4", "name", null), "-Dname");
    }

    @Test
    public void rejectsAnInPathWithoutTheCsvFiles() throws IOException {
        assertRejected(options("1", "city", "VAN"), "arbolesVAN.csv");
        assertRejected(options("1", "inPath", folder.newFolder("empty").getPath()), "arbolesBUE.csv");
    }
}
