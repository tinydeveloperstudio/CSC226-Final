# Hospital System

This project is a Java application for modeling core hospital operations for the CSC226 final project. It uses a Maven build, JUnit tests, and standard Java collections and custom data structures.

## Features

### Patient and Staff Models

- `Patient` represents a person receiving care, including a patient ID, complaint, triage level, treatment stage, assigned room, arrival hour, and insurance ID.
- `Person` provides shared identity and demographic information.
- `StaffMember` represents hospital staff and tracks seniority and current case load.
- `Seniority` defines the available staff levels.
- `TreatmentRecord` records a patient's treatment, timestamp, and the staff member who performed it.

### Hospital Services

- `PatientRegistry` manages patient lookup and registration.
- `EmergencyWaitingRoom` manages patients waiting for emergency care.
- `StaffRoster` assigns cases to available staff according to seniority and case load.
- `TreatmentHistory` maintains treatment records and supports undo operations.

### Data Structures

- `LinkedQueue` provides FIFO patient waiting-room behavior.
- `LinkedStack` provides LIFO treatment history and assignment undo behavior.
- `Graph` represents hospital locations and connections for navigation and routing.
- Java collections such as trees and maps support ordered staff rosters and efficient staff lookup.

## Persistence Plan

The application will separate runtime state from storage:

1. `src/data/patients.csv` is the current external source for initial patient data.
2. `src/data/hospital_map.csv` is the external source for the hospital map data.
3. A future implementation may extend this CSV approach to save patient updates, treatment records, staffing assignments, and hospital graph locations.

Persisted values should use stable identifiers for patients and staff, and serialization should preserve treatment order and graph connections. The persistence layer should validate missing files, malformed rows, duplicate IDs, and invalid required fields.

## Project Structure
src/main/java/
  model/                  Patient and staff domain models
  service/                Registry, waiting room, roster, and history services
  structures/             Linked queue, linked stack, and hospital graph
  persistence/            Main application entry point
src/test/java/            JUnit 5 tests
src/data/patients.csv     Initial patient data
src/data/hospital_map.csv Initial graph data

## Requirements

- JDK 17.0.12
- Maven 3.8 or newer and the included Maven Wrapper
- VS Code with the Extension Pack for Java or another Java IDE

## Setup (See SETUP.md for additional details)

Clone the repository
git clone https://github.com/tinydeveloperstudio/CSC226-Final

Compile the project:
./mvnw clean compile

Run the tests:
./mvnw test

Run the application from the project root after compilation:
In a local version of the repository (using VS Code), navigate to App.java. Click Run above the Main method of App.java to run the GUI application.
