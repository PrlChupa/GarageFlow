# GarageFlow

A car service management application (Java 21, Swing + SQLite): customers, vehicles, employees, repair orders, parts, payments and reports.
It also includes a web server: customers can check their order status, and staff can view orders and change their stages.

## Running (Windows)

Only **JDK 21** is required (`winget install EclipseAdoptium.Temurin.21.JDK`). Maven is downloaded automatically on the first build.

| File | What it does |
|---|---|
| `run.bat` | Starts the application (builds it on the first run; `run.bat rebuild` forces a rebuild) |
| `build.bat` | Only builds `target\garageflow.jar` |
| `server.bat` | Runs only the web server, without the window |

Linux/macOS: `mvn clean package`, then `java -jar target/garageflow.jar` (or `./server.sh`).

## Web server

* Customers: `http://localhost:8080/` — order number + last 4 digits of the phone number. An open order refreshes automatically every **10 seconds**.
* Staff: `http://localhost:8080/staff` — login `admin`; the password is printed to the console on startup and stored in `data/server.properties`.
  The list, counters and open order refresh every **5 seconds**.
* The port and password can be set with: `GARAGEFLOW_PORT=8080`, `GARAGEFLOW_PASSWORD=...`.

In the desktop application, the "Repair Orders" and "Dashboard" pages also refresh every 5 seconds, so changes made through the web are visible right away.

## Quick form filling

* **Employee**: name, position and specialization are searchable drop-down lists (start typing). "Random" buttons next to the name and phone,
  and "Fill randomly" fills in the whole form. The email is generated from the name. The list of positions depends on the role (mechanic / manager).
* **Vehicle**: make and model are searchable lists (25 makes; models adapt to the selected make, and the vehicle type is set automatically).
  "Random car" picks a random vehicle; "Random" buttons next to the plate number and VIN.
* **Repair order**: the "Mechanic" field has a "Random" button that picks a random available mechanic.

The preset lists are in `src/main/java/com/garageflow/util/Presets.java` — add your own names, positions and models there.

## Data

The database, log and web server password are created in the `data` folder next to the project. Delete `data/garageflow.db` to start
over with fresh demo data.

## Team Contribution

| Member | GitHub | Contribution |
|---|---|---|
| PrlChupa | [@PrlChupa](https://github.com/PrlChupa) | Project setup (Maven build, launch scripts), configuration and SQLite database layer, main window and application panels, README |
| Dmitriydyo | [@Dmitriydyo](https://github.com/Dmitriydyo) | Domain model and enums, repository interfaces and JDBC implementations, utility classes |
| Stas484 | [@Stas484](https://github.com/Stas484) | Custom exceptions, payment methods, entity dialogs, web server with customer and staff pages |
| ShioNoki | [@ShioNoki](https://github.com/ShioNoki) | Business services, report generation and exporters, reusable Swing UI components |
