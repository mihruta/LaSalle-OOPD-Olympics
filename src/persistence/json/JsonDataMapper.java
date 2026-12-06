package persistence.json;

import business.model.Delegation;
import business.model.Athlete;
import business.model.CompetitionWeights;
import business.model.Competition;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import persistence.exceptions.InvalidDataException;

import java.util.ArrayList;
import java.util.HashSet;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/**
 * Converts JSON data into model objects and checks its contents.
 */
public class JsonDataMapper {

    /**
     * Parses and validates a JSON array of delegations.
     *
     * @param json the JSON text to parse
     * @return the parsed delegations
     * @throws InvalidDataException if the JSON or delegation data is invalid
     */
    public ArrayList<Delegation> parseDelegations(String json) throws InvalidDataException {

        if (json == null || json.isBlank()) {
            throw new InvalidDataException("Delegation data is empty.");
        }

        Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();

        try {
            JsonElement root = gson.fromJson(json, JsonElement.class);

            if (root == null || !root.isJsonArray()) {
                throw new InvalidDataException("Delegations must be a JSON array.");
            }

            ArrayList<Delegation> delegations = new ArrayList<>();
            HashSet<String> codes = new HashSet<>();

            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new InvalidDataException("Invalid delegation object.");
                }

                JsonObject object = element.getAsJsonObject();

                for (String field : new String[]{"code", "name"}) {
                    if (!object.has(field) || !object.get(field).isJsonPrimitive() || !object.get(field).getAsJsonPrimitive().isString()) {
                        throw new InvalidDataException("Invalid field: " + field);
                    }

                    if (object.get(field).getAsString().isBlank()) {
                        throw new InvalidDataException("Empty field: " + field);
                    }
                }

                for (String field : new String[]{"goldMedals", "silverMedals", "bronzeMedals"}) {
                    if (!object.has(field) || !object.get(field).isJsonPrimitive() || !object.get(field).getAsJsonPrimitive().isNumber()) {
                        throw new InvalidDataException("Invalid field: " + field);
                    }

                    int medals;

                    try {
                        medals = object.get(field).getAsBigDecimal().intValueExact();
                    } catch (ArithmeticException | NumberFormatException e) {
                        throw new InvalidDataException("Invalid medal count: " + field, e);
                    }

                    if (medals < 0) {
                        throw new InvalidDataException("Invalid medal count: " + field);
                    }
                }

                String code = object.get("code").getAsString();

                if (!code.matches("DLG-[A-Z]{3}")) {
                    throw new InvalidDataException("Delegation code is invalid.");
                }

                if (!codes.add(code)) {
                    throw new InvalidDataException("Duplicate delegation code.");
                }

                Delegation delegation = gson.fromJson(object, Delegation.class);

                delegations.add(delegation);
            }

            return delegations;

        } catch (JsonParseException e) {
            throw new InvalidDataException("Invalid JSON format.", e);
        }
    }

    /**
     * Converts one delegation into a JSON object.
     *
     * @param delegation the delegation to convert
     * @return the delegation JSON
     */
    public String toDelegationJson(Delegation delegation) {
        Gson gson = new Gson();
        return gson.toJson(delegation);
    }

    /**
     * Converts a list of delegations into a JSON array.
     *
     * @param delegations the delegations to convert
     * @return the delegations JSON
     */
    public String toDelegationsJson(ArrayList<Delegation> delegations) {
        Gson gson = new Gson();
        return gson.toJson(delegations);
    }

    /**
     * Parses and validates a JSON array of athletes.
     *
     * @param json the JSON text to parse
     * @return the parsed athletes
     * @throws InvalidDataException if the JSON or athlete data is invalid
     */
    public ArrayList<Athlete> parseAthletes(String json) throws InvalidDataException {

        if (json == null || json.isBlank()) {
            throw new InvalidDataException("Athlete data is empty.");
        }

        Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).setDateFormat("yyyy-MM-dd").create();

        try {
            JsonElement root = gson.fromJson(json, JsonElement.class);

            if (root == null || !root.isJsonArray()) {
                throw new InvalidDataException("Athletes must be a JSON array.");
            }

            ArrayList<Athlete> athletes = new ArrayList<>();
            HashSet<String> ids = new HashSet<>();

            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new InvalidDataException("Invalid athlete object.");
                }

                JsonObject object = element.getAsJsonObject();

                for (String field : new String[]{"id", "profile", "name", "birthDate", "delegationCode"}) {
                    if (!object.has(field) || !object.get(field).isJsonPrimitive() || !object.get(field).getAsJsonPrimitive().isString()) {
                        throw new InvalidDataException("Invalid field: " + field);
                    }

                    if (object.get(field).getAsString().isBlank()) {
                        throw new InvalidDataException("Empty field: " + field);
                    }
                }

                for (String field : new String[]{"speed", "endurance", "strength", "technique", "precision"}) {
                    if (!object.has(field) || !object.get(field).isJsonPrimitive() || !object.get(field).getAsJsonPrimitive().isNumber()) {
                        throw new InvalidDataException("Invalid field: " + field);
                    }

                    int value;

                    try {
                        value = object.get(field).getAsBigDecimal().intValueExact();
                    } catch (ArithmeticException | NumberFormatException e) {
                        throw new InvalidDataException("Invalid athlete attribute: " + field, e);
                    }

                    if (value < 1 || value > 100) {
                        throw new InvalidDataException("Invalid athlete attribute: " + field);
                    }
                }

                String id = object.get("id").getAsString();

                if (!ids.add(id)) {
                    throw new InvalidDataException("Duplicate athlete ID.");
                }

                String delegationCode = object.get("delegationCode").getAsString();

                if (!delegationCode.matches("DLG-[A-Z]{3}")) {
                    throw new InvalidDataException("Delegation code is invalid.");
                }

                String birthDate = object.get("birthDate").getAsString();

                if (!birthDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    throw new InvalidDataException("Invalid athlete birthDate: " + birthDate);
                }

                try {
                    LocalDate.parse(birthDate);
                } catch (DateTimeParseException e) {
                    throw new InvalidDataException("Invalid athlete birthDate: " + birthDate, e);
                }

                Athlete athlete = gson.fromJson(object, Athlete.class);

                if (athlete.getProfile() == null) {
                    throw new InvalidDataException("Invalid athlete profile.");
                }

                for (Athlete existing : athletes) {
                    if (existing.getDelegationCode().equals(athlete.getDelegationCode()) && existing.getName().equalsIgnoreCase(athlete.getName())) {
                        throw new InvalidDataException("Duplicate athlete name in the same delegation.");
                    }
                }

                athletes.add(athlete);
            }

            return athletes;

        } catch (JsonParseException e) {
            throw new InvalidDataException("Invalid JSON format.", e);
        }
    }

    /**
     * Converts one athlete into a JSON object.
     *
     * @param athlete the athlete to convert
     * @return the athlete JSON
     */
    public String toAthleteJson(Athlete athlete) {
        Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd").create();
        return gson.toJson(athlete);
    }

    /**
     * Converts a list of athletes into a JSON array.
     *
     * @param athletes the athletes to convert
     * @return the athletes JSON
     */
    public String toAthletesJson(ArrayList<Athlete> athletes) {
        Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd").create();
        return gson.toJson(athletes);
    }

    /**
     * Checks the competition attribute weights.
     *
     * @param object the competition JSON object
     * @throws InvalidDataException if the weights are invalid
     */
    private void validateCompetitionWeights(JsonObject object) throws InvalidDataException {

        if (!object.has("weights") || !object.get("weights").isJsonObject()) {
            throw new InvalidDataException("Invalid weights object.");
        }

        JsonObject weightsJson = object.getAsJsonObject("weights");

        for (String field : new String[]{"speed", "endurance", "strength", "technique", "precision"}) {
            if (!weightsJson.has(field) || !weightsJson.get(field).isJsonPrimitive() || !weightsJson.get(field).getAsJsonPrimitive().isNumber()) {
                throw new InvalidDataException("Invalid weight field: " + field);
            }
        }

        Gson gson = new Gson();

        CompetitionWeights weights = gson.fromJson(weightsJson, CompetitionWeights.class);

        if (!weights.isValid()) {
            throw new InvalidDataException("Invalid competition weights.");
        }
    }

    /**
     * Checks the participant IDs and returns their unique values.
     *
     * @param object the competition JSON object
     * @return the participant IDs
     * @throws InvalidDataException if the participant IDs are invalid
     */
    private HashSet<String> validateCompetitionParticipants(JsonObject object) throws InvalidDataException {

        if (!object.has("athleteIds") || !object.get("athleteIds").isJsonArray()) {
            throw new InvalidDataException("Invalid athlete IDs array.");
        }

        if (object.getAsJsonArray("athleteIds").size() < 3) {
            throw new InvalidDataException("Competition must have at least 3 athletes.");
        }

        HashSet<String> participantIds = new HashSet<>();

        for (JsonElement element : object.getAsJsonArray("athleteIds")) {
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                throw new InvalidDataException("Invalid athlete ID.");
            }

            String id = element.getAsString();

            if (id.isBlank()) {
                throw new InvalidDataException("Empty athlete ID.");
            }

            if (!participantIds.add(id)) {
                throw new InvalidDataException("Duplicate athlete ID: " + id);
            }
        }

        return participantIds;
    }

    /**
     * Parses and validates a JSON array of competitions.
     *
     * @param json the JSON text to parse
     * @return the parsed competitions
     * @throws InvalidDataException if the JSON or competition data is invalid
     */
    public ArrayList<Competition> parseCompetitions(String json) throws InvalidDataException {

        if (json == null || json.isBlank()) {
            throw new InvalidDataException("Competition data is empty.");
        }

        Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).setDateFormat("yyyy-MM-dd HH:mm").create();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

        try {
            JsonElement root = gson.fromJson(json, JsonElement.class);

            if (root == null || !root.isJsonArray()) {
                throw new InvalidDataException("Competitions must be a JSON array.");
            }

            ArrayList<Competition> competitions = new ArrayList<>();
            HashSet<String> ids = new HashSet<>();

            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new InvalidDataException("Invalid competition object.");
                }

                JsonObject object = element.getAsJsonObject();

                for (String field : new String[]{"id", "format", "name", "dateTime"}) {
                    if (!object.has(field) || !object.get(field).isJsonPrimitive() || !object.get(field).getAsJsonPrimitive().isString()) {
                        throw new InvalidDataException("Invalid field: " + field);
                    }

                    if (object.get(field).getAsString().isBlank()) {
                        throw new InvalidDataException("Empty field: " + field);
                    }
                }

                String id = object.get("id").getAsString();

                if (!id.matches("CMP-[0-9]+")) {
                    throw new InvalidDataException("Invalid competition ID: " + id);
                }

                if (!ids.add(id)) {
                    throw new InvalidDataException("Duplicate competition ID: " + id);
                }

                String dateTime = object.get("dateTime").getAsString();

                if (!dateTime.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
                    throw new InvalidDataException("Invalid competition dateTime: " + dateTime);
                }

                try {
                    LocalDateTime.parse(dateTime, formatter);
                } catch (DateTimeParseException e) {
                    throw new InvalidDataException("Invalid competition dateTime: " + dateTime, e);
                }

                validateCompetitionWeights(object);

                HashSet<String> participantIds = validateCompetitionParticipants(object);

                validateCompetitionResults(object, participantIds);

                Competition competition = gson.fromJson(object, Competition.class);

                if (competition.getFormat() == null) {
                    throw new InvalidDataException("Invalid competition format.");
                }

                competitions.add(competition);
            }

            return competitions;

        } catch (JsonParseException e) {
            throw new InvalidDataException("Invalid JSON format.", e);
        }
    }

    /**
     * Checks that medal winners are different competition participants.
     *
     * @param object         the competition JSON object
     * @param participantIds the competition participant IDs
     * @throws InvalidDataException if the results are invalid
     */
    private void validateCompetitionResults(JsonObject object, HashSet<String> participantIds) throws InvalidDataException {

        if (!object.has("results") || object.get("results").isJsonNull()) {
            return;
        }

        if (!object.get("results").isJsonObject()) {
            throw new InvalidDataException("Invalid competition results.");
        }

        JsonObject results = object.getAsJsonObject("results");
        HashSet<String> winners = new HashSet<>();

        for (String medal : new String[]{"gold", "silver", "bronze"}) {
            if (!results.has(medal) || !results.get(medal).isJsonPrimitive() || !results.get(medal).getAsJsonPrimitive().isString()) {
                throw new InvalidDataException("Invalid medal field: " + medal);
            }

            String id = results.get(medal).getAsString();

            if (!participantIds.contains(id)) {
                throw new InvalidDataException("Medal winner is not a competition participant: " + id);
            }

            if (!winners.add(id)) {
                throw new InvalidDataException("Duplicate medal winner: " + id);
            }
        }
    }

    /**
     * Converts one competition into a JSON object.
     *
     * @param competition the competition to convert
     * @return the competition JSON
     */
    public String toCompetitionJson(Competition competition) {
        Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm").serializeNulls().create();
        return gson.toJson(competition);
    }

    /**
     * Converts a list of competitions into a JSON array.
     *
     * @param competitions the competitions to convert
     * @return the competitions JSON
     */
    public String toCompetitionsJson(ArrayList<Competition> competitions) {
        Gson gson = new GsonBuilder().setDateFormat("yyyy-MM-dd HH:mm").serializeNulls().create();
        return gson.toJson(competitions);
    }
}