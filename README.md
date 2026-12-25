# TaskX — Java Cyber Security Suite

Desktop security monitoring and Windows process-management application built in **Java Swing / AWT**, combining an Intrusion Detection System (IDS) engine, an encrypted alert viewer, and a live Windows process manager.

![Java](https://img.shields.io/badge/Java-JDK%208%2B-ED8B00)
![Platform](https://img.shields.io/badge/Platform-Windows-0078D6)
![GUI](https://img.shields.io/badge/GUI-Java%20Swing-5382A1)

---

## Core Modules

- **Intrusion Detection System (`EventCollector.java`, `Analyzer.java`):** Concurrent background monitoring pipeline (`LinkedBlockingQueue`) that collects system events, analyzes them for suspicious patterns, and logs alerts.
- **Event Viewer (`EventViewerGUI.java`, `AlertStorage.java`, `FileAlertStorage.java`):** Interactive Swing table view for inspecting recorded alerts backed by encrypted local storage (`data/alerts.enc`, `data/logs.csv`).
- **Windows Process Killer (`ProcessKillerGUI.java`):** Real-time Windows process monitor displaying running processes and memory usage with manual termination controls.

---

## Prerequisites

- **Java Development Kit (JDK):** Version 8 or higher
- **Operating System:** Windows (required for the Process Killer module)

---

## Build & Run

```bash
git clone https://github.com/KunalxKumar/taskx.git
cd taskx
```

**Windows PowerShell:**
```powershell
mkdir bin -Force
javac -d bin (Get-ChildItem -Recurse -Filter *.java src).FullName
java -cp bin Main
```

**Git Bash / Linux / macOS (for compilation):**
```bash
mkdir -p bin
find src -name "*.java" > sources.txt
javac -d bin @sources.txt
java -cp bin Main
```

---

## Project Structure

```text
taskx/
├── src/
│   ├── Main.java                       # Application entry point
│   ├── gui/
│   │   ├── MainDashboard.java          # Primary navigation dashboard
│   │   ├── EventViewerGUI.java         # Security alert table & inspector
│   │   └── ProcessKillerGUI.java       # Windows process monitor & terminator
│   ├── backend/
│   │   ├── EventCollector.java         # Background event collector
│   │   ├── Analyzer.java               # Rule/pattern anomaly analyzer
│   │   ├── AlertStorage.java           # Storage interface
│   │   └── FileAlertStorage.java       # Encrypted file persistence
│   ├── model/                          # Event, Alert, ProcessInfo & table models
│   └── util/                           # Swing document listener utility
└── data/
    ├── alerts.enc                      # Encrypted alert store
    └── logs.csv                        # Sample event logs
```
