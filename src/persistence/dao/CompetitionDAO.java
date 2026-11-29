package persistence.dao;

import business.model.Competition;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Defines the persistence operations for competitions.
 */
public interface CompetitionDAO {

    /**
     * Loads the competitions from the persistence source.
     *
     * @return the stored competitions
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    ArrayList<Competition> loadCompetitions() throws DataAccessException, InvalidDataException;

    /**
     * Adds a competition to the persistence source.
     *
     * @param competition the competition to add
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid
     */
    void addCompetition(Competition competition) throws DataAccessException, InvalidDataException;

    /**
     * Updates an existing competition in the persistence source.
     *
     * @param competition the competition with updated data
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid
     */
    void updateCompetition(Competition competition) throws DataAccessException, InvalidDataException;

    /**
     * Deletes a competition from the persistence source.
     *
     * @param id the identifier of the competition to delete
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid
     */
    void deleteCompetition(String id) throws DataAccessException, InvalidDataException;
}