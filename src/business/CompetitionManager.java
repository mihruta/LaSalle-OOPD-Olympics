package business;

import business.model.Competition;
import business.model.CompetitionImportResult;

import persistence.CompetitionCSVManager;
import persistence.dao.CompetitionDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Manages competitions in the Olympic Games.
 * Handles loading, importing, and deleting competitions.
 */
public class CompetitionManager {

    private final CompetitionDAO competitionDAO;
    private final CompetitionCSVManager competitionCSVManager;
    private final GamesManager gamesManager;

    /**
     * Creates a competition manager with the required dependencies.
     *
     * @param competitionDAO        the persistence source for competitions
     * @param competitionCSVManager the manager for CSV imports
     * @param gamesManager          the manager for game simulations
     */
    public CompetitionManager(
            CompetitionDAO competitionDAO,
            CompetitionCSVManager competitionCSVManager,
            GamesManager gamesManager
    ) {
        this.competitionDAO = competitionDAO;
        this.competitionCSVManager = competitionCSVManager;
        this.gamesManager = gamesManager;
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
        return competitionCSVManager.importFile(fileName);
    }

    /**
     * Deletes a competition after resetting simulation results.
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

        gamesManager.resetSimulation();
        competitionDAO.deleteCompetition(id);

        return true;
    }
}
