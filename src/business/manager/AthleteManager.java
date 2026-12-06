package business.manager;

import business.model.Athlete;
import business.model.AthleteProfile;

import persistence.dao.AthleteDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;

/**
 * Manages athletes in the Olympic Games.
 * Handles registration, searching, and deletion.
 */
public class AthleteManager {

    private final AthleteDAO athleteDAO;
    private final DelegationManager delegationManager;

    /**
     * Creates the athlete manager with its required dependencies.
     *
     * @param athleteDAO the persistence source for athletes
     * @param delegationManager the manager for delegation queries
     */
    public AthleteManager(
            AthleteDAO athleteDAO,
            DelegationManager delegationManager
    ) {
        this.athleteDAO = athleteDAO;
        this.delegationManager = delegationManager;
    }

    /**
     * Loads athletes for operations inside the business package.
     *
     * @return the stored athletes
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    ArrayList<Athlete> getAthletes() throws DataAccessException, InvalidDataException {
        return athleteDAO.loadAthletes();
    }

    /**
     * Creates a new athlete with a unique ID and random attributes.
     *
     * @param name           the athlete's name
     * @param birthDate      the athlete's date of birth
     * @param delegationCode the athlete's delegation code
     * @param profile        the athlete's profile
     * @return the athlete after successful persistence
     * @throws InvalidDataException if the delegation does not exist or the athlete already exists
     * @throws DataAccessException  if the data cannot be read or saved
     */
    public Athlete createAthlete(String name, Date birthDate, String delegationCode, AthleteProfile profile)
            throws InvalidDataException, DataAccessException {

        if (!delegationManager.exists(delegationCode)) {
            throw new InvalidDataException("Delegation does not exist.");
        }

        if (isAthleteDuplicate(name, delegationCode)) {
            throw new InvalidDataException("Athlete already exists in this delegation.");
        }

        String newId = generateAthleteId();

        int speed = generateRandomAttribute();
        int endurance = generateRandomAttribute();
        int strength = generateRandomAttribute();
        int technique = generateRandomAttribute();
        int precision = generateRandomAttribute();

        Athlete newAthlete = new Athlete(
                newId, name, birthDate, delegationCode, profile,
                speed, endurance, strength, technique, precision
        );
        athleteDAO.addAthlete(newAthlete);
        return newAthlete;
    }

    /**
     * Searches for athletes by name, ignoring uppercase and lowercase letters.
     *
     * @param query the name or part of the name to search for
     * @return the list of matching athletes
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException  if the athlete source cannot be read
     */
    public ArrayList<Athlete> searchAthletes(String query) throws InvalidDataException, DataAccessException {

        ArrayList<Athlete> athletes = getAthletes();
        ArrayList<Athlete> result = new ArrayList<>();
        String searchTerm = query.toLowerCase(Locale.ROOT);

        for (Athlete athlete : athletes) {
            if (athlete.getName().toLowerCase(Locale.ROOT).contains(searchTerm)) {
                result.add(athlete);
            }
        }

        return result;
    }

    /**
     * Returns all athletes belonging to a delegation.
     *
     * @param code the delegation code
     * @return the athletes in the delegation
     * @throws DataAccessException if the athlete source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public ArrayList<Athlete> getAthletesByDelegation(String code) throws DataAccessException, InvalidDataException {

        ArrayList<Athlete> athletes = getAthletes();
        ArrayList<Athlete> result = new ArrayList<>();

        for (Athlete athlete : athletes) {
            if (code.equals(athlete.getDelegationCode())) {
                result.add(athlete);
            }
        }

        return result;
    }

    /**
     * Finds an athlete by its identifier.
     *
     * @param id the athlete identifier
     * @return the athlete, or null if it does not exist
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public Athlete getAthlete(String id) throws DataAccessException, InvalidDataException {
        for (Athlete athlete : getAthletes()) {
            if (athlete.getId().equals(id)) {
                return athlete;
            }
        }

        return null;
    }

    /**
     * Deletes an athlete after the controller handles affected competitions.
     *
     * @param id the athlete identifier
     * @return true if deleted, or false if the athlete does not exist
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the stored data is invalid
     */
    public boolean deleteAthlete(String id) throws DataAccessException, InvalidDataException {
        if (getAthlete(id) == null) {
            return false;
        }

        athleteDAO.deleteAthlete(id);
        return true;
    }

    /**
     * Checks if an athlete with the same name exists in a delegation.
     *
     * @param name           the athlete's name
     * @param delegationCode the delegation's code
     * @return true if the athlete already exists, false otherwise
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException  if the athlete source cannot be read
     */
    private boolean isAthleteDuplicate(String name, String delegationCode)
            throws InvalidDataException, DataAccessException {

        ArrayList<Athlete> athletes = getAthletes();

        for (Athlete athlete : athletes) {
            if (athlete.getName().equalsIgnoreCase(name)
                    && athlete.getDelegationCode().equals(delegationCode)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Generates an unused athlete ID without assuming a format for stored IDs.
     *
     * @return the new athlete ID
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException  if the athlete source cannot be read
     */
    private String generateAthleteId()
            throws InvalidDataException, DataAccessException {

        ArrayList<Athlete> athletes = getAthletes();

        HashSet<String> existingIds = new HashSet<>();

        for (Athlete athlete : athletes) {
            existingIds.add(athlete.getId());
        }

        int number = 1;
        String id = String.format(Locale.ROOT, "ATH-%04d", number);

        while (existingIds.contains(id)) {
            number++;
            id = String.format(Locale.ROOT, "ATH-%04d", number);
        }

        return id;
    }

    /**
     * Generates a random attribute value from 1 to 100.
     *
     * @return a random attribute value
     */
    private int generateRandomAttribute() {
        return (int) (Math.random() * 100) + 1;
    }
}
