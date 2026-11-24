package structures;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class GraphTest {

    private Graph graph;

    @BeforeEach
    public void setUp() {
        graph = new Graph();

        graph.addLocation("ER");
        graph.addLocation("ICU");
        graph.addLocation("Pharmacy");
    }

    @Test
    public void testAddLocation() {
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
}