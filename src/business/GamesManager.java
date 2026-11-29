package business;

import business.model.Athlete;
import business.model.Competition;
import business.model.CompetitionResult;
import business.model.Delegation;
import business.model.AthleteResult;
import business.model.SimulationReport;
import business.simulation.CompetitionSimulation;

import persistence.dao.AthleteDAO;
import persistence.dao.CompetitionDAO;
import persistence.dao.DelegationDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Simulates competitions and updates delegation medals.
 */
public class GamesManager {

    private final DelegationDAO delegationDAO;
    private final AthleteDAO athleteDAO;
    private final CompetitionDAO competitionDAO;

    /**
     * Creates the games manager with the required persistence sources.
     *
     * @param delegationDAO  the persistence source for delegations
     * @param athleteDAO     the persistence source for athletes
     * @param competitionDAO the persistence source for competitions
     */
    public GamesManager(
            DelegationDAO delegationDAO,
            AthleteDAO athleteDAO,
            CompetitionDAO competitionDAO
    ) {
        this.delegationDAO = delegationDAO;
        this.athleteDAO = athleteDAO;
        this.competitionDAO = competitionDAO;
    }

    /**
     * Checks if there are competitions to simulate.
     *
     * @return true if at least one competition exists
     * @throws DataAccessException  if the competition source cannot be read
     * @throws InvalidDataException if the competitions data is invalid
     */
    public boolean isAbleToSimulate() throws DataAccessException, InvalidDataException {
        ArrayList<Competition> competitions = competitionDAO.loadCompetitions();

        return !competitions.isEmpty();
    }

    /**
     * Simulates the first competition without saved results.
     *
     * @return the simulation report, or null if no competitions remain
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data or references are invalid
     */
    public SimulationReport simulateNextCompetition() throws DataAccessException, InvalidDataException {
        ArrayList<Competition> competitions = competitionDAO.loadCompetitions();

        for (Competition competition : competitions) {
            if (competition.getResults() == null) {
                validateSimulationData(competitions);

                SimulationReport report = simulateCompetition(competition);
                CompetitionResult result = report.getMedalists();

                competition.setResults(result);

                updateMedals(result);
                competitionDAO.updateCompetition(competition);

                return report;
            }
        }

        return null;
    }

    /**
     * Clears competition results and resets delegation medals.
     *
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data is invalid
     */
    public void resetSimulation() throws DataAccessException, InvalidDataException {
        ArrayList<Competition> competitions = competitionDAO.loadCompetitions();
        ArrayList<Delegation> delegations = delegationDAO.loadDelegations();

        validateSimulationData(competitions);

        for (Competition competition : competitions) {
            if (competition.getResults() != null) {
                competition.clearResults();
                competitionDAO.updateCompetition(competition);
            }
        }

        for (Delegation delegation : delegations) {
            if (delegation.getGoldMedals() != 0 || delegation.getSilverMedals() != 0 || delegation.getBronzeMedals() != 0) {
                delegation.resetMedals();
                delegationDAO.updateDelegation(delegation);
            }
        }
    }

    /**
     * Simulates one competition using its format strategy.
     *
     * @param competition the competition to simulate
     * @return the ranked participant results and medal winners
     * @throws DataAccessException  if the athletes source cannot be read
     * @throws InvalidDataException if the data or participants are invalid
     */
    private SimulationReport simulateCompetition(Competition competition) throws DataAccessException, InvalidDataException {

        if (competition.getAthleteIds().size() < 3) {
            throw new InvalidDataException("A competition must have at least 3 athletes.");
        }

        ArrayList<Athlete> athletes = athleteDAO.loadAthletes();
        ArrayList<AthleteResult> athleteResults = new ArrayList<>();

        CompetitionSimulation simulation = CompetitionSimulation.forFormat(competition.getFormat());

        for (String athleteId : competition.getAthleteIds()) {
            Athlete athlete = findAthlete(athleteId, athletes);

            AthleteResult athleteResult = simulation.simulate(athlete, competition.getWeights());

            int position = 0;

            while (position < athleteResults.size() &&
                    simulation.compareResults(athleteResult, athleteResults.get(position)) >= 0) {
                position++;
            }

            athleteResults.add(position, athleteResult);
        }

        CompetitionResult medalists = new CompetitionResult(
                athleteResults.get(0).getAthlete().getId(),
                athleteResults.get(1).getAthlete().getId(),
                athleteResults.get(2).getAthlete().getId()
        );

        return new SimulationReport(athleteResults, medalists);
    }

    /**
     * Finds an athlete in the given list.
     *
     * @param id       the athlete's identifier
     * @param athletes the loaded athletes
     * @return the athlete with the given identifier
     * @throws InvalidDataException if the athlete does not exist
     */
    private Athlete findAthlete(String id, ArrayList<Athlete> athletes) throws InvalidDataException {

        for (Athlete athlete : athletes) {
            if (athlete.getId().equals(id)) {
                return athlete;
            }
        }

        throw new InvalidDataException("Athlete \"" + id + "\" does not exist.");
    }

    /**
     * Finds a delegation in the given list.
     *
     * @param code        the delegation's code
     * @param delegations the loaded delegations
     * @return the delegation with the given code
     * @throws InvalidDataException if the delegation does not exist
     */
    private Delegation findDelegation(String code, ArrayList<Delegation> delegations) throws InvalidDataException {

        for (Delegation delegation : delegations) {
            if (delegation.getCode().equals(code)) {
                return delegation;
            }
        }

        throw new InvalidDataException("Delegation \"" + code + "\" does not exist.");
    }

    /**
     * Checks that all participants and their delegations exist.
     *
     * @param competitions the competitions to simulate
     * @throws DataAccessException  if the data cannot be read
     * @throws InvalidDataException if the data or references are invalid
     */
    private void validateSimulationData(ArrayList<Competition> competitions) throws DataAccessException, InvalidDataException {
        ArrayList<Athlete> athletes = athleteDAO.loadAthletes();
        ArrayList<Delegation> delegations = delegationDAO.loadDelegations();

        for (Competition competition : competitions) {
            for (String athleteId : competition.getAthleteIds()) {
                Athlete athlete = findAthlete(athleteId, athletes);

                findDelegation(athlete.getDelegationCode(), delegations);
            }
        }
    }

    /**
     * Adds medals to the winners' delegations and saves the changes.
     *
     * @param result the medal winners of one competition
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data or references are invalid
     */
    private void updateMedals(CompetitionResult result) throws DataAccessException, InvalidDataException {
        ArrayList<Athlete> athletes = athleteDAO.loadAthletes();
        ArrayList<Delegation> delegations = delegationDAO.loadDelegations();

        Athlete goldAthlete = findAthlete(result.getGoldMedalist(), athletes);
        Athlete silverAthlete = findAthlete(result.getSilverMedalist(), athletes);
        Athlete bronzeAthlete = findAthlete(result.getBronzeMedalist(), athletes);

        Delegation goldDelegation = findDelegation(goldAthlete.getDelegationCode(), delegations);
        Delegation silverDelegation = findDelegation(silverAthlete.getDelegationCode(), delegations);
        Delegation bronzeDelegation = findDelegation(bronzeAthlete.getDelegationCode(), delegations);

        goldDelegation.addGoldMedals();
        silverDelegation.addSilverMedals();
        bronzeDelegation.addBronzeMedals();

        for (Delegation delegation : delegations) {
            if (delegation.getCode().equals(goldDelegation.getCode())
                    || delegation.getCode().equals(silverDelegation.getCode())
                    || delegation.getCode().equals(bronzeDelegation.getCode())) {
                delegationDAO.updateDelegation(delegation);
            }
        }
    }
}
