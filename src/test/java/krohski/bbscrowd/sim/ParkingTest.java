package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/** Checks how police cars stop around whoever they have caught, out in the open and between walls. */
public class ParkingTest
{
    /** @param half how far the walls are from the middle of the road */
    private record Street(double half) implements Ground
    {
        @Override
        public double step(double x, double y, double z)
        {
            return Math.abs(x) > this.half ? Double.NaN : y;
        }

        @Override
        public double find(double x, double y, double z)
        {
            return Math.abs(x) > this.half ? 6D : 0D;
        }
    }

    static void run()
    {
        for (double half : new double[] {200D, 6D, 2.2D})
        {
            for (boolean drives : new boolean[] {false, true})
            {
                double spread = 0D;
                int left = 0;

                for (int seed = 0; seed < 12; seed++)
                {
                    ChaseSimulation chase = new ChaseSimulation();
                    int number = seed;
                    int cars = 2 + seed % 4;
                    IntFunction<ChaseInput> inputs = (t) ->
                    {
                        ChaseInput input = new ChaseInput();

                        input.path = new CrowdPath(List.of(new double[] {0D, 0D, -60D}, new double[] {0D, 0D, 0D}, new double[] {0D, 0D, 60D}), false, true);
                        input.seed = number;
                        input.drives = drives;
                        input.speed = drives ? 13D : 5D;
                        input.cars = cars;
                        input.cops = drives ? 0 : 4;
                        input.caught = t >= 160 && t < 420;
                        input.scatter = 0.7D;
                        input.gap = 5D;

                        return input;
                    };
                    Timeline timeline = new Timeline(List.of(chase));
                    Street street = new Street(half);
                    String before = null;

                    for (int tick = 0; tick <= 560; tick++)
                    {
                        timeline.seek(tick, inputs, street);

                        for (int i = 0; i < chase.cars.size(); i++)
                        {
                            TrafficCar car = chase.cars.get(i);

                            SimulationTest.check(Double.isFinite(car.x) && Double.isFinite(car.yaw), "a broken police car");
                            SimulationTest.check(tick < 2 || Math.hypot(car.x - car.prevX, car.z - car.prevZ) < 1.2D, "a police car jumps at " + tick + ": " + Math.hypot(car.x - car.prevX, car.z - car.prevZ));
                            SimulationTest.check(tick < 2 || Math.abs(Driving.wrap(car.yaw - car.prevYaw)) < 20D, "a police car turns too fast at " + tick + ": " + Driving.wrap(car.yaw - car.prevYaw));

                            if (tick != 410) continue;

                            SimulationTest.check(car.speed == 0D, "still rolling: car " + i + " of " + cars + ", " + half + ", seed " + seed);

                            if (car.detour == null) left += 1;

                            spread += Math.abs(Driving.wrap(car.yaw)) / cars / 12D;

                            for (int j = 0; j < i; j++) SimulationTest.check(!Driving.touch(car, 4.25D, 1.95D, chase.cars.get(j), 4.25D, 1.95D, 0.1D), "two police cars in one place, seed " + seed + " between " + half);
                        }

                        if (tick == 410)
                        {
                            before = describe(chase);
                            System.out.println("PARK " + half + " " + (drives ? 1 : 0) + " " + seed + " " + before);
                        }
                    }

                    timeline.seek(300, inputs, street);
                    timeline.seek(410, inputs, street);
                    SimulationTest.check(describe(chase).equals(before), "cars park somewhere else the second time");
                }

                System.out.println(String.format(Locale.ROOT, "parked between %.1f, %s: %.0f degrees off on average, %d kept in line", half, drives ? "car" : "on foot", spread, left));
                SimulationTest.check(spread > (half > 100D ? 25D : half > 5D ? 12D : 0.5D), "they stand in line");
            }
        }
    }

    private static String describe(ChaseSimulation chase)
    {
        StringBuilder out = new StringBuilder();
        List<double[]> places = new ArrayList<>();

        if (chase.getaway != null) places.add(new double[] {2, chase.getaway.x, chase.getaway.z, chase.getaway.yaw});

        for (TrafficCar car : chase.cars) places.add(new double[] {1, car.x, car.z, car.yaw});
        for (CrowdAgent agent : chase.runners) places.add(new double[] {3, agent.x, agent.z, agent.yaw});
        for (CrowdAgent agent : chase.cops) if (agent.hiddenUntil == 0) places.add(new double[] {4, agent.x, agent.z, agent.yaw});
        for (double[] place : places) out.append(String.format(Locale.ROOT, "%.0f,%.3f,%.3f,%.1f;", place[0], place[1], place[2], place[3]));

        return out.toString();
    }
}
