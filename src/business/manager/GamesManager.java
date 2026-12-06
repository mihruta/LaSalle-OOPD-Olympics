package business.manager;

import business.model.Athlete;
import business.model.Competition;
import business.model.CompetitionResult;
import business.model.Delegation;
import business.model.AthleteResult;
import business.model.SimulationReport;
import business.simulation.CompetitionSimulation;

import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Simulates competitions and updates delegation medals.
 */
public class GamesManager {

    private final DelegationManager delegationManager;
    private final AthleteManager athleteManager;
    private final CompetitionManager competitionManager;

    /**
     * Creates the games manager with the required business managers.
     *
     * @param delegationManager  the manager for delegations
     * @param athleteManager     the manager for athletes
     * @param competitionManager the manager for competitions
     */
    public GamesManager(
            DelegationManager delegationManager,
            AthleteManager athleteManager,
            CompetitionManager competitionManager
    ) {
        this.delegationManager = delegationManager;
        this.athleteManager = athleteManager;
        this.competitionManager = competitionManager;
    }

    /**
     * Checks if there are competitions to simulate.
     *
     * @return true if at least one competition exists
     * @throws DataAccessException  if the competition source cannot be read
     * @throws InvalidDataException if the competitions data is invalid
     */
    public boolean isAbleToSimulate() throws DataAccessException, InvalidDataException {
        ArrayList<Competition> competitions = competitionManager.getCompetitions();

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
        ArrayList<Competition> competitions = competitionManager.getCompetitions();

        for (int i = 0; i < competitions.size(); i++) {
            Competition competition = competitions.get(i);
            if (competition.getResults() == null) {
                validateSimulationData(competitions);

                ArrayList<Delegation> delegations = delegationManager.getDelegations();
                ArrayList<Delegation> updatedDelegations = copyDelegations(delegations);
                ArrayList<Competition> updatedCompetitions = new ArrayList<>(competitions);
                competition = copyCompetition(competition);
                updatedCompetitions.set(i, competition);

                SimulationReport report = simulateCompetition(competition);
                CompetitionResult result = report.getMedalists();

                competition.setResults(result);

                updateMedals(result, updatedDelegations);
                saveSimulationChanges(competitions, updatedCompetitions, delegations, updatedDelegations);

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
        ArrayList<Competition> competitions = competitionManager.getCompetitions();
        ArrayList<Delegation> delegations = delegationManager.getDelegations();

        validateSimulationData(competitions);

        ArrayList<Competition> updatedCompetitions = new ArrayList<>();
        ArrayList<Delegation> updatedDelegations = copyDelegations(delegations);

        for (Competition competition : competitions) {
            Competition updatedCompetition = copyCompetition(competition);
            updatedCompetition.clearResults();
            updatedCompetitions.add(updatedCompetition);
        }

        for (Delegation delegation : updatedDelegations) {
            delegation.resetMedals();
        }

        saveSimulationChanges(competitions, updatedCompetitions, delegations, updatedDelegations);
    }

    /**
     * Copies a competition before changing its results.
     *
     * @param competition the stored competition
     * @return a copy with the same details and results
     */
    private Competition copyCompetition(Competition competition) {
        Competition copy = new Competition(
                competition.getId(), competition.getName(), competition.getFormat(),
                competition.getDateTime(), competition.getWeights(),
                new ArrayList<>(competition.getAthleteIds())
        );
        copy.setResults(competition.getResults());
        return copy;
    }

    /**
     * Copies delegations so their previous medals remain available for recovery.
     *
     * @param delegations the stored delegations
     * @return copies in the same order
     */
    private ArrayList<Delegation> copyDelegations(ArrayList<Delegation> delegations) {
        ArrayList<Delegation> copies = new ArrayList<>();

        for (Delegation delegation : delegations) {
            copies.add(new Delegation(
                    delegation.getCode(), delegation.getName(), delegation.getGoldMedals(),
                    delegation.getSilverMedals(), delegation.getBronzeMedals()
            ));
        }

        return copies;
    }

    /**
     * Saves changed results and medals, restoring previous values on failure.
     * Original and updated lists must have the same order.
     *
     * @param competitions        the previous competitions
     * @param updatedCompetitions the competitions after simulation or reset
     * @param delegations         the previous delegations
     * @param updatedDelegations  the delegations with updated medals
     * @throws DataAccessException  if saving or recovery fails
     * @throws InvalidDataException if the changes cannot be saved
     */
    private void saveSimulationChanges(
            ArrayList<Competition> competitions,
            ArrayList<Competition> updatedCompetitions,
            ArrayList<Delegation> delegations,
            ArrayList<Delegation> updatedDelegations
    ) throws DataAccessException, InvalidDataException {
        ArrayList<Integer> attemptedCompetitions = new ArrayList<>();
        ArrayList<Integer> attemptedDelegations = new ArrayList<>();

        try {
            for (int i = 0; i < competitions.size(); i++) {
                // Copies share the original result until it is replaced or cleared.
                if (competitions.get(i).getResults() != updatedCompetitions.get(i).getResults()) {
                    attemptedCompetitions.add(i);
                    competitionManager.updateCompetition(updatedCompetitions.get(i));
                }
            }

            for (int i = 0; i < delegations.size(); i++) {
                Delegation original = delegations.get(i);
                Delegation updated = updatedDelegations.get(i);

                if (original.getGoldMedals() != updated.getGoldMedals()
                        || original.getSilverMedals() != updated.getSilverMedals()
                        || original.getBronzeMedals() != updated.getBronzeMedals()) {
                    attemptedDelegations.add(i);
                    delegationManager.updateDelegation(updated);
                }
            }
        } catch (DataAccessException | InvalidDataException failure) {
            boolean restored = true;

            for (int i = attemptedDelegations.size() - 1; i >= 0; i--) {
                try {
                    delegationManager.updateDelegation(delegations.get(attemptedDelegations.get(i)));
                } catch (DataAccessException | InvalidDataException recoveryError) {
                    failure.addSuppressed(recoveryError);
                    restored = false;
                }
            }

            for (int i = attemptedCompetitions.size() - 1; i >= 0; i--) {
                try {
                    competitionManager.updateCompetition(competitions.get(attemptedCompetitions.get(i)));
                } catch (DataAccessException | InvalidDataException recoveryError) {
                    failure.addSuppressed(recoveryError);
                    restored = false;
                }
            }

            if (!restored) {
                throw new DataAccessException(
                        "Simulation data could not be saved or fully restored. "
                                + "Check stored results and medals before retrying.", failure
                );
            }

            throw failure;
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

        ArrayList<Athlete> athletes = athleteManager.getAthletes();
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

        return new SimulationReport(competition, athleteResults, medalists);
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
        ArrayList<Athlete> athletes = athleteManager.getAthletes();
        ArrayList<Delegation> delegations = delegationManager.getDelegations();

        for (Competition competition : competitions) {
            for (String athleteId : competition.getAthleteIds()) {
                Athlete athlete = findAthlete(athleteId, athletes);

                findDelegation(athlete.getDelegationCode(), delegations);
            }
        }
    }

    /**
     * Adds medals to temporary delegation copies before saving.
     *
     * @param result      the medal winners of one competition
     * @param delegations the delegation copies to update
     * @throws DataAccessException  if the athletes cannot be read
     * @throws InvalidDataException if the data or references are invalid
     */
    private void updateMedals(CompetitionResult result, ArrayList<Delegation> delegations)
            throws DataAccessException, InvalidDataException {
        ArrayList<Athlete> athletes = athleteManager.getAthletes();

        Athlete goldAthlete = findAthlete(result.getGoldMedalist(), athletes);
        Athlete silverAthlete = findAthlete(result.getSilverMedalist(), athletes);
        Athlete bronzeAthlete = findAthlete(result.getBronzeMedalist(), athletes);

        Delegation goldDelegation = findDelegation(goldAthlete.getDelegationCode(), delegations);
        Delegation silverDelegation = findDelegation(silverAthlete.getDelegationCode(), delegations);
        Delegation bronzeDelegation = findDelegation(bronzeAthlete.getDelegationCode(), delegations);

        goldDelegation.addGoldMedals();
        silverDelegation.addSilverMedals();
        bronzeDelegation.addBronzeMedals();
    }
}
