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
- Staff identify themselves by staff ID and Rescue Teams by team ID. There are no passwords or accounts, consistent with the no-login rule.
- Reporters only receive an incident ID and can view the status of an incident. The priority score and category are visible only to the Rescue Coordinator.
- Team matching uses hard criteria (animal category, skills, equipment, availability, workload) to decide which teams are suitable. Location is a ranking factor: teams whose operating area is closer to the incident are listed first, but a team from another area is not excluded.

---

## 2. Functional requirements

### Public Reporter
| ID | Requirement | Feature |
|---|---|---|
| R1 | Submit an incident with animal type, condition, location, animal count, immediate danger, special requirements and reporter contact details | 1 |
| R2 | Receive a unique incident ID as confirmation | 1 |
| R3 | Receive clear error messages if a report is invalid (e.g. missing location, unrecognised animal type) | 6 |
| R4 | View the status of their own incidents only | 1 |

### Staff Reporter
Inherits R1 to R4 from Public Reporter.

| ID | Requirement | Feature |
|---|---|---|
| R5 | Submit a report using their staff ID as the reporter identifier, while still providing all other required incident information | 1 |
| R6 | View all incidents (read-only) | 1 |

### Rescue Coordinator
| ID | Requirement | Feature |
|---|---|---|
| R7 | View all incidents ordered with Critical first | 3 |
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
| SR5 | Use threads to calculate the priorities of loaded incidents concurrently and to search for teams for multiple pending incidents concurrently | 7 |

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
| View My Incident | Public Reporter (Staff Reporter inherits) | Own incidents only, verified by incident ID and contact details |
| View All Incidents | Staff Reporter (read-only), Rescue Coordinator | Coordinator view is ordered with Critical first |
| Assess Incident Priority | None (automatic) | Included by Report Incident |
| Register Rescue Team | Rescue Coordinator | |
| Search Available Teams | None (automatic) | Included by Assign Rescue Team and Re-check Pending Incidents |
| Assign Rescue Team | Rescue Coordinator | `<<include>>` Search Available Teams. Incident becomes Pending Assignment if no suitable team exists |
| Re-check Pending Incidents | Rescue Coordinator | `<<include>>` Search Available Teams. Displays ranked matches only; does not assign |
| Update Incident Status | Rescue Team | Completing an incident releases the team's workload |
| Generate Rescue Report | Rescue Coordinator | |

Include arrows point from the base use case to the included use case. Staff Reporter inherits from Public Reporter through a generalisation arrow, so Staff Reporter has no separate links to Report Incident or View My Incident.

Detailed use case descriptions are provided for: Report Incident, Assess Incident Priority, Assign Rescue Team and Generate Rescue Report.

### Requirement to use case traceability
| Use case | Requirements covered |
|---|---|
| Report Incident | R1, R2, R3, R5, SR2, SR3, SR4 |
| View My Incident | R4 |
| View All Incidents | R6, R7, R8 |
| Assess Incident Priority | R8 |
| Register Rescue Team | R11, R14, SR2 |
| Search Available Teams | R9, R15 |
| Assign Rescue Team | R9, R10, R13, R15, SR2, SR3 |
| Re-check Pending Incidents | R13, R15, SR5 |
| Update Incident Status | R16, SR2 |
| Generate Rescue Report | R12 |
| Load Data (system start-up, not a use case; sequence diagram SD6) | SR1, SR3, SR5, NFR1, NFR2 |

---

## 6. Use case descriptions

### 6.1 Report Incident

**Use Case: Report Incident**  
*Section: Main*

**Use case:** Report Incident  
**Actor(s):** Public Reporter, Staff Reporter  
**Purpose:** To record a new animal rescue incident so that it can be prioritised and attended by a suitable rescue team.  
**Overview:** This Use Case begins when a reporter chooses to report an injured, trapped, displaced or abandoned animal. This Use Case validates the incident details, gives the incident a unique ID and assesses its priority. This Use Case concludes when the incident is saved and the reporter receives the incident ID.  
**Preconditions:** Existing incident records have been loaded.  
**Postconditions:** A new incident with a unique ID, a priority score and category, and the status Reported is saved. The reporter has received the incident ID.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. The Reporter chooses to report an incident. | 2. The system asks for the incident details. |
| 3. The Reporter enters the animal type, condition, location, number of animals, immediate danger, special requirements and contact details. | 4. The system validates the incident details. |
| | 5. The system generates a unique incident ID. |
| | 6. The system performs the Assess Incident Priority use case. |
| | 7. The system saves the incident with the status Reported. |
| | 8. The system displays the incident ID to the Reporter. |

**Alternative Courses**
- Line 3: If the Reporter is a Staff Reporter, the Reporter enters their staff ID in place of contact details.
- Line 4: If the animal type is not recognised, the system displays an error message. Go to step 3.
- Line 4: If the location is missing, the system displays an error message. Go to step 3.
- Line 5: If the generated incident ID already exists, the system records the clash and generates a new incident ID.
- Line 7: If the incident cannot be saved, the system displays an error message and the use case ends without an incident ID.

**Related Use Cases**
Includes Assess Incident Priority

### 6.2 Assess Incident Priority

**Use Case: Assess Incident Priority**  
*Section: Main*

**Use case:** Assess Incident Priority  
**Actor(s):** None (performed within Report Incident)  
**Purpose:** To calculate how urgent an incident is, so that Critical incidents are handled before lower ones.  
**Overview:** This Use Case begins when Report Incident provides the details of a new incident. This Use Case calculates a priority score from the animal's condition, immediate danger, number of animals and location risk, and gives the incident a priority category. This Use Case concludes when the score and category are recorded against the incident.  
**Preconditions:** The incident details have been validated.  
**Postconditions:** The incident has a priority score and a priority category of Critical, High, Medium or Low.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. Report Incident provides the incident details. | 2. The system determines the location risk from the incident location. |
| | 3. The system calculates the priority score from the condition, immediate danger, number of animals and location risk. |
| | 4. The system assigns the priority category that matches the score. |
| | 5. The system records the score and category against the incident. |

**Alternative Courses**
- Line 2: If the location does not match a known risk, the system uses the lowest location risk.
- Line 3: If the priority score cannot be calculated or is outside the valid range, the use case ends without recording a priority. Report Incident displays an error message and the Reporter returns to its step 3.

**Related Use Cases**
None. This use case is included by Report Incident.

### 6.3 Assign Rescue Team

**Use Case: Assign Rescue Team**  
*Section: Main*

**Use case:** Assign Rescue Team  
**Actor(s):** Rescue Coordinator  
**Purpose:** To assign a suitable rescue team to an incident.  
**Overview:** This Use Case begins when the Rescue Coordinator chooses to assign a team to an incident. This Use Case searches for suitable teams, checks the Coordinator's choice and records the assignment. This Use Case concludes when the incident is assigned to a team, or is held in Pending Assignment if no suitable team exists.  
**Preconditions:** Incident and rescue team records have been loaded. At least one incident has the status Reported or Pending Assignment.  
**Postconditions:** The incident has the status Assigned and is linked to the chosen team. The team's workload has increased by one and its status is Assigned. The changes are saved.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. The Rescue Coordinator chooses to assign a rescue team. | 2. The system displays the incidents with the status Reported or Pending Assignment, Critical first. |
| 3. The Rescue Coordinator selects an incident. | 4. The system performs the Search Available Teams use case. |
| | 5. The system displays the ranked list of suitable teams. |
| 6. The Rescue Coordinator enters the ID of the chosen team. | 7. The system checks that the team exists, is available and has the required equipment. |
| | 8. The system assigns the team to the incident, sets the incident and team status to Assigned and increases the team's workload. |
| | 9. The system saves the changes and confirms the assignment. |

**Alternative Courses**
- Line 4: If no suitable team is found, the system sets the incident status to Pending Assignment, saves it and informs the Rescue Coordinator. The use case ends.
- Line 7: If the team ID does not exist, the system displays an error message. Go to step 6.
- Line 7: If the team is unavailable or has reached its maximum number of incidents, the system displays an error message. Go to step 6.
- Line 7: If the team does not have the required equipment, the system displays an error message. Go to step 6.
- Line 9: If the changes cannot be saved, the system undoes the assignment and displays an error message. The use case ends.

**Related Use Cases**
Includes Search Available Teams

### 6.4 Generate Rescue Report

**Use Case: Generate Rescue Report**  
*Section: Main*

**Use case:** Generate Rescue Report  
**Actor(s):** Rescue Coordinator  
**Purpose:** To produce a record of completed and pending incidents so that the Coordinator can review the rescue work.  
**Overview:** This Use Case begins when the Rescue Coordinator chooses to generate a rescue report. This Use Case lists completed incidents and incidents that are not yet completed, and saves the report to a file. This Use Case concludes when the report is saved and a summary is displayed to the Coordinator.  
**Preconditions:** Incident records have been loaded.  
**Postconditions:** A report of completed and pending incidents is saved to a report file. The Coordinator has seen the number of completed and pending incidents.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. The Rescue Coordinator chooses to generate a rescue report. | 2. The system retrieves all incidents. |
| | 3. The system lists the completed incidents. |
| | 4. The system lists the incidents that are not completed, grouped by status, with Critical first. |
| | 5. The system saves the report to a report file. |
| | 6. The system displays a summary with the number of completed and pending incidents. |

**Alternative Courses**
- Line 2: If there are no incidents, the system produces the report with empty sections and informs the Rescue Coordinator.
- Line 5: If the report cannot be saved, the system displays an error message and the use case ends without a report file.

**Related Use Cases**
None
