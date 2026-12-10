# Urban Wildlife Rescue Coordination System

CM2601 Object-Oriented Development coursework. A console-based Java application that collects wildlife incident reports, calculates their priority, matches suitable rescue teams and saves data to CSV files.

## Requirements
- Java 17 or newer
- JUnit 5 (for tests)

## Structure
- `src/model` : entities and enums
- `src/service` : priority, matching and coordination logic
- `src/exception` : custom exceptions
- `src/io` : CSV file handling and logging
- `src/ui` : console menu (main entry point)
- `test` : JUnit tests
- `data` : CSV files
- `docs` : diagrams

## How to run
Run these commands from the project folder (the folder containing `src` and `data`), or run `ui.ConsoleMenu` from the IDE.

macOS / Linux:
```
javac -d out $(find src -name "*.java")
java -cp out ui.ConsoleMenu
```

Windows (Command Prompt):
```
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp out ui.ConsoleMenu
```