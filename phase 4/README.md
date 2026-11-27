# Elmwood University Guest House Booking System

Java console application using JDBC and MySQL to manage guests, rooms, bookings and cancellations.

## Recommended setup: Docker

Docker Desktop is required. JDK and MySQL Connector/J do not need to be installed on the host; the Docker image includes Java and downloads the JDBC driver.

Run the following commands from this `docker` folder (the folder containing `docker-compose.yml`).

### First-time setup

1. Start MySQL:

   ```sh
   docker compose up -d db
   ```

   Compose creates the database and application user, then loads `sql/01_schema.sql` and `sql/02_test_data.sql`. Wait until `docker compose ps` shows the `db` service as `healthy`.

2. Start the console application:

   ```sh
   docker compose run --rm app
   ```

3. Use the menu and choose **0** to exit.

### Run it again

The database is stored in the `dbdata` Docker volume and is preserved when containers stop. If the database is already running, start the app with:

```sh
docker compose run --rm app
```

To stop the database without deleting its data:

```sh
docker compose down
```

To start it again later, run `docker compose up -d db`, then `docker compose run --rm app`.

### Database connection details

| Client | Host | Port | Database | User |
|---|---|---:|---|---|
| App running in Docker | `db` | `3306` | `ElmwoodGuestHouse` | `elmwood_user` |
| MySQL Workbench on the host | `localhost` | `3308` | `ElmwoodGuestHouse` | `elmwood_user` |

The password is `Elmwood#2026`. The host port `3308` maps to MySQL's container port `3306`.

### Connect with MySQL Workbench

1. Make sure the database is running from this `docker` folder:

   ```sh
   docker compose up -d db
   ```

2. In MySQL Workbench, click **+** beside **MySQL Connections** to create a connection.
3. Set **Connection Method** to **Standard (TCP/IP)**, then enter:
   - **Hostname:** `127.0.0.1`
   - **Port:** `3308`
   - **Username:** `elmwood_user`
   - **Default Schema:** `ElmwoodGuestHouse` (optional)
4. Click **Test Connection**, enter the password above, then save and open the connection.

If you change the host side of the Compose port mapping because `3308` is already in use, use that new host port in Workbench too. The app container continues to use `db:3306`.

### Important: initialization and existing databases

MySQL runs files in `/docker-entrypoint-initdb.d` only when its data directory is first initialized. In this project, Compose mounts `sql/01_schema.sql` and `sql/02_test_data.sql` for that first initialization. Recreating or restarting the database container does **not** rerun those scripts while the `dbdata` volume remains.

If the app reports `Table 'ElmwoodGuestHouse.Guest' doesn't exist`, the database is reachable but its schema was not loaded. To load it into the existing database without deleting the volume:

1. Connect in MySQL Workbench to `localhost:3308` as `elmwood_user`.
2. Open and execute `sql/01_schema.sql`.
3. Open and execute `sql/02_test_data.sql`.
4. Run `docker compose run --rm app` again.

**Warning:** `01_schema.sql` drops and recreates the application's tables. Running it removes existing bookings, guests and rooms before recreating the schema and loading the test data.

You can also completely reset the Docker database so the initialization scripts run again:

```sh
docker compose down -v
docker compose up -d db
docker compose run --rm app
```

**Warning:** `docker compose down -v` permanently deletes the `dbdata` volume and all data stored in it. Use this only when you intend to reset the database.

### Other SQL scripts

- `sql/03_queries.sql` contains table listings, reports and example updates for MySQL Workbench. Run it manually after the schema and test data are loaded; it is not an initialization script. Its update demo is rolled back so it does not leave changes in the sample database.

## Optional: use an existing MySQL installation

For a MySQL server managed outside Docker, run `sql/01_schema.sql` and `sql/02_test_data.sql` in that order as a MySQL administrator (or execute them in MySQL Workbench). Create an application user with privileges on `ElmwoodGuestHouse`, then set matching credentials in `db.properties`. From Windows Command Prompt in this `docker` folder, for example:

```bat
mysql -h 127.0.0.1 -P 3308 -u root -p < sql\01_schema.sql
mysql -h 127.0.0.1 -P 3308 -u root -p < sql\02_test_data.sql
```

Configure the connection in `db.properties` to match that server. The URL currently uses `localhost:3308`.

The project requires JDK 17 or newer and MySQL Connector/J on the Java classpath. `sql/03_queries.sql` contains optional example queries and update demonstrations.

To compile and run directly on Windows, put the MySQL Connector/J jar in `lib/` and run these commands from this `docker` folder:

```bat
mkdir out
javac -cp "lib/*" -d out src\*.java
java -cp "out;lib/*" Main
```

## Troubleshooting

- **Communications link failure:** confirm the database container is healthy with `docker compose ps`. From the host, test port `3308`; the app container uses `db:3306` instead.
- **Table does not exist (error 1146):** the database volume exists but the schema was not initialized. Follow the existing-database steps above.
- **Access denied:** check the username/password. Docker Compose creates `elmwood_user`; the separate `03_create_user.sql` script is not needed for Docker.
- **No suitable driver:** when running outside Docker, ensure MySQL Connector/J is on the classpath.
