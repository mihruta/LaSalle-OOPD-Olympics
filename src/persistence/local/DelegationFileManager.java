package persistence.local;

import business.model.Delegation;

import persistence.json.JsonDataMapper;
import persistence.dao.DelegationDAO;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

/**
 * Loads, saves, and updates delegations in a local JSON file.
 */
public class DelegationFileManager implements DelegationDAO {

    private final String fileName;
    private final JsonDataMapper jsonDataMapper;

    /**
     * Creates a file manager for delegations.json.
     */
    public DelegationFileManager() {
        this.fileName = "data/delegations.json";
        this.jsonDataMapper = new JsonDataMapper();
    }

    /**
     * Loads delegations from the required local file.
     *
     * @return the stored delegations
     * @throws DataAccessException  if the file cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    @Override
    public ArrayList<Delegation> loadDelegations() throws DataAccessException, InvalidDataException {

        try {
            String json = Files.readString(Path.of(this.fileName));
            return this.jsonDataMapper.parseDelegations(json);
        } catch (IOException e) {
            throw new DataAccessException("The delegations.json file can’t be accessed.", e);
        }
    }

    /**
     * Updates an existing delegation identified by its code.
     *
     * @param delegation the delegation with updated data
     * @throws DataAccessException  if the file cannot be read or written
     * @throws InvalidDataException if the data is invalid
     *                              or the delegation does not exist
     */
    @Override
    public void updateDelegation(Delegation delegation) throws DataAccessException, InvalidDataException {

        if (delegation == null) {
            throw new InvalidDataException("Delegation cannot be null.");
        }

        ArrayList<Delegation> delegations = loadDelegations();

        for (int i = 0; i < delegations.size(); i++) {
            if (delegations.get(i).getCode().equals(delegation.getCode())) {
                delegations.set(i, delegation);
                saveDelegations(delegations);
                return;
            }
        }

        throw new InvalidDataException("Delegation does not exist: " + delegation.getCode());
    }

    /**
     * Saves a validated list of delegations to the local file.
     *
     * @param delegations the delegations to save
     * @throws DataAccessException  if the file cannot be written
     * @throws InvalidDataException if the data is invalid
     */
    private void saveDelegations(ArrayList<Delegation> delegations) throws DataAccessException, InvalidDataException {

        String json = this.jsonDataMapper.toDelegationsJson(delegations);

        this.jsonDataMapper.parseDelegations(json);

        try {
            Files.writeString(Path.of(this.fileName), json);

        } catch (IOException e) {
            throw new DataAccessException("Cannot write in delegations.json", e);
        }
    }
}
