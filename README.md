# TaskX — Java Cyber Security Suite

Desktop security monitoring and Windows process-management application built in **Java Swing / AWT**, combining a deterministic rule-based Intrusion Detection System (IDS) engine (currently running in **demonstration mode** via `SimulatedEventSource`), a thread-safe alert viewer, and a Windows process manager.

![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00)
![Platform](https://img.shields.io/badge/Platform-Windows-0078D6)
![Build](https://img.shields.io/badge/Build-Maven%20%2B%20JUnit%205-C71A36)

---

## Current Status (Phase 1 — Foundation & Correctness)

- **Event Collection:** Runs in **demonstration mode** (`SimulatedEventSource` behind the `EventSource` interface). Real Windows Event Log / OS telemetry is planned for Phase 3.
- **Detection Rules:** Deterministic rule evaluation via `DetectionRule` and `DefaultDetectionRules` (zero random alert dropping).
- **Alert Storage Format:** **Plaintext UTF-8** pipe-delimited lines (`timestamp|severity|sourceIP|type|message`) stored in `data/alerts.log` with thread-safe locking across `save()`, `loadAll()`, and `clear()`.
  > **Important:** Alerts are **not encrypted** in Phase 1. The legacy `data/alerts.enc` file in the repository is a 0-byte unused placeholder. Real AES-GCM encryption is planned for Phase 2.
- **Process Killer:** Manual termination only — processes are never automatically killed.

---

## Core Modules

- **Event Pipeline (`EventSource`, `SimulatedEventSource`, `EventCollector`):** Producer thread reading from a pluggable `EventSource` into a `BlockingQueue<Event>` with clean shutdown support.
- **Rule Analyzer (`DetectionRule`, `DefaultDetectionRules`, `Analyzer`):** Consumer thread evaluating events deterministically and logging structured output via `AppLogger` (`java.util.logging`).
- **Alert Storage (`AlertStorage`, `FileAlertStorage`):** Synchronized persistence layer that skips malformed records with warnings and throws `UncheckedStorageException` on I/O failures.
- **Swing UI (`MainDashboard`, `EventViewerGUI`, `ProcessKillerGUI`):** Launches and views alerts/processes; background collector/analyzer threads stop cleanly when the dashboard closes.

---

## Build & Test

### With Maven (Java 21 LTS + JUnit 5)
```bash
git clone https://github.com/KunalxKumar/taskx.git
cd taskx

mvn -B test
```

### Without Maven (Compile & Run Locally)
**Windows PowerShell:**
```powershell
mkdir bin -Force
javac --release 21 -d bin (Get-ChildItem -Recurse -Filter *.java src).FullName
java -cp bin Main
```

**Git Bash / Linux / macOS:**
```bash
mkdir -p bin
find src -name "*.java" > sources.txt
javac --release 21 -d bin @sources.txt
java -cp bin Main
```

---

## Project Structure

```text
taskx/
├── .github/workflows/ci.yml            # GitHub Actions CI (Java 21 + mvn test)
├── pom.xml                             # Minimal Maven build (Java 21, JUnit 5)
├── src/
│   ├── Main.java                       # Application entry point
│   ├── backend/
│   │   ├── AlertStorage.java           # Storage interface
│   │   ├── FileAlertStorage.java       # Thread-safe plaintext storage (data/alerts.log)
│   │   ├── DetectionRule.java          # Deterministic rule interface
│   │   ├── DefaultDetectionRules.java  # Baseline rule set
│   │   ├── Analyzer.java               # Rule-based event analyzer
│   │   ├── EventSource.java            # Pluggable telemetry interface
│   │   ├── SimulatedEventSource.java   # Demo synthetic event source
│   │   └── EventCollector.java         # Event collector worker
│   ├── gui/
│   │   ├── MainDashboard.java          # Primary dashboard + IDS thread lifecycle
│   │   ├── EventViewerGUI.java         # Alert table & inspector
│   │   └── ProcessKillerGUI.java       # Manual Windows process manager
│   ├── model/                          # Event, Alert, ProcessInfo & table models
│   └── util/
│       ├── AppLogger.java              # Structured java.util.logging helper
│       └── SimpleDocumentListener.java # Swing search filter helper
├── test/backend/                       # JUnit 5 tests (rules, storage, lifecycle)
└── data/
    ├── alerts.enc                      # Legacy 0-byte unused placeholder (not encrypted)
    └── logs.csv                        # Legacy 0-byte placeholder
```
