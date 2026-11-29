package persistence.dao;

import business.model.Athlete;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;

/**
 * Defines the persistence operations for athletes.
 */
public interface AthleteDAO {

    /**
     * Loads the athletes from the persistence source.
     *
     * @return the stored athletes
     * @throws DataAccessException  if the source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    ArrayList<Athlete> loadAthletes() throws DataAccessException, InvalidDataException;

    /**
     * Adds an athlete to the persistence source.
     *
     * @param athlete the athlete to add
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid
     */
    void addAthlete(Athlete athlete) throws DataAccessException, InvalidDataException;

    /**
     * Deletes an athlete from the persistence source.
     *
     * @param id the identifier of the athlete to delete
     * @throws DataAccessException  if the data cannot be read or saved
     * @throws InvalidDataException if the data is invalid
     */
    void deleteAthlete(String id) throws DataAccessException, InvalidDataException;
}