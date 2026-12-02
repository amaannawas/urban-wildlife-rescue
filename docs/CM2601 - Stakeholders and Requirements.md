# CM2601 - Stakeholders and Requirements

**Project:** Urban Wildlife Rescue Coordination System
**Module:** CM2601 Object Oriented Development

Feature numbers refer to the seven key features in the coursework brief:
1 Incident Reporting, 2 Rescue Team Profiles, 3 Priority Classification, 4 Team Matching, 5 File Handling, 6 Exception Handling, 7 Concurrency.

---

## 1. Stakeholders (actors)

| Actor | Description |
|---|---|
| Public Reporter | A member of the public who reports an injured, trapped or displaced animal |
| Staff Reporter | An organisation staff member who reports incidents. Specialisation of Public Reporter |
| Rescue Coordinator | Manages incidents, assigns teams and produces reports |
| Rescue Team | A team that attends assigned incidents and updates their progress |

### Actor design notes
- The brief allows reports from "a member of the public or an organisation staff member", so these are modelled as two separate actors.
- Staff Reporter is a generalisation of Public Reporter. Staff can do everything the public can, plus more, which avoids duplicate use case links.
- Staff use their staff ID as their reporter identifier, and can view all incidents (read-only).
- A Public Reporter can only view incidents they reported. Ownership is checked by incident ID plus the contact details used in the report. No accounts or logins are needed.
- Only the Rescue Coordinator assigns teams and registers new teams.
- Team matching uses hard criteria (animal category, skills, equipment, availability, workload) to decide which teams are suitable. Location is a ranking factor: teams whose operating area is closer to the incident are listed first, but a team from another area is not excluded.

---

## 2. Functional requirements

### Public Reporter
| ID | Requirement | Feature |
|---|---|---|
| R1 | Submit an incident with animal type, condition, location, animal count, immediate danger, special requirements and reporter contact details | 1 |
| R2 | Receive a unique incident ID as confirmation | 1 |
| R3 | Receive clear error messages if a report is invalid (e.g. missing location, unrecognised animal type) | 6 |
| R4 | View the status of their own incidents only | 1, 4 |

### Staff Reporter
Inherits R1 to R4 from Public Reporter.

| ID | Requirement | Feature |
|---|---|---|
| R5 | Submit a report using their staff ID as the reporter identifier, while still providing all other required incident information | 1 |
| R6 | View all incidents (read-only) | 1, 5 |

### Rescue Coordinator
| ID | Requirement | Feature |
|---|---|---|
| R7 | View all incidents ordered with Critical first | 3, 5 |
| R8 | See the automatically calculated priority score and category (Critical, High, Medium, Low) | 3 |
| R9 | See a ranked list of suitable available teams for an incident and assign one | 4 |
| R10 | Have invalid assignments blocked (unavailable team, team without required equipment) | 6 |
| R11 | Register new rescue teams | 2 |
| R12 | Generate a report of completed and pending incidents | 5 |
| R13 | Have an incident held in `Pending Assignment` when no suitable team is available, until a team can be assigned | 4 |

### Rescue Team
| ID | Requirement | Feature |
|---|---|---|
| R14 | Have a complete profile: team ID, team members, animal categories, rescue skills, available equipment, current status (Available, Assigned, Unavailable), maximum simultaneous incidents, and operating area | 2 |
| R15 | Only be considered for incidents that match on animal category, rescue skills, equipment, team availability and current workload, and be ranked by how close their operating area is to the incident location | 4, 6 |
| R16 | Update the status of incidents assigned to their own team only, to `In Progress` or `Completed`, with the team's workload updated automatically | 5 |

---

## 3. System requirements

| ID | Requirement | Feature |
|---|---|---|
| SR1 | Load existing incident data and rescue team data from CSV files | 5 |
| SR2 | Save newly reported incidents, team assignments and incident status changes to CSV files | 5 |
| SR3 | Handle the specified error cases: invalid animal type, invalid priority information, missing location, invalid team information, duplicate incident IDs, invalid CSV data, file read/write failures, unavailable team assignment, missing equipment assignment | 6 |
| SR4 | Validate all user input before it is processed | 6 |
| SR5 | Process multiple reports, calculate priorities, and search for teams concurrently using threads | 7 |

## 4. Non-functional requirements

| ID | Requirement | Feature |
|---|---|---|
| NFR1 | Reliability: invalid CSV rows and file failures must not crash the application | 6 |
| NFR2 | Data integrity: concurrent processing must not produce duplicate incident IDs or lose data | 7 |

---

## 5. Use cases and actors

| Use case | Actor(s) | Relationship / notes |
|---|---|---|
| Report Incident | Public Reporter (Staff Reporter inherits) | `<<include>>` Assess Incident Priority |
| View Incident | Public Reporter (own incidents only), Staff Reporter (all), Rescue Coordinator (all) | Behaviour differs by actor |
| Assess Incident Priority | None (automatic) | Included by Report Incident |
| Register Rescue Team | Rescue Coordinator | |
| Search Available Teams | None (automatic) | Included by Assign Rescue Team |
| Assign Rescue Team | Rescue Coordinator | `<<include>>` Search Available Teams |
| Update Incident Status | Rescue Team | Completing an incident releases the team's workload |
| Generate Rescue Report | Rescue Coordinator | |

Detailed use case descriptions are provided for: Report Incident, Assess Incident Priority, Assign Rescue Team and Generate Rescue Report.

### Requirement to use case traceability
| Use case | Requirements covered |
|---|---|
| Report Incident | R1, R2, R3, R5, SR2, SR3, SR4, SR5 |
| View Incident | R4, R6, R7 |
| Assess Incident Priority | R8, SR5 |
| Register Rescue Team | R11, R14, SR2 |
| Search Available Teams | R9, R13, R15, SR5 |
| Assign Rescue Team | R9, R10, R13, R15, SR2, SR3 |
| Update Incident Status | R16, SR2 |
| Generate Rescue Report | R12, SR1 |

---

## 6. Use case descriptions

To be added.