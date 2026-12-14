Austin Contribution Log:
November 23rd, 2026 - Pull request #20 for the GUI shell with the four tabs, the patient CSV loader, and the CsvUtil parser.
November 23rd, 2026 - Pull request #24 to fix the main build and the persistence service tests.
November 23rd, 2026 - Pull request #25 to remove the package line from App so ./mvnw exec:java can find it.
November 24th, 2026 - Pull request #29 for the GUI graph loader test.
December 3rd, 2026  - Pull request #46 to move the README and docs folder to the repo root and fix the data paths.
December 4th, 2026  - Pull request #50 for the Navigation tab, the Route class, and LayoutService.findRoute. Turned on the
                      Main Entrance to Patient Room Wing weight 15 test.
December 6th, 2026  - Reviewed pull request #54 from Beck for the Visit class. Asked for a visit ID, a reload constructor that
                      rejects assigned visits with no staff, no println, and assertEquals for caseloads.
December 6th, 2026  - Pull request #53 for save and reload part 1, so patients survive a restart through data/state/.
December 6th, 2026  - Pull request #55 for VisitService (open, assign, and complete with an exactly-once workload change) and
                      removing an assigned patient from their lane.
December 6th, 2026  - Pull request #56 for the Visit tab, with Open visit from the sidebar.
December 6th, 2026  - Reviewed Eliseo's staff loading pull requests and requested changes twice (tests that didn't compile,
                      then a dropped availability check) before it merged as #59.
December 9th, 2026  - Pull request #60 for save and reload part 2: visits, exact waiting-lane order, and workloads rebuilt
                      from active assignments, with reconstruction tests.
December 9th, 2026  - Pull request #61 to stop tracking the Mac .DS_Store file.
December 13th, 2026 - Reviewed pull request #64 from Eliseo for care actions. Caught null timestamps on every care record and
                      a merge that would have loaded staff twice.
December 13th, 2026 - Reviewed Beck's pull request #66 for saving care history through a restart.
December 13th, 2026 - Pull request #67 to show each visit's care on the Visit tab and in the sidebar, newest first.
December 13th, 2026 - Pull request to replace the Dashboard placeholders with the staff list, recent care across the
                      hospital, and an Open visit button for the next patient.
December 13th, 2026 - Took the six workflow screenshots and filled in Section 2 of the report.


Beck Contribution Log:
November 22nd, 2026 - Commit and pull request for updated file/folder structure matching the Phase 2 Report. (Merged by me after review)
November 22nd, 2026 - Reviewed and merged initial skeleton framework of hospital graph file committed by Eliseo.
November 22nd, 2026 - Merge pull request that deletes unused or redundant files, adds App.java and hospital-map.csv, and adds maven wrapper to
                      the project.
November 22nd, 2026 - Merge pull request for repository setup test and setup documentation. (Merged by me after review)
November 23rd, 2026 - Merge pull requests that updates the package dependencies and import names in each file to match the updated file
                      structure. Changes setCaseLoad to public for use from other files and folders.
November 23rd, 2026 - Merge pull request for IntakeService.java with appropriate tests IntakeServiceTest.java.
November 23rd, 2026 - Merge pull request to fix errors in IntakeService.java and PatientRegistry.java.
November 23rd, 2026 - Merge pull request to update file/folder structure with .csv files, data folder out of src, updates readme file, and 
                      deletes InClassNotes files/folders from the final project repository. (Merged by me after review)
November 23rd, 2026 - Reviewed and merged pull request number 16 from Eliseo.
November 23rd, 2026 - Reviewed and merged pull request number 20 from Austin for GUI implementation.
November 23rd, 2026 - Reviewed and merged pull request number 24 from Austin for fixed persistence service tests.
November 23rd, 2026 - Reviewed and merged pull request number 25 from Austin for local App running.
November 23rd, 2026 - Merge pull request to move layout files to service folder. (Merged by me after review)
November 23rd, 2026 - Merge pull request to add EmergencyWaitingRoom to IntakeService.
November 24th, 2026 - Reviewed and merged commit number 29 from Austin for the UI graph loader test.
November 25th, 2026 - Merge pull request to update run instructions in readme file.
December 3rd, 2026  - Merge pull request to move maven files to the correct folder.
December 3rd, 2026  - Reviewed and merged pull request number 46 from Austin for moving the docs folder to the root.
December 4th, 2026  - Merge pull request to delete duplicate Intake checks, fixes error in registerPatient method, and adds appropriate tests.
December 5th, 2026  - Merge pull request to add Visit.java and VisitStatus.java for patient visits with appropriate tests.
December 6th, 2026  - Reviewed and merged pull request number 53 from Austin for saving and reloading patients.
December 6th, 2026  - Reviewed and merged pull request number 55 from Austin for the visit service.
December 6th, 2026  - Reviewed and merged pull request number 56 from Austin for the visit tab.
December 9th, 2026  - Reviewed and merged pull request number 60 from Austin for additional save and reload functionality.
December 9th, 2026  - Reviewed and merged pull request number 61 from Austin for removing a hidden file meant for mac computers.
December 13th, 2026 - Reviewed and merged pull request number 64 from Eliseo for treatment record functionaity and testing.
December 13th, 2026 - Merge pull request to update the readme file with folders and run instructions and added contribution-log.md to docs.

Eliseo Contribution Log:
November 22nd, 2026 - Pull request #3 for adding the hospital graph methods and signatures.
November 22nd, 2026 - Pull request #9 for adding the hospital layout CSV.
November 22nd, 2026 - Reviewed and approved pull request #2 for Austin's setup check.
November 22nd, 2026 - Reviewed and approved pull request #5 for updating the project's file and folder structure.
November 22nd, 2026 - Reviewed and approved pull request #7 for adding the missing hospital_map.csv and App.java files and removing unnecessary testing files.
November 23rd, 2026 - Pull request #10 for correcting hospital layout mistakes.
November 23rd, 2026 - Pull request #13 for adding LayoutService functionality.
November 23rd, 2026 - Pull request #16 for updating packages and fixing import issues.
November 23rd, 2026 - Reviewed and approved pull request #17 for moving layout files into the service folder.
November 23rd, 2026 - Pull request #19 for adding the toList() method to LinkedQueue.
November 23rd, 2026 - Pull request #21 for implementing getWaitingOrder().
November 23rd, 2026 - Pull request #22 for adding eliseo.md with setup information. 
November 24th, 2026 - Pull request #26 for implementing the adjacency list.
November 24th, 2026 - Pull request #27 for adding the predicted route test from Main Entrance to Patient Room Wing.
November 24th, 2026 - Pull request #28 for adding a HashMap to LayoutService.java.
December 4th, 2026 - Pull request #48 for implementing Dijkstra's shortest-path algorithm in findShortestPath() and getShortestDistance().
December 4th, 2026 - Pull request #49 for updating Dijkstra's algorithm and its tests.
December 4th, 2026 - Reviewed and approved pull request #50 from Austin for navigation and route functionality.
December 4th, 2026 - Reviewed and approved pull request #51 for fixing IntakeService checks, correcting errors, and adding tests.
December 6th, 2026 - Pull request #57 for loading staff from data/staff.csv and handling unavailable staff.
December 6th, 2026 - Pull request #58 for implementing staff availability and roster updates.
December 6th, 2026 - Pull request #59 for restoring the staff availability check and adding tests.
December 10th, 2026 - Pull request #62 for linking care actions to patient visits and adding TreatmentRecord tests.
December 13th, 2026 - Pull request #63 for resolving merge conflicts and linking care actions to visits.
December 13th, 2026 - Pull request #64 for modifying TreatmentRecord tests.
December 13th, 2026 - Reviewed and approved pull request #65 for updating the README and creating contribution-log.md.
December 13th, 2026 - Pull request #68 for adding the Rehabilitation Clinic to the hospital layout CSV and updating GraphLoaderTest to test 13 locations.


