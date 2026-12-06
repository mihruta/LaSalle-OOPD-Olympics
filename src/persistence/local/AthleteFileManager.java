package persistence.local;

import business.model.Athlete;

import persistence.json.JsonDataMapper;
import persistence.dao.AthleteDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;

/**
 * Loads, saves, adds, and deletes athletes in a local JSON file.
 */
public class AthleteFileManager implements AthleteDAO {

    private final String fileName;
    private final JsonDataMapper jsonDataMapper;

    /**
     * Creates a file manager for athletes.json.
     */
    public AthleteFileManager() {
        this.fileName = "data/athletes.json";
        this.jsonDataMapper = new JsonDataMapper();
    }

    /**
     * Loads athletes from the local file.
     * Returns an empty list if the file does not exist.
     *
     * @return the stored athletes
     * @throws DataAccessException  if the file cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    @Override
    public ArrayList<Athlete> loadAthletes() throws DataAccessException, InvalidDataException {

        try {
            String json = Files.readString(Path.of(this.fileName));
            return this.jsonDataMapper.parseAthletes(json);
        } catch (NoSuchFileException e) {
            return new ArrayList<>();
        } catch (IOException e) {
            throw new DataAccessException("Cannot read athletes.json.", e);
        }
    }

    /**
     * Adds an athlete to the local file.
     *
     * @param athlete the athlete to add
     * @throws DataAccessException  if the file cannot be read or written
     * @throws InvalidDataException if the data is invalid or duplicated
     */
    @Override
    public void addAthlete(Athlete athlete) throws DataAccessException, InvalidDataException {

        if (athlete == null) {
            throw new InvalidDataException("Athlete cannot be null.");
        }

        ArrayList<Athlete> athletes = loadAthletes();

        athletes.add(athlete);
        saveAthletes(athletes);
    }

    /**
     * Deletes an athlete identified by its ID.
     *
     * @param id the identifier of the athlete to delete
     * @throws DataAccessException  if the file cannot be read or written
     * @throws InvalidDataException if the data is invalid
     *                              or the athlete does not exist
     */
    @Override
    public void deleteAthlete(String id) throws DataAccessException, InvalidDataException {

        ArrayList<Athlete> athletes = loadAthletes();

        for (int i = 0; i < athletes.size(); i++) {
            if (athletes.get(i).getId().equals(id)) {
                athletes.remove(i);
                saveAthletes(athletes);
                return;
            }
        }

        throw new InvalidDataException("Athlete does not exist: " + id);
    }

    /**
     * Saves a validated list of athletes to the local file.
     *
     * @param athletes the athletes to save
     * @throws DataAccessException  if the file cannot be written
     * @throws InvalidDataException if the data is invalid
     */
    private void saveAthletes(ArrayList<Athlete> athletes) throws DataAccessException, InvalidDataException {

        String json = this.jsonDataMapper.toAthletesJson(athletes);

        this.jsonDataMapper.parseAthletes(json);

        try {
            Files.writeString(Path.of(this.fileName), json);

        } catch (IOException e) {
            throw new DataAccessException("Cannot write in athletes.json", e);
        }
    }
}