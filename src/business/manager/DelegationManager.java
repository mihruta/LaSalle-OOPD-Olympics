package business.manager;

import business.model.Delegation;
import persistence.dao.DelegationDAO;

import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Handles delegation queries and medal standings.
 */
public class DelegationManager {

    private final DelegationDAO delegationDAO;

    /**
     * Creates a manager for delegation queries.
     *
     * @param delegationDAO the persistence source for delegations
     */
    public DelegationManager(DelegationDAO delegationDAO) {
        this.delegationDAO = delegationDAO;
    }

    /**
     * Returns all delegations sorted by name.
     *
     * @return the list of delegations in alphabetical order
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException if the delegation source cannot be read
     */
    public ArrayList<Delegation> getDelegations() throws InvalidDataException, DataAccessException {
        ArrayList<Delegation> delegations = delegationDAO.loadDelegations();

        delegations.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return delegations;
    }

    /**
     * Returns delegations sorted by their medals.
     * Sorts by gold, silver, bronze, and then by name.
     *
     * @return the list of delegations sorted by medals
     * @throws InvalidDataException if the stored data is invalid
     * @throws DataAccessException if the delegation source cannot be read
     */
    public ArrayList<Delegation> getDelegationsByMedals() throws InvalidDataException, DataAccessException {
        ArrayList<Delegation> delegations = getDelegations();

        delegations.sort((a, b) -> {
            if (a.getGoldMedals() != b.getGoldMedals()) {
                return Integer.compare(b.getGoldMedals(), a.getGoldMedals());
            }

            if (a.getSilverMedals() != b.getSilverMedals()) {
                return Integer.compare(b.getSilverMedals(), a.getSilverMedals());
            }

            if (a.getBronzeMedals() != b.getBronzeMedals()) {
                return Integer.compare(b.getBronzeMedals(), a.getBronzeMedals());
            }

            return a.getName().compareToIgnoreCase(b.getName());
        });

        return delegations;
    }

    /**
     * Checks whether a delegation with the given code exists.
     *
     * @param code the delegation code
     * @return true if the delegation exists
     * @throws DataAccessException if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    public boolean exists(String code) throws DataAccessException, InvalidDataException {

        for (Delegation delegation : delegationDAO.loadDelegations()) {
            if (delegation.getCode().equals(code)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Saves changes to an existing delegation during business operations.
     *
     * @param delegation the delegation with updated data
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid or the delegation is absent
     */
    void updateDelegation(Delegation delegation) throws DataAccessException, InvalidDataException {
        delegationDAO.updateDelegation(delegation);
    }

}
