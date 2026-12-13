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

## Data and Persistence

The application loads its sample data from the project-root `data/` directory:

- `data/patients.csv` contains the initial patient records.
- `data/staff.csv` contains the initial staff roster.
- `data/hospital_map.csv` contains the hospital layout and connections.

Saved application state is kept separately in `data/state/`, so the sample files remain unchanged:

- `data/state/patients.csv` stores patient state.
- `data/state/visits.csv` stores visit history.
- `data/state/waiting_lanes.csv` stores patients still waiting for care.

## Project Structure
App.java                     Main application entry point
src/main/java/
  model/                  Patient and staff domain models
  service/                Registry, waiting room, roster, and history services
  structures/             Linked queue, linked stack, and hospital graph
  persistence/            CSV loading and saved-state persistence
src/test/java/            JUnit 5 tests
data/patients.csv              Initial patient data
data/staff.csv                 Initial staff roster
data/hospital_map.csv          Initial hospital layout
data/state/patients.csv        Saved patient state
data/state/visits.csv          Saved visit history
data/state/waiting_lanes.csv   Saved waiting-room state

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

Run the application from the project root:
./mvnw compile exec:java

You can also run the application by opening App.java and hitting Run above the main method.