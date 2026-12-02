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
- Staff report with a staff ID instead of public contact details, and can view all incidents (read-only).
- A Public Reporter can only view incidents they reported. Ownership is checked by incident ID plus the contact details used in the report. No accounts or logins are needed.
- Only the Rescue Coordinator assigns teams and registers new teams.

---

## 2. Functional requirements

### Public Reporter
| ID | Requirement | Feature |
|---|---|---|
| R1 | Submit an incident with animal type, condition, location, animal count, immediate danger, special requirements and contact details | 1 |
| R2 | Receive a unique incident ID as confirmation | 1 |
| R3 | Receive clear error messages if a report is invalid (e.g. missing location, unrecognised animal type) | 6 |
| R4 | View the status of their own incidents only | 1, 4 |

### Staff Reporter
Inherits R1 to R4 from Public Reporter.

| ID | Requirement | Feature |
|---|---|---|
| R5 | Submit a report using a staff ID instead of public contact details | 1 |
| R6 | View all incidents (read-only) | 1, 5 |

### Rescue Coordinator
| ID | Requirement | Feature |
|---|---|---|
| R7 | View all incidents ordered with Critical first | 3, 5 |
| R8 | See the automatically calculated priority score and category | 3 |
| R9 | See a ranked list of suitable available teams and assign one | 4 |
| R10 | Have invalid assignments blocked (unavailable team, missing equipment) | 6 |
| R11 | Register new rescue teams | 2 |
| R12 | Generate a report of completed and pending incidents | 5 |

### Rescue Team
| ID | Requirement | Feature |
|---|---|---|
| R13 | Have an accurate profile (categories, skills, equipment, status, maximum load) | 2 |
| R14 | Only be assigned incidents matching their categories, equipment and capacity | 4, 6 |
| R15 | Update the status of assigned incidents (In Progress, Completed), with workload updated automatically | 5 |

## 3. Non-functional requirements

| ID | Requirement | Feature |
|---|---|---|
| NFR1 | Data persists in CSV files across restarts | 5 |
| NFR2 | Invalid CSV rows and file failures are handled without crashing | 6 |
| NFR3 | Multiple reports can be processed concurrently with no duplicate IDs or lost data | 7 |

---

## 4. Use cases and actors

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
| Report Incident | R1, R2, R3, R5 |
| View Incident | R4, R6, R7 |
| Assess Incident Priority | R8 |
| Register Rescue Team | R11, R13 |
| Search Available Teams | R9, R14 |
| Assign Rescue Team | R9, R10, R14 |
| Update Incident Status | R15 |
| Generate Rescue Report | R12 |

---

## 5. Use case descriptions

To be added.
