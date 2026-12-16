# CM2601 - Stakeholders and Requirements

**Project:** Urban Wildlife Rescue Coordination System
**Module:** CM2601 Object Oriented Development

The Feature column refers to the seven features in the brief: 1 Incident Reporting, 2 Rescue Team Profiles, 3 Priority Classification, 4 Team Matching, 5 File Handling, 6 Exception Handling, 7 Concurrency.

## 1. Stakeholders

| Actor | Description |
|---|---|
| Public Reporter | A member of the public who reports an injured, trapped, displaced or abandoned animal |
| Staff Reporter | A staff member who reports incidents. Can do everything a Public Reporter can, and can also view all incidents |
| Rescue Coordinator | Manages incidents, registers and assigns teams, and produces reports |
| Rescue Team | Attends assigned incidents and updates their status |

There are no logins. Staff identify themselves with a staff ID and teams with a team ID. A Public Reporter can only view their own incidents, checked using the incident ID and the contact details given in the report. Only the Coordinator sees priority scores and categories.

## 2. Functional requirements

### Public Reporter
| ID | Requirement | Feature |
|---|---|---|
| R1 | Report an incident with the animal type, condition, location, number of animals, immediate danger, special requirements and contact details | 1 |
| R2 | Receive a unique incident ID | 1 |
| R3 | Get a clear error message when a report is invalid, for example a missing location | 6 |
| R4 | View the status of their own incidents | 1 |

### Staff Reporter (also has R1 to R4)
| ID | Requirement | Feature |
|---|---|---|
| R5 | Report an incident using a staff ID instead of contact details | 1 |
| R6 | View all incidents (read only) | 1 |

### Rescue Coordinator
| ID | Requirement | Feature |
|---|---|---|
| R7 | View all incidents with Critical first | 3 |
| R8 | See each incident's priority score and category | 3 |
| R9 | See a ranked list of suitable teams for an incident and assign one | 4 |
| R10 | Be stopped from assigning an unavailable team or one without the required equipment | 6 |
| R11 | Register new rescue teams | 2 |
| R12 | Generate a report of completed and pending incidents | 5 |
| R13 | Have an incident held as Pending Assignment when no suitable team is available | 4 |

### Rescue Team
| ID | Requirement | Feature |
|---|---|---|
| R14 | Have a profile with team ID, members, animal categories, skills, equipment, status, maximum incidents and operating area | 2 |
| R15 | Only be matched to incidents it can handle (animal, skills, equipment, availability, workload), ranked by operating area | 4 |
| R16 | Update its own incidents to In Progress or Completed | 5 |

## 3. System and non-functional requirements

| ID | Requirement | Feature |
|---|---|---|
| SR1 | Load incidents and teams from CSV files | 5 |
| SR2 | Save new incidents, assignments and status changes to CSV files | 5 |
| SR3 | Handle every error case listed in the brief | 6 |
| SR4 | Validate all user input | 6 |
| SR5 | Use threads to assess loaded incidents and search teams for pending incidents | 7 |
| NFR1 | Bad CSV rows and file errors must not crash the program | 6 |
| NFR2 | Concurrent work must not create duplicate IDs or lose data | 7 |

## 4. Use cases

| Use case | Actor | Notes | Requirements |
|---|---|---|---|
| Report Incident | Public Reporter (Staff inherits) | Includes Assess Incident Priority | R1, R2, R3, R5, SR2, SR3, SR4 |
| View My Incident | Public Reporter (Staff inherits) | Own incidents only | R4 |
| View All Incidents | Staff Reporter, Rescue Coordinator | Critical first for the Coordinator | R6, R7, R8 |
| Assess Incident Priority | None | Included by Report Incident | R8 |
| Register Rescue Team | Rescue Coordinator | | R11, R14, SR2 |
| Search Available Teams | None | Included by Assign Rescue Team and Re-check Pending Incidents | R9, R15 |
| Assign Rescue Team | Rescue Coordinator | Includes Search Available Teams | R9, R10, R13, R15, SR2, SR3 |
| Re-check Pending Incidents | Rescue Coordinator | Includes Search Available Teams; shows matches only | R13, R15, SR5 |
| Update Incident Status | Rescue Team | Completing an incident frees up the team | R16, SR2 |
| Generate Rescue Report | Rescue Coordinator | | R12 |

Loading data at start-up is not a use case, but it covers SR1, SR3, SR5, NFR1 and NFR2 (sequence diagram SD6).

## 5. Use case descriptions

### Report Incident

**Use case:** Report Incident  
**Actor(s):** Public Reporter, Staff Reporter  
**Purpose:** To record a new rescue incident so that it can be prioritised and assigned.  
**Overview:** Begins when a reporter chooses to report an animal in need. The details are validated, given a unique ID and prioritised. Ends when the incident is saved and its ID is shown.  
**Preconditions:** Incident records have been loaded.  
**Postconditions:** A new incident with a unique ID, a priority and the status Reported is saved.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. The Reporter chooses to report an incident. | 2. The system asks for the incident details. |
| 3. The Reporter enters the animal type, condition, location, number of animals, immediate danger, special requirements and contact details. | 4. The system validates the details. |
| | 5. The system generates a unique incident ID. |
| | 6. The system performs Assess Incident Priority. |
| | 7. The system saves the incident as Reported and displays its ID. |

**Alternative Courses**
- Line 3: A Staff Reporter enters a staff ID instead of contact details.
- Line 4: If the animal type is unknown or the location is missing, an error is shown and the Reporter re-enters that detail. Go to step 4.
- Line 5: If the ID already exists, a new ID is generated.
- Line 7: If the incident cannot be saved, an error is shown and the use case ends without an ID.

**Related Use Cases:** Includes Assess Incident Priority

### Assess Incident Priority

**Use case:** Assess Incident Priority  
**Actor(s):** None (performed within Report Incident)  
**Purpose:** To calculate how urgent an incident is, so that Critical incidents are handled first.  
**Overview:** Begins when Report Incident provides the details of a new incident. A score is calculated from the condition, immediate danger, number of animals and location risk, and mapped to a category. Ends when both are recorded.  
**Preconditions:** The incident details have been validated.  
**Postconditions:** The incident has a priority score and a category of Critical, High, Medium or Low.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. Report Incident provides the incident details. | 2. The system determines the location risk. |
| | 3. The system calculates the priority score. |
| | 4. The system assigns the matching priority category. |
| | 5. The system records the score and category. |

**Alternative Courses**
- Line 2: If the location matches no known risk, the lowest risk is used.
- Line 3: If the score is outside the valid range, the use case ends without a priority and Report Incident shows an error.

**Related Use Cases:** Included by Report Incident

### Assign Rescue Team

**Use case:** Assign Rescue Team  
**Actor(s):** Rescue Coordinator  
**Purpose:** To assign a suitable rescue team to an incident.  
**Overview:** Begins when the Coordinator chooses to assign a team. Suitable teams are found and the chosen team is checked. Ends when the team is assigned, or the incident is held in Pending Assignment.  
**Preconditions:** Incidents and teams have been loaded; at least one incident is Reported or Pending Assignment.  
**Postconditions:** The incident is Assigned to the team, the team's workload has increased and the changes are saved.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. The Coordinator chooses to assign a rescue team. | 2. The system displays the waiting incidents, Critical first. |
| 3. The Coordinator selects an incident. | 4. The system performs Search Available Teams and displays the ranked teams. |
| 5. The Coordinator enters the chosen team ID. | 6. The system checks that the team can handle the animal, is available and has the required equipment. |
| | 7. The system assigns the team, saves the changes and confirms. |

**Alternative Courses**
- Line 4: If no suitable team is found, the incident is saved as Pending Assignment. The use case ends.
- Line 6: If the team does not exist, cannot handle the animal, is unavailable or full, or lacks equipment, an error is shown. Go to step 5.
- Line 7: If the changes cannot be saved, the assignment is undone and an error is shown. The use case ends.

**Related Use Cases:** Includes Search Available Teams

### Generate Rescue Report

**Use case:** Generate Rescue Report  
**Actor(s):** Rescue Coordinator  
**Purpose:** To produce a record of completed and pending incidents for review.  
**Overview:** Begins when the Coordinator chooses to generate a report. Completed and pending incidents are listed and saved to a file. Ends when a summary is displayed.  
**Preconditions:** Incident records have been loaded.  
**Postconditions:** The report is saved to a file and the Coordinator has seen the completed and pending totals.

**Typical Course of Events**

| Actor Action | System Response |
|---|---|
| 1. The Coordinator chooses to generate a rescue report. | 2. The system retrieves all incidents. |
| | 3. The system lists the completed incidents. |
| | 4. The system lists the pending incidents, grouped by status, Critical first. |
| | 5. The system saves the report to a file. |
| | 6. The system displays the completed and pending totals. |

**Alternative Courses**
- Line 2: If there are no incidents, the report is produced with empty sections.
- Line 5: If the report cannot be saved, an error is shown and the use case ends.

**Related Use Cases:** None
