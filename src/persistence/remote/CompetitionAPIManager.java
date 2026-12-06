package persistence.remote;

import business.model.Competition;

import persistence.json.JsonDataMapper;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import persistence.dao.CompetitionDAO;

import java.util.ArrayList;

/**
 * Loads, adds, updates, and deletes competitions through the API.
 */
public class CompetitionAPIManager implements CompetitionDAO {

    private final ApiClient apiClient;
    private final JsonDataMapper jsonDataMapper;

    /**
     * Creates a competition manager using the shared API client.
     *
     * @param apiClient the client for the selected project group
     */
    public CompetitionAPIManager(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.jsonDataMapper = new JsonDataMapper();
    }

    /**
     * Loads and validates the competitions stored in the API.
     *
     * @return the stored competitions
     * @throws DataAccessException  if the request fails
     * @throws InvalidDataException if the stored data is invalid
     */
    @Override
    public ArrayList<Competition> loadCompetitions() throws DataAccessException, InvalidDataException {
        String json = this.apiClient.get("competitions");
        return this.jsonDataMapper.parseCompetitions(json);
    }

    /**
     * Adds a validated competition with a unique identifier.
     *
     * @param competition the competition to add
     * @throws DataAccessException  if the request or verification fails
     * @throws InvalidDataException if the data is invalid or duplicated
     */
    @Override
    public void addCompetition(Competition competition) throws DataAccessException, InvalidDataException {

        if (competition == null) {
            throw new InvalidDataException("Competition cannot be null.");
        }

        ArrayList<Competition> competitions = loadCompetitions();
        competitions.add(competition);

        String listJson = this.jsonDataMapper.toCompetitionsJson(competitions);
        this.jsonDataMapper.parseCompetitions(listJson);

        String competitionJson = this.jsonDataMapper.toCompetitionJson(competition);
        this.apiClient.post("competitions", competitionJson);

        String savedJson = findCompetitionJson(competition.getId());

        if (!competitionJson.equals(savedJson)) {
            throw new DataAccessException(
                    "Competition creation was not confirmed: " + competition.getId() + ". Remote data may have changed.", null
            );
        }
    }

    /**
     * Deletes an existing competition identified by its exact ID.
     *
     * @param id the identifier of the competition to delete
     * @throws DataAccessException  if the request or verification fails
     * @throws InvalidDataException if the stored data is invalid
     *                              or the competition does not exist
     */
    @Override
    public void deleteCompetition(String id) throws DataAccessException, InvalidDataException {

        if (findCompetitionJson(id) == null) {
            throw new InvalidDataException("Competition does not exist: " + id);
        }

        this.apiClient.delete("competitions", id);

        if (findCompetitionJson(id) != null) {
            throw new DataAccessException("Cannot verify that the competition was deleted.", null);
        }
    }

    /**
     * Finds the current JSON of one competition.
     *
     * @param id the competition identifier
     * @return the competition JSON, or null if it is absent
     * @throws DataAccessException  if the request fails
     * @throws InvalidDataException if the stored data is invalid
     */
    private String findCompetitionJson(String id) throws DataAccessException, InvalidDataException {

        for (Competition competition : loadCompetitions()) {
            if (competition.getId().equals(id)) {
                return this.jsonDataMapper.toCompetitionJson(competition);
            }
        }

        return null;
    }

    /**
     * Checks an uncertain update and restores an absent competition.
     * Does not overwrite an existing record or blindly repeat a POST.
     *
     * @param id the competition identifier
     * @param updatedJson the intended new data
     * @param originalJson the original stored data
     * @param updateFailure the original update error
     * @return true if the update is confirmed, or false if original data is present
     * @throws DataAccessException if recovery cannot be confirmed
     */
    private boolean recoverCompetition(
            String id,
            String updatedJson,
            String originalJson,
            Exception updateFailure
    ) throws DataAccessException {

        try {
            String currentJson = findCompetitionJson(id);

            if (updatedJson.equals(currentJson)) {
                return true;
            }

            if (originalJson.equals(currentJson)) {
                return false;
            }

            if (currentJson != null) {
                throw new DataAccessException(
                        "Different competition data is present. " + "It was not overwritten.", null
                );
            }

            try {
                this.apiClient.post("competitions", originalJson);

            } catch (DataAccessException restoreFailure) {
                updateFailure.addSuppressed(restoreFailure);
            }

            currentJson = findCompetitionJson(id);

            if (originalJson.equals(currentJson)) {
                return false;
            }

            if (updatedJson.equals(currentJson)) {
                return true;
            }

            throw new DataAccessException("Competition restoration was not confirmed.", null);

        } catch (DataAccessException | InvalidDataException recoveryFailure) {
            DataAccessException error = new DataAccessException(
                    "Competition update and recovery were not confirmed: " + id + ". Check the remote data before retrying.",
                    updateFailure
            );

            error.addSuppressed(recoveryFailure);
            throw error;
        }
    }

    /**
     * Replaces an existing competition with updated data.
     * The replacement uses separate DELETE and POST requests.
     *
     * @param competition the competition with updated data
     * @throws DataAccessException if a request or recovery fails
     * @throws InvalidDataException if the data is invalid
     *                              or the competition does not exist
     */
    @Override
    public void updateCompetition(Competition competition)
            throws DataAccessException, InvalidDataException {

        if (competition == null) {
            throw new InvalidDataException("Competition cannot be null.");
        }

        ArrayList<Competition> competitions = loadCompetitions();

        int index = -1;

        for (int i = 0; i < competitions.size(); i++) {
            if (competitions.get(i).getId().equals(competition.getId())) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            throw new InvalidDataException(
                    "Competition does not exist: " + competition.getId()
            );
        }

        String originalJson = this.jsonDataMapper.toCompetitionJson(competitions.get(index));
        competitions.set(index, competition);

        String listJson = this.jsonDataMapper.toCompetitionsJson(competitions);
        this.jsonDataMapper.parseCompetitions(listJson);

        String competitionJson = this.jsonDataMapper.toCompetitionJson(competition);

        if (originalJson.equals(competitionJson)) {
            return;
        }

        try {
            this.apiClient.delete("competitions", competition.getId());

            ArrayList<Competition> remainingCompetitions = loadCompetitions();

            for (Competition remaining : remainingCompetitions) {
                if (remaining.getId().equals(competition.getId())) {
                    throw new DataAccessException("The previous competition was not deleted.", null);
                }
            }

            this.apiClient.post("competitions", competitionJson);

            ArrayList<Competition> savedCompetitions = loadCompetitions();

            for (Competition saved : savedCompetitions) {
                if (saved.getId().equals(competition.getId())) {
                    String savedJson = this.jsonDataMapper.toCompetitionJson(saved);
                    if (!savedJson.equals(competitionJson)) {
                        throw new DataAccessException("Stored competition data does not match the request.", null);
                    }

                    return;
                }
            }

            throw new DataAccessException("The updated competition was not found.", null);

        } catch (DataAccessException | InvalidDataException e) {
            if (recoverCompetition(competition.getId(), competitionJson, originalJson, e)) {
                return;
            }

            throw new DataAccessException(
                    "Competition update failed: " + competition.getId() + ". The original data is present.", e
            );
        }
    }
}