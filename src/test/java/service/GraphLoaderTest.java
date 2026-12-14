package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import structures.Graph;

public class GraphLoaderTest {
    @Test
    public void loadsSampleMapWithTwelveLocationsAndSeventeenHallways() {
        LayoutService layoutService = new LayoutService(new Graph());
        Result<LayoutSummary> result = layoutService.loadLayout("data/hospital_map.csv");
        assertTrue(result.isSuccess(), result.getMessage());
        assertEquals(13, result.getData().getLocationCount());
        assertEquals(17, result.getData().getConnectionCount());
    }

    @Test
    public void rehabilitationClinicExistsButIsUnreachable() {
        Graph graph = new Graph();
        LayoutService layoutService = new LayoutService(graph);

        Result<LayoutSummary> result =
                layoutService.loadLayout("data/hospital_map.csv");

        assertTrue(result.isSuccess(), result.getMessage());


        //Verify the clinic exists in the graph
        assertTrue(graph.containsLocation("Rehabilitation Clinic"));

        // Verify the clinic is isolated
        assertFalse(graph.containsConnection(
                "Rehabilitation Clinic", "Emergency Room"));

        // Verify no route exists
        assertTrue(graph.findShortestPath(
                "Emergency Room", "Rehabilitation Clinic").isEmpty());

        // Verify shortest distance is -1
        assertEquals(-1, graph.getShortestDistance(
                "Emergency Room", "Rehabilitation Clinic"));
    }

}