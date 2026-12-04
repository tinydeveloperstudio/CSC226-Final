package structures;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;

public class GraphTest {

    private Graph graph;

    @BeforeEach
    public void setUp() {
        graph = new Graph();

        graph.addLocation("Main Entrance");
        graph.addLocation("ER");
        graph.addLocation("ICU");
        graph.addLocation("Pharmacy");
        graph.addLocation("Reception");
        graph.addLocation("Patient Room Wing");

        graph.addConnection("Main Entrance", "Reception", 3);
        graph.addConnection("Reception", "Pharmacy", 5);
        graph.addConnection("Pharmacy", "Patient Room Wing", 7);

    }

    @Test
    public void testAddLocation() {
        assertTrue(graph.containsLocation("Main Entrance"));
        assertTrue(graph.containsLocation("ER"));
        assertTrue(graph.containsLocation("ICU"));
        assertTrue(graph.containsLocation("Pharmacy"));
    }

    @Test
    public void testLocationDoesNotExist() {
        assertFalse(graph.containsLocation("Radiology"));
    }

    @Test
    public void testAddDuplicateLocation() {
        graph.addLocation("ER");

        assertTrue(graph.containsLocation("ER"));
    }

    @Test
    public void testAddConnection() {
        assertDoesNotThrow(() ->
            graph.addConnection("ER", "ICU", 15)
        );
    }

    @Test
    public void testRejectZeroDistance() {
        assertThrows(IllegalArgumentException.class, () ->
            graph.addConnection("ER", "ICU", 0)
        );
    }

    @Test
    public void testRejectNegativeDistance() {
        assertThrows(IllegalArgumentException.class, () ->
            graph.addConnection("ER", "ICU", -5)
        );
    }

    @Test
    public void testRejectNonexistentStartingLocation() {
        assertThrows(IllegalArgumentException.class, () ->
            graph.addConnection("Radiology", "ICU", 10)
        );
    }

    @Test
    public void testRejectNonexistentDestinationLocation() {
        assertThrows(IllegalArgumentException.class, () ->
            graph.addConnection("ER", "Radiology", 10)
        );
    }

    @Test
    public void predictedRouteMainEntranceToPatientRoomWing() {
        // Check that every stop exists
        assertTrue(graph.containsLocation("Main Entrance"));
        assertTrue(graph.containsLocation("Reception"));
        assertTrue(graph.containsLocation("Pharmacy"));
        assertTrue(graph.containsLocation("Patient Room Wing"));

        // Check that every connection exists
        assertTrue(graph.containsConnection("Main Entrance", "Reception"));
        assertTrue(graph.containsConnection("Reception", "Pharmacy"));
        assertTrue(graph.containsConnection("Pharmacy", "Patient Room Wing"));

        assertEquals(15,
            graph.getConnectionDistance("Main Entrance", "Reception")
            + graph.getConnectionDistance("Reception", "Pharmacy")
            + graph.getConnectionDistance("Pharmacy", "Patient Room Wing")
        );

        //checks if Dijkstra returns the expected route in the correct order
        assertEquals( 
            List.of("Main Entrance", "Reception", "Pharmacy", "Patient Room Wing"),
            graph.findShortestPath("Main Entrance", "Patient Room Wing")
        );
        //checks if the correct total distance is returned
        assertEquals(15,
            graph.getShortestDistance("Main Entrance", "Patient Room Wing")
        );
    }
    //checks whether Dijktra updates a route when a better one is found later
    @Test
    public void findsShorterRouteWhenOneIsDiscoveredLater() {
        graph.addLocation("A");
        graph.addLocation("B");
        graph.addLocation("C");
        graph.addLocation("D");

        graph.addConnection("A", "B", 5);
        graph.addConnection("A", "C", 8);
        graph.addConnection("B", "C", 2);
        graph.addConnection("C", "D", 3);
        graph.addConnection("B", "D", 10);

        assertEquals(
            List.of("A", "B", "C", "D"),
            graph.findShortestPath("A", "D")
        );

        assertEquals(10, graph.getShortestDistance("A", "D"));
    }
}