# 🚕 TaxiFlow

A web-based taxi booking and management system built with **Java 17 + Spring Boot 3**, packaged with **Maven**, run in **Docker**, and built, tested and deployed by a **Jenkins** CI/CD pipeline.

Passengers book rides and see the fare upfront. Drivers accept requests and update the ride until it's complete. The admin manages everyone from a dashboard.

---

## Features

| Module | What it does |
|---|---|
| **Passenger** | Register and log in · pick pickup and drop from preset city places · see the distance and a live fare for Auto, Hatchback, Sedan and SUV · book (Cash / UPI / Card, simulated) · track the ride on a live status tracker · cancel before the trip starts · view booking history |
| **Driver** | Register with licence and vehicle details · go online or offline (only after admin verification) · see open requests for their vehicle type · accept or reject · update the status: *Arrived → Trip started → Completed* · see earnings and trip history |
| **Admin** | Dashboard with passengers, drivers, bookings, completed rides and revenue · list of all passengers, drivers and bookings with search and status filters · enable or disable accounts · verify or suspend drivers · cancel bookings |
| **Booking & fare** | `fare = (base + rate/km × distance) × vehicle multiplier`, never below the vehicle's minimum fare · Haversine distance between preset places · status flow **Requested → Driver assigned → Driver arriving → In progress → Completed** (or **Cancelled**) |

**Fare settings** (in `application.properties`): base ₹30, ₹12 per km.

| Vehicle | Multiplier | Minimum fare | Seats |
|---|---|---|---|
| 🛺 Auto | 0.8 | ₹40 | 3 |
| 🚗 Hatchback | 1.0 | ₹60 | 4 |
| 🚘 Sedan | 1.25 | ₹80 | 4 |
| 🚙 SUV | 1.6 | ₹120 | 6 |

Example: a 10 km Sedan trip costs (30 + 12 × 10) × 1.25 = **₹188**.

---

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.3 (Web, Data JPA, Security, Validation, Actuator) |
| Frontend | Thymeleaf, HTML, CSS, a small amount of JavaScript (no frameworks) |
| Database | MySQL 8 (Docker) · H2 in-memory (development and tests) |
| Build | Maven |
| Tests | JUnit 5, Mockito, Spring Boot Test, MockMvc |
| Containers | Docker (multi-stage), Docker Compose |
| CI/CD | Jenkins declarative pipeline (`Jenkinsfile`) |

---

## Project structure

```
taxiflow/
├── pom.xml                      Maven build (produces target/taxiflow.jar)
├── Dockerfile                   Multi-stage image build
├── docker-compose.yml           App + MySQL containers
├── Jenkinsfile                  CI/CD pipeline
└── src/
    ├── main/java/com/taxiflow/
    │   ├── TaxiFlowApplication.java
    │   ├── config/              SecurityConfig (login, roles), DataInitializer (admin + demo data)
    │   ├── model/               User, DriverProfile, Booking, Payment + enums
    │   ├── repository/          Spring Data JPA repositories
    │   ├── service/             BookingService, UserService, FareCalculator,
    │   │                        DistanceCalculator (Haversine), LocationService
    │   ├── dto/                 Forms, FareEstimate, DashboardStats
    │   └── web/                 Passenger, Driver, Admin, Auth, Home and REST API controllers
    ├── main/resources/
    │   ├── application.properties          H2 (default)
    │   ├── application-mysql.properties    MySQL profile
    │   ├── templates/                      Thymeleaf pages
    │   └── static/                         CSS + JS
    └── test/java/com/taxiflow/             Unit and integration tests
```

---

## Running the project

You need **JDK 17 or newer** and **Maven 3.9+**. For Docker you also need **Docker Desktop**.

### Option 1: Quick start with Maven (no database setup)

Uses an in-memory H2 database, so the data resets when you stop the app.

```bash
mvn spring-boot:run
```

Open **http://localhost:8080**.

### Option 2: Build and test with one command

```bash
mvn clean package
java -jar target/taxiflow.jar
```

`mvn clean package` compiles, runs all tests and creates `target/taxiflow.jar`. A failing test stops the build.

### Option 3: The whole system in Docker (app + MySQL)

```bash
docker compose up --build
```

This starts two containers on a shared network:

- `taxiflow-app` at http://localhost:8080
- `taxiflow-mysql` at localhost:**3307** (user `taxiflow` / password `taxiflow`). Data is kept in the `mysql-data` volume.

Stop with `docker compose down`. Add `-v` to also delete the database volume.

### Demo accounts

These are created automatically on first start:

| Role | Email | Password |
|---|---|---|
| Admin | admin@taxiflow.com | admin123 |
| Passenger | ravi@taxiflow.com | pass123 |
| Passenger | priya@taxiflow.com | pass123 |
| Driver (Sedan, verified) | suresh@taxiflow.com | driver123 |
| Driver (Auto, verified) | lakshmi@taxiflow.com | driver123 |
| Driver (Hatchback, **not verified**) | kiran@taxiflow.com | driver123 |

To turn off the demo data, set `taxiflow.demo-data=false`.

### Try the full flow

Use two browsers, or one normal window and one private window:

1. Log in as **ravi** and book **Railway Station → Rushikonda Beach** as a **Sedan**.
2. In the other window, log in as **suresh**, switch **Online**, then **Accept** the request.
3. Click **Mark arrived → Start trip → Complete trip**. Ravi's ride page updates by itself.
4. Log in as **admin** to see the ride, the revenue and the updated statistics.

---

## Tests

```bash
mvn test
```

| Test class | Type | What it covers |
|---|---|---|
| `FareCalculatorTest` | Unit | Formula, multipliers, minimum fare, invalid distance |
| `DistanceCalculatorTest` | Unit | Haversine accuracy, symmetry, rounding, preset places |
| `BookingStatusTest` | Unit | Status flow, no skipped steps, cancellation rules |
| `BookingServiceTest` | Unit (Mockito) | Booking validation, one active ride per passenger, driver accept rules, vehicle-type matching, simulated payment, reject hides the request |
| `TaxiFlowApplicationTests` | Integration (Spring Boot + MockMvc + H2) | Pages load, health check, fare API, role security, login redirects, **full ride flow from booking to admin statistics** |

Reports are written to `target/surefire-reports/`, and Jenkins publishes them.

---

## CI/CD with Jenkins

Every push goes through the same path:

**Git push → Jenkins → Maven build and tests → Docker image → running containers**

| # | Stage | Command |
|---|---|---|
| 1 | Checkout | `checkout scm` (latest code from GitHub) |
| 2 | Build | `mvn clean compile` |
| 3 | Test | `mvn test`. JUnit reports are published in Jenkins. |
| 4 | Package | `mvn package`. `taxiflow.jar` is archived as a build artifact. |
| 5 | Docker build | `docker build -t taxiflow:<build number> .` |
| 6 | Deploy | `docker compose up -d` with the new image |
| 7 | Health check | Calls `http://localhost:8080/actuator/health` until it returns `UP`. If it never does, the pipeline rolls back to the previous image. |

If any stage fails, the pipeline stops and the build turns **red**. The previous version keeps running.

### Setting up Jenkins

1. Install Jenkins. It needs JDK 17, Maven and Docker available on the same machine.
   - **Windows:** make sure `mvn`, `docker` and `curl` work in a Command Prompt. Docker Desktop must be running. The Jenkinsfile uses `bat` automatically on Windows.
   - **Jenkins in Docker:** mount the Docker socket (`-v /var/run/docker.sock:/var/run/docker.sock`) and install the Docker CLI in the container.
2. Install these plugins: **Git**, **Pipeline**, **JUnit** (usually installed by default).
3. Push this project to a GitHub repository.
4. In Jenkins, go to **New Item → Pipeline**. Under *Pipeline*, choose **Pipeline script from SCM**, select **Git**, enter your repository URL and branch, and set the script path to `Jenkinsfile`.
5. For triggers, the Jenkinsfile already polls GitHub every 5 minutes (*Poll SCM*). For instant builds, add a GitHub webhook to `http://<jenkins-host>:8080/github-webhook/` and enable **GitHub hook trigger** in the job.

   > Jenkins also defaults to port 8080. If it runs on the same machine as TaxiFlow, change Jenkins's port (for example to 9090) so the two don't conflict.

6. Click **Build Now**. You'll see the stages turn green, with test results and the archived JAR on the build page.

---

## REST API

| Method | URL | Description |
|---|---|---|
| GET | `/api/locations` | Preset places with coordinates |
| GET | `/api/fare?pickup=RK Beach&drop=MVP Colony` | Distance and a fare for each vehicle type |
| GET | `/api/rides/{id}/status` | Current ride status (logged-in passenger or driver of that ride) |
| GET | `/actuator/health` | Health check used by Docker and Jenkins |

---

## Scope notes

To keep the project simple, as the problem statement asks:

- No real GPS or live maps. Places come from a preset list of Visakhapatnam locations, and distance is straight-line (Haversine).
- Payment is simulated. Completing a ride records a "PAID" payment with a fake transaction reference.
- No surge pricing, no automatic driver matching (drivers pick requests for their vehicle type), no mobile app and no microservices.

## Troubleshooting

- **Port 8080 already in use:** stop the other program (often Jenkins), or run with `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`.
- **MySQL port clash:** the container uses host port 3307. Change it in `docker-compose.yml` if needed.
- **Changing the places list:** edit `LocationService.java`.
