package persistence.remote;

import business.model.Athlete;

import persistence.json.JsonDataMapper;
import persistence.dao.AthleteDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Loads, adds, and deletes athletes through the API.
 */
public class AthleteAPIManager implements AthleteDAO {

    private final ApiClient apiClient;
    private final JsonDataMapper jsonDataMapper;

    /**
     * Creates an athlete manager using the shared API client.
     *
     * @param apiClient the client for the selected project group
     */
    public AthleteAPIManager(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.jsonDataMapper = new JsonDataMapper();
    }

    /**
     * Loads and validates the athletes stored in the API.
     *
     * @return the stored athletes
     * @throws DataAccessException  if the request fails
     * @throws InvalidDataException if the stored data is invalid
     */
    @Override
    public ArrayList<Athlete> loadAthletes() throws DataAccessException, InvalidDataException {
        String json = this.apiClient.get("athletes");

        return this.jsonDataMapper.parseAthletes(json);
    }

    /**
     * Adds a validated athlete with a unique identifier.
     *
     * @param athlete the athlete to add
     * @throws DataAccessException  if the request or verification fails
     * @throws InvalidDataException if the data is invalid or duplicated
     */
    @Override
    public void addAthlete(Athlete athlete) throws DataAccessException, InvalidDataException {

        if (athlete == null) {
            throw new InvalidDataException("Athlete cannot be null.");
        }

        ArrayList<Athlete> athletes = loadAthletes();
        athletes.add(athlete);

        String listJson = this.jsonDataMapper.toAthletesJson(athletes);
        this.jsonDataMapper.parseAthletes(listJson);

        String athleteJson = this.jsonDataMapper.toAthleteJson(athlete);
        this.apiClient.post("athletes", athleteJson);

        ArrayList<Athlete> savedAthletes = loadAthletes();

        for (Athlete savedAthlete : savedAthletes) {
            if (savedAthlete.getId().equals(athlete.getId())) {
                String savedJson = this.jsonDataMapper.toAthleteJson(savedAthlete);

                if (!savedJson.equals(athleteJson)) {
                    throw new DataAccessException("Stored athlete data does not match the request.", null);
                }

                return;
            }
        }

        throw new DataAccessException("Cannot verify that the athlete was added.", null);
    }

    /**
     * Deletes an existing athlete identified by its exact ID.
     *
     * @param id the identifier of the athlete to delete
     * @throws DataAccessException  if the request or verification fails
     * @throws InvalidDataException if the data is invalid or the athlete does not exist
     */
    @Override
    public void deleteAthlete(String id) throws DataAccessException, InvalidDataException {

        ArrayList<Athlete> athletes = loadAthletes();

        boolean found = false;

        for (Athlete athlete : athletes) {
            if (athlete.getId().equals(id)) {
                found = true;
                break;
            }
        }

        if (!found) {
            throw new InvalidDataException("Athlete does not exist: " + id);
        }

        this.apiClient.delete("athletes", id);

        ArrayList<Athlete> remainingAthletes = loadAthletes();

        for (Athlete athlete : remainingAthletes) {
            if (athlete.getId().equals(id)) {
                throw new DataAccessException("Cannot verify that the athlete was deleted.", null);
            }
        }
    }
}