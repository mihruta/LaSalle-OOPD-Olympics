package business;

import business.manager.AthleteManager;
import business.manager.CompetitionManager;
import business.manager.DelegationManager;
import business.manager.GamesManager;

import business.model.Athlete;
import business.model.AthleteProfile;
import business.model.Competition;
import business.model.CompetitionImportResult;
import business.model.Delegation;
import business.model.SimulationReport;

import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;
import java.util.Date;

/**
 * Provides application operations for the console menus.
 */
public class GamesController {

    private final DelegationManager delegationManager;
    private final AthleteManager athleteManager;
    private final CompetitionManager competitionManager;
    private final GamesManager gamesManager;

    /**
     * Creates the controller with the required business managers.
     *
     * @param delegationManager  the delegation manager
     * @param athleteManager     the athlete manager
     * @param competitionManager the competition manager
     * @param gamesManager       the simulation manager
     */
    public GamesController(
            DelegationManager delegationManager,
            AthleteManager athleteManager,
            CompetitionManager competitionManager,
            GamesManager gamesManager
    ) {
        this.delegationManager = delegationManager;
        this.athleteManager = athleteManager;
        this.competitionManager = competitionManager;
        this.gamesManager = gamesManager;
    }

    /**
     * Returns delegations sorted by name.
     *
     * @return the available delegations
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public ArrayList<Delegation> getDelegations() throws DataAccessException, InvalidDataException {
        return delegationManager.getDelegations();
    }

    /**
     * Returns delegations sorted by medals and then by name.
     *
     * @return the delegation standings
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public ArrayList<Delegation> getDelegationsByMedals() throws DataAccessException, InvalidDataException {
        return delegationManager.getDelegationsByMedals();
    }

    /**
     * Returns the athletes belonging to a delegation.
     *
     * @param code the delegation code
     * @return the athletes in the delegation
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public ArrayList<Athlete> getAthletesByDelegation(String code) throws DataAccessException, InvalidDataException {
        return athleteManager.getAthletesByDelegation(code);
    }

    /**
     * Registers an athlete in an existing delegation.
     *
     * @param name           the athlete name
     * @param birthDate      the athlete birth date
     * @param delegationCode the selected delegation code
     * @param profile        the selected athlete profile
     * @return the athlete after successful persistence
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the registration data is invalid
     */
    public Athlete createAthlete(String name, Date birthDate, String delegationCode, AthleteProfile profile)
            throws DataAccessException, InvalidDataException {
        return athleteManager.createAthlete(name, birthDate, delegationCode, profile);
    }

    /**
     * Searches for athletes by name.
     *
     * @param query the name or part of the name to search for
     * @return the matching athletes
     * @throws DataAccessException  if the athlete source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public ArrayList<Athlete> searchAthletes(String query) throws DataAccessException, InvalidDataException {
        return athleteManager.searchAthletes(query);
    }

    /**
     * Deletes an athlete and updates affected competition data.
     *
     * @param id the athlete identifier
     * @return true if deleted, or false if the athlete does not exist
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data is invalid
     */
    public boolean deleteAthlete(String id) throws DataAccessException, InvalidDataException {
        if (athleteManager.getAthlete(id) == null) {
            return false;
        }

        boolean participates = false;

        for (Competition competition : competitionManager.getCompetitions()) {
            if (competition.getAthleteIds().contains(id)) {
                participates = true;
                break;
            }
        }

        if (participates) {
            gamesManager.resetSimulation();
            competitionManager.removeAthleteFromCompetitions(id);
        }

        return athleteManager.deleteAthlete(id);
    }

    /**
     * Returns the stored competitions.
     *
     * @return the available competitions
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public ArrayList<Competition> getCompetitions() throws DataAccessException, InvalidDataException {
        return competitionManager.getCompetitions();
    }

    /**
     * Imports valid competitions from a CSV file.
     *
     * @param fileName the CSV file path
     * @return the result for each processed row
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data or CSV header is invalid
     */
    public ArrayList<CompetitionImportResult> importCompetitions(String fileName)
            throws DataAccessException, InvalidDataException {
        return competitionManager.importCompetitions(fileName);
    }

    /**
     * Deletes a competition and resets simulation results.
     *
     * @param id the competition identifier
     * @return true if deleted, or false if the competition does not exist
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data is invalid
     */
    public boolean deleteCompetition(String id) throws DataAccessException, InvalidDataException {
        if (competitionManager.getCompetition(id) == null) {
            return false;
        }

        gamesManager.resetSimulation();
        return competitionManager.deleteCompetition(id);
    }

    /**
     * Checks whether competitions are available for simulation.
     *
     * @return true if at least one competition exists
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public boolean isAbleToSimulate() throws DataAccessException, InvalidDataException {
        return gamesManager.isAbleToSimulate();
    }

    /**
     * Clears saved competition results and delegation medals.
     *
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data or references are invalid
     */
    public void resetSimulation() throws DataAccessException, InvalidDataException {
        gamesManager.resetSimulation();
    }

    /**
     * Simulates the next competition without saved results.
     *
     * @return the simulation report, or null if none remain
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data or references are invalid
     */
    public SimulationReport simulateNextCompetition() throws DataAccessException, InvalidDataException {
        return gamesManager.simulateNextCompetition();
    }

}
