package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Checks what came with 0.4: stars, ways around houses, lights, stops, accidents, rain, night and chases. */
public class StageTest
{
    private static int checks;

    private static void check(boolean condition, String message)
    {
        checks += 1;

        if (!condition) throw new AssertionError(message);
    }

    /** A flat world with walls and roofs in it. */
    private record Houses(List<int[]> walls, List<int[]> roofs) implements Ground
    {
        private static boolean in(List<int[]> boxes, double x, double z)
        {
            for (int[] box : boxes)
            {
                if (x >= box[0] && x < box[2] && z >= box[1] && z < box[3]) return true;
            }

            return false;
        }

        @Override
        public double step(double x, double y, double z)
        {
            return in(this.walls, x, z) ? Double.NaN : 0D;
        }

        @Override
        public double find(double x, double y, double z)
        {
            return in(this.walls, x, z) ? Double.NaN : 0D;
        }

        @Override
        public boolean isCovered(double x, double y, double z)
        {
            return in(this.roofs, x, z);
        }
    }

    private static CrowdPath path(double... values)
    {
        return new CrowdPath(TrafficTest.points(values), false, false);
    }

    static int run()
    {
        around();
        stars();
        rain();
        night();
        lights();
        stripes();
        stops();
        accidents();
        chases();
        brawlWithStar();

        return checks;
    }

    /* Ways around houses */

    private static void around()
    {
        /* A house across the street, with a dead end in front of it */
        List<int[]> walls = List.of(new int[] {18, -9, 24, 7}, new int[] {12, -9, 18, -8}, new int[] {12, 6, 18, 7});
        int[] passed = new int[2];

        for (int mode = 0; mode < 2; mode++)
        {
            Ground ground = mode == 0 ? Ground.FLAT : new Houses(walls, List.of());
            CrowdTimeline timeline = new CrowdTimeline();
            IntFunction<CrowdInput> inputs = (t) ->
            {
                CrowdInput input = new CrowdInput();

                input.count = 24;
                input.seed = 5;
                input.talkChance = 0D;
                input.stopChance = 0D;
                input.pathEnds = CrowdInput.END_FADE;
                input.paths.add(path(0, 0, 45, 0));

                return input;
            };
            boolean[] before = new boolean[24];

            for (int tick = 0; tick < 2400; tick++)
            {
                timeline.seek(tick, inputs, ground);

                for (CrowdAgent agent : timeline.getAgents())
                {
                    if (agent.hiddenUntil != 0) continue;

                    check(Double.isFinite(agent.x) && !Double.isNaN(ground.step(agent.x, 0D, agent.z)), "inside of a wall");

                    boolean now = agent.x > 21D;

                    if (now != before[agent.index] && Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ) < 0.5D) passed[mode] += 1;

                    before[agent.index] = now;
                }
            }
        }

        System.out.printf("around a house: %d go past, %d without one%n", passed[1], passed[0]);
        check(passed[1] > passed[0] / 3, "nobody finds the way around the house");
    }

    /* Stars */

    private static CrowdInput square(int count)
    {
        CrowdInput input = new CrowdInput();

        input.count = count;
        input.behavior = CrowdInput.WANDER;
        input.radius = 9D;
        input.seed = 3;

        return input;
    }

    /** Someone who walks back and forth through all of them. */
    private static Star star(int tick)
    {
        double angle = tick * 0.011D;
        double x = Math.sin(angle) * 9D;

        return new Star(x, 0D, Math.sin(angle * 2.3D) * 2D, x - Math.sin(angle - 0.011D) * 9D, 0D);
    }

    private static void stars()
    {
        int[] inside = new int[4];
        double[] near = new double[4];
        int[] looking = new int[4];
        int[] seen = new int[4];

        /* 0: not noticed, 1: noticed, 2: surrounded, 3: fled from */
        for (int mode = 0; mode < 4; mode++)
        {
            int m = mode;
            CrowdTimeline timeline = new CrowdTimeline();
            IntFunction<CrowdInput> inputs = (t) ->
            {
                CrowdInput input = square(30);

                if (m > 0) input.stars.add(star(t));

                input.starFollow = m == 2;
                input.starFlee = m == 3;

                return input;
            };
            String at700 = null;

            for (int tick = 0; tick <= 1500; tick++)
            {
                timeline.seek(tick, inputs, Ground.FLAT);

                Star star = star(tick);

                for (CrowdAgent agent : timeline.getAgents())
                {
                    double distance = Math.hypot(agent.x - star.x(), agent.z - star.z());

                    if (distance < 0.45D) inside[mode] += 1;
                    if (tick > 200) near[mode] += distance / 1300D / 30D;

                    if (distance < 6D && !agent.mode.moving)
                    {
                        double yaw = Math.toDegrees(Math.atan2(-(star.x() - agent.x), star.z() - agent.z));

                        seen[mode] += 1;
                        if (Math.abs(Math.IEEEremainder(yaw - agent.headYaw, 360D)) < 25D) looking[mode] += 1;
                    }
                }

                if (tick == 700) at700 = describe(timeline.getAgents());
            }

            timeline.seek(700, inputs, Ground.FLAT);
            check(at700.equals(describe(timeline.getAgents())), "a star makes scrubbing different");
        }

        System.out.printf("star: walked through %d times, then %d, %d, %d; %.1f blocks away, then %.1f, %.1f, %.1f; looked at %d%%, then %d%%, %d%%%n", inside[0], inside[1], inside[2], inside[3], near[0], near[1], near[2], near[3], looking[0] * 100 / Math.max(1, seen[0]), looking[1] * 100 / Math.max(1, seen[1]), looking[2] * 100 / Math.max(1, seen[2]));
        check(inside[1] * 8 < inside[0] && inside[2] < 60 && inside[3] < 30, "the star walks through people");
        check(near[2] < near[1] * 0.75D && near[3] > near[1] * 1.2D, "nobody comes, or nobody runs");
        check(looking[1] * 5 > seen[1] * 2 && looking[2] * 10 > seen[2] * 9, "nobody looks at the star");
    }

    private static String describe(List<? extends CrowdAgent> agents)
    {
        StringBuilder builder = new StringBuilder();

        for (CrowdAgent a : agents) builder.append(a.x).append(' ').append(a.z).append(' ').append(a.yaw).append(' ').append(a.headYaw).append(' ').append(a.fade).append(' ').append(a.cover).append(' ').append(a.mode).append('\n');

        return builder.toString();
    }

    /* Weather and time */

    private static void rain()
    {
        Houses ground = new Houses(List.of(), List.of(new int[] {-10, -10, 10, -6}));
        CrowdTimeline timeline = new CrowdTimeline();
        IntFunction<CrowdInput> inputs = (t) ->
        {
            CrowdInput input = square(30);

            input.rain = t > 300 && t < 1200;

            return input;
        };
        int[] dry = new int[3];
        int up = 0;

        for (int tick : new int[] {290, 1100, 1900})
        {
            timeline.seek(tick, inputs, ground);

            for (CrowdAgent agent : timeline.getAgents())
            {
                if (ground.isCovered(agent.x, 0D, agent.z)) dry[tick == 290 ? 0 : tick == 1100 ? 1 : 2] += 1;
                if (tick == 1100 && agent.cover > 0.9F) up += 1;

                check(tick == 1100 || agent.cover == 0F, "an umbrella without rain");
            }
        }

        System.out.printf("rain: %d of 30 below the roof, then %d and %d umbrellas, %d after it%n", dry[0], dry[1], up, dry[2]);
        check(dry[1] > dry[0] + 3 && up > 8 && dry[2] < dry[1], "nobody minds the rain");
    }

    private static void night()
    {
        CrowdTimeline timeline = new CrowdTimeline();
        IntFunction<CrowdInput> inputs = (t) ->
        {
            CrowdInput input = square(50);

            input.night = t > 400 && t < 1200;

            return input;
        };
        int[] there = new int[3];
        int i = 0;

        for (int tick : new int[] {390, 1100, 2000})
        {
            timeline.seek(tick, inputs, Ground.FLAT);

            for (CrowdAgent agent : timeline.getAgents()) if (agent.hiddenUntil == 0) there[i] += 1;

            i += 1;
        }

        System.out.printf("night: %d people, then %d, then %d%n", there[0], there[1], there[2]);
        check(there[0] == 50 && there[1] > 8 && there[1] < 32 && there[2] == 50, "the night makes no difference");

        TrafficSimulation traffic = new TrafficSimulation();
        Timeline road = new Timeline(List.of(traffic));

        road.seek(600, (t) ->
        {
            TrafficInput input = TrafficTest.input(20);

            input.paths.add(path(-60, 0, 60, 0));
            input.night = true;

            return input;
        }, Ground.FLAT);

        int cars = (int) traffic.cars.stream().filter((car) -> car.hiddenUntil == 0).count();

        check(cars > 2 && cars < 16, "as many cars as by day: " + cars);
    }

    /* Roads */

    private static TrafficInput cross(int count)
    {
        TrafficInput input = TrafficTest.input(count);

        input.paths.add(path(-60, 0, 60, 0));
        input.paths.add(path(0, -60, 0, 60));
        input.lights = true;

        return input;
    }

    /** Whether two cars that aren't wrecks are in the same place. */
    private static int countCrashes(List<TrafficCar> cars, TrafficInput input)
    {
        int crashes = 0;

        for (int i = 0; i < cars.size(); i++)
        {
            for (int j = 0; j < i; j++)
            {
                TrafficCar a = cars.get(i);
                TrafficCar b = cars.get(j);

                if (a.hiddenUntil != 0 || b.hiddenUntil != 0 || a.isWreck() && b.isWreck()) continue;

                TrafficInput.Kind ka = input.kinds.get(a.kind);
                TrafficInput.Kind kb = input.kinds.get(b.kind);

                if (Driving.touch(a, ka.length(), ka.width(), b, kb.length(), kb.width(), 0.12D)) crashes += 1;
            }
        }

        return crashes;
    }

    private static void lights()
    {
        for (int count : new int[] {14, 40})
        {
            TrafficSimulation traffic = new TrafficSimulation();
            Timeline timeline = new Timeline(List.of(traffic));
            int crashes = 0;
            int ran = 0;
            int longest = 0;
            double way = 0D;
            int present = 0;

            for (int tick = 0; tick <= 6000; tick++)
            {
                TrafficInput input = cross(count);

                timeline.seek(tick, (t) -> cross(count), Ground.FLAT);
                crashes += countCrashes(traffic.cars, input);

                for (TrafficCar car : traffic.cars)
                {
                    if (car.hiddenUntil != 0) continue;

                    present += 1;
                    way += car.speed;
                    longest = Math.max(longest, car.waiting);

                    for (TrafficSimulation.Zebra zebra : traffic.zebras)
                    {
                        if (zebra.route() != car.route || zebra.entry() != car.direction || traffic.getLight(zebra, tick) != Lights.RED) continue;

                        double front = (zebra.at() - car.distance) * car.direction - input.kinds.get(car.kind).length() / 2D;

                        if (front < TrafficSimulation.STRIPES && front + car.speed >= TrafficSimulation.STRIPES) ran += 1;
                    }
                }
            }

            System.out.printf("lights with %d cars: %.1f blocks/s, %d ran a red light, %d crashes, longest wait %d%n", count, way / present * 20D, ran, crashes, longest);
            check(crashes == 0 && ran == 0, "nobody cares about the lights");
            check(longest < 1500 && way / present * 20D > 1.2D, "the lights stop everything");
        }

        for (int tick = 0; tick < 2000; tick++)
        {
            check(Lights.get(tick, 160, true) == Lights.RED || Lights.get(tick, 160, false) == Lights.RED, "green for everyone");
            check(!Lights.mayWalk(tick, 160, true) || Lights.get(tick, 160, true) == Lights.RED, "people walk while it's green");
        }
    }

    private static CrowdInput crossers(int count)
    {
        CrowdInput input = new CrowdInput();

        input.count = count;
        input.seed = 9;
        input.mingle = CrowdInput.MINGLE_DODGE;
        input.pathWidth = 2D;
        input.talkChance = 0D;
        input.pathEnds = CrowdInput.END_FADE;
        input.paths.add(path(0, -16, 0, 16));

        return input;
    }

    /** People on the stripes, with a light and without one. */
    private static void stripes()
    {
        for (boolean lit : new boolean[] {true, false})
        {
            TrafficSimulation traffic = new TrafficSimulation();
            List<CrowdAct> crowd = CrowdAct.create(1);
            Timeline timeline = new Timeline(List.of(crowd.get(0), traffic));
            IntFunction<TrafficInput> road = (t) ->
            {
                TrafficInput input = TrafficTest.input(9);

                input.paths.add(path(-60, 0, 60, 0));
                input.spots.add(new TrafficInput.Spot(TrafficInput.CROSSWALK, 0, 60D, 0D, 0D, 0D, 0D, true, lit, 0, 0));

                return input;
            };
            int hits = 0;
            int crossed = 0;
            int waited = 0;
            double way = 0D;
            int present = 0;
            boolean[] side = new boolean[16];

            for (int tick = 0; tick <= 5000; tick++)
            {
                timeline.seek(tick, List.of(new Timeline.Member((t) -> crossers(16), Ground.FLAT), new Timeline.Member(road, Ground.FLAT)));

                TrafficInput input = road.apply(tick);

                for (CrowdAgent agent : crowd.get(0).getAgents())
                {
                    if (agent.hiddenUntil != 0) continue;
                    if (Math.abs(agent.z) > 3D && Math.abs(agent.z) < 5D && agent.mode == CrowdMode.IDLE) waited += 1;

                    boolean now = agent.z > 0D;

                    if (now != side[agent.index] && Math.abs(agent.z) < 1D) crossed += 1;

                    side[agent.index] = now;

                    for (TrafficCar car : traffic.cars)
                    {
                        if (car.hiddenUntil == 0 && car.speed > 0.02D && Math.abs(agent.x - car.x) < input.kinds.get(car.kind).length() / 2D && Math.abs(agent.z - car.z) < input.kinds.get(car.kind).width() / 2D) hits += 1;
                    }
                }

                for (TrafficCar car : traffic.cars)
                {
                    if (car.hiddenUntil != 0) continue;

                    present += 1;
                    way += car.speed;
                }
            }

            System.out.printf("stripes %s light: %d crossed, %d ticks of waiting, %d ticks below a moving car, cars at %.1f blocks/s%n", lit ? "with a" : "without a", crossed, waited, hits, way / present * 20D);
            check(crossed > 40 && hits <= 3 && waited > 200, "the stripes are of no use");
            check(way / present * 20D > 1.5D, "the stripes stop all the cars");
        }
    }

    private static void stops()
    {
        TrafficSimulation traffic = new TrafficSimulation();
        Timeline timeline = new Timeline(List.of(traffic));
        IntFunction<TrafficInput> road = (t) ->
        {
            TrafficInput input = new TrafficInput();

            input.count = 8;
            input.seed = 2;
            input.kinds.add(new TrafficInput.Kind(4.2D, 1.9D, 3, false));
            input.kinds.add(new TrafficInput.Kind(8.7D, 2.5D, 2, false, TrafficInput.PASSENGERS));
            input.paths.add(path(-60, 0, 60, 0));
            input.spots.add(new TrafficInput.Spot(TrafficInput.STOP, 0, 60D, 4D, 0D, 0D, 4D, true, true, 5, 80));

            return input;
        };
        int served = 0;
        int crashes = 0;
        int most = 0;
        int longest = 0;
        String at = null;

        for (int tick = 0; tick <= 5000; tick++)
        {
            timeline.seek(tick, road, Ground.FLAT);
            crashes += countCrashes(traffic.cars, road.apply(tick));

            int walking = 0;

            for (TrafficCar car : traffic.cars)
            {
                if (car.hiddenUntil == 0 && car.dwellUntil != 0 && car.dwellFrom == tick) served += 1;
                if (car.hiddenUntil == 0 && car.dwellUntil != 0) check(Math.abs(car.x) < 1.6D, "it stops somewhere else: " + car.x);
                if (car.hiddenUntil == 0) longest = Math.max(longest, car.waiting);
            }

            for (CrowdAgent agent : traffic.stops.people)
            {
                if (agent.hiddenUntil != 0) continue;
                if (agent.mode.moving) walking += 1;

                check(Double.isFinite(agent.x) && Math.abs(agent.x) < 22D && Math.abs(agent.z) < 9D, "a passenger gets lost");
                check(Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ) < 0.25D, "a passenger jumps");
            }

            most = Math.max(most, walking);

            if (tick == 3000) at = describe(traffic.stops.people);
        }

        timeline.seek(3000, road, Ground.FLAT);
        check(at.equals(describe(traffic.stops.people)), "scrubbing changes the passengers");
        System.out.printf("stops: %d times somebody stopped, up to %d getting on and off, longest wait %d, %d crashes%n", served, most, longest, crashes);
        check(served > 10 && most > 3 && crashes == 0 && longest < 900, "nobody gets on or off");
    }

    private static void accidents()
    {
        int wrecks = 0;

        for (int seed = 0; seed < 12; seed++)
        {
            int s = seed;
            TrafficSimulation traffic = new TrafficSimulation();
            Timeline timeline = new Timeline(List.of(traffic));
            IntFunction<TrafficInput> road = (t) ->
            {
                TrafficInput input = TrafficTest.input(14);

                input.seed = s;
                input.paths.add(path(-60, 0, 60, 0));
                input.spots.add(new TrafficInput.Spot(TrafficInput.CRASH, 0, 60D, 1.5D, 0D, 0D, 1.5D, t > 200 && t < 900, false, 0, 0));

                return input;
            };
            int crashes = 0;
            int most = 0;
            String at = null;

            for (int tick = 0; tick <= 1600; tick++)
            {
                timeline.seek(tick, road, Ground.FLAT);

                int now = 0;

                for (TrafficCar car : traffic.cars)
                {
                    if (car.hiddenUntil == 0 && car.isWreck()) now += 1;

                    check(Double.isFinite(car.x) && Math.abs(car.z) < 7D && Math.hypot(car.x - car.prevX, car.z - car.prevZ) < 2D, "a wreck flies off");
                }

                most = Math.max(most, now);

                if (now == 0 || tick > 500 && tick < 880) crashes += countCrashes(traffic.cars, road.apply(tick));

                check(tick != 1500 || now == 0, "the wrecks are still there");

                if (tick == 420) at = traffic.cars.toString().length() + describeCars(traffic.cars);
            }

            timeline.seek(420, road, Ground.FLAT);
            check(at.equals(traffic.cars.toString().length() + describeCars(traffic.cars)) || at.endsWith(describeCars(traffic.cars)), "scrubbing changes the accident");
            check(most >= 1, "no accident with seed " + seed);
            check(crashes <= 2, "others drive into it: " + crashes);
            wrecks += most;
        }

        System.out.printf("accidents: %.1f wrecks each%n", wrecks / 12D);
        check(wrecks >= 18, "hardly anyone runs into them");
    }

    private static String describeCars(List<TrafficCar> cars)
    {
        StringBuilder builder = new StringBuilder();

        for (TrafficCar car : cars) builder.append(car.x).append(' ').append(car.z).append(' ').append(car.yaw).append(' ').append(car.fade).append(' ').append(car.speed).append('\n');

        return builder.toString();
    }

    /* Chases */

    private static void chases()
    {
        CrowdPath route = new CrowdPath(TrafficTest.points(-60, 0, -20, 3, 20, -3, 60, 0), false, true);
        CrowdPath ring = new CrowdPath(TrafficTest.points(-20, -20, 20, -20, 20, 20, -20, 20), true, true);

        for (int mode = 0; mode < 5; mode++)
        {
            int m = mode;
            ChaseSimulation chase = new ChaseSimulation();
            Timeline timeline = new Timeline(List.of(chase));
            IntFunction<ChaseInput> inputs = (t) ->
            {
                ChaseInput input = new ChaseInput();

                input.path = m == 2 ? ring : route;
                input.ending = m == 1 || m == 3 ? ChaseInput.CAUGHT : ChaseInput.ESCAPE;
                input.running = t > 40;
                input.drives = m == 3;
                input.speed = m == 3 ? 10D : 5D;
                input.cops = m == 3 ? 0 : 5;

                if (m == 4)
                {
                    /* A replay that runs, and then stands still */
                    input.trail = Math.min(70D, 8D + t * 0.22D);
                    double[] at = new double[5];

                    route.sample(input.trail, at);
                    input.stars.add(new Star(at[0], 0D, at[2], 0D, 0D));
                    input.caught = t > 420;
                }

                return input;
            };
            double jump = 0D;
            double nearest = Double.MAX_VALUE;
            int touching = 0;
            int there = 0;
            int hands = 0;
            String at = null;

            for (int tick = 0; tick <= 1200; tick++)
            {
                timeline.seek(tick, inputs, Ground.FLAT);

                List<CrowdAgent> all = new ArrayList<>(chase.runners);

                all.addAll(chase.cops);

                for (CrowdAgent agent : all)
                {
                    check(Double.isFinite(agent.x) && Double.isFinite(agent.yaw) && Double.isFinite(agent.fade), "broken in chase " + mode);

                    if (agent.hiddenUntil != 0 || agent.fade <= 0F) continue;

                    there += 1;
                    jump = Math.max(jump, Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ));
                }

                for (int i = 0; i < chase.cars.size(); i++)
                {
                    TrafficCar car = chase.cars.get(i);

                    if (car.fade > 0F) jump = Math.max(jump, Math.hypot(car.x - car.prevX, car.z - car.prevZ));

                    for (int j = 0; j < i; j++) if (car.fade > 0F && Driving.touch(car, 4.25D, 1.95D, chase.cars.get(j), 4.25D, 1.95D, 0.05D)) touching += 1;

                    if (chase.getaway != null && Driving.touch(car, 4.25D, 1.95D, chase.getaway, 4.25D, 1.95D, 0.05D)) touching += 1;
                }

                if (!chase.runners.isEmpty())
                {
                    for (CrowdAgent agent : chase.cops) if (agent.hiddenUntil == 0) nearest = Math.min(nearest, Math.hypot(agent.x - chase.runners.get(0).x, agent.z - chase.runners.get(0).z));
                }

                if (tick == 700) at = describe(all) + describeCars(chase.cars);
            }

            int around = 0;

            for (CrowdAgent agent : chase.cops) if (agent.hiddenUntil == 0 && agent.mode == CrowdMode.AIM) around += 1;
            for (CrowdAgent agent : chase.runners) if (agent.mode == CrowdMode.SURRENDER) hands += 1;

            timeline.seek(700, inputs, Ground.FLAT);

            List<CrowdAgent> all = new ArrayList<>(chase.runners);

            all.addAll(chase.cops);
            check(at.equals(describe(all) + describeCars(chase.cars)), "scrubbing changes chase " + mode);
            System.out.printf("chase %d: furthest step %.2f, closest %.1f, %d ticks of cars in each other, %d around at the end, %d with their hands up%n", mode, jump, nearest, touching, around, hands);
            check(jump < 1D, "someone jumps in chase " + mode);
            check(touching == 0, "the cars of chase " + mode + " run into each other");

            if (mode == 1) check(hands == 1 && around >= 7, "nobody gets arrested");
            if (mode == 3) check(around == 4, "nobody gets out of the cars");
            if (mode == 4) check(around >= 7, "the replay isn't surrounded");
            if (mode == 0 || mode == 2) check(hands == 0 && nearest > 2.5D, "caught by accident");
        }

        /* Everybody makes way for it */
        TrafficSimulation traffic = new TrafficSimulation();
        ChaseSimulation chase = new ChaseSimulation();
        Timeline timeline = new Timeline(List.of(traffic, chase));
        int close = 0;
        int blocked = 0;

        for (int tick = 0; tick <= 900; tick++)
        {
            timeline.seek(tick, List.of(new Timeline.Member((t) ->
            {
                TrafficInput input = TrafficTest.input(9);

                input.paths.add(path(-90, 0, 90, 0));

                return input;
            }, Ground.FLAT), new Timeline.Member((t) ->
            {
                ChaseInput input = new ChaseInput();

                input.path = path(-90, 0, 90, 0);
                input.drives = true;
                input.speed = 13D;
                input.cops = 0;

                return input;
            }, Ground.FLAT)));

            for (TrafficCar car : traffic.cars)
            {
                if (car.hiddenUntil != 0 || car.fade < 1F) continue;

                for (TrafficCar other : chase.cars)
                {
                    if (other.fade < 1F) continue;
                    if (Math.hypot(car.x - other.x, car.z - other.z) < 8D) close += 1;
                    if (Driving.touch(car, TrafficTest.input(1).kinds.get(car.kind).length(), TrafficTest.input(1).kinds.get(car.kind).width(), other, 4.25D, 1.95D, 0.15D)) blocked += 1;
                }
            }
        }

        System.out.printf("siren: %d ticks next to other cars, %d of them in the way%n", close, blocked);
        check(close > 20 && blocked * 12 < close, "nobody makes way for the police");
    }

    private static void brawlWithStar()
    {
        FightSimulation fight = new FightSimulation();
        Timeline timeline = new Timeline(List.of(fight));
        int blows = 0;
        int inside = 0;
        int around = 0;

        for (int tick = 0; tick <= 900; tick++)
        {
            timeline.seek(tick, (t) ->
            {
                FightInput input = new FightInput();

                input.style = FightInput.BRAWL;
                input.outcome = FightInput.ENDLESS;
                input.against = 1;
                input.width = 5D;
                input.sides[0].count = 6;
                input.sides[0].x = -4D;
                input.sides[1].count = 0;
                input.sides[1].x = 4D;
                input.stars.add(new Star(Math.sin(t * 0.01D) * 5D, 0D, 0D, Math.cos(t * 0.01D) * 0.05D, 0D));

                return input;
            }, Ground.FLAT);

            double x = Math.sin(tick * 0.01D) * 5D;

            for (Fighter fighter : fight.sides.get(0))
            {
                double distance = Math.hypot(fighter.x - x, fighter.z);

                if (fighter.mode == CrowdMode.ATTACK && fighter.modeStart == tick) blows += 1;
                if (distance < 0.5D) inside += 1;
                if (tick == 900 && distance < 5D) around += 1;
            }
        }

        System.out.printf("six against the star: %d blows, %d around, %d ticks inside%n", blows, around, inside);
        check(blows > 20 && around == 6 && inside < 20, "nobody goes for the star");
    }
}
