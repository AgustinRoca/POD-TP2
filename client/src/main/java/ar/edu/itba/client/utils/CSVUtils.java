package ar.edu.itba.client.utils;

import com.opencsv.*;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.QuoteMode;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public abstract class CSVUtils {
    public static final String CSV_EXTENSION = "csv";

    public static CSVReaderHeaderAware getReader(Reader reader) {
        return (CSVReaderHeaderAware) new CSVReaderHeaderAwareBuilder(reader)
                .withCSVParser(
                        new CSVParserBuilder()
                                .withSeparator(';')
                                .build()
                )
                .build();
    }

    public static CSVPrinter getWriter(Writer writer, String[] headers) throws IOException {
        return new CSVPrinter(
                writer,
                CSVFormat.DEFAULT.
                        withQuoteMode(QuoteMode.MINIMAL)
                        .withQuote('"')
                        .withRecordSeparator('\n')
                        .withHeader(headers)
                        .withDelimiter(';')
        );
    }

    // Reads the file from the filesystem (not the classpath) with the file's own charset, not the platform's
    public static Reader getFileReader(String filepath, Charset charset) throws IOException {
        return new BufferedReader(new InputStreamReader(Files.newInputStream(Paths.get(filepath)), charset));
    }

    // Results are always written in UTF-8, whatever the platform charset
    public static Writer getFileWriter(String filepath) throws IOException {
        return Files.newBufferedWriter(Paths.get(filepath), StandardCharsets.UTF_8);
    }
}
