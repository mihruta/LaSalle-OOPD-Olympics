package persistence.local;

import business.model.Competition;

import persistence.json.JsonDataMapper;
import persistence.dao.CompetitionDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;

/**
 * Loads, saves, adds, updates, and deletes local competitions.
 */
public class CompetitionFileManager implements CompetitionDAO {

    private final String fileName;
    private final JsonDataMapper jsonDataMapper;

    /**
     * Creates a file manager for competitions.json.
     */
    public CompetitionFileManager() {
        this.fileName = "data/competitions.json";
        this.jsonDataMapper = new JsonDataMapper();
    }

    /**
     * Loads competitions from the local file.
     * Returns an empty list if the file does not exist.
     *
     * @return the stored competitions
     * @throws DataAccessException  if the file cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    @Override
    public ArrayList<Competition> loadCompetitions() throws DataAccessException, InvalidDataException {
        try {
            String json = Files.readString(Path.of(this.fileName));
            return this.jsonDataMapper.parseCompetitions(json);
        } catch (NoSuchFileException e) {
            return new ArrayList<>();
        } catch (IOException e) {
            throw new DataAccessException("Cannot read competitions.json", e);
        }
    }

    /**
     * Adds a competition to the local file.
     *
     * @param competition the competition to add
     * @throws DataAccessException  if the file cannot be read or written
     * @throws InvalidDataException if the data is invalid or duplicated
     */
    @Override
    public void addCompetition(Competition competition) throws DataAccessException, InvalidDataException {

        if (competition == null) {
            throw new InvalidDataException("Competition cannot be null.");
        }

        ArrayList<Competition> competitions = loadCompetitions();

        competitions.add(competition);
        saveCompetitions(competitions);
    }

    /**
     * Updates an existing competition identified by its ID.
     *
     * @param competition the competition with updated data
     * @throws DataAccessException  if the file cannot be read or written
     * @throws InvalidDataException if the data is invalid
     *                              or the competition does not exist
     */
    @Override
    public void updateCompetition(Competition competition) throws DataAccessException, InvalidDataException {

        if (competition == null) {
            throw new InvalidDataException("Competition cannot be null.");
        }

        ArrayList<Competition> competitions = loadCompetitions();

        for (int i = 0; i < competitions.size(); i++) {
            if (competitions.get(i).getId().equals(competition.getId())) {
                competitions.set(i, competition);
                saveCompetitions(competitions);
                return;
            }
        }

        throw new InvalidDataException("Competition does not exist: " + competition.getId());
    }

    /**
     * Deletes a competition identified by its ID.
     *
     * @param id the identifier of the competition to delete
     * @throws DataAccessException  if the file cannot be read or written
     * @throws InvalidDataException if the data is invalid
     *                              or the competition does not exist
     */
    @Override
    public void deleteCompetition(String id) throws DataAccessException, InvalidDataException {

        ArrayList<Competition> competitions = loadCompetitions();

        for (int i = 0; i < competitions.size(); i++) {
            if (competitions.get(i).getId().equals(id)) {
                competitions.remove(i);
                saveCompetitions(competitions);
                return;
            }
        }

        throw new InvalidDataException("Competition does not exist: " + id);
    }

    /**
     * Saves a validated list of competitions to the local file.
     *
     * @param competitions the competitions to save
     * @throws DataAccessException  if the file cannot be written
     * @throws InvalidDataException if the data is invalid
     */
    private void saveCompetitions(ArrayList<Competition> competitions) throws DataAccessException, InvalidDataException {

        String json = this.jsonDataMapper.toCompetitionsJson(competitions);

        this.jsonDataMapper.parseCompetitions(json);

        try {
            Files.writeString(Path.of(this.fileName), json);

        } catch (IOException e) {
            throw new DataAccessException("Cannot write in competitions.json", e);
        }
    }
}