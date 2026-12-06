import business.GamesController;

import business.manager.AthleteManager;
import business.manager.CompetitionManager;
import business.manager.DelegationManager;
import business.manager.GamesManager;

import persistence.local.AthleteFileManager;
import persistence.csv.CompetitionCSVReader;
import persistence.local.CompetitionFileManager;
import persistence.local.DelegationFileManager;

import persistence.remote.ApiClient;
import persistence.remote.AthleteAPIManager;
import persistence.remote.CompetitionAPIManager;
import persistence.remote.DelegationAPIManager;

import persistence.dao.AthleteDAO;
import persistence.dao.CompetitionDAO;
import persistence.dao.DelegationDAO;

import persistence.exceptions.DataAccessException;
import persistence.exceptions.InvalidDataException;

import presentation.menu.AthleteMenu;
import presentation.menu.CompetitionMenu;
import presentation.io.ConsoleIO;
import presentation.menu.DelegationMenu;
import presentation.view.MedalTableView;
import presentation.menu.Menu;
import presentation.menu.SimulationMenu;

/**
 * LA28 Games Lab - Olympic Games Simulator
 *
 * This project was developed with a lot of effort, dedication,
 * and teamwork. We worked hard to make the application complete,
 * well-organized, and easy to understand.
 *
 * We also wanted to follow a real team development process.
 * We planned and divided our work into GitHub issues, assigned
 * tasks, used separate branches, and reviewed each other's
 * pull requests before merging our changes.
 *
 * Our GitHub repository shows the development process,
 * including the tasks, contributions, and project history.
 * We hope it reflects the effort we put into this project.
 *
 * GitHub Repository:
 * https://github.com/mihruta/LaSalle-OOPD-Olympics
 *
 * This class initializes and starts the application.
 */
public class Main {

    /**
     * Checks the required data and starts the main menu.
     *
     * @param args the command-line arguments
     */
    public static void main(String[] args) {
        showWelcome();

        DelegationDAO delegationDAO;
        AthleteDAO athleteDAO;
        CompetitionDAO competitionDAO;

        System.out.println("Checking API status...");

        try {
            ApiClient apiClient = new ApiClient("S1-Project-ICE20");

            delegationDAO = new DelegationAPIManager(apiClient);
            athleteDAO = new AthleteAPIManager(apiClient);
            competitionDAO = new CompetitionAPIManager(apiClient);

            validatePersistenceSource(delegationDAO, athleteDAO, competitionDAO);

            System.out.println("API OK");

        } catch (DataAccessException | InvalidDataException e) {
            System.out.println("Error: The API isn’t available.");
            System.out.println();
            System.out.println("Verifying local files...");

            delegationDAO = new DelegationFileManager();
            athleteDAO = new AthleteFileManager();
            competitionDAO = new CompetitionFileManager();

            try {
                validatePersistenceSource(delegationDAO, athleteDAO, competitionDAO);

            } catch (DataAccessException localError) {
                System.out.println();
                System.out.println("Error: " + localError.getMessage());
                System.out.println("Shutting down...");
                return;

            } catch (InvalidDataException localError) {
                System.out.println();
                System.out.println("Error: Local files contain invalid data.");
                System.out.println(localError.getMessage());
                System.out.println("Shutting down...");
                return;
            }

        }

        System.out.println();
        System.out.println("Starting program...");

        CompetitionCSVReader competitionCSVReader = new CompetitionCSVReader();

        DelegationManager delegationManager = new DelegationManager(delegationDAO);

        AthleteManager athleteManager = new AthleteManager(
                athleteDAO,
                delegationManager
        );

        CompetitionManager competitionManager = new CompetitionManager(
                competitionDAO,
                competitionCSVReader,
                athleteManager
        );

        GamesManager gamesManager = new GamesManager(
                delegationManager,
                athleteManager,
                competitionManager
        );

        GamesController gamesController = new GamesController(
                delegationManager,
                athleteManager,
                competitionManager,
                gamesManager
        );

        ConsoleIO consoleIO = new ConsoleIO();
        MedalTableView medalTableView = new MedalTableView();

        DelegationMenu delegationMenu = new DelegationMenu(
                gamesController,
                consoleIO,
                medalTableView
        );

        AthleteMenu athleteMenu = new AthleteMenu(
                gamesController,
                consoleIO
        );

        CompetitionMenu competitionMenu = new CompetitionMenu(
                gamesController,
                consoleIO
        );

        SimulationMenu simulationMenu = new SimulationMenu(
                gamesController,
                consoleIO,
                medalTableView
        );
        Menu menu = new Menu(
                delegationMenu,
                athleteMenu,
                competitionMenu,
                simulationMenu,
                consoleIO
        );

        menu.run();
    }

    /**
     * Checks that all selected persistence sources can be read and parsed.
     *
     * @param delegationDAO the selected delegation source
     * @param athleteDAO the selected athlete source
     * @param competitionDAO the selected competition source
     * @throws DataAccessException if a source cannot be read
     * @throws InvalidDataException if the stored data is invalid
     */
    private static void validatePersistenceSource(
            DelegationDAO delegationDAO,
            AthleteDAO athleteDAO,
            CompetitionDAO competitionDAO
    ) throws DataAccessException, InvalidDataException {

        delegationDAO.loadDelegations();
        athleteDAO.loadAthletes();
        competitionDAO.loadCompetitions();
    }

    /**
     * Shows the application logo and welcome message.
     */
    private static void showWelcome() {
        System.out.println("""
                 __     __   ____  ____     ___   __   _  _  ____  ____    __     __   ____
                (  )   / _\\ (___ \\/ _  \\   / __) / _\\ ( \\/ )(  __)/ ___)  (  )   / _\\ (  _ \\
                / (_/\\/    \\ / __/) _  (  ( (_ \\/    \\/ \\/ \\ ) _) \\___ \\  / (_/\\/    \\ ) _ (
                \\____/\\_/\\_/(____)\\____/   \\___/\\_/\\_/\\_)(_/(____)(____/  \\____/\\_/\\_/(____/
                """);

        System.out.println("Welcome to LA28 Games Lab.");
        System.out.println("The Olympics Simulator.");
        System.out.println();
    }
}
