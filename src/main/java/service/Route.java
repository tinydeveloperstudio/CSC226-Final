package service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// a finished route for the Navigation tab: the stops in order and the total hallway weight.
// LayoutService.findRoute hands it back inside a Result, which adds the success flag and the
// message, so together they make the structured route result the final handout asks for
public class Route {
    private final List<String> stops;
    private final int totalWeight;

    public Route(List<String> stops, int totalWeight) {
        this.stops = Collections.unmodifiableList(new ArrayList<>(stops));
        this.totalWeight = totalWeight;
    }

    // every location from start to destination, in walking order
    public List<String> getStops() {
        return stops;
    }

    // all the hallway weights along the route added up
    public int getTotalWeight() {
        return totalWeight;
    }

    // one readable line, like "Main Entrance → Reception → Pharmacy"
    public String describe() {
        return String.join(" → ", stops);
    }
}
