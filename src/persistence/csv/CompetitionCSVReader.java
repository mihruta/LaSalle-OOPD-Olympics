package persistence.csv;

import business.model.CompetitionImportResult;

import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;

/**
 * Reads competition CSV files and parses their rows.
 */
public class CompetitionCSVReader {

    /**
     * Creates a reader for competition CSV files.
     */
    public CompetitionCSVReader() {
    }

    /**
     * Checks the header and reads all nonblank data rows.
     * Does not validate business rules or save competitions.
     *
     * @param fileName the CSV file path
     * @return the parsed rows and CSV syntax errors in file order
     * @throws DataAccessException  if the file cannot be read
     * @throws InvalidDataException if the file is empty or the header is invalid
     */
    public ArrayList<CompetitionImportResult> readFile(String fileName)
            throws DataAccessException, InvalidDataException {

        ArrayList<CompetitionImportResult> results = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(Path.of(fileName))) {
            validateHeader(reader.readLine());

            String line;
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.isBlank()) {
                    continue;
                }

                String[] fields = new String[0];
                ArrayList<String> errors = new ArrayList<>();

                try {
                    fields = parseCSVRow(line);
                } catch (InvalidDataException e) {
                    errors.add(e.getMessage());
                }

                results.add(new CompetitionImportResult(lineNumber, fields, errors));
            }

        } catch (IOException | InvalidPathException e) {
            throw new DataAccessException("Cannot read CSV file \"" + fileName + "\".", e);
        }

        return results;
    }

    /**
     * Checks the CSV header and removes the UTF-8 BOM if present.
     *
     * @param line the first line of the CSV file
     * @throws InvalidDataException if the file is empty or the header is invalid
     */
    private void validateHeader(String line) throws InvalidDataException {
        if (line == null) {
            throw new InvalidDataException("The CSV file is empty.");
        }

        if (line.startsWith("\uFEFF")) {
            line = line.substring(1);
        }

        String[] expectedFields = {
                "id",
                "format",
                "name",
                "dateTime",
                "speedWeight",
                "enduranceWeight",
                "strengthWeight",
                "techniqueWeight",
                "precisionWeight",
                "athleteIds"
        };

        String[] fields = parseCSVRow(line);

        if (fields.length != expectedFields.length) {
            throw new InvalidDataException("The CSV header must contain exactly 10 columns.");
        }

        for (int i = 0; i < expectedFields.length; i++) {
            if (!fields[i].equals(expectedFields[i])) {
                throw new InvalidDataException(
                        "Invalid CSV header. Expected \"" + expectedFields[i] + "\" in column " + (i + 1) + "."
                );
            }
        }
    }

    /**
     * Splits one CSV line into fields and handles quoted values.
     *
     * @param line one line from the CSV file
     * @return the fields without surrounding spaces or quotes
     * @throws InvalidDataException if the quotes are invalid
     */
    private String[] parseCSVRow(String line) throws InvalidDataException {
        ArrayList<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        boolean insideQuotes = false;
        boolean quoteClosed = false;

        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);

            if (insideQuotes) {
                if (character == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        insideQuotes = false;
                        quoteClosed = true;
                    }
                } else {
                    field.append(character);
                }
            } else if (character == ',') {
                fields.add(field.toString().trim());
                field.setLength(0);
                quoteClosed = false;
            } else if (character == '"') {
                if (quoteClosed || !field.toString().isBlank()) {
                    throw new InvalidDataException("Unexpected quote in a CSV field.");
                }

                field.setLength(0);
                insideQuotes = true;
            } else if (quoteClosed) {
                if (!Character.isWhitespace(character)) {
                    throw new InvalidDataException("Unexpected text after a closing quote.");
                }
            } else {
                field.append(character);
            }
        }

        if (insideQuotes) {
            throw new InvalidDataException("Unclosed quote in the CSV row.");
        }

        fields.add(field.toString().trim());

        return fields.toArray(new String[0]);
    }

}
