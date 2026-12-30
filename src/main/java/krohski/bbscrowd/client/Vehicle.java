package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.TrafficForm;

import java.util.List;

/** The vehicles that come with the addon. Their sizes are those of their models, in blocks. */
public enum Vehicle
{
    CAR("car", 4.25D, 1.95D, "car_red", "car_white", "car_black", "car_silver", "car_blue", "car_green", "car_teal", "car_orange"),
    TAXI("taxi", 4.25D, 1.95D, "taxi"),
    VAN("van", 5D, 2.1D, "van_white", "van_blue", "van_red", "van_grey"),
    TRUCK("truck", 6.6D, 2.4D, "truck_white", "truck_blue", "truck_red", "truck_green"),
    BUS("bus", 8.75D, 2.55D, "bus_teal", "bus_red", "bus_yellow"),
    BIKE("bike", 2D, 0.8D, "bike_red", "bike_black", "bike_blue", "bike_white", "bike_teal");

    public final String id;
    public final double length;
    public final double width;
    public final List<String> textures;

    Vehicle(String id, double length, double width, String... textures)
    {
        this.id = id;
        this.length = length;
        this.width = width;
        this.textures = List.of(textures);
    }

    public int getWeight(TrafficForm form)
    {
        return switch (this)
        {
            case CAR -> form.cars.get();
            case TAXI -> form.taxis.get();
            case VAN -> form.vans.get();
            case TRUCK -> form.trucks.get();
            case BUS -> form.buses.get();
            case BIKE -> form.bikes.get();
        };
    }
}
