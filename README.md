# 🚕 TaxiFlow

A full-stack, real-world-style taxi booking and fleet management web application built with **Java 17 + Spring Boot 3**, featuring **three live role-based dashboards** (Passenger, Driver, and Admin) backed by real-time JSON polling, an interactive city route map, and revenue analytics—packaged with **Maven**, containerized with **Docker & MySQL**, and automated via a **Jenkins** CI/CD pipeline.

---

## ✨ Key Features & 3 Live Dashboards

| Role | Route | What It Does |
|---|---|---|
| **Passenger** | `/passenger` | Register & log in · KPI strip (completed rides, total spent, distance, live online drivers) · interactive **Visakhapatnam geo-route map** (17 preset city hubs, click-to-select pickup & drop) · live Haversine distance, ETA & upfront fare comparison across **Auto, Hatchback, Sedan & SUV** · live online driver availability per vehicle type · simulated payment (**Cash / UPI / Card**) · in-place live ride tracker (`Requested → Driver assigned → Driver arriving → In progress → Completed`) · cancel before trip starts · one-click **Rebook** & trip history (`/passenger/history`) |
| **Driver** | `/driver` | Register with licence & vehicle details · KPI strip (today's earnings, total earnings, completed trips, distance driven) · **Online / Offline** toggle (enabled after admin verification) · auto-syncing incoming request queue filtered by vehicle type (no full-page flicker) · hover/click route map preview · optimistic-locked **Accept / Reject** · step-by-step ride progression (*Mark arrived at pickup → Start trip → Complete trip*) · full trip & earnings history (`/driver/history`) |
| **Admin** | `/admin` | Live operations dashboard with Pause/Resume toggle · real-time KPIs (passengers, total/online/pending drivers, active/cancelled/completed bookings, today's & total revenue) · **7-day revenue & trips SVG chart**, **revenue by vehicle type**, and **payment & status split** · **Live Active Rides** monitor with one-click cancel · **Live Fleet & Approvals** queue with one-click driver verification · searchable & filterable management tables (`/admin/passengers`, `/admin/drivers`, `/admin/bookings`) |

> **Quick Demo Switcher:** Visit `/login` to use **1-click demo login buttons** for Passenger, Live Ride Passenger, Driver, Active Driver, and Admin dashboards.

---

## 💰 Fare & Ride Flow

### Pricing Formula
Configured in `src/main/resources/application.properties` (base **₹30**, **₹12/km**):

```text
fare = round( max( (base + ratePerKm × distanceKm) × vehicleMultiplier, minimumFare ) )
```

| Vehicle | Multiplier | Minimum Fare | Seats |
|---|---|---|---|
| 🛺 Auto | `0.8×` | ₹40 | 3 |
| 🚗 Hatchback | `1.0×` | ₹60 | 4 |
| 🚘 Sedan | `1.25×` | ₹80 | 4 |
| 🚙 SUV | `1.6×` | ₹120 | 6 |

*Example:* A `10 km` Sedan trip costs `(30 + 12 × 10) × 1.25` = **₹188**.

### Ride Lifecycle Flow
```text
REQUESTED ──▶ DRIVER_ASSIGNED ──▶ DRIVER_ARRIVING ──▶ IN_PROGRESS ──▶ COMPLETED (Payment PAID recorded)
    │                │                   │
    └────────────────┴───────────────────┴──▶ CANCELLED (by Passenger before trip starts, or by Admin while active)
```

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Java 17 |
| **Framework** | Spring Boot 3.3.5 (Spring Web, Spring Data JPA, Spring Security 6, Bean Validation, Spring Boot Actuator) |
| **Frontend** | Thymeleaf, HTML5, CSS3, Vanilla JavaScript (interactive SVG city map, live 4s dashboard polling, SVG/HTML analytics charts — zero external CDN dependencies) |
| **Database** | MySQL 8.0 (Docker `mysql` profile) · H2 in-memory (default local dev & test profile) |
| **Build Tool** | Apache Maven (`pom.xml` produces `target/taxiflow.jar`) |
| **Testing** | JUnit 5, Mockito, Spring Boot Test, MockMvc, Spring Security Test |
| **Containers** | Docker (multi-stage build), Docker Compose |
| **CI/CD** | Jenkins Declarative Pipeline (`Jenkinsfile`) |

---

## 📁 Project Structure

```text
taxiflow/
├── pom.xml                                  # Maven build & dependencies (target/taxiflow.jar)
├── Dockerfile                               # Multi-stage build (Maven JDK 17 -> JRE 17 Alpine)
├── docker-compose.yml                       # App + MySQL 8.0 services, healthcheck & volume
├── Jenkinsfile                              # 7-stage CI/CD pipeline with rollback
└── src/
    ├── main/
    │   ├── java/com/taxiflow/
    │   │   ├── TaxiFlowApplication.java
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java      # Role-based routing & endpoint protection
    │   │   │   └── DataInitializer.java     # Seeds admin + multi-day demo data & live rides
    │   │   ├── model/                       # User, DriverProfile, Booking, Payment, enums
    │   │   ├── repository/                  # Spring Data JPA repositories & analytics queries
    │   │   ├── service/                     # BookingService, UserService, FareCalculator,
    │   │   │                                # DistanceCalculator (Haversine), LocationService
    │   │   ├── dto/                         # BookingForm, FareEstimate, DashboardStats, Location
    │   │   └── web/                         # Passenger, Driver, Admin, Auth, Home & ApiController
    │   └── resources/
    │       ├── application.properties       # Default H2 profile (PORT env var or 8080)
    │       ├── application-mysql.properties # MySQL profile for Docker Compose
    │       ├── templates/                   # Thymeleaf views (auth, passenger, driver, admin)
    │       └── static/
    │           ├── css/style.css
    │           └── js/app.js                # City map, fare estimator, live polling & charts
    └── test/java/com/taxiflow/              # Unit & MockMvc integration tests (34 tests)
```

---

## 🚀 Running Locally

**Prerequisites:** JDK 17+ and Maven 3.9+. (For Docker mode: Docker Desktop / Docker Engine + Docker Compose.)

### Option 1: Quick Start with Maven (H2 In-Memory DB)
No database setup required. Demo accounts and 7-day sample rides are seeded automatically on startup (`taxiflow.demo-data=true`).

```bash
mvn spring-boot:run
```

Open **http://localhost:8080** (or **http://localhost:8080/login**).

> If port `8080` is already in use (e.g., by Jenkins or Apache), run on another port:
> ```bash
> # Linux / macOS
> PORT=8081 mvn spring-boot:run
>
> # Windows PowerShell
> $env:PORT = '8081'; mvn spring-boot:run
> ```

### Option 2: Build JAR & Run
```bash
mvn clean package
java -jar target/taxiflow.jar
```

---

## 🐳 Running with Docker & MySQL

Starts both `taxiflow-mysql` (MySQL 8.0) and `taxiflow-app` (Spring Boot with `SPRING_PROFILES_ACTIVE=mysql`) on the `taxiflow-net` bridge network:

```bash
docker compose up --build
```

- **Health Check:** `http://localhost:8080/actuator/health`
- **MySQL Host Port:** `localhost:3307` (database: `taxiflow`, user: `taxiflow`, password: `taxiflow`, persisted in the `mysql-data` Docker volume)

Stop containers:
```bash
docker compose down        # keep MySQL data volume
docker compose down -v     # remove MySQL data volume too
```

### Multi-Stage `Dockerfile` Overview
1. **Build Stage (`maven:3.9-eclipse-temurin-17`):** Resolves dependencies (`mvn dependency:go-offline`) and builds `target/taxiflow.jar`.
2. **Runtime Stage (`eclipse-temurin:17-jre-alpine`):** Runs as a non-root `taxiflow` user with JVM container memory limits (`-XX:MaxRAMPercentage=75`) and a built-in Docker `HEALTHCHECK` polling `/actuator/health`.

---

## 🔑 Demo Accounts

Automatically created on startup (disable anytime with `--taxiflow.demo-data=false`):

| Role | Email | Password | Initial State |
|---|---|---|---|
| **Admin** | `admin@taxiflow.com` | `admin123` | Full fleet & revenue analytics |
| **Passenger** | `ravi@taxiflow.com` | `pass123` | Ready to book a new ride |
| **Passenger** | `priya@taxiflow.com` | `pass123` | Has a live `IN_PROGRESS` SUV ride |
| **Passenger** | `ananya@taxiflow.com` | `pass123` | Has an open `REQUESTED` Sedan ride |
| **Driver (Sedan)** | `suresh@taxiflow.com` | `driver123` | Verified & Online (sees Ananya's request) |
| **Driver (Auto)** | `lakshmi@taxiflow.com` | `driver123` | Verified & Online |
| **Driver (SUV)** | `arjun@taxiflow.com` | `driver123` | Verified & Online (on active ride with Priya) |
| **Driver (Hatchback)** | `meena@taxiflow.com` | `driver123` | Verified & Online |
| **Driver (Hatchback)** | `kiran@taxiflow.com` | `driver123` | **Pending admin verification** |

### Try the End-to-End Live Flow
1. Open one browser window and log in as **Ravi** (`ravi@taxiflow.com`), select Pickup & Drop on the map, choose **Sedan**, and click **Request ride**.
2. Open a second/incognito window and log in as **Suresh** (`suresh@taxiflow.com`). Within ~4 seconds the new request appears automatically — click **Accept**, then step through **Mark arrived at pickup → Start trip → Complete trip**.
3. Open a third window as **Admin** (`admin@taxiflow.com`) to watch the live active ride, online fleet, charts, and revenue update in real time.

---

## 🌐 REST & Live Dashboard APIs

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/locations` | Public | Preset city hubs with latitude & longitude |
| `GET` | `/api/fare?pickup=...&drop=...` | Public | Haversine distance, ETA & fare estimates for all vehicles |
| `GET` | `/api/rides/{id}/status` | Passenger / Driver | Live status, step, and driver info for a ride |
| `GET` | `/api/passenger/dashboard` | `ROLE_PASSENGER` | Live KPIs, online drivers per vehicle, active & recent rides |
| `GET` | `/api/driver/dashboard` | `ROLE_DRIVER` | Live driver earnings, online status, active ride & open requests |
| `GET` | `/api/admin/dashboard` | `ROLE_ADMIN` | Live platform KPIs, active rides, fleet, pending approvals & chart data |
| `GET` | `/actuator/health` | Public | Application health endpoint used by Docker & Jenkins |

---

## 🧪 Testing

Run the full unit and integration test suite:

```bash
mvn test
```

| Test Class | Scope | What It Verifies |
|---|---|---|
| `FareCalculatorTest` | Unit | Formula, multipliers, minimum fares, negative-distance guard |
| `DistanceCalculatorTest` | Unit | Haversine accuracy, symmetry, rounding, preset locations |
| `BookingStatusTest` | Unit | Status transitions, step order, cancellation rules |
| `BookingServiceTest` | Unit (Mockito) | Booking validation, single active ride rule, optimistic accept, vehicle matching, simulated payment, reject filtering |
| `TaxiFlowApplicationTests` | Integration (Spring Boot + MockMvc + H2) | Pages load, `/actuator/health`, `/api/fare`, role-based security, login redirects, full end-to-end ride lifecycle, and all 3 live dashboard JSON APIs |

JUnit XML reports are generated in `target/surefire-reports/`.

---

## ⚙️ CI/CD with Jenkins (`Jenkinsfile`)

Every code push runs automatically through the 7-stage declarative pipeline (supports both Linux `sh` and Windows `bat` agents):

```text
Git Push ──▶ Checkout ──▶ Build ──▶ Test ──▶ Package ──▶ Docker Build ──▶ Deploy ──▶ Health Check
                                                                                          │
                                                                             (if failed) ─┴─▶ Rollback to :previous
```

| Stage | Command / Action | Purpose |
|---|---|---|
| **1. Checkout** | `checkout scm` | Pulls the latest source from GitHub |
| **2. Build** | `mvn -B clean compile` | Compiles Java sources & copies resources |
| **3. Test** | `mvn -B test` | Runs all 34 tests & publishes JUnit XML reports |
| **4. Package** | `mvn -B package -DskipTests` | Builds & archives `target/taxiflow.jar` |
| **5. Docker Build** | `docker build -t taxiflow:${BUILD_NUMBER} .` | Builds versioned Docker image |
| **6. Deploy** | `docker tag` + `docker compose up -d --no-build` | Tags `:latest` as `:previous` and starts new containers |
| **7. Health Check** | Retries `curl -fsS http://localhost:8080/actuator/health` | Verifies `UP`; tags build as `:latest`, or rolls back to `:previous` on failure |

### Jenkins Setup Guide
1. **Prerequisites on the Jenkins agent:** Install **JDK 17+**, **Maven 3.9+**, **Docker**, and `curl` (ensure Docker Desktop / Docker daemon is running).
   - *If running Jenkins inside a container:* mount `-v /var/run/docker.sock:/var/run/docker.sock` and install the Docker CLI inside the Jenkins container.
2. **Port Conflict Tip:** Jenkins defaults to port `8080`, which is the same port TaxiFlow uses. Run Jenkins on another port (e.g., `--httpPort=9090`) so `http://localhost:8080/actuator/health` remains dedicated to TaxiFlow.
3. **Create the Pipeline Job:**
   - In Jenkins, click **New Item → Pipeline**.
   - Under **Pipeline**, choose **Pipeline script from SCM** → **Git**, enter your GitHub repo URL, and set **Script Path** to `Jenkinsfile` (or `taxiflow/Jenkinsfile` if `taxiflow/` is a subfolder in your repository).
4. **Triggers:**
   - Polling is pre-configured (`pollSCM('H/5 * * * *')`) to check GitHub every 5 minutes.
   - For instant builds on push, enable **GitHub hook trigger for GITScm polling** and add a GitHub webhook pointing to `http://<jenkins-host>:9090/github-webhook/`.
5. Click **Build Now** to run the full pipeline and inspect test results, archived `taxiflow.jar`, and live deployment.
