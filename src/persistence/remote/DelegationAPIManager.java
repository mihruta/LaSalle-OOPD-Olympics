package persistence.remote;

import business.model.Delegation;

import persistence.json.JsonDataMapper;
import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import persistence.dao.DelegationDAO;

import java.util.ArrayList;

/**
 * Loads and updates delegations through the API.
 */
public class DelegationAPIManager implements DelegationDAO {

    private final ApiClient apiClient;
    private final JsonDataMapper jsonDataMapper;

    /**
     * Creates a delegation manager using the shared API client.
     *
     * @param apiClient the client for the selected project group
     */
    public DelegationAPIManager(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.jsonDataMapper = new JsonDataMapper();
    }

    /**
     * Loads and validates the delegations stored in the API.
     *
     * @return the stored delegations
     * @throws DataAccessException if the request fails
     * @throws InvalidDataException if the stored data is invalid
     */
    @Override
    public ArrayList<Delegation> loadDelegations() throws DataAccessException, InvalidDataException {
        String json = this.apiClient.get("delegations");
        return this.jsonDataMapper.parseDelegations(json);
    }

    /**
     * Replaces an existing delegation with updated data.
     * The replacement uses separate DELETE and POST requests.
     *
     * @param delegation the delegation with updated data
     * @throws DataAccessException if a request or verification fails
     * @throws InvalidDataException if the data is invalid or the delegation does not exist
     */
    @Override
    public void updateDelegation(Delegation delegation) throws DataAccessException, InvalidDataException {

        if (delegation == null) {
            throw new InvalidDataException("Delegation cannot be null.");
        }

        ArrayList<Delegation> delegations = loadDelegations();

        int index = -1;

        for (int i = 0; i < delegations.size(); i++) {
            if (delegations.get(i).getCode().equals(delegation.getCode())) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            throw new InvalidDataException("Delegation does not exist: " + delegation.getCode());
        }

        String originalJson = this.jsonDataMapper.toDelegationJson(delegations.get(index));
        delegations.set(index, delegation);

        String listJson = this.jsonDataMapper.toDelegationsJson(delegations);
        this.jsonDataMapper.parseDelegations(listJson);

        String delegationJson = this.jsonDataMapper.toDelegationJson(delegation);

        if (originalJson.equals(delegationJson)) {
            return;
        }

        try {
            this.apiClient.delete("delegations", delegation.getCode());

            ArrayList<Delegation> remainingDelegations = loadDelegations();

            for (Delegation remaining : remainingDelegations) {
                if (remaining.getCode().equals(delegation.getCode())) {
                    throw new DataAccessException("The previous delegation was not deleted.", null);
                }
            }

            this.apiClient.post("delegations", delegationJson);

            ArrayList<Delegation> savedDelegations = loadDelegations();

            for (Delegation saved : savedDelegations) {
                if (saved.getCode().equals(delegation.getCode())) {
                    String savedJson = this.jsonDataMapper.toDelegationJson(saved);

                    if (!savedJson.equals(delegationJson)) {
                        throw new DataAccessException("Stored delegation data does not match the request.", null);
                    }

                    return;
                }
            }

            throw new DataAccessException("The updated delegation was not found.", null);

        } catch (DataAccessException | InvalidDataException e) {
            if (recoverDelegation(delegation.getCode(), delegationJson, originalJson, e)) {
                return;
            }

            throw new DataAccessException(
                    "Delegation update failed: " + delegation.getCode() + ". The original data is present.", e
            );
        }
    }

    /**
     * Finds the current JSON of one delegation.
     *
     * @param code the delegation code
     * @return the delegation JSON, or null if it is absent
     * @throws DataAccessException if the request fails
     * @throws InvalidDataException if the stored data is invalid
     */
    private String findDelegationJson(String code) throws DataAccessException, InvalidDataException {

        for (Delegation delegation : loadDelegations()) {
            if (delegation.getCode().equals(code)) {
                return this.jsonDataMapper.toDelegationJson(delegation);
            }
        }

        return null;
    }

    /**
     * Checks an uncertain update and restores an absent delegation.
     * Does not overwrite an existing record or blindly repeat a POST.
     *
     * @param code the delegation code
     * @param updatedJson the intended new data
     * @param originalJson the original stored data
     * @param updateFailure the original update error
     * @return true if the update is confirmed, or false if original data is present
     * @throws DataAccessException if recovery cannot be confirmed
     */
    private boolean recoverDelegation(
            String code,
            String updatedJson,
            String originalJson,
            Exception updateFailure
    ) throws DataAccessException {

        try {
            String currentJson = findDelegationJson(code);

            if (updatedJson.equals(currentJson)) {
                return true;
            }

            if (originalJson.equals(currentJson)) {
                return false;
            }

            if (currentJson != null) {
                throw new DataAccessException(
                        "Different delegation data is present. " + "It was not overwritten.", null
                );
            }

            try {
                this.apiClient.post("delegations", originalJson);

            } catch (DataAccessException restoreFailure) {
                updateFailure.addSuppressed(restoreFailure);
            }

            currentJson = findDelegationJson(code);

            if (originalJson.equals(currentJson)) {
                return false;
            }

            if (updatedJson.equals(currentJson)) {
                return true;
            }

            throw new DataAccessException("Delegation restoration was not confirmed.", null);

        } catch (DataAccessException | InvalidDataException recoveryFailure) {
            DataAccessException error = new DataAccessException(
                    "Delegation update and recovery were not confirmed: " + code + ". Check the remote data before retrying.",
                    updateFailure
            );

            error.addSuppressed(recoveryFailure);
            throw error;
        }
    }
}