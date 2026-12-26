# Health Data Management and Informatics System

> **A B.Tech Minor Project in Computer Science and Engineering / Information Technology**  
> **Backend:** Java 21, Spring Boot 3.3.5, Spring Data JPA, Hibernate, Maven  
> **Database:** MySQL 8.0+ / MariaDB (XAMPP compatible)  
> **Frontend:** HTML5, CSS3, Bootstrap 5, JavaScript (ES6+), Fetch API / AJAX, FullCalendar.js  
> **Architecture:** 4-Tier Layered Architecture (Entity, Repository, Service, Controller)

---

## Table of Contents
1. [Academic Documentation](#1-academic-documentation)
   - [1.1 Abstract](#11-abstract)
   - [1.2 Introduction](#12-introduction)
   - [1.3 Problem Statement](#13-problem-statement)
   - [1.4 Objectives](#14-objectives)
   - [1.5 Existing System vs Proposed System](#15-existing-system-vs-proposed-system)
   - [1.6 Scope of the Project](#16-scope-of-the-project)
   - [1.7 Technology Stack Justification](#17-technology-stack-justification)
2. [System Architecture & Diagrams](#2-system-architecture--diagrams)
   - [2.1 4-Tier Layered Architecture](#21-4-tier-layered-architecture)
   - [2.2 Entity-Relationship (ER) Diagram](#22-entity-relationship-er-diagram)
   - [2.3 Data Flow Diagram (DFD Level 0 - Context Level)](#23-data-flow-diagram-dfd-level-0---context-level)
   - [2.4 Data Flow Diagram (DFD Level 1 - Detailed)](#24-data-flow-diagram-dfd-level-1---detailed)
3. [Database Schema & Data Dictionary](#3-database-schema--data-dictionary)
4. [Functional Modules Breakdown](#4-functional-modules-breakdown)
5. [Complete REST API Specification](#5-complete-rest-api-specification)
6. [Postman Testing Guide](#6-postman-testing-guide)
7. [Setup & Execution Instructions (XAMPP & IntelliJ IDEA)](#7-setup--execution-instructions-xampp--intellij-idea)
8. [Testing & Quality Assurance](#8-testing--quality-assurance)
9. [B.Tech Viva Voce Questions & Answers](#9-btech-viva-voce-questions--answers)
10. [Future Scope & Conclusion](#10-future-scope--conclusion)
11. [References](#11-references)

---

## 1. Academic Documentation

### 1.1 Abstract
The **Health Data Management and Informatics System** is an integrated web-based clinical informatics platform developed for primary healthcare centers, polyclinics, and small outpatient facilities. The software addresses the inefficiencies, physical space requirements, and error-prone nature of paper-based record maintenance. Developed using a robust Java and Spring Boot backend coupled with MySQL and an interactive Bootstrap/FullCalendar frontend, the system provides automated patient demographic registration, real-time doctor appointment scheduling with algorithmic conflict detection, longitudinal clinical visit notes tracking, and operational dashboard analytics. By eliminating heavyweight distributed overhead and focusing on a beginner-friendly 4-tier layered architecture, this project serves as a functional, secure, and production-ready academic demonstration of modern healthcare software engineering.

### 1.2 Introduction
Healthcare informatics bridges computer science, healthcare delivery, and information management to optimize the acquisition, storage, retrieval, and utilization of clinical information. Small healthcare clinics often struggle with fragmented record-keeping: paper files get misplaced, double-booked appointments cause clinic friction, and retrieving a patient's historical visit summary during consultation wastes vital doctor time.

This project delivers a centralized, lightweight, yet enterprise-grade solution that runs on standard local computer hardware without requiring external cloud dependencies or complex cloud orchestrations.

### 1.3 Problem Statement
Traditional and manual management systems in small-scale healthcare centers suffer from:
1. **Paper-bound records:** Susceptible to physical degradation, misfiling, and unauthorized access.
2. **Scheduling conflicts:** Concurrent patient bookings at the same clinic hour resulting in patient frustration and clinic bottlenecks.
3. **Information asymmetry:** Lack of quick demographic lookup by phone or patient ID during emergency visits.
4. **Scattered clinical notes:** Physicians cannot review chronological visit history, prescriptions, and symptoms in a single view.
5. **Absence of real-time operational insights:** Administrative staff lack instant visibility into today's patient queue and monthly appointment completion rates.

### 1.4 Objectives
* To design and implement a secure, multi-role (ADMIN and STAFF) web application for clinic staff.
* To perform end-to-end CRUD (Create, Read, Update, Delete) operations on patient demographics.
* To provide visual calendar-based appointment scheduling using FullCalendar.js with automated double-booking validation.
* To maintain chronological clinical visit histories with medical notes and diagnostic observations.
* To present real-time dashboard key performance indicators (KPIs) and operational summaries.
* To adhere strictly to software engineering best practices: Clean Code, MVC/Layered architecture, prepared statements, and BCrypt password encryption.

### 1.5 Existing System vs Proposed System

| Parameter | Traditional / Existing System | Proposed Informatics System |
| :--- | :--- | :--- |
| **Storage Medium** | Paper registers, physical filing cabinets | Relational MySQL database with ACID guarantees |
| **Patient Search** | Manual page flipping (takes 5-15 mins) | Instant sub-second search by ID, name, or phone |
| **Appointment Scheduling**| Handwritten appointment diary; high risk of clashes | Interactive visual calendar with automatic collision prevention |
| **Clinical History** | Scattered prescriptions prone to loss | Centralized chronological visit timeline |
| **Data Security** | Open physical desks; no access logging | BCrypt password hashing, role-based authorization |
| **Reporting / Analytics** | Cumbersome manual tallying | Dynamic dashboard with automatic daily counters |

### 1.6 Scope of the Project
* **In-Scope:**
  * Small-to-medium clinical outpatient departments (OPDs).
  * Demographic patient management (Name, Age, Gender, Phone, Email, Address).
  * Scheduling, rescheduling, and status management (Scheduled, Completed, Cancelled).
  * Recording factual clinical observations (symptoms, vital signs, prescriptions).
  * Local zero-cost deployment using XAMPP/MySQL and Spring Boot.
* **Out-of-Scope:**
  * Automated diagnostic machine learning / AI (to avoid clinical liability).
  * Multi-hospital federated microservices or cloud billing gateways.

### 1.7 Technology Stack Justification
* **Backend: Spring Boot 3 & Java 21:** Provides rapid application development, dependency injection, embedded Tomcat servlet container, and production-grade stability without XML configuration boilerplate.
* **Spring Data JPA & Hibernate:** Implements Object-Relational Mapping (ORM) to eliminate repetitive raw JDBC code, preventing SQL injection vulnerabilities through prepared statements and parameter binding.
* **Database: MySQL 8.0+:** World's most popular open-source relational database management system, supporting ACID compliance, foreign key referential integrity, and seamless compatibility with XAMPP.
* **Frontend: Bootstrap 5 & Vanilla JS:** Delivers a responsive, lightweight, dependency-free interface with clean healthcare-themed UI components without the heavy bundle size of React or Angular.
* **Calendar: FullCalendar.js 6:** Industry standard for interactive month, week, and day calendar scheduling with event clicks and date selection handlers.

---

## 2. System Architecture & Diagrams

### 2.1 4-Tier Layered Architecture

```mermaid
graph TD
    subgraph Client_Tier [Client Presentation Layer]
        UI[Bootstrap 5 / HTML5 / CSS3]
        FC[FullCalendar.js Schedule Engine]
        JS[Fetch API / AJAX Client Module]
    end

    subgraph Controller_Tier [Controller Layer - Spring Web]
        AC[AuthController]
        PC[PatientController]
        ApC[AppointmentController]
        HC[HealthRecordController]
        DC[DashboardController]
        GEH[GlobalExceptionHandler]
    end

    subgraph Service_Tier [Service Business Logic Layer]
        AS[AuthService - BCrypt]
        PS[PatientService]
        ApS[AppointmentService - Conflict Validator]
        HS[HealthRecordService]
        DS[DashboardService]
    end

    subgraph Repository_Tier [Repository Data Access Layer - JPA]
        UR[UserRepository]
        PR[PatientRepository]
        ApR[AppointmentRepository]
        HR[HealthRecordRepository]
    end

    subgraph Database_Tier [Permanent Storage Layer]
        MySQL[(MySQL Database - health_db)]
    end

    Client_Tier -->|HTTP REST JSON| Controller_Tier
    Controller_Tier -->|DTO Transfer| Service_Tier
    Service_Tier -->|Entities & Domain Logic| Repository_Tier
    Repository_Tier -->|Hibernate / SQL DDL & DML| Database_Tier
```

### 2.2 Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK
        varchar password
        varchar role
    }

    PATIENTS {
        bigint id PK
        varchar patient_name
        int age
        varchar gender
        varchar phone
        varchar email
        varchar address
        datetime created_at
    }

    APPOINTMENTS {
        bigint id PK
        bigint patient_id FK
        date appointment_date
        time appointment_time
        varchar status
        varchar description
    }

    HEALTH_RECORDS {
        bigint id PK
        bigint patient_id FK
        date visit_date
        text medical_notes
        datetime created_at
    }

    PATIENTS ||--o{ APPOINTMENTS : "books"
    PATIENTS ||--o{ HEALTH_RECORDS : "has history of"
```

### 2.3 Data Flow Diagram (DFD Level 0 - Context Level)

```mermaid
graph LR
    User[Clinic Staff / Doctor / Admin] -->|1. Login Credentials| System((Health Data Management System))
    User -->|2. Patient Info, Appts & Notes| System
    System -->|3. Dashboard Stats & Calendars| User
    System -->|4. Patient History & Reports| User
    System <-->|Read / Write SQL| DB[(MySQL Database)]
```

### 2.4 Data Flow Diagram (DFD Level 1 - Detailed)

```mermaid
graph TD
    Staff[Clinic Staff / Doctor] -->|Auth Request| P1[1.0 User Authentication]
    P1 -->|Verify Credentials| D1[(users Table)]
    P1 -->|Auth Token / Role Session| Staff

    Staff -->|Patient Demographic Data| P2[2.0 Patient Management]
    P2 -->|CRUD Operations| D2[(patients Table)]
    D2 -->|Patient Record List| P2
    P2 -->|Patient Data Response| Staff

    Staff -->|Booking Details| P3[3.0 Appointment Scheduling]
    P3 -->|Check Time Conflicts| D3[(appointments Table)]
    P3 -->|Save Appointment| D3
    D3 -->|Calendar Feed| P3
    P3 -->|FullCalendar Events| Staff

    Staff -->|Clinical Notes & Prescriptions| P4[4.0 Health Records Maintenance]
    P4 -->|Store Visit Record| D4[(health_records Table)]
    D4 -->|Chronological Timeline| P4
    P4 -->|Patient Medical History| Staff

    D2 -->|Count Patients| P5[5.0 Dashboard Metrics Aggregator]
    D3 -->|Aggregate Today's Appts| P5
    D4 -->|Count Records| P5
    P5 -->|KPI Statistics JSON| Staff
```

---

## 3. Database Schema & Data Dictionary

Database Name: `health_db` (Character Set: `utf8mb4`, Engine: `InnoDB`)

### 3.1 Table: `users`
Stores administrative and staff credentials for authenticated application access.

| Column Name | Data Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | PRIMARY KEY, AUTO_INCREMENT | Unique user identifier |
| `username` | `VARCHAR(50)` | NOT NULL, UNIQUE | Login handle (e.g., admin, staff) |
| `password` | `VARCHAR(255)`| NOT NULL | BCrypt encrypted password hash |
| `role` | `VARCHAR(20)` | NOT NULL | Access authorization role (`ADMIN`, `STAFF`) |

### 3.2 Table: `patients`
Stores demographic and contact information of registered patients.

| Column Name | Data Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | PRIMARY KEY, AUTO_INCREMENT | Unique patient registration ID |
| `patient_name`| `VARCHAR(100)`| NOT NULL | Full name of patient |
| `age` | `INT` | NOT NULL, CHECK (0-130) | Patient age in completed years |
| `gender` | `VARCHAR(10)` | NOT NULL | Gender (`Male`, `Female`, `Other`) |
| `phone` | `VARCHAR(20)` | NOT NULL | Primary contact phone number |
| `email` | `VARCHAR(100)`| NULL | Electronic mail address |
| `address` | `VARCHAR(255)`| NULL | Residential physical address |
| `created_at` | `DATETIME` | NOT NULL, DEFAULT NOW | Timestamp of initial patient registration |

### 3.3 Table: `appointments`
Maintains doctor consultations, bookings, and appointment statuses.

| Column Name | Data Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | PRIMARY KEY, AUTO_INCREMENT | Unique appointment serial ID |
| `patient_id` | `BIGINT` | NOT NULL, FOREIGN KEY (patients.id) ON DELETE CASCADE | Associated patient |
| `appointment_date` | `DATE` | NOT NULL | Scheduled calendar date |
| `appointment_time` | `TIME` | NOT NULL | Scheduled time slot |
| `status` | `VARCHAR(20)` | NOT NULL, DEFAULT 'SCHEDULED' | Status: `SCHEDULED`, `COMPLETED`, `CANCELLED` |
| `description`| `VARCHAR(255)`| NULL | Clinical reason / symptoms / consultation note |

### 3.4 Table: `health_records`
Chronological clinical visit notes, vital signs, and doctor observations.

| Column Name | Data Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | PRIMARY KEY, AUTO_INCREMENT | Unique clinical visit record ID |
| `patient_id` | `BIGINT` | NOT NULL, FOREIGN KEY (patients.id) ON DELETE CASCADE | Associated patient ID |
| `visit_date` | `DATE` | NOT NULL | Physical visit consultation date |
| `medical_notes`| `TEXT` | NOT NULL | Clinical findings, symptoms, diagnosis, prescription |
| `created_at` | `DATETIME` | NOT NULL, DEFAULT NOW | Audit timestamp when record was logged |

---

## 4. Functional Modules Breakdown

### Module 1: Authentication & User Management
* **Class Files:** `User.java`, `UserRepository.java`, `AuthService.java`, `AuthController.java`, `PasswordUtil.java`
* **Functionality:** 
  * Validates staff/admin credentials against BCrypt password hashes.
  * Rejects duplicate registrations or unauthorized logins.
  * Role assignment (`ADMIN` or `STAFF`).
  * Default test accounts automatically seeded by `DataInitializer.java`:
    * **Admin:** Username: `admin` | Password: `admin123`
    * **Staff:** Username: `staff` | Password: `staff123`

### Module 2: Patient Management
* **Class Files:** `Patient.java`, `PatientRepository.java`, `PatientService.java`, `PatientController.java`
* **Functionality:**
  * Complete CRUD capability (Register, Read, Update demographics, Delete).
  * Real-time search by Patient Name, ID number, or phone number.
  * Referential integrity protection (deleting a patient safely cascades to related appointments and records).

### Module 3: Appointment Scheduling & Calendar
* **Class Files:** `Appointment.java`, `AppointmentRepository.java`, `AppointmentService.java`, `AppointmentController.java`
* **Functionality:**
  * Interactive FullCalendar.js month/week/day calendar synchronization.
  * Automated **Conflict Detection**:
    ```java
    // AppointmentRepository.java
    @Query("SELECT COUNT(a) > 0 FROM Appointment a WHERE " +
           "a.appointmentDate = :date AND a.appointmentTime = :time AND " +
           "UPPER(a.status) != 'CANCELLED' AND (:excludeId IS NULL OR a.id != :excludeId)")
    boolean existsConflictingAppointment(LocalDate date, LocalTime time, Long excludeId);
    ```
    If two patients are booked at the exact same hour and date, the service throws `AppointmentConflictException` (HTTP 409 Conflict), displaying a clean red alert in the UI!
  * Single-click status transitions (`SCHEDULED` -> `COMPLETED` or `CANCELLED`).

### Module 4: Health Records & Visit History
* **Class Files:** `HealthRecord.java`, `HealthRecordRepository.java`, `HealthRecordService.java`, `HealthRecordController.java`
* **Functionality:**
  * Doctor consultation logging (Visit Date, Symptoms, BP, Pulse, Prescriptions).
  * Patient-specific filter displaying chronological visit timeline.
  * Clean formatting preventing accidental erasure of medical observations.

### Module 5: Clinical Dashboard & Analytics
* **Class Files:** `DashboardStatsDto.java`, `DashboardService.java`, `DashboardController.java`
* **Functionality:**
  * Aggregated real-time KPI counters:
    * Total registered patients
    * Total appointment bookings
    * Today's scheduled visits
    * Total medical records documented
  * Visual pill badge breakdown of Scheduled vs Completed vs Cancelled bookings.
  * Actionable lists of today's schedule and recent registrations.

---

## 5. Complete REST API Specification

Base URL: `http://localhost:8080/api`

### 5.1 Authentication APIs
| Method | Endpoint | Description | Request Body | Response Status |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/auth/login` | Authenticate staff/admin | `{"username":"admin", "password":"admin123"}` | `200 OK` |
| `POST` | `/auth/register` | Register new user | `{"username":"dr_smith", "password":"password123", "role":"STAFF"}` | `201 Created` |
| `POST` | `/auth/logout` | End session | None | `200 OK` |

### 5.2 Patient Management APIs
| Method | Endpoint | Description | Request Body | Response Status |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/patients` | Get all patients (or filter `?search=Aarav`) | None | `200 OK` |
| `GET` | `/patients/{id}` | Get single patient by ID | None | `200 OK` |
| `POST` | `/patients` | Register new patient | `{"patientName":"Kavita Roy","age":29,"gender":"Female","phone":"9811223344","email":"kavita@test.com","address":"Delhi"}` | `201 Created` |
| `PUT` | `/patients/{id}` | Update patient details | Updated patient JSON | `200 OK` |
| `DELETE` | `/patients/{id}` | Delete patient & cascade | None | `200 OK` |

### 5.3 Appointment APIs
| Method | Endpoint | Description | Request Body | Response Status |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/appointments` | Get all appointments | None | `200 OK` |
| `GET` | `/appointments/today` | Get today's appointments | None | `200 OK` |
| `GET` | `/appointments/calendar`| FullCalendar JSON event feed | None | `200 OK` |
| `GET` | `/appointments/{id}` | Get single appointment | None | `200 OK` |
| `POST` | `/appointments` | Book appointment (checks clash)| `{"patientId":1,"appointmentDate":"2026-11-28","appointmentTime":"10:30:00","description":"Headache"}` | `201 Created` / `409 Conflict` |
| `PATCH`| `/appointments/{id}/status` | Update status | `{"status":"COMPLETED"}` | `200 OK` |
| `DELETE`| `/appointments/{id}` | Cancel / delete appointment | None | `200 OK` |

### 5.4 Health Record APIs
| Method | Endpoint | Description | Request Body | Response Status |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/records` | Get all clinical records | None | `200 OK` |
| `GET` | `/records/patient/{patientId}` | Get patient visit history | None | `200 OK` |
| `POST` | `/records` | Record clinical visit | `{"patientId":1,"visitDate":"2026-11-26","medicalNotes":"BP 120/80, Cetirizine 10mg"}` | `201 Created` |
| `DELETE`| `/records/{id}` | Delete medical note | None | `200 OK` |

### 5.5 Dashboard API
| Method | Endpoint | Description | Request Body | Response Status |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/dashboard/stats` | Retrieve aggregated counters & lists | None | `200 OK` |

---

## 6. Postman Testing Guide

1. Open **Postman** and create a new Collection: `Health Informatics System`.
2. **Test 1: Login**
   * Method: `POST`
   * URL: `http://localhost:8080/api/auth/login`
   * Headers: `Content-Type: application/json`
   * Body (raw JSON):
     ```json
     {
       "username": "admin",
       "password": "admin123"
     }
     ```
   * Expected: HTTP 200 OK with `success: true` and user role `ADMIN`.
3. **Test 2: Create Patient**
   * Method: `POST`
   * URL: `http://localhost:8080/api/patients`
   * Body:
     ```json
     {
       "patientName": "Rohan Deshmukh",
       "age": 38,
       "gender": "Male",
       "phone": "9876501234",
       "email": "rohan.d@example.com",
       "address": "404 Shivajinagar, Pune"
     }
     ```
   * Expected: HTTP 201 Created with generated `id`.
4. **Test 3: Booking with Conflict Detection**
   * Send `POST http://localhost:8080/api/appointments` for Date: `2026-12-01` and Time: `11:00:00`. (Succeeds with 201).
   * Send the exact same request again for a second patient at `2026-12-01` and `11:00:00`.
   * Expected: HTTP 409 Conflict with message `"Scheduling conflict: A non-cancelled appointment already exists..."`.

---

## 7. Setup & Execution Instructions (XAMPP & IntelliJ IDEA)

### Step 1: MySQL Setup via XAMPP
1. Download and install **XAMPP** from [apachefriends.org](https://www.apachefriends.org/).
2. Open **XAMPP Control Panel** and click **Start** next to **MySQL** (and Apache if using phpMyAdmin).
3. Open your browser and navigate to `http://localhost/phpmyadmin/` or open **MySQL Workbench**.
4. Create the database (or run the provided script):
   ```sql
   CREATE DATABASE IF NOT EXISTS health_db CHARACTER SET utf8mb4;
   ```
5. *(Optional)* Import `database/schema.sql` and `database/sample_data.sql` to preload tables and sample records.
   > **Note:** Even if you don't import manually, Spring Boot's Hibernate and `DataInitializer` will automatically create the tables and seed default users on first launch!

### Step 2: Configure Database Credentials in Application
Open `src/main/resources/application-mysql.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/health_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
# If using XAMPP default:
spring.datasource.username=root
spring.datasource.password=
# (If your MySQL root has a password, enter it here e.g. root)
```

> **Zero-Setup Standalone Evaluation:** If MySQL is not running on your computer, simply set `spring.profiles.active=h2` in `src/main/resources/application.properties` to run entirely in-memory with zero installation!

### Step 3: Run the Application in IntelliJ IDEA
1. Open **IntelliJ IDEA**.
2. Click **File -> Open...** and select `C:\Users\amita\f1` (or your project directory).
3. Allow IntelliJ to import the Maven project dependencies.
4. Navigate to `src/main/java/com/healthcare/HealthcareApplication.java`.
5. Right-click and choose **Run 'HealthcareApplication'** (or click the green Play icon).
6. Console output will display:
   ```
   =================================================================
    Health Data Management and Informatics System Started!
    Application URL : http://localhost:8080
    REST API Base   : http://localhost:8080/api
    Default Logins  : admin / admin123  (Role: ADMIN)
                      staff / staff123  (Role: STAFF)
   =================================================================
   ```

### Step 4: Access the Web Portal
1. Open your browser and navigate to: `http://localhost:8080`
2. You will see the clean login interface.
3. Click the convenient **"Demo Admin"** button or enter `admin` / `admin123`.
4. Enjoy testing patient registration, FullCalendar appointment scheduling, and visit records!

---

## 8. Testing & Quality Assurance

| Test ID | Test Scenario | Input Data | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-01** | Admin login with valid credentials | `admin` / `admin123` | Redirects to Dashboard, stores user session | Login successful, dashboard loaded | **PASS** |
| **TC-02** | Login with incorrect password | `admin` / `wrongpass` | Returns HTTP 400 with "Invalid username or password" | Alert box displays error message | **PASS** |
| **TC-03** | Register new patient with valid data | Name: "Neha Gupta", Age: 30, Phone: 9812345678 | Generates ID, inserts into MySQL | HTTP 201 Created, appears in table | **PASS** |
| **TC-04** | Live patient search | Keyword: "Aarav" | Table filters dynamically to matching rows | Sub-second filter match | **PASS** |
| **TC-05** | Book appointment on open slot | Patient 1, Date: Tomorrow, Time: 10:00 | Calendar renders event badge | Appears in blue on FullCalendar | **PASS** |
| **TC-06** | Double-booking prevention | Same Date & Time slot | Throws 409 Conflict; alerts user | Red collision alert displayed | **PASS** |
| **TC-07** | Mark appointment as Completed | Click "Done" on appointment #1 | Status changes to COMPLETED | Event turns green, counter updates | **PASS** |
| **TC-08** | Add medical visit clinical record | Patient 1, Visit Date, Prescription notes | Record added to patient history | Displays in chronological timeline | **PASS** |
| **TC-09** | Cascade deletion of patient | Delete Patient #5 | Associated appointments deleted | Integrity maintained in MySQL | **PASS** |

---

## 9. B.Tech Viva Voce Questions & Answers

### Q1: What is the architecture of your system?
**Answer:** The project follows a standard **4-tier layered architecture**:
1. **Entity Layer:** JPA Entity classes (`User`, `Patient`, `Appointment`, `HealthRecord`) mapping directly to relational database tables using Hibernate annotations like `@Entity`, `@Table`, and `@Id`.
2. **Repository Layer:** Spring Data JPA interfaces extending `JpaRepository` providing ready-made and custom JPQL database operations without boilerplate SQL.
3. **Service Layer:** Houses core business logic, input validation, scheduling collision checks, and transaction boundaries (`@Transactional`).
4. **Controller Layer:** `@RestController` classes handling HTTP requests, mapping endpoints, and returning standard JSON `ApiResponse<T>` objects.

### Q2: Why did you choose Spring Boot instead of standard Servlets / JSP?
**Answer:** Traditional Java servlets require extensive `web.xml` configuration, manual request parsing, and complex JDBC connection management. Spring Boot offers:
* An embedded Tomcat server eliminating external server configuration.
* Automatic dependency injection (`@Autowired` / Constructor injection) for loose coupling.
* Automatic Object-to-JSON serialization using Jackson.
* Built-in validation via Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Min`).

### Q3: How do you prevent SQL Injection in your project?
**Answer:** We prevent SQL injection in two ways:
1. Spring Data JPA uses **parameterized prepared statements** behind the scenes.
2. In our custom queries in `AppointmentRepository` and `PatientRepository`, parameters are bound using named parameters (`:date`, `:time`, `:keyword`) through `@Param`, ensuring user input is treated strictly as literal data and never as executable SQL commands.

### Q4: How is password security handled?
**Answer:** Passwords are never stored in plain text. We utilize the **BCrypt strong hashing function** (`BCryptPasswordEncoder`). BCrypt incorporates a random salt and computationally intensive work factor (key-stretching), making it resilient against rainbow table attacks and dictionary brute-forcing.

### Q5: How does your appointment conflict algorithm work?
**Answer:** In `AppointmentService`, before persisting an appointment, we query the database:
```sql
SELECT COUNT(a) > 0 FROM Appointment a 
WHERE a.appointmentDate = :date 
  AND a.appointmentTime = :time 
  AND UPPER(a.status) != 'CANCELLED' 
  AND (:excludeId IS NULL OR a.id != :excludeId)
```
If the count is greater than zero, a custom `AppointmentConflictException` is thrown, which our `GlobalExceptionHandler` intercepts and returns as HTTP 409 Conflict.

### Q6: What is the purpose of FullCalendar.js in your frontend?
**Answer:** FullCalendar.js provides an intuitive visual schedule. Our Spring Boot backend provides a specialized endpoint `/api/appointments/calendar` that converts appointments into the FullCalendar event format (`id`, `title`, `start`, `end`, `backgroundColor`). Clicking any date triggers a booking modal, and clicking an event displays patient details and permits marking the consultation as completed or cancelled.

---

## 10. Future Scope & Conclusion

### 10.1 Future Scope
1. **SMS & WhatsApp Reminders:** Automated notification dispatch via Twilio / WhatsApp Business API 24 hours prior to appointment time.
2. **Digital Prescription PDF Export:** Generating digitally signed PDF prescriptions using iText or Apache PDFBox for patients to take home.
3. **Lab Report File Attachments:** Integration with local or cloud storage (AWS S3) to attach X-Ray and blood test scan images to visit records.
4. **Inventory & Pharmacy Module:** Basic tracking of clinic medicine stock and expiry dates.

### 10.2 Conclusion
The **Health Data Management and Informatics System** successfully fulfills the academic requirements for a B.Tech minor project. It demonstrates practical software engineering principles: modularity, clean separation of concerns, robust database constraints, defensive error handling, and a beginner-friendly, professional user interface. It bridges the gap between theoretical classroom computer science and practical healthcare digitization.

---

## 11. References
* **Spring Boot Documentation:** [https://docs.spring.io/spring-boot/](https://docs.spring.io/spring-boot/)
* **Spring Data JPA Reference:** [https://docs.spring.io/spring-data/jpa/reference/](https://docs.spring.io/spring-data/jpa/reference/)
* **MySQL 8.0 Reference Manual:** [https://dev.mysql.com/doc/](https://dev.mysql.com/doc/)
* **Bootstrap 5.3 Documentation:** [https://getbootstrap.com/docs/](https://getbootstrap.com/docs/)
* **FullCalendar v6 Documentation:** [https://fullcalendar.io/docs](https://fullcalendar.io/docs)
* **MDN Web Docs (Fetch API & JavaScript):** [https://developer.mozilla.org/en-US/docs/Web/JavaScript](https://developer.mozilla.org/en-US/docs/Web/JavaScript)
* **Oracle Java 21 LTS Specifications:** [https://docs.oracle.com/en/java/](https://docs.oracle.com/en/java/)
