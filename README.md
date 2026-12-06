# 🚕 TaxiFlow – Smart Taxi Booking & Fleet Management System

A full-stack taxi booking and fleet management application built using **Java 17, Spring Boot 3, and MySQL**. TaxiFlow provides a centralized platform for passengers to book rides, drivers to manage trip requests, and administrators to monitor fleet operations and business performance.

The application features three role-based dashboards, real-time ride status updates, interactive route selection, dynamic fare calculation, fleet management, and revenue analytics. It also includes containerized deployment using Docker and an automated CI/CD pipeline with Jenkins.

---

## 📌 Table of Contents

- [Overview](#-overview)
- [Key Features](#-key-features)
- [Application Workflow](#-application-workflow)
- [Fare Calculation](#-fare-calculation)
- [Technology Stack](#-technology-stack)
- [Application Architecture](#-application-architecture)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Docker Deployment](#-docker-deployment)
- [Demo Accounts](#-demo-accounts)
- [REST API Reference](#-rest-api-reference)
- [Testing](#-testing)
- [CI/CD Pipeline](#-cicd-pipeline)
- [Future Enhancements](#-future-enhancements)

---

## 🎯 Overview

TaxiFlow simulates the core operations of a real-world ride-booking platform through three independent role-based interfaces.

| User Role | Responsibilities |
|---|---|
| Passenger | Book rides, compare fares, track trips, manage bookings and view ride history |
| Driver | Manage availability, accept ride requests, update trip status and track earnings |
| Administrator | Manage users and drivers, verify registrations, monitor rides and analyze revenue |

The application uses Spring Boot REST endpoints to exchange JSON data with the frontend. Dashboard information and ride updates are refreshed through periodic polling without requiring full-page reloads.

---

## ✨ Key Features

### 1. Passenger Dashboard

- Passenger registration and authentication.
- Dashboard displaying completed rides, total expenditure, distance travelled and available drivers.
- Interactive Visakhapatnam city map with 17 predefined locations.
- Select pickup and destination locations directly from the map.
- Calculate route distance using the Haversine formula.
- Estimate journey duration and fares across four vehicle categories.
- View driver availability based on vehicle type.
- Book rides with Cash, UPI or Card payment options (simulated).
- Track ride progress through live status updates.
- Cancel eligible bookings before the trip starts.
- Rebook previous journeys.
- Access complete booking history.

### 2. Driver Dashboard

- Driver registration with driving licence and vehicle information.
- Admin-controlled driver verification.
- Online and offline availability management.
- Automatically refreshed ride request queue.
- Incoming requests filtered according to vehicle category.
- Interactive pickup and destination route preview.
- Accept or reject incoming ride requests.
- Optimistic locking to prevent concurrent ride acceptance conflicts.
- Update ride progress through individual lifecycle stages.
- View completed trips, daily earnings and overall earnings.
- Access complete trip history.

### 3. Admin Dashboard

- Centralized fleet and booking management.
- Pause and resume platform operations.
- Monitor passenger and driver statistics.
- Track online, offline and pending drivers.
- Monitor active, completed and cancelled bookings.
- View daily and overall platform revenue.
- Seven-day revenue and trip analytics.
- Revenue breakdown by vehicle category.
- Payment method and booking status distribution.
- Monitor active rides and cancel eligible bookings.
- Verify pending driver registrations.
- Search and filter passenger, driver and booking records.

### 4. Additional Capabilities

- Role-based authentication and authorization using Spring Security.
- Dynamic fare calculation based on distance and vehicle category.
- Haversine-based geographic distance calculation.
- Real-time dashboard updates through JSON polling.
- Optimistic locking for concurrent booking operations.
- Database persistence using Spring Data JPA.
- Unit and integration testing with JUnit 5 and Mockito.
- Docker-based application and database deployment.
- Jenkins-based automated build, test and deployment pipeline.

---

## 🔄 Application Workflow

TaxiFlow follows a structured booking lifecycle from ride creation to completion.

```text
             PASSENGER
                 |
                 v
          Select Pickup & Drop
                 |
                 v
           Fare Estimation
                 |
                 v
            Request Ride
                 |
                 v
             REQUESTED
                 |
                 v
          DRIVER ASSIGNED
                 |
                 v
          DRIVER ARRIVING
                 |
                 v
            IN PROGRESS
                 |
                 v
             COMPLETED
                 |
                 v
          PAYMENT RECORDED
```

A passenger can cancel an eligible ride before the trip begins. Administrators can also cancel active bookings according to the application's cancellation rules.

### Ride Status Transitions

| Status | Description |
|---|---|
| `REQUESTED` | Passenger has created a booking |
| `DRIVER_ASSIGNED` | A driver has accepted the request |
| `DRIVER_ARRIVING` | Driver is proceeding to the pickup location |
| `IN_PROGRESS` | The journey has started |
| `COMPLETED` | The journey has finished and payment is recorded |
| `CANCELLED` | The booking has been cancelled |

---

## 💰 Fare Calculation

TaxiFlow calculates fares dynamically using the selected route distance and vehicle category.

### Pricing Formula

```text
Base Fare = ₹30
Rate Per KM = ₹12

Fare = MAX(
    (Base Fare + Rate Per KM × Distance) × Vehicle Multiplier,
    Minimum Fare
)
```

The final fare is rounded to the nearest rupee.

### Vehicle Pricing Configuration

| Vehicle | Multiplier | Minimum Fare | Seats |
|---|---:|---:|---:|
| Auto | 0.8x | ₹40 | 3 |
| Hatchback | 1.0x | ₹60 | 4 |
| Sedan | 1.25x | ₹80 | 4 |
| SUV | 1.6x | ₹120 | 6 |

**Example:**

For a 10 km Sedan journey:

```text
Fare = (30 + 12 × 10) × 1.25
     = 150 × 1.25
     = ₹187.50
     ≈ ₹188
```

Pricing values are configurable through `application.properties`.

---

## 🛠️ Technology Stack

| Component | Technologies |
|---|---|
| Programming Language | Java 17 |
| Backend Framework | Spring Boot 3.3.5 |
| Web Layer | Spring MVC, Spring Web |
| Security | Spring Security 6 |
| ORM | Spring Data JPA, Hibernate |
| Frontend | Thymeleaf, HTML5, CSS3, JavaScript |
| Database | MySQL 8.0, H2 Database |
| Build Tool | Apache Maven |
| Testing | JUnit 5, Mockito, MockMvc |
| Containerization | Docker, Docker Compose |
| CI/CD | Jenkins Declarative Pipeline |
| Monitoring | Spring Boot Actuator |
| Visualization | SVG-based maps and analytics charts |

The frontend uses vanilla JavaScript and does not depend on external CDN libraries.

---

## 🏗️ Application Architecture

TaxiFlow follows a layered Spring Boot architecture that separates web requests, business logic, persistence and presentation.

```text
                 CLIENT / BROWSER
                        |
                        v
              THYMELEAF + JAVASCRIPT
                        |
                        v
                 SPRING MVC LAYER
              Controllers / REST APIs
                        |
                        v
                  SERVICE LAYER
           Business Logic and Validation
                        |
             +----------+----------+
             |                     |
             v                     v
       REPOSITORY LAYER       SECURITY LAYER
        Spring Data JPA       Spring Security
             |
             v
        HIBERNATE ORM
             |
             v
       DATABASE LAYER
        MySQL / H2
```

### Architectural Components

| Layer | Responsibility |
|---|---|
| Controller | Handles HTTP requests, authentication flows and API responses |
| Service | Implements booking, fare calculation, driver management and business rules |
| Repository | Handles database operations through Spring Data JPA |
| Model | Defines users, driver profiles, bookings, payments and enums |
| DTO | Transfers structured data between application layers |
| Configuration | Manages security, application initialization and environment settings |

---

## 📁 Project Structure

```text
taxiflow/
│
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── Jenkinsfile
│
└── src/
    ├── main/
    │   ├── java/com/taxiflow/
    │   │   │
    │   │   ├── TaxiFlowApplication.java
    │   │   │
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java
    │   │   │   └── DataInitializer.java
    │   │   │
    │   │   ├── model/
    │   │   ├── repository/
    │   │   ├── service/
    │   │   ├── dto/
    │   │   └── web/
    │   │
    │   └── resources/
    │       ├── application.properties
    │       ├── application-mysql.properties
    │       │
    │       ├── templates/
    │       │   ├── auth/
    │       │   ├── passenger/
    │       │   ├── driver/
    │       │   └── admin/
    │       │
    │       └── static/
    │           ├── css/
    │           │   └── style.css
    │           └── js/
    │               └── app.js
    │
    └── test/
        └── java/com/taxiflow/
```

---

## 🚀 Getting Started

### Prerequisites

Make sure the following tools are installed:

- Java Development Kit (JDK) 17 or later
- Apache Maven 3.9+
- Git

Docker is required only if you want to run the MySQL containerized setup.

### 1. Clone the Repository

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
cd taxiflow
```

### 2. Run the Application

The default configuration uses an H2 in-memory database, so no external database installation is required.

```bash
mvn spring-boot:run
```

### 3. Access the Application

Open your browser:

```text
http://localhost:8080
```

Login page:

```text
http://localhost:8080/login
```

Demo data is initialized automatically when enabled.

### 4. Build and Run the JAR

```bash
mvn clean package
```

Run the generated application:

```bash
java -jar target/taxiflow.jar
```

### 5. Change the Application Port

Linux/macOS:

```bash
PORT=8081 mvn spring-boot:run
```

Windows PowerShell:

```powershell
$env:PORT = '8081'
mvn spring-boot:run
```

---

## 🐳 Docker Deployment

TaxiFlow supports containerized deployment using Docker Compose with MySQL 8.0.

The Compose configuration starts two services:

- `taxiflow-app`: Spring Boot application.
- `taxiflow-mysql`: MySQL database.

### Start the Application

```bash
docker compose up --build
```

### Service Configuration

| Service | Configuration |
|---|---|
| Application | `localhost:8080` |
| Health Endpoint | `localhost:8080/actuator/health` |
| MySQL Host Port | `localhost:3307` |
| Database Name | `taxiflow` |
| Database User | `taxiflow` |

Database credentials should be moved to environment variables or a secrets manager before production deployment.

### Stop the Containers

Stop containers while preserving database data:

```bash
docker compose down
```

Stop containers and remove the database volume:

```bash
docker compose down -v
```

### Multi-Stage Docker Build

The Dockerfile uses a multi-stage build:

1. **Build Stage:** Maven with Eclipse Temurin JDK 17 compiles and packages the application.
2. **Runtime Stage:** A lightweight Eclipse Temurin JRE 17 Alpine image runs the generated JAR.
3. The application runs using a non-root Linux user.
4. JVM memory settings are configured for container environments.
5. Docker health checks monitor the application health endpoint.

---

## 🔑 Demo Accounts

The application provides preconfigured demo accounts for testing all three dashboards.

| Role | Email | Password |
|---|---|---|
| Admin | `admin@taxiflow.com` | `admin123` |
| Passenger | `ravi@taxiflow.com` | `pass123` |
| Passenger | `priya@taxiflow.com` | `pass123` |
| Passenger | `ananya@taxiflow.com` | `pass123` |
| Driver – Sedan | `suresh@taxiflow.com` | `driver123` |
| Driver – Auto | `lakshmi@taxiflow.com` | `driver123` |
| Driver – SUV | `arjun@taxiflow.com` | `driver123` |
| Driver – Hatchback | `meena@taxiflow.com` | `driver123` |
| Driver – Pending | `kiran@taxiflow.com` | `driver123` |

### Suggested Demo Scenarios

**Scenario 1 – Passenger Booking**

1. Log in as Ravi.
2. Select pickup and drop locations.
3. Compare the fare estimates.
4. Select a vehicle and request a ride.
5. Track the booking status.

**Scenario 2 – Driver Ride Management**

1. Log in as Suresh in another browser or incognito window.
2. Wait for the incoming ride request.
3. Accept the booking.
4. Mark arrival at pickup.
5. Start and complete the trip.

**Scenario 3 – Admin Monitoring**

1. Log in as Admin.
2. Monitor the active ride.
3. Review driver availability.
4. Verify pending driver registrations.
5. Observe the dashboard analytics.

The login page also provides one-click demo login options.

---

## 🌐 REST API Reference

TaxiFlow exposes REST endpoints for location lookup, fare estimation, booking status and dashboard updates.

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/locations` | Public | Retrieves predefined city locations |
| GET | `/api/fare` | Public | Calculates distance, ETA and vehicle fares |
| GET | `/api/rides/{id}/status` | Passenger / Driver | Retrieves ride status |
| GET | `/api/passenger/dashboard` | Passenger | Passenger dashboard data |
| GET | `/api/driver/dashboard` | Driver | Driver dashboard data |
| GET | `/api/admin/dashboard` | Admin | Administrative dashboard data |
| GET | `/actuator/health` | Public | Application health status |

### Fare API Example

```http
GET /api/fare?pickup=1&drop=5
```

The API returns route distance, estimated travel duration and fare estimates for the available vehicle categories.

### Live Dashboard Updates

The frontend periodically requests dashboard JSON data using JavaScript polling.

This allows dashboard statistics, ride requests and booking statuses to update without refreshing the entire page.

---

## 🧪 Testing

TaxiFlow includes unit and integration tests using JUnit 5, Mockito and Spring Boot Test.

Run the test suite:

```bash
mvn test
```

### Test Coverage

| Test Class | Testing Scope |
|---|---|
| `FareCalculatorTest` | Fare formula, vehicle multipliers and minimum fares |
| `DistanceCalculatorTest` | Haversine calculation, distance symmetry and rounding |
| `BookingStatusTest` | Ride status transitions and cancellation rules |
| `BookingServiceTest` | Booking validation, concurrency handling, vehicle matching and payment simulation |
| `TaxiFlowApplicationTests` | Application integration, REST APIs, security and ride lifecycle |

The integration tests use MockMvc and an H2 database.

JUnit XML test reports are generated under:

```text
target/surefire-reports/
```

---

## ⚙️ CI/CD Pipeline with Jenkins

TaxiFlow includes a Jenkins Declarative Pipeline that automates the application build, testing, packaging, containerization and deployment process.

### Pipeline Workflow

```text
       GITHUB REPOSITORY
               |
               v
           CHECKOUT
               |
               v
          BUILD PROJECT
               |
               v
          RUN TESTS
               |
               v
        PACKAGE APPLICATION
               |
               v
          DOCKER BUILD
               |
               v
            DEPLOY
               |
               v
          HEALTH CHECK
               |
          +----+----+
          |         |
        PASS       FAIL
          |         |
          v         v
       SUCCESS   ROLLBACK
```

### Pipeline Stages

| Stage | Operation | Purpose |
|---|---|---|
| 1. Checkout | `checkout scm` | Retrieves the latest source code |
| 2. Build | `mvn clean compile` | Compiles the application |
| 3. Test | `mvn test` | Executes unit and integration tests |
| 4. Package | `mvn package -DskipTests` | Generates the executable JAR |
| 5. Docker Build | `docker build` | Creates a versioned Docker image |
| 6. Deploy | `docker compose up -d --no-build` | Deploys the application containers |
| 7. Health Check | `curl` | Checks application availability and triggers rollback on failure |

### Jenkins Configuration

1. Install JDK 17, Maven 3.9+, Docker and curl on the Jenkins agent.
2. Create a new Jenkins Pipeline job.
3. Select **Pipeline script from SCM**.
4. Configure Git as the source control system.
5. Provide the GitHub repository URL.
6. Set the script path to `Jenkinsfile`.
7. Configure a GitHub webhook or use the configured SCM polling schedule.
8. Execute the pipeline and monitor the build stages.

**Note:** Jenkins and TaxiFlow should use different host ports if they run on the same machine. The example configuration uses port `9090` for Jenkins and `8080` for TaxiFlow.

---

## 🔮 Future Enhancements

Potential improvements for future versions include:

- WebSocket-based real-time ride updates instead of periodic polling.
- Integration with real payment gateways.
- Google Maps or OpenStreetMap routing integration.
- GPS-based live driver tracking.
- Automated driver-passenger matching.
- Redis caching for frequently accessed dashboard data.
- Cloud deployment with automated release management.
- Advanced analytics and operational reporting.

---

## 👨‍💻 Author

**Mugada Ashok**

B.Tech – Computer Science and Engineering

**Technical Interests:** Java, Spring Boot, Backend Development, REST APIs and Database Systems.

- GitHub: [MUGADA-ASHOK](https://github.com/MUGADA-ASHOK)
- LinkedIn: [ashokmugada](https://www.linkedin.com/in/ashokmugada/)
- LeetCode: [ashok_mugada](https://leetcode.com/u/ashok_mugada/)

---

## 📄 License

This project is developed for learning and demonstration purposes. Add a LICENSE file to the repository if you intend to distribute it under a specific open-source license.
