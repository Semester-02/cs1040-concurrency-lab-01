# CS1040 — University Study Room Reservation System (Concurrency Lab 01)

Thread-safe University Study Room Reservation System (USRRS) for the University of Moratuwa Educational Resources Center (ERC), implemented in Java for **CS1040 — Program Construction** (Semester 02, Department of Computer Science and Engineering, University of Moratuwa).

## Overview

- Models 3 ERC study rooms (`ERC-101`, `ERC-102`, `ERC-103`) with distinct capacities (4, 6, and 8).
- Runs 3 concurrent student threads (`Student-1`, `Student-2`, `Student-3`), each repeatedly inspecting available rooms, picking one at random, attempting to reserve it, holding it briefly, and releasing it in a `finally` block.
- Uses core Java synchronization (`Thread`, `Runnable`, `synchronized`) and throws `StudyRoomUnavailableException` whenever a reservation targets an already occupied room.

## Concurrency Interaction

```mermaid
sequenceDiagram
    participant S1 as Student-1
    participant S2 as Student-2
    participant S3 as Student-3
    participant USRRS as StudyRoomReservationSystem

    par Concurrent Inspection
        S1->>USRRS: getAvailableRoomNumbers()
        S2->>USRRS: getAvailableRoomNumbers()
        S3->>USRRS: getAvailableRoomNumbers()
    end
    S1->>USRRS: reserveStudyRoom("ERC-102")
    USRRS-->>S1: Reserved (monitor lock)
    S3->>USRRS: reserveStudyRoom("ERC-102")
    USRRS--xS3: StudyRoomUnavailableException
    S1->>USRRS: releaseStudyRoom("ERC-102")
```

## Build and Run

Requires JDK 17 or later:

```bash
javac -d out UniversityStudyRoomReservationSystemGroup_BinaryMinds.java
java -cp out UniversityStudyRoomReservationSystemGroup_BinaryMinds
```

## Multi-Run Concurrency Observations (3 Runs)

Running the program three consecutive times demonstrates the core properties of concurrent execution:

1. **Non-deterministic scheduling:** Across runs 1, 2, and 3, the order in which `Student-1`, `Student-2`, and `Student-3` acquired `ERC-101`, `ERC-102`, and `ERC-103` varied on every run depending on OS thread scheduling and random room selection.
2. **Check-then-act contention handled safely:** Because inspecting available rooms and reserving a chosen room are separate steps, two students occasionally observed the same room as free and raced to reserve it (for example, `Student-1` and `Student-3` both choosing `ERC-102` in Run 1, and `Student-1` and `Student-2` both choosing `ERC-103` in Run 2). Synchronizing `StudyRoom.reserve(...)` ensured only one thread succeeded while the other received `StudyRoomUnavailableException` cleanly without double-booking.
3. **Guaranteed cleanup and consistent final state:** Releasing each reserved room inside a `finally` block guaranteed that all three ERC study rooms returned to `Available` after all student threads terminated across every run.
