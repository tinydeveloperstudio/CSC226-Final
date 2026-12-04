package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import structures.Graph;

// tests for the route method the Navigation tab calls. these check the service layer,
// and GraphTest checks Dijkstra itself
public class LayoutServiceRouteTest {
    private LayoutService layoutService;
    private LayoutSummary summary;

    @BeforeEach
    void loadSampleMap() {
        layoutService = new LayoutService(new Graph());
        Result<LayoutSummary> loaded = layoutService.loadLayout("data/hospital_map.csv");
        assertTrue(loaded.isSuccess(), loaded.getMessage());
        summary = loaded.getData();
    }

    @Test
    void locationNamesMatchTheMapAndComeBackSorted() {
        List<String> names = layoutService.getLocationNames();
        assertEquals(summary.getLocationCount(), names.size());
        assertTrue(names.contains("Main Entrance"));
        assertTrue(names.contains("Patient Room Wing"));
        for (int i = 1; i < names.size(); i++) {
            assertTrue(names.get(i - 1).compareTo(names.get(i)) < 0, "names should be A to Z");
        }
    }

    @Test
    void invalidLocationNamesTheInput() {
        Result<Route> result = layoutService.findRoute("Main Entrance", "Gift Shop");
        assertFalse(result.isSuccess());
        assertNull(result.getData());
        assertTrue(result.getMessage().contains("Gift Shop"), result.getMessage());
    }

    @Test
    void sameStartAndDestinationIsWeightZero() {
        Result<Route> result = layoutService.findRoute("Radiology", "Radiology");
        assertTrue(result.isSuccess(), result.getMessage());
        assertEquals(List.of("Radiology"), result.getData().getStops());
        assertEquals(0, result.getData().getTotalWeight());
    }

    @Test
    void blankChoicesAreRejected() {
        assertFalse(layoutService.findRoute("", "Pharmacy").isSuccess());
        assertFalse(layoutService.findRoute("Pharmacy", null).isSuccess());
    }

    // turn this on (delete the @Disabled line) once Eliseo's Dijkstra is merged into Graph
    @Disabled("waiting on Dijkstra in Graph.findShortestPath")
    @Test
    void mainEntranceToPatientRoomWingIsWeightFifteen() {
        Result<Route> result = layoutService.findRoute("Main Entrance", "Patient Room Wing");
        assertTrue(result.isSuccess(), result.getMessage());
        assertEquals(List.of("Main Entrance", "Reception", "Pharmacy", "Patient Room Wing"),
                result.getData().getStops());
        assertEquals(15, result.getData().getTotalWeight());
    }
}
