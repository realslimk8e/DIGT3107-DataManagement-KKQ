# Elmwood University Guest House Booking System

DIGT 3107 – Data Management | Team 10 | Phase 4

## Overview

The Elmwood University Guest House Booking System is a Java console application connected to a MySQL database through JDBC. It allows staff to manage guests, rooms and reservations, and generate management reports using the SQL queries developed in earlier phases of the project.

## Features

| Menu Options | Functionality |
|---|---|
| 1–3 | Add, view and update guests |
| 4–6 | View rooms and room types, update nightly rates and check availability |
| 7–12 | Create, view, update, complete and cancel bookings |
| 13–18 | Room popularity, revenue and cancellation reports |
| 0 | Exit the application |

The application checks for overlapping reservations, calculates a 10% staff discount when creating a booking for a university employee, and uses JDBC prepared statements and transactions for relevant database operations.

## Getting Started (Recommended: Docker)

### Prerequisites

- [Docker Desktop](https://www.docker.com/products/docker-desktop/), installed and running
- Git, if cloning the repository rather than downloading it as a ZIP
- [MySQL Workbench](https://dev.mysql.com/downloads/workbench/) (optional, for inspecting database records)

No separate Java installation, MySQL Server installation or manual JDBC driver download is required when using Docker. The application image uses Java 21 and downloads MySQL Connector/J 8.4.0 during the build.

### 1. Download the Project

```bash
git clone https://github.com/realslimk8e/DIGT3107-DataManagement-KKQ.git
cd "DIGT3107-DataManagement-KKQ/phase 4"
```

If the repository is already downloaded, open a terminal in its `phase 4` directory (the folder containing `docker-compose.yml`).

All Docker commands below are run from this directory.

### 2. Start the MySQL Database

```bash
docker compose up -d db
```

On first startup, Docker creates the database and test user, then runs `sql/01_schema.sql` and `sql/02_test_data.sql` to initialize the tables and sample data.

Check the database status:

```bash
docker compose ps
```

Wait until the `db` service is marked `healthy` before continuing.

### 3. Launch the Java Application

```bash
docker compose run --rm app
```

The first launch builds the Java application image. When the application starts, it displays the successful database connection and the main menu.

Enter a menu option to perform an operation, and select `0` to exit.

### 4. Stop or Restart the Application

To stop the database without deleting its records:

```bash
docker compose down
```

To start the project again, repeat steps 2 and 3. The `dbdata` Docker volume preserves database records between sessions.

## Database Connection Details

The following credentials are intended for the local coursework test database only.

| Setting | Java Application (Docker) | MySQL Workbench (Host) |
|---|---|---|
| Host | `db` | `127.0.0.1` |
| Port | `3306` | `3308` |
| Database | `ElmwoodGuestHouse` | `ElmwoodGuestHouse` |
| Username | `elmwood_user` | `elmwood_user` |
| Password | `Elmwood#2026` | `Elmwood#2026` |

### Connect Using MySQL Workbench (Optional)

1. Ensure the database container is running and healthy.
2. Open MySQL Workbench and click **+** beside MySQL Connections.
3. Enter a connection name, such as **Elmwood Guest House**.
4. Select **Standard (TCP/IP)** as the connection method.
5. Enter the host, port, username and password from the host column above.
6. Set the default schema to `ElmwoodGuestHouse` (optional).
7. Click **Test Connection**, then save and open the connection.

The host port `3308` maps to MySQL's internal container port `3306`. If the host port is changed in `docker-compose.yml`, use the new port in Workbench. The Java container continues to connect to `db:3306`.

To inspect the database directly, run:

```sql
USE ElmwoodGuestHouse;

SELECT * FROM Guest;
SELECT * FROM RoomType;
SELECT * FROM Room;
SELECT * FROM Booking;
```

## Example Workflow

1. Select option `1` to add a guest, and note the generated GuestID.
2. Select option `2` to confirm that the guest was added.
3. Select option `6` to check room availability for a date range.
4. Select option `7` to create a booking using the guest ID and an available room ID. Note the generated BookingID.
5. Select option `10` to change the booking dates, or option `12` to cancel an active booking.
6. Select option `9` to view the guest's booking history.
7. Select options `13`–`18` to explore management reports.

Records created or updated through the console can also be inspected in MySQL Workbench.

## Project Files

| File or Directory | Purpose |
|---|---|
| `src/Main.java` | Application entry point and main menu |
| `src/Console.java` | Console input and result display |
| `src/Database.java` | JDBC database connection |
| `src/GuestService.java` | Guest operations |
| `src/RoomService.java` | Room and room type operations |
| `src/BookingService.java` | Availability and booking operations |
| `src/ReportService.java` | Management reporting queries |
| `sql/01_schema.sql` | Creates the database tables and constraints |
| `sql/02_test_data.sql` | Populates sample guests, rooms and bookings |
| `sql/03_queries.sql` | Additional SQL examples and reports |
| `Dockerfile` | Builds the Java application and installs the JDBC driver |
| `docker-compose.yml` | Configures the Java and MySQL services |
| `db.properties` | Connection settings for running Java outside Docker |

The Docker build compiles the Java files in `src/`.

## Reset the Sample Database

MySQL runs the initialization scripts only when the database volume is first created. Restarting containers does not rerun these scripts.

To restore the original sample data for testing or a demonstration, exit the Java application and run the following commands.

> **Warning:** This permanently deletes the project's database volume, including any records added or changed since initialization. Only use this when intentionally resetting the test database.

```bash
docker compose down -v
docker compose up -d db
docker compose ps
```

Once the database is healthy, launch the application again:

```bash
docker compose run --rm app
```

Alternatively, connect through MySQL Workbench and execute `sql/01_schema.sql` followed by `sql/02_test_data.sql`. This also removes existing application table data because the schema script drops and recreates the tables.

The optional `sql/03_queries.sql` file is not an initialization script. Run it manually after loading the schema and sample data. Its example update is rolled back.

## Optional: Run Without Docker

For an existing MySQL installation, use JDK 17 or newer and [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/).

1. Run `sql/01_schema.sql` and `sql/02_test_data.sql`, in that order, as a MySQL administrator.
2. Create an application user with privileges on `ElmwoodGuestHouse`.
3. Update `db.properties` with the appropriate database URL, username and password. Its existing configuration uses `localhost:3308`; change the port if your MySQL server uses a different one.
4. Place the Connector/J JAR in a `lib/` directory inside `phase 4`.
5. Compile and run from the `phase 4` directory.

### macOS / Linux

```bash
mkdir -p out
javac -cp "lib/*" -d out src/*.java
java -cp "out:lib/*" Main
```

### Windows (Command Prompt)

```bat
mkdir out
javac -cp "lib/*" -d out src\*.java
java -cp "out;lib/*" Main
```

## Troubleshooting

| Issue | Solution |
|---|---|
| Docker is not running | Open Docker Desktop and wait for the engine to start. |
| Communications link failure | Run `docker compose ps` and confirm the database is healthy. Check that the application uses `db:3306` inside Docker. |
| Port 3308 already in use | Change the host port mapping in `docker-compose.yml` and use the new port in Workbench. |
| Table does not exist (error 1146) | The database may not have initialized correctly. Follow the reset instructions above if the test data can be safely deleted. |
| Access denied | Check the test username and password, or the credentials in `db.properties` when running outside Docker. |
| No suitable driver | When running outside Docker, check that Connector/J is included on the Java classpath. |

## Phase 4 Deliverables

- [Java Console Application and SQL Scripts](.)
- [Final Report](../reports/team10_phase4.pdf)
- Video Demonstration: Submitted separately

## Repository

[Elmwood University Guest House Booking System – GitHub](https://github.com/realslimk8e/DIGT3107-DataManagement-KKQ)
