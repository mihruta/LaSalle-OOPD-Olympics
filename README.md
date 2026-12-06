# 🏅 LA28 Games Lab

**Olympic Games Simulator | Object-Oriented Programming and Design**

A university Java project developed for the Object-Oriented Programming and Design course at **La Salle – Universitat Ramon Llull**.

LA28 Games Lab is a console application designed to manage delegations, athletes, and sports competitions for the Los Angeles 2028 Olympic Games.

## 📋 Project Overview

The application is designed to provide the following functionality:

- Manage country delegations and their medal counts.
- Register, search, and delete athletes.
- Load and manage sports competitions.
- Simulate competition results based on athlete attributes and a luck factor.
- Calculate Olympic medal standings.
- Store and retrieve data through the university API, with local JSON fallback at startup.
- Apply four athlete profiles and simulate TIMED, SCORED, and MEASURED events.

## 🛠️ Technologies

- **Language:** Java 21
- **Build Tool:** Maven
- **JSON Library:** Gson
- **IDE:** IntelliJ IDEA
- **Design:** UML Class Diagram
- **Version Control:** Git & GitHub

## 📂 Project Structure

```text
LaSalle-OOPD-Olympics/
├── data/                       # Local JSON and example CSV
├── docs/                       # UML, reports and testing notes
├── src/
│   ├── Main.java
│   ├── business/
│   │   ├── GamesController.java
│   │   ├── manager/
│   │   ├── model/profile/
│   │   └── simulation/
│   ├── persistence/
│   │   ├── dao/
│   │   ├── local/
│   │   ├── remote/
│   │   ├── json/
│   │   ├── csv/
│   │   └── exceptions/
│   └── presentation/
│       ├── menu/
│       ├── io/
│       └── view/
├── tests/
├── README.md
└── pom.xml
```

The project follows a layered architecture:

- **Business:** Contains the application logic, managers, and data models.
- **Persistence:** Handles JSON files, CSV imports, and data validation.
- **Presentation:** Contains the console menus and user interaction.
- **Data:** Stores delegations, athletes, and competitions.
- **Docs:** Contains the Astah UML project, UML diagrams, and PDF reports.

The project uses Maven for dependency management and includes Javadoc comments to explain the classes and methods.

## 🚀 Project Phases

| Phase | Description |
|---|---|
| Phase 1 | UML design and software architecture |
| Phase 2 | Initial Java implementation and local persistence |
| Phase 3 | Design of extended system functionality |
| Phase 4 | Implementation of the extended functionality |

**Current development stage:** Phase 4 — Implementation and final testing

## 🔀 Development Workflow

The project uses separate branches for development:

- `main` — main project branch.
- `dev` — integration branch for approved changes.
- `feature/*` — individual development tasks.

All feature changes are submitted through Pull Requests and reviewed before merging into `dev`.

## 📊 Project Management

Development tasks, Pull Requests, and progress across all phases are tracked using GitHub Projects.

**[View Project Management Board](https://github.com/users/mihruta/projects/1)**

Each project phase has its own board and milestone.

## 👥 Contributors

Developed as a university team project by:

- [mihruta](https://github.com/mihruta)
- [sviatoslavadamiv](https://github.com/sviatoslavadamiv)

## 📌 Development Status

The project is currently under development. Features are being implemented and integrated according to the project statement.

The implementation includes the Phase 4 extensions. See `docs/testing/final-review.md` for the latest verification results and remaining submission checks.

## Running the application

Open `pom.xml` in IntelliJ, select Java 21 or newer, load Maven dependencies, and run `Main` with this repository as the working directory. Local paths are relative to that directory.

On macOS/Linux, you can also run:

```bash
mvn clean compile
java -cp "target/classes:$HOME/.m2/repository/com/google/code/gson/gson/2.15.0/gson-2.15.0.jar" Main
```

The API uses group `S1-Project-ICE20` and requires campus eduroam or the university VPN. If it is unavailable at startup, the application checks the local files. `data/delegations.json` is required. Missing athlete and competition files are treated as empty and created on the first successful addition. The selected source remains fixed during execution.

## Acceptance checks

```bash
bash tests/run-final-tests.sh
python3 tests/check-startup.py
```

The first command needs a JDK and the existing Gson JAR. The second additionally needs Python 3. Set `GSON_JAR` if the dependency is in a different location. Both commands use isolated temporary data. They do not write to the university API or the repository's `data/` directory. These standalone checks are not run by `mvn test`.

To keep console transcripts, set `TEST_OUTPUT_DIR` to an absolute output directory before running the first command.

## JavaDoc

Generate documentation from the repository root:

```bash
javadoc -encoding UTF-8 -d target/site/apidocs -classpath "$HOME/.m2/repository/com/google/code/gson/gson/2.15.0/gson-2.15.0.jar" -sourcepath src -subpackages business:persistence:presentation src/Main.java
```

Open `target/site/apidocs/index.html`. Include the generated documentation when preparing the Phase 4 submission.
