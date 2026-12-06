package business.model;

import java.util.ArrayList;

/**
 * Stores the full simulation report of one competition.
 */
public class SimulationReport {

    private final Competition competition;
    private final ArrayList<AthleteResult> athleteResults;
    private final CompetitionResult medalists;

    /**
     * Creates a competition simulation report.
     *
     * @param competition the competition that was simulated
     * @param athleteResults the athlete results in ranking order
     * @param medalists the gold, silver and bronze medal winners
     */
    public SimulationReport(
            Competition competition,
            ArrayList<AthleteResult> athleteResults,
            CompetitionResult medalists
    ) {
        this.competition = competition;
        this.athleteResults = athleteResults;
        this.medalists = medalists;
    }

    /**
     * Returns the competition that was simulated.
     *
     * @return the simulated competition
     */
    public Competition getCompetition() {
        return competition;
    }

    /**
     * Returns the athlete results in ranking order.
     *
     * @return the athlete results in ranking order
     */
    public ArrayList<AthleteResult> getAthleteResults() {
        return athleteResults;
    }

    /**
     * Returns the medal winners.
     *
     * @return the gold, silver and bronze medal winners
     */
    public CompetitionResult getMedalists() {
        return medalists;
    }
}
