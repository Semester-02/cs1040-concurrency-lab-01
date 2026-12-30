/**
 * UniversityStudyRoomReservationSystemGroup_BinaryMinds.java
 *
 * <p>Group: BinaryMinds
 *
 * <p>Functional Requirements:
 * 1. Represent ERC study rooms with unique room number, seating capacity, and availability status.
 * 2. Display all study rooms along with their capacities and current availability.
 * 3. Support reserving an available study room by room number and releasing it when finished.
 * 4. Throw {@code StudyRoomUnavailableException} whenever a reservation is attempted on an
 *    already occupied study room.
 * 5. Simulate 3 students concurrently inspecting, randomly selecting, reserving, using,
 *    and releasing 3 study rooms.
 *
 * <p>Non-Functional Requirements:
 * - Thread-safe reservation and release using core Java synchronization primitives
 *   ({@code Thread}, {@code Runnable}, {@code synchronized}).
 * - Single-file OOP Java program with complete Javadoc comments (lab constraint).
 *
 * <p>Overview: Models the University of Moratuwa Educational Resources Center (ERC)
 * University Study Room Reservation System (USRRS) and demonstrates concurrent access
 * across multiple student threads.
 *
 * @author BinaryMinds
 * @version 1.0
 */

import java.util.*;

/**
 * Checked exception thrown when a student attempts to reserve a study room
 * that is currently occupied.
 */
class StudyRoomUnavailableException extends Exception {
    /**
     * @param roomNumber identifier of the unavailable room
     * @param holder     student currently occupying the room
     */
    public StudyRoomUnavailableException(String roomNumber, String holder) {
        super("Study room " + roomNumber + " is currently occupied by " + holder + ".");
    }
}

/**
 * Represents a single study room in the Educational Resources Center (ERC).
 */
class StudyRoom {
    private final String roomNumber;
    private final int capacity;
    private boolean available;
    private String occupiedBy;

    /**
     * Constructs a study room initially marked as available.
     *
     * @param roomNumber unique study room identifier
     * @param capacity   maximum number of students supported
     */
    public StudyRoom(String roomNumber, int capacity) {
        this.roomNumber = roomNumber;
        this.capacity = capacity;
        this.available = true;
        this.occupiedBy = null;
    }

    /** @return unique room number */
    public String getRoomNumber() {
        return roomNumber;
    }

    /** @return seating capacity */
    public int getCapacity() {
        return capacity;
    }

    /** @return true if the room is currently free */
    public synchronized boolean isAvailable() {
        return available;
    }

    /** @return student currently occupying the room, or null if free */
    public synchronized String getOccupiedBy() {
        return occupiedBy;
    }

    /**
     * Atomically reserves the study room for a student.
     *
     * @param studentName student requesting the room
     * @throws StudyRoomUnavailableException if the room is already occupied
     */
    public synchronized void reserve(String studentName) throws StudyRoomUnavailableException {
        if (!available) {
            throw new StudyRoomUnavailableException(roomNumber, occupiedBy);
        }
        available = false;
        occupiedBy = studentName;
    }

    /**
     * Releases the study room back to the available pool.
     *
     * @param studentName student releasing the room
     */
    public synchronized void release(String studentName) {
        if (!available && Objects.equals(occupiedBy, studentName)) {
            available = true;
            occupiedBy = null;
        }
    }

    @Override
    public synchronized String toString() {
        String status = available ? "Available" : "Occupied (" + occupiedBy + ")";
        return String.format("Room %-7s | Capacity: %2d | Status: %s", roomNumber, capacity, status);
    }
}

/**
 * Central manager for ERC study room reservations.
 */
class StudyRoomReservationSystem {
    private final Map<String, StudyRoom> rooms = new LinkedHashMap<>();

    /**
     * Registers a study room in the reservation system.
     *
     * @param room study room instance to add
     */
    public synchronized void addStudyRoom(StudyRoom room) {
        rooms.put(room.getRoomNumber(), room);
    }

    /**
     * Prints a thread-safe snapshot of all rooms, capacities, and availability statuses.
     *
     * @param requester label identifying who triggered the listing
     */
    public synchronized void displayStudyRooms(String requester) {
        System.out.println("[" + requester + "] Current ERC Study Rooms:");
        for (StudyRoom room : rooms.values()) {
            System.out.println("  " + room);
        }
    }

    /**
     * Returns a snapshot list of room numbers that appear available at inspection time.
     * Because another thread may reserve a room before the caller invokes
     * {@link #reserveStudyRoom}, callers must still handle {@link StudyRoomUnavailableException}.
     *
     * @return list of currently available room numbers
     */
    public synchronized List<String> getAvailableRoomNumbers() {
        List<String> availableRooms = new ArrayList<>();
        for (StudyRoom room : rooms.values()) {
            if (room.isAvailable()) {
                availableRooms.add(room.getRoomNumber());
            }
        }
        return availableRooms;
    }

    /**
     * Reserves a study room by room number.
     *
     * @param roomNumber  target room identifier
     * @param studentName student requesting the reservation
     * @throws StudyRoomUnavailableException if the room is already occupied
     * @throws IllegalArgumentException      if the room number does not exist
     */
    public void reserveStudyRoom(String roomNumber, String studentName)
            throws StudyRoomUnavailableException {
        StudyRoom room = rooms.get(roomNumber);
        if (room == null) {
            throw new IllegalArgumentException("Unknown room number: " + roomNumber);
        }
        room.reserve(studentName);
        System.out.println("[" + studentName + "] RESERVED " + roomNumber
                + " (capacity " + room.getCapacity() + ")");
    }

    /**
     * Releases a previously reserved study room by room number.
     *
     * @param roomNumber  target room identifier
     * @param studentName student releasing the room
     * @throws IllegalArgumentException if the room number does not exist
     */
    public void releaseStudyRoom(String roomNumber, String studentName) {
        StudyRoom room = rooms.get(roomNumber);
        if (room == null) {
            throw new IllegalArgumentException("Unknown room number: " + roomNumber);
        }
        room.release(studentName);
        System.out.println("[" + studentName + "] RELEASED " + roomNumber);
    }
}

/**
 * Runnable task simulating a student inspecting, reserving, using, and releasing ERC study rooms.
 */
class StudentSession implements Runnable {
    private final String studentName;
    private final StudyRoomReservationSystem system;
    private final int rounds;
    private final Random random = new Random();

    /**
     * Creates a student concurrency task.
     *
     * @param studentName unique student label
     * @param system      shared USRRS instance
     * @param rounds      number of reservation attempts to perform
     */
    public StudentSession(String studentName, StudyRoomReservationSystem system, int rounds) {
        this.studentName = studentName;
        this.system = system;
        this.rounds = rounds;
    }

    @Override
    public void run() {
        for (int round = 1; round <= rounds; round++) {
            List<String> available = system.getAvailableRoomNumbers();
            if (available.isEmpty()) {
                System.out.println("[" + studentName + "] Round " + round
                        + ": no free rooms at inspection; waiting briefly...");
                sleepQuietly(120 + random.nextInt(150));
                continue;
            }

            // Pick a random room from the observed available set
            String chosenRoom = available.get(random.nextInt(available.size()));
            // Brief pause between inspection and booking to expose realistic race windows
            sleepQuietly(random.nextInt(40));

            boolean reserved = false;
            try {
                system.reserveStudyRoom(chosenRoom, studentName);
                reserved = true;
                // Study inside the reserved room for a short random duration
                sleepQuietly(150 + random.nextInt(200));
            } catch (StudyRoomUnavailableException ex) {
                System.out.println("[" + studentName + "] Conflict on round " + round
                        + " -> " + ex.getMessage());
            } finally {
                if (reserved) {
                    system.releaseStudyRoom(chosenRoom, studentName);
                }
            }
            sleepQuietly(50 + random.nextInt(100));
        }
        System.out.println("[" + studentName + "] Finished all rounds.");
    }

    /**
     * Sleeps the current thread while preserving interrupt status.
     *
     * @param millis sleep duration in milliseconds
     */
    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}

/**
 * Main driver class launching the concurrent USRRS simulation.
 */
public class UniversityStudyRoomReservationSystemGroup_BinaryMinds {
    /**
     * Initializes 3 ERC study rooms and 3 concurrent student threads, runs the simulation,
     * and prints initial and final room states.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        StudyRoomReservationSystem usrrs = new StudyRoomReservationSystem();
        usrrs.addStudyRoom(new StudyRoom("ERC-101", 4));
        usrrs.addStudyRoom(new StudyRoom("ERC-102", 6));
        usrrs.addStudyRoom(new StudyRoom("ERC-103", 8));

        usrrs.displayStudyRooms("System Init");
        System.out.println();

        Thread s1 = new Thread(new StudentSession("Student-1", usrrs, 3), "Student-1");
        Thread s2 = new Thread(new StudentSession("Student-2", usrrs, 3), "Student-2");
        Thread s3 = new Thread(new StudentSession("Student-3", usrrs, 3), "Student-3");

        s1.start();
        s2.start();
        s3.start();

        try {
            s1.join();
            s2.join();
            s3.join();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }

        System.out.println();
        usrrs.displayStudyRooms("System Final");
    }
}
