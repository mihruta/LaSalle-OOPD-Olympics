package persistence.dao;

import business.model.Delegation;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Defines the persistence operations for delegations.
 */
public interface DelegationDAO {

    /**
     * Loads the delegations from the persistence source.
     *
     * @return the stored delegations
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    ArrayList<Delegation> loadDelegations() throws DataAccessException, InvalidDataException;

    /**
     * Updates an existing delegation in the persistence source.
     *
     * @param delegation the delegation with updated data
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid
     */
    void updateDelegation(Delegation delegation) throws DataAccessException, InvalidDataException;
}