package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Checks the traffic, see {@link SimulationTest}. */
public class TrafficTest
{
    private static int checks;

    private static void check(boolean condition, String message)
    {
        checks += 1;

        if (!condition) throw new AssertionError(message);
    }

    static List<double[]> points(double... values)
    {
        List<double[]> list = new ArrayList<>();

        for (int i = 0; i < values.length; i += 2) list.add(new double[] {values[i], 0D, values[i + 1]});

        return list;
    }

    static TrafficInput input(int count)
    {
        TrafficInput input = new TrafficInput();

        input.count = count;
        input.seed = 4;
        input.kinds.add(new TrafficInput.Kind(4.2D, 1.9D, 6, false));
        input.kinds.add(new TrafficInput.Kind(2D, 0.8D, 3, true));
        input.kinds.add(new TrafficInput.Kind(8.5D, 2.4D, 1, false));

        return input;
    }

    /** Whether two cars are in the same place, as turned boxes. */
    private static boolean overlap(TrafficCar a, TrafficInput.Kind ka, TrafficCar b, TrafficInput.Kind kb, double margin)
    {
        double[][] axes = new double[4][];

        for (int i = 0; i < 2; i++)
        {
            double yaw = Math.toRadians((i == 0 ? a : b).yaw);

            axes[i * 2] = new double[] {-Math.sin(yaw), Math.cos(yaw)};
            axes[i * 2 + 1] = new double[] {Math.cos(yaw), Math.sin(yaw)};
        }

        for (double[] axis : axes)
        {
            double distance = Math.abs((a.x - b.x) * axis[0] + (a.z - b.z) * axis[1]);
            double reach = 0D;

            for (int i = 0; i < 2; i++)
            {
                TrafficInput.Kind kind = i == 0 ? ka : kb;

                reach += Math.abs(axes[i * 2][0] * axis[0] + axes[i * 2][1] * axis[1]) * (kind.length() / 2D - margin);
                reach += Math.abs(axes[i * 2 + 1][0] * axis[0] + axes[i * 2 + 1][1] * axis[1]) * (kind.width() / 2D - margin);
            }

            if (distance > reach) return false;
        }

        return true;
    }

    private static void scenario(String name, IntFunction<TrafficInput> inputs, int ticks, boolean flows)
    {
        TrafficSimulation traffic = new TrafficSimulation();
        Timeline timeline = new Timeline(List.of(traffic));
        double[][] seen = new double[ticks + 1][];
        int crashes = 0;
        int longest = 0;
        double way = 0D;
        double jump = 0D;
        int present = 0;

        for (int tick = 0; tick <= ticks; tick++)
        {
            timeline.seek(tick, inputs, Ground.FLAT);

            TrafficInput input = inputs.apply(tick);
            List<TrafficCar> cars = traffic.cars;
            double[] state = new double[cars.size() * 4];

            for (int i = 0; i < cars.size(); i++)
            {
                TrafficCar car = cars.get(i);

                state[i * 4] = car.x;
                state[i * 4 + 1] = car.z;
                state[i * 4 + 2] = car.yaw;
                state[i * 4 + 3] = car.fade;
                check(Double.isFinite(car.x) && Double.isFinite(car.z) && Float.isFinite(car.yaw) && Float.isFinite(car.pitch) && Float.isFinite(car.roll), name + ": broken car at " + tick);

                if (car.hiddenUntil != 0) continue;

                present += 1;
                way += car.speed;
                longest = Math.max(longest, car.waiting);

                double moved = Math.hypot(car.x - car.prevX, car.z - car.prevZ);

                jump = Math.max(jump, moved);

                for (int j = 0; j < i; j++)
                {
                    TrafficCar other = cars.get(j);

                    if (other.hiddenUntil == 0 && overlap(car, input.kinds.get(car.kind), other, input.kinds.get(other.kind), 0.12D)) crashes += 1;
                }
            }

            seen[tick] = state;
        }

        for (int tick : new int[] {ticks / 2, 3, ticks - 7, ticks / 3, 0, ticks})
        {
            timeline.seek(tick, inputs, Ground.FLAT);

            for (int i = 0; i < traffic.cars.size(); i++)
            {
                TrafficCar car = traffic.cars.get(i);

                check(seen[tick][i * 4] == car.x && seen[tick][i * 4 + 1] == car.z && seen[tick][i * 4 + 2] == car.yaw && seen[tick][i * 4 + 3] == car.fade, name + ": scrubbing to " + tick + " is different");
            }
        }

        System.out.printf("traffic, %s: %.1f cars, %.1f blocks/s, %d ticks of crashes, longest wait %d, furthest step %.2f%n", name, present / (double) (ticks + 1), way / Math.max(1, present) * 20D, crashes, longest, jump);
        check(crashes == 0, name + ": cars drive through each other");
        check(!flows || longest < 1200, name + ": stuck for good");
        check(jump < 2.2D, name + ": a car jumps");
    }

    private static TrafficInput road(int count, int ends)
    {
        TrafficInput input = input(count);

        input.paths.add(new CrowdPath(points(-40, 0, -10, 4, 15, -6, 40, 0), ends == 1, true));

        return input;
    }

    private static TrafficInput cross(int count)
    {
        TrafficInput input = input(count);

        input.paths.add(new CrowdPath(points(-45, 0, 45, 0), false, true));
        input.paths.add(new CrowdPath(points(0, -45, 0, 45), false, true));

        return input;
    }

    static int run()
    {
        scenario("road", (t) -> road(10, 0), 2400, true);
        scenario("jam", (t) -> road(60, 0), 2400, true);
        scenario("ring", (t) ->
        {
            TrafficInput input = input(14);

            input.paths.add(new CrowdPath(points(-20, -15, 20, -15, 20, 15, -20, 15), true, true));

            return input;
        }, 2400, true);
        scenario("crossing", (t) -> cross(12), 4800, true);
        scenario("busy crossing", (t) -> cross(40), 4800, true);
        scenario("two lanes", (t) ->
        {
            TrafficInput input = cross(30);

            input.lanes = 2;
            input.keepLeft = true;

            return input;
        }, 4800, true);
        scenario("one way", (t) ->
        {
            TrafficInput input = road(16, 0);

            input.oneWay = true;
            input.lanes = 3;

            return input;
        }, 2400, true);
        scenario("three routes", (t) ->
        {
            TrafficInput input = cross(24);

            input.paths.add(new CrowdPath(points(-40, 25, 40, 25), false, true));

            return input;
        }, 4800, true);
        scenario("stop and go", (t) ->
        {
            TrafficInput input = road(20, 0);

            input.stop = t > 300 && t < 700;

            return input;
        }, 1500, true);
        scenario("fewer and more", (t) -> road(t < 300 ? 5 : t < 600 ? 25 : 8, 0), 1000, true);
        scenario("nothing", (t) -> input(5), 100, false);

        people();

        return checks;
    }

    /** People wander over the road while cars drive on it. */
    private static void people()
    {
        int[] hits = new int[2];
        double[] speeds = new double[2];

        for (int mode = 0; mode < 2; mode++)
        {
            boolean minds = mode == 1;
            TrafficSimulation traffic = new TrafficSimulation();
            List<CrowdAct> crowd = CrowdAct.create(1);
            Timeline together = new Timeline(List.of(crowd.get(0), traffic));
            Timeline first = new Timeline(crowd);
            Timeline second = new Timeline(List.of(traffic));
            IntFunction<CrowdInput> walk = (t) ->
            {
                CrowdInput input = new CrowdInput();

                input.count = 30;
                input.behavior = CrowdInput.WANDER;
                input.radius = 14D;
                input.seed = 3;

                return input;
            };
            IntFunction<TrafficInput> drive = (t) -> road(8, 0);
            int samples = 0;

            for (int tick = 0; tick <= 3000; tick++)
            {
                if (minds) together.seek(tick, List.of(new Timeline.Member(walk, Ground.FLAT), new Timeline.Member(drive, Ground.FLAT)));
                else
                {
                    first.seek(tick, walk, Ground.FLAT);
                    second.seek(tick, drive, Ground.FLAT);
                }

                TrafficInput input = drive.apply(tick);

                for (TrafficCar car : traffic.cars)
                {
                    if (car.hiddenUntil != 0) continue;

                    double yaw = Math.toRadians(car.yaw);

                    samples += 1;
                    speeds[mode] += car.speed * 20D;

                    for (CrowdAgent agent : crowd.get(0).getAgents())
                    {
                        double dx = agent.x - car.x;
                        double dz = agent.z - car.z;
                        double along = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
                        double side = dx * Math.cos(yaw) + dz * Math.sin(yaw);

                        if (Math.abs(along) < input.kinds.get(car.kind).length() / 2D && Math.abs(side) < input.kinds.get(car.kind).width() / 2D) hits[mode] += 1;
                    }
                }
            }

            speeds[mode] /= samples;
        }

        System.out.printf("people on the road: %d ticks under a car when nobody minds, %d when they do (cars at %.1f and %.1f blocks/s)%n", hits[0], hits[1], speeds[0], speeds[1]);
        check(hits[1] * 10 < hits[0], "cars drive over people");
        check(speeds[1] > 0.8D, "people bring the traffic to a halt");
    }
}
