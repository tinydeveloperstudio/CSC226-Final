package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import structures.Graph;

public class GraphLoaderTest {
    @Test
    public void loadsSampleMapWithTwelveLocationsAndSeventeenHallways() {
        LayoutService layoutService = new LayoutService(new Graph());
        Result<LayoutSummary> result = layoutService.loadLayout("data/hospital_map.csv");
        assertTrue(result.isSuccess(), result.getMessage());
        assertEquals(12, result.getData().getLocationCount());
        assertEquals(17, result.getData().getConnectionCount());
    }
}