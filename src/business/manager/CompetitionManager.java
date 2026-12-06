package business.manager;

import business.model.Athlete;
import business.model.Competition;
import business.model.CompetitionFormat;
import business.model.CompetitionWeights;
import business.model.CompetitionImportResult;

import persistence.csv.CompetitionCSVReader;
import persistence.dao.CompetitionDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Manages competitions in the Olympic Games.
 * Handles loading, importing, and deleting competitions.
 */
public class CompetitionManager {

    private final CompetitionDAO competitionDAO;
    private final CompetitionCSVReader competitionCSVReader;
    private final AthleteManager athleteManager;

    /**
     * Creates a competition manager with the required dependencies.
     *
     * @param competitionDAO        the persistence source for competitions
     * @param competitionCSVReader the reader for competition CSV files
     * @param athleteManager the manager for registered athletes
     */
    public CompetitionManager(
            CompetitionDAO competitionDAO,
            CompetitionCSVReader competitionCSVReader,
            AthleteManager athleteManager
    ) {
        this.competitionDAO = competitionDAO;
        this.competitionCSVReader = competitionCSVReader;
        this.athleteManager = athleteManager;
    }

    /**
     * Finds a competition by its ID.
     *
     * @param id the competition's ID
     * @return the competition, or null if not found
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException  if the competition source cannot be read
     */
    public Competition getCompetition(String id) throws InvalidDataException, DataAccessException {

        ArrayList<Competition> competitions = getCompetitions();

        for (Competition competition : competitions) {
            if (competition.getId().equals(id)) {
                return competition;
            }
        }

        return null;
    }

    /**
     * Returns all competitions stored in the system.
     *
     * @return the list of competitions
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException  if the competition source cannot be read
     */
    public ArrayList<Competition> getCompetitions() throws InvalidDataException, DataAccessException {
        return competitionDAO.loadCompetitions();
    }

    /**
     * Imports competitions from a CSV file.
     *
     * @param fileName the path to the CSV file
     * @return the result for each processed CSV row
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data or CSV header is invalid
     */
    public ArrayList<CompetitionImportResult> importCompetitions(String fileName) throws InvalidDataException, DataAccessException {
        ArrayList<Athlete> athletes = athleteManager.getAthletes();
        ArrayList<Competition> competitions = getCompetitions();
        ArrayList<CompetitionImportResult> results = competitionCSVReader.readFile(fileName);

        for (CompetitionImportResult result : results) {
            if (result.hasErrors()) {
                continue;
            }

            String[] fields = result.getFields();
            ArrayList<String> errors = result.getErrors();

            errors.addAll(checkRow(fields));

            if (fields.length == 10) {
                errors.addAll(validateReferences(fields, athletes, competitions));
            }

            if (errors.isEmpty()) {
                try {
                    Competition competition = createCompetition(fields);

                    competitionDAO.addCompetition(competition);
                    competitions.add(competition);

                } catch (InvalidDataException | ParseException e) {
                    errors.add(e.getMessage());
                }
            }
        }

        return results;
    }

    /**
     * Deletes a competition after the controller resets simulation results.
     *
     * @param id the ID of the competition to delete
     * @return true if deleted, false if not found
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException  if the data cannot be read or saved
     */
    public boolean deleteCompetition(String id) throws InvalidDataException, DataAccessException {

        Competition competition = getCompetition(id);

        if (competition == null) {
            return false;
        }

        competitionDAO.deleteCompetition(id);

        return true;
    }
    /**
     * Removes an athlete from competitions after simulation results are reset.
     * Deletes competitions with fewer than three remaining participants.
     *
     * @param id the athlete identifier
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data is invalid
     */
    public void removeAthleteFromCompetitions(String id) throws DataAccessException, InvalidDataException {
        for (Competition competition : getCompetitions()) {
            if (competition.getAthleteIds().remove(id)) {
                if (competition.getAthleteIds().size() < 3) {
                    competitionDAO.deleteCompetition(competition.getId());
                } else {
                    competitionDAO.updateCompetition(competition);
                }
            }
        }
    }


    /**
     * Saves changes to an existing competition during business operations.
     *
     * @param competition the competition with updated data
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid or the competition is absent
     */
    void updateCompetition(Competition competition) throws DataAccessException, InvalidDataException {
        competitionDAO.updateCompetition(competition);
    }

    /**
     * Checks the data in a competition CSV row.
     *
     * @param data the competition fields
     * @return the errors found in the row
     */
    private ArrayList<String> checkRow(String[] data) {
        ArrayList<String> errors = new ArrayList<>();

        if (data.length != 10) {
            errors.add("The row must contain exactly 10 fields.");
            return errors;
        }

        if (!data[0].matches("CMP-[0-9]+")) {
            errors.add("Invalid competition identifier \"" + data[0] + "\". Expected CMP- followed by digits.");
        }

        try {
            CompetitionFormat.valueOf(data[1]);
        } catch (IllegalArgumentException e) {
            errors.add("Invalid competition format \"" + data[1] + "\".");
        }

        if (data[2].isBlank()) {
            errors.add("The competition name cannot be empty.");
        }

        try {
            parseDateTime(data[3]);
        } catch (ParseException e) {
            errors.add("Invalid start date and time \"" + data[3] + "\".");
        }

        errors.addAll(validateWeights(data));

        errors.addAll(validateParticipants(data[9]));

        return errors;
    }

    /**
     * Checks the five competition weights and their sum.
     *
     * @param data the CSV row with exactly 10 fields
     * @return the errors found in the weights
     */
    private ArrayList<String> validateWeights(String[] data) {
        ArrayList<String> errors = new ArrayList<>();

        String[] weightNames = {"speed", "endurance", "strength", "technique", "precision"};

        double totalWeight = 0.0;
        boolean canCheckSum = true;

        for (int i = 0; i < weightNames.length; i++) {
            try {
                double weight = Double.parseDouble(data[i + 4]);

                if (!Double.isFinite(weight)) {
                    errors.add("The " + weightNames[i] + " weight must be a finite number.");
                    canCheckSum = false;
                } else {
                    totalWeight += weight;

                    if (weight < 0.0 || weight > 1.0) {
                        errors.add("The " + weightNames[i] + " weight must be between 0.0 and 1.0.");
                    }
                }
            } catch (NumberFormatException e) {
                errors.add("The " + weightNames[i] + " weight must be a number.");
                canCheckSum = false;
            }
        }

        if (canCheckSum && Math.abs(totalWeight - 1.0) >= 0.000001) {
            errors.add(String.format(Locale.ROOT, "The weights add up to %.2f. Their sum must be 1.0.", totalWeight));
        }

        return errors;
    }

    /**
     * Checks participant IDs for empty values and duplicates.
     *
     * @param value the participant IDs separated by |
     * @return the errors found in the participant list
     */
    private ArrayList<String> validateParticipants(String value) {
        ArrayList<String> errors = new ArrayList<>();
        ArrayList<String> athleteIds = new ArrayList<>();

        String[] participants = value.split("\\|", -1);

        for (String participant : participants) {
            String id = participant.trim();

            if (id.isEmpty()) {
                errors.add("An athlete identifier cannot be empty.");
            } else if (athleteIds.contains(id)) {
                errors.add("Duplicate athlete identifier \"" + id + "\".");
            } else {
                athleteIds.add(id);
            }
        }

        if (athleteIds.size() < 3) {
            errors.add("A competition must have at least 3 different athletes.");
        }

        return errors;
    }

    /**
     * Checks the competition ID and participant references.
     *
     * @param data         the CSV row with exactly 10 fields
     * @param athletes     the registered athletes
     * @param competitions the existing and accepted competitions
     * @return the errors found in the references
     */
    private ArrayList<String> validateReferences(String[] data, ArrayList<Athlete> athletes, ArrayList<Competition> competitions) {
        ArrayList<String> errors = new ArrayList<>();

        for (Competition competition : competitions) {
            if (competition.getId().equals(data[0])) {
                errors.add("Competition identifier \"" + data[0] + "\" already exists.");
                break;
            }
        }

        String[] participants = data[9].split("\\|", -1);
        ArrayList<String> checkedIds = new ArrayList<>();

        for (String participant : participants) {
            String id = participant.trim();

            if (id.isEmpty() || checkedIds.contains(id)) {
                continue;
            }

            checkedIds.add(id);

            boolean athleteExists = false;

            for (Athlete athlete : athletes) {
                if (athlete.getId().equals(id)) {
                    athleteExists = true;
                    break;
                }
            }

            if (!athleteExists) {
                errors.add("Athlete \"" + id + "\" does not exist in the system.");
            }
        }

        return errors;
    }

    /**
     * Creates a competition from a validated CSV row.
     *
     * @param data the competition fields
     * @return the new competition
     * @throws ParseException if the date and time are invalid
     */
    private Competition createCompetition(String[] data) throws ParseException {
        String id = data[0];
        CompetitionFormat format = CompetitionFormat.valueOf(data[1]);
        String name = data[2];
        Date dateTime = parseDateTime(data[3]);

        double speed = Double.parseDouble(data[4]);
        double endurance = Double.parseDouble(data[5]);
        double strength = Double.parseDouble(data[6]);
        double technique = Double.parseDouble(data[7]);
        double precision = Double.parseDouble(data[8]);

        CompetitionWeights weights = new CompetitionWeights(speed, endurance, strength, technique, precision);

        ArrayList<String> athleteIds = new ArrayList<>();
        String[] participants = data[9].split("\\|", -1);

        for (String participant : participants) {
            athleteIds.add(participant.trim());
        }

        return new Competition(id, name, format, dateTime, weights, athleteIds);
    }

    /**
     * Parses a competition date and time using the required format.
     *
     * @param value the date and time in yyyy-MM-dd HH:mm format
     * @return the parsed date and time
     * @throws ParseException if the value is invalid
     */
    private Date parseDateTime(String value) throws ParseException {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);

        formatter.setLenient(false);

        Date dateTime = formatter.parse(value);

        if (!formatter.format(dateTime).equals(value)) {
            throw new ParseException("Invalid date and time format.", 0);
        }

        return dateTime;
    }
}
