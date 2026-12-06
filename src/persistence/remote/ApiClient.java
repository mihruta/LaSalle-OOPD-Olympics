package persistence.remote;

import persistence.exceptions.DataAccessException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Sends HTTP requests to the university API.
 */
public class ApiClient {

    private static final String BASE_URL = "https://balandrau.salle.url.edu/dpoo";
    private final String groupId;
    private final HttpClient httpClient;

    /**
     * Creates an API client for a project group.
     *
     * @param groupId the group identifier from eStudy
     * @throws IllegalArgumentException if the group identifier is invalid
     */
    public ApiClient(String groupId) {
        if (groupId == null || !groupId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid API group identifier.");
        }

        this.groupId = groupId;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    /**
     * Loads a resource from the API.
     *
     * @param resource athletes, delegations, or competitions
     * @return the response body
     * @throws DataAccessException      if the request fails
     * @throws IllegalArgumentException if the resource is unsupported
     */
    public String get(String resource) throws DataAccessException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(resource))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

        return send(request);
    }

    /**
     * Sends JSON data to an API resource.
     *
     * @param resource athletes, delegations, or competitions
     * @param json the JSON body to send
     * @return the response body
     * @throws DataAccessException if the request fails
     * @throws IllegalArgumentException if the resource or body is invalid
     */
    public String post(String resource, String json) throws DataAccessException {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("JSON body cannot be empty.");
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(resource))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        json,
                        StandardCharsets.UTF_8
                ))
                .build();

        return send(request);
    }

    /**
     * Deletes records with an exact identifier.
     * Uses code for delegations and id for other resources.
     *
     * @param resource athletes, delegations, or competitions
     * @param identifier the athlete ID, competition ID, or delegation code
     * @return the response body
     * @throws DataAccessException if the request fails
     * @throws IllegalArgumentException if the resource or identifier is invalid
     */
    public String delete(String resource, String identifier) throws DataAccessException {

        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Record identifier cannot be empty.");
        }

        URI resourceUri = buildUri(resource);

        String field = "delegations".equals(resource) ? "code" : "id";
        String encodedIdentifier = URLEncoder.encode(identifier, StandardCharsets.UTF_8).replace("+", "%20");

        URI uri = URI.create(resourceUri + "?" + field + "=" + encodedIdentifier);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .DELETE()
                .build();

        return send(request);
    }

    /**
     * Builds the URL of a resource for the configured group.
     *
     * @param resource the resource name
     * @return the resource URI
     * @throws IllegalArgumentException if the resource is unsupported
     */
    private URI buildUri(String resource) {
        if (!"athletes".equals(resource) && !"delegations".equals(resource) && !"competitions".equals(resource)) {
            throw new IllegalArgumentException("Unsupported API resource: " + resource);
        }

        String encodedGroupId = URLEncoder.encode(this.groupId, StandardCharsets.UTF_8).replace("+", "%20");
        return URI.create(BASE_URL + "/" + encodedGroupId + "/" + resource);
    }

    /**
     * Sends a request and checks its HTTP status.
     *
     * @param request the request to send
     * @return the response body
     * @throws DataAccessException if the connection or request fails
     */
    private String send(HttpRequest request) throws DataAccessException {
        try {
            HttpResponse<String> response = this.httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            int statusCode = response.statusCode();

            if (statusCode < 200 || statusCode >= 300) {
                throw new DataAccessException(
                        "API request failed: "
                                + request.method()
                                + " "
                                + request.uri()
                                + " (HTTP "
                                + statusCode
                                + ").",
                        null
                );
            }

            return response.body();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DataAccessException("API request was interrupted.", e);

        } catch (IOException e) {
            throw new DataAccessException("Cannot connect to the API.", e);
        }
    }
}