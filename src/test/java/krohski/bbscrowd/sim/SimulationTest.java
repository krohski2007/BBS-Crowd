package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/** Checks how the crowd behaves without starting Minecraft. */
public class SimulationTest
{
    private static int checks;

    public static void main(String[] args)
    {
        path();
        sameCrowd();
        walking();
        restarting();
        bounds();
        avoiding();
        panicking();
        gathering();
        standing();
        walls();
        roofs();
        features();
        mingling();
        everything();
        changingCount();
        speed();

        checks += TrafficTest.run();
        checks += FightTest.run();
        checks += StageTest.run();
        ParkingTest.run();
        BrawlTest.run();
        DoorTest.run();
        TaleTest.run();
        System.out.println("All " + checks + " checks passed");
    }

    static void check(boolean condition, String message)
    {
        checks += 1;

        if (!condition) throw new AssertionError(message);
    }

    private static CrowdInput street()
    {
        CrowdInput input = new CrowdInput();

        input.count = 40;
        input.seed = 7;
        input.paths.add(new CrowdPath(List.of(new double[] {0, 64, 0}, new double[] {20, 64, 5}, new double[] {40, 64, 0}, new double[] {60, 64, 10}), false, true));

        return input;
    }

    private static CrowdInput square(double half)
    {
        CrowdInput input = new CrowdInput();

        input.count = 40;
        input.behavior = CrowdInput.WANDER;
        input.areas.add(new CrowdArea(CrowdArea.BOUNDS, 0, 64, 0, half, half, 1, 0, 0));

        return input;
    }

    private static String describe(CrowdTimeline timeline)
    {
        StringBuilder builder = new StringBuilder();

        for (CrowdAgent a : timeline.getAgents())
        {
            builder.append(a.x).append(' ').append(a.y).append(' ').append(a.z).append(' ').append(a.yaw).append(' ').append(a.headYaw).append(' ').append(a.mode).append('\n');
        }

        return builder.toString();
    }

    private static Map<CrowdMode, Integer> count(CrowdTimeline timeline)
    {
        Map<CrowdMode, Integer> map = new EnumMap<>(CrowdMode.class);

        for (CrowdMode mode : CrowdMode.values()) map.put(mode, 0);
        for (CrowdAgent agent : timeline.getAgents()) map.merge(agent.mode, 1, Integer::sum);

        return map;
    }

    private static void path()
    {
        CrowdPath path = new CrowdPath(List.of(new double[] {0, 0, 0}, new double[] {10, 2, 0}, new double[] {10, 2, 10}), false, false);
        double[] out = new double[5];

        check(Math.abs(path.getLength() - 20) < 1.0E-9, "length of a straight path");
        path.sample(15, out);
        check(Math.abs(out[0] - 10) < 1.0E-9 && Math.abs(out[2] - 5) < 1.0E-9 && Math.abs(out[4] - 1) < 1.0E-9, "position on a straight path");
        check(Math.abs(path.project(11, 5) - 15) < 1.0E-9, "projection onto a path");

        CrowdPath loop = new CrowdPath(List.of(new double[] {0, 0, 0}, new double[] {10, 0, 0}, new double[] {10, 0, 10}, new double[] {0, 0, 10}), true, true);

        loop.sample(loop.getLength() + 1, out);
        double x = out[0];
        loop.sample(1, out);
        check(Math.abs(out[0] - x) < 1.0E-9, "a loop goes on after its end");

        /* All points in the same spot, as they are for a moment when they get created */
        CrowdPath empty = new CrowdPath(List.of(new double[] {1, 0, 1}, new double[] {1, 0, 1}), false, true);
        empty.sample(3, out);
        check(!Double.isNaN(out[0]) && !Double.isNaN(empty.project(5, 5)), "a path without length");

        CrowdInput input = new CrowdInput();
        input.count = 5;
        input.paths.add(empty);
        CrowdTimeline timeline = new CrowdTimeline();
        timeline.seek(200, (t) -> input, Ground.FLAT);
        check(!describe(timeline).contains("NaN"), "walking on a path without length");
    }

    private static void sameCrowd()
    {
        CrowdInput calm = street();
        CrowdInput scared = street();
        scared.panic = true;
        IntFunction<CrowdInput> inputs = (t) -> t > 300 && t < 420 ? scared : calm;

        CrowdTimeline a = new CrowdTimeline();
        CrowdTimeline b = new CrowdTimeline();

        a.seek(777, inputs, Ground.FLAT);
        String expected = describe(a);

        for (int t = 0; t <= 1000; t++) b.seek(t, inputs, Ground.FLAT);
        b.seek(35, inputs, Ground.FLAT);
        b.seek(500, inputs, Ground.FLAT);
        b.seek(499, inputs, Ground.FLAT);
        b.seek(777, inputs, Ground.FLAT);
        check(expected.equals(describe(b)), "scrubbing and playing must give the same crowd");

        ModeLog x = a.getLog(0, 3);
        ModeLog y = b.getLog(0, 3);
        for (int i = 0; i <= x.find(777); i++) check(x.getTick(i) == y.getTick(i) && x.getMode(i) == y.getMode(i), "same history of modes");

        calm.seed = 8;
        a.reset();
        a.seek(777, inputs, Ground.FLAT);
        check(!expected.equals(describe(a)), "another seed gives another crowd");
    }

    private static void walking()
    {
        CrowdInput input = street();
        CrowdTimeline timeline = new CrowdTimeline();
        int talks = 0;
        int walks = 0;
        int overlaps = 0;
        int switches = 0;
        double off = 0;
        double fastest = 0;

        for (int t = 0; t <= 2400; t++)
        {
            timeline.seek(t, (i) -> input, Ground.FLAT);
            List<CrowdAgent> agents = timeline.getAgents();

            for (int i = 0; i < agents.size(); i++)
            {
                CrowdAgent agent = agents.get(i);
                double[] out = new double[5];
                CrowdPath path = input.paths.get(0);

                path.sample(path.project(agent.x, agent.z), out);
                off = Math.max(off, Math.hypot(agent.x - out[0], agent.z - out[2]));
                fastest = Math.max(fastest, Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ));

                if (agent.mode == CrowdMode.TALK) talks++;
                if (agent.mode == CrowdMode.WALK) walks++;

                for (int j = 0; j < i; j++) if (Math.hypot(agent.x - agents.get(j).x, agent.z - agents.get(j).z) < 0.3D) overlaps++;
            }
        }

        for (int i = 0; i < 40; i++) switches += timeline.getLog(0, i).getSize();

        int total = 2401 * 40;
        System.out.printf("street: walk %.0f%%, talk %.1f%%, overlaps %.2f%%, furthest from path %.1f, mode changes per npc %.1f in 2 min%n", 100D * walks / total, 100D * talks / total, 100D * overlaps / total, off, switches / 40D);
        check(walks > total * 0.4D, "most of a street walks");
        check(talks > total * 0.01D, "some of a street talks");
        check(overlaps < total * 0.02D, "NPCs keep apart, " + overlaps);
        check(off < 5D, "NPCs stay around the path, " + off);
        check(fastest < 0.2D, "nobody jumps, " + fastest);
    }

    private static void restarting()
    {
        CrowdInput input = street();
        input.pathEnds = CrowdInput.END_RESTART;
        input.direction = CrowdInput.FORWARD;
        CrowdTimeline timeline = new CrowdTimeline();
        int restarts = 0;

        for (int t = 0; t <= 2000; t++)
        {
            Map<Integer, Double> before = new java.util.HashMap<>();
            for (CrowdAgent a : timeline.getAgents()) before.put(a.index, a.x);
            timeline.seek(t, (i) -> input, Ground.FLAT);

            for (CrowdAgent a : timeline.getAgents())
            {
                if (before.containsKey(a.index) && before.get(a.index) - a.x > 40D) restarts++;
                check(Math.abs(a.x - a.prevX) < 1D, "a restart is not a slide across the scene");
            }
        }

        check(restarts > 10, "NPCs come back at the start of the path");
    }

    private static void bounds()
    {
        for (CrowdInput input : new CrowdInput[] {square(8), square(8), street()})
        {
            if (input.behavior == CrowdInput.WALK) input.areas.add(new CrowdArea(CrowdArea.BOUNDS, 20, 64, 3, 9, 5, Math.cos(0.3), Math.sin(0.3), 0));

            input.panic = input.count == 40 && input.areas.get(0).halfX == 8 && input.seed == 0;
            CrowdTimeline timeline = new CrowdTimeline();

            for (int t = 0; t <= 1500; t++)
            {
                timeline.seek(t, (i) -> input, Ground.FLAT);

                for (CrowdAgent a : timeline.getAgents()) check(input.areas.get(0).contains(a.x, a.z, 0.01D), "NPC left the bounds at " + t);
            }
        }
    }

    private static void avoiding()
    {
        CrowdInput input = square(12);
        CrowdArea fountain = new CrowdArea(CrowdArea.AVOID, 0, 64, 0, 3, 3, Math.cos(0.5), Math.sin(0.5), 0);
        input.areas.add(fountain);
        CrowdTimeline timeline = new CrowdTimeline();
        double travelled = 0;

        for (int t = 0; t <= 2000; t++)
        {
            timeline.seek(t, (i) -> input, Ground.FLAT);

            for (CrowdAgent a : timeline.getAgents())
            {
                check(!fountain.contains(a.x, a.z, 0.25D), "NPC inside of a forbidden area at " + t);
                travelled += Math.hypot(a.x - a.prevX, a.z - a.prevZ);
            }
        }

        check(travelled / 40D > 60D, "nobody gets stuck on a forbidden area, " + travelled / 40D);
    }

    private static void panicking()
    {
        CrowdInput calm = street();
        CrowdInput boom = street();
        boom.areas.add(new CrowdArea(CrowdArea.DANGER, 20, 64, 5, 1, 1, 1, 0, 10));
        CrowdTimeline timeline = new CrowdTimeline();
        IntFunction<CrowdInput> inputs = (t) -> t >= 200 && t < 300 ? boom : calm;

        timeline.seek(199, inputs, Ground.FLAT);
        long near = timeline.getAgents().stream().filter((a) -> Math.hypot(a.x - 20, a.z - 5) < 10).count();
        timeline.seek(290, inputs, Ground.FLAT);
        long after = timeline.getAgents().stream().filter((a) -> Math.hypot(a.x - 20, a.z - 5) < 9).count();
        System.out.println("danger: " + near + " near before, " + after + " after, modes " + count(timeline));
        check(near > 3 && after == 0, "NPCs run away from danger, " + near + " -> " + after);
        check(count(timeline).get(CrowdMode.PANIC) > 0, "they do it in panic");
        timeline.seek(1200, inputs, Ground.FLAT);
        check(count(timeline).get(CrowdMode.PANIC) == 0, "and calm down later");

        double[] out = new double[5];
        CrowdPath path = calm.paths.get(0);
        for (CrowdAgent a : timeline.getAgents())
        {
            path.sample(path.project(a.x, a.z), out);
            check(Math.hypot(a.x - out[0], a.z - out[2]) < 5D, "back on the path");
        }
    }

    private static void gathering()
    {
        CrowdInput input = square(20);
        input.gather = true;
        CrowdArea stage = new CrowdArea(CrowdArea.GATHER, 5, 64, 5, 6, 6, 1, 0, 0);
        input.areas.add(stage);
        CrowdTimeline timeline = new CrowdTimeline();
        timeline.seek(700, (i) -> input, Ground.FLAT);
        System.out.println("gather: " + count(timeline));
        check(count(timeline).get(CrowdMode.WATCH) >= 32, "everyone came to watch");
        for (CrowdAgent a : timeline.getAgents())
        {
            if (a.mode != CrowdMode.WATCH || a.modeTicks < 40) continue;

            double yaw = Math.toDegrees(Math.atan2(-(5 - a.x), 5 - a.z));
            double difference = Math.abs(((a.yaw - yaw) % 360 + 540) % 360 - 180);
            check(difference < 25D, "looking at the middle, " + difference);
        }
    }

    private static void standing()
    {
        CrowdInput input = new CrowdInput();
        input.count = 25;
        input.behavior = CrowdInput.STAND;
        input.radius = 6;
        CrowdTimeline timeline = new CrowdTimeline();
        timeline.seek(0, (i) -> input, Ground.FLAT);
        List<double[]> start = new ArrayList<>();
        for (CrowdAgent a : timeline.getAgents()) start.add(new double[] {a.x, a.z});
        timeline.seek(1500, (i) -> input, Ground.FLAT);
        for (CrowdAgent a : timeline.getAgents()) check(Math.hypot(a.x - start.get(a.index)[0], a.z - start.get(a.index)[1]) < 3D, "standing NPCs stay around");
    }

    private static void walls()
    {
        /* A wall along x = 0 with a step up behind z = 5 */
        Ground ground = new Ground()
        {
            @Override
            public double step(double x, double y, double z)
            {
                if (Math.abs(x) < 0.5D) return Double.NaN;

                double height = z > 5D ? 65D : 64D;

                return Math.abs(height - y) > 1.05D ? Double.NaN : height;
            }

            @Override
            public double find(double x, double y, double z)
            {
                return Math.abs(x) < 0.5D ? Double.NaN : z > 5D ? 65D : 64D;
            }
        };
        CrowdInput input = square(12);
        CrowdTimeline timeline = new CrowdTimeline();
        timeline.seek(0, (i) -> input, ground);
        List<Double> sides = new ArrayList<>();
        for (CrowdAgent a : timeline.getAgents()) sides.add(Math.signum(a.x));
        timeline.seek(1500, (i) -> input, ground);
        double moved = 0;
        for (CrowdAgent a : timeline.getAgents())
        {
            check(Math.signum(a.x) == sides.get(a.index), "nobody walks through a wall");
            check(a.y >= 64D && a.y <= 65D, "feet on the ground");
            moved += a.modeTicks;
        }
        check(moved >= 0, "");
    }

    private static void roofs()
    {
        /* Houses on both sides of a street, closer to each other than the route is wide */
        Ground ground = new Ground()
        {
            @Override
            public double step(double x, double y, double z)
            {
                double height = this.find(x, y, z);

                return Math.abs(height - y) > 1.05D ? Double.NaN : height;
            }

            @Override
            public double find(double x, double y, double z)
            {
                return Math.abs(z) > 2D ? 72D : 64D;
            }
        };

        for (int ends = 0; ends < 2; ends++)
        {
            CrowdInput input = street();
            CrowdTimeline timeline = new CrowdTimeline();

            input.paths.clear();
            input.paths.add(new CrowdPath(List.of(new double[] {0, 64, 0}, new double[] {60, 64, 0}), false, true));
            input.pathWidth = 12D;
            input.pathEnds = ends;

            for (int tick = 0; tick <= 1200; tick += 200)
            {
                timeline.seek(tick, (i) -> input, ground);

                for (CrowdAgent agent : timeline.getAgents())
                {
                    check(agent.y == 64D, "nobody on the roofs");
                }
            }
        }
    }

    private static List<CrowdAgent> run(CrowdInput input, int tick)
    {
        CrowdTimeline timeline = new CrowdTimeline();

        timeline.seek(tick, (i) -> input, Ground.FLAT);

        return timeline.getAgents();
    }

    private static void features()
    {
        /* Fading at the end: nobody turns around, everyone is replaced sooner or later, the street stays busy */
        CrowdInput input = street();
        CrowdTimeline timeline = new CrowdTimeline();
        int[] directions = new int[40];
        int[] generations = new int[40];
        int hidden = 0;
        int jumps = 0;

        input.pathEnds = CrowdInput.END_FADE;
        input.talkChance = 0D;

        for (int tick = 0; tick <= 2400; tick++)
        {
            timeline.seek(tick, (i) -> input, Ground.FLAT);

            for (CrowdAgent agent : timeline.getAgents())
            {
                int i = agent.index;

                check(tick == 0 || agent.born == tick || agent.hiddenUntil != 0 || directions[i] == agent.direction, "keeps its direction");

                if (Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ) > 1D && agent.fade > 0.1F) jumps += 1;
                if (agent.hiddenUntil != 0) hidden += 1;

                check(agent.fade >= 0F && agent.fade <= 1F && Math.abs(agent.fade - agent.prevFade) < 0.11F, "fades slowly " + agent.prevFade + " " + agent.fade);
                directions[i] = agent.direction;
                generations[i] = agent.generation;
            }
        }

        check(jumps == 0, "nobody is seen jumping");
        for (int generation : generations) check(generation > 0, "everyone is replaced");
        System.out.printf("fading: %.1f%% away at a time%n", hidden * 100D / (2401 * 40));
        check(hidden < 2401 * 40 * 0.1D, "the street stays busy");

        /* One way */
        CrowdInput oneWay = street();
        oneWay.direction = CrowdInput.BACKWARD;
        oneWay.pathEnds = CrowdInput.END_FADE;
        for (CrowdAgent agent : run(oneWay, 900)) check(agent.direction == -1, "one way");

        /* No talking */
        CrowdInput silent = street();
        silent.talkChance = 0D;
        CrowdTimeline quiet = new CrowdTimeline();
        for (int tick = 0; tick < 1500; tick += 3)
        {
            quiet.seek(tick, (i) -> silent, Ground.FLAT);
            for (CrowdAgent agent : quiet.getAgents()) check(agent.mode != CrowdMode.TALK && agent.group == 0, "nobody talks");
        }

        /* Being in a hurry */
        for (int contact = 0; contact < 2; contact++)
        {
            CrowdInput hurried = street();
            CrowdTimeline rush = new CrowdTimeline();
            int running = 0;
            int bumped = 0;
            int looking = 0;

            hurried.hurry = 0.25D;
            hurried.contact = contact;

            for (int tick = 0; tick < 1500; tick++)
            {
                rush.seek(tick, (i) -> hurried, Ground.FLAT);

                for (CrowdAgent agent : rush.getAgents())
                {
                    if (agent.mode == CrowdMode.RUN) running += 1;

                    if (tick < agent.bumpUntil)
                    {
                        bumped += 1;
                        if (agent.bumpUntil - tick < 20 && !agent.mode.moving) looking += 1;
                    }
                }
            }

            System.out.printf("hurry (contact %d): %.0f%% running, %d ticks standing after a bump%n", contact, running / 600D, bumped);
            check(running > 1500 * 40 * 0.12D && running < 1500 * 40 * 0.4D, "about a quarter runs");
            check(contact == CrowdInput.BUMP ? bumped > 100 && looking > 0 : bumped == 0, "bumps only when they are on");
        }

        /* Circles */
        CrowdInput circle = square(9);
        circle.areas.add(new CrowdArea(CrowdArea.AVOID, 1, 64, 1, 3, 3, 1, 0, 0, true));
        CrowdTimeline around = new CrowdTimeline();
        for (int tick = 0; tick < 2000; tick += 2)
        {
            around.seek(tick, (i) -> circle, Ground.FLAT);
            for (CrowdAgent agent : around.getAgents()) check(Math.hypot(agent.x - 1, agent.z - 1) > 3D, "stays out of the circle");
        }

        /* Going home */
        CrowdInput leaving = square(8);
        leaving.leaveChance = 1D;
        int gone = 0;
        for (CrowdAgent agent : run(leaving, 2400)) gone += agent.generation;
        System.out.println("going home: " + gone + " people in 2 minutes");
        check(gone > 40, "people leave");

        /* Gathering: room for everyone */
        CrowdInput gathering = square(14);
        gathering.gather = true;
        gathering.areas.add(new CrowdArea(CrowdArea.GATHER, 0, 64, 0, 4, 4, 1, 0, 0));
        List<CrowdAgent> gathered = run(gathering, 700);
        double[] closest = new double[gathered.size()];
        int watching = 0;
        for (CrowdAgent a : gathered)
        {
            closest[a.index] = 100D;
            if (a.mode == CrowdMode.WATCH) watching += 1;
            for (CrowdAgent b : gathered) if (a != b) closest[a.index] = Math.min(closest[a.index], Math.hypot(a.x - b.x, a.z - b.z));
        }
        java.util.Arrays.sort(closest);
        System.out.printf("gathering: %d of %d watching, closest neighbour %.2f to %.2f%n", watching, gathered.size(), closest[0], closest[closest.length - 1]);
        check(watching > 34 && closest[2] > 0.55D, "nobody stands in a heap");

        /* An audience looks at the point, but doesn't come closer */
        CrowdInput audience = new CrowdInput();
        audience.count = 30;
        audience.behavior = CrowdInput.STAND;
        audience.reactChance = 0.6D;
        audience.areas.add(new CrowdArea(CrowdArea.FOCUS, 0, 66, 20, 1, 1, 1, 0, 60));
        CrowdTimeline show = new CrowdTimeline();
        int turned = 0;
        int[] modes = new int[CrowdMode.values().length];
        double[] x = new double[30], z = new double[30];
        for (int tick = 0; tick < 1200; tick++)
        {
            show.seek(tick, (i) -> audience, Ground.FLAT);
            for (CrowdAgent agent : show.getAgents())
            {
                if (tick == 0) { x[agent.index] = agent.x; z[agent.index] = agent.z; }
                check(Math.hypot(agent.x - x[agent.index], agent.z - z[agent.index]) < 1.2D, "stays in place " + tick + " " + Math.hypot(agent.x - x[agent.index], agent.z - z[agent.index]) + " " + agent.mode + " " + agent.stuck + " home " + Math.hypot(agent.homeX - x[agent.index], agent.homeZ - z[agent.index]));
                modes[agent.mode.ordinal()] += 1;
                if (tick > 40 && agent.mode == CrowdMode.WATCH)
                {
                    double yaw = Math.toDegrees(Math.atan2(agent.x, 20 - agent.z));
                    if (Math.abs(yaw - agent.yaw) < 25D) turned += 1;
                }
            }
        }
        check(turned > modes[CrowdMode.WATCH.ordinal()] * 0.9D, "turned to it");
        System.out.printf("audience: %.1f%% walking, %.0f%% watching, %.0f%% whispering, %.0f%% reacting%n", modes[CrowdMode.WALK.ordinal()] / 360D, modes[CrowdMode.WATCH.ordinal()] / 360D, modes[CrowdMode.TALK.ordinal()] / 360D, modes[CrowdMode.REACT.ordinal()] / 360D);
        check(modes[CrowdMode.TALK.ordinal()] > 300 && modes[CrowdMode.REACT.ordinal()] > 100, "remarks");

        /* A line */
        CrowdInput line = street();
        line.behavior = CrowdInput.QUEUE;
        line.count = 15;
        List<CrowdAgent> waiting = run(line, 1190);
        boolean[] slots = new boolean[15];
        int served = 0;
        for (CrowdAgent agent : waiting) { slots[agent.slot] = true; served += agent.generation; }
        for (boolean slot : slots) check(slot, "every place is taken once");
        check(served >= 12, "the line moves: " + served);

        /* A parade */
        CrowdInput parade = street();
        parade.behavior = CrowdInput.PARADE;
        parade.count = 24;
        parade.paths.clear();
        parade.paths.add(new CrowdPath(List.of(new double[] {0, 64, 0}, new double[] {200, 64, 0}), false, true));
        for (CrowdAgent agent : run(parade, 400))
        {
            check(Math.abs(agent.x - 40D - (5 - agent.index / 4) * 1.4D) < 0.01D && Math.abs(agent.z - (agent.index % 4 - 1.5D) * 0.9D) < 0.01D, "in formation");
            check(agent.mode == CrowdMode.WALK, "marching");
        }

        /* A hallway */
        CrowdInput hall = street();
        hall.behavior = CrowdInput.HALL;
        hall.company = 0.6D;
        hall.pathEnds = CrowdInput.END_FADE;
        hall.direction = CrowdInput.BOTH_WAYS;
        CrowdTimeline hallway = new CrowdTimeline();
        java.util.Arrays.fill(modes, 0);
        int standing = 0;
        for (int tick = 0; tick < 1200; tick++)
        {
            hallway.seek(tick, (i) -> hall, Ground.FLAT);
            standing = 0;
            for (CrowdAgent agent : hallway.getAgents())
            {
                modes[agent.mode.ordinal()] += 1;
                if (!agent.mode.moving) standing += 1;
            }
        }
        System.out.printf("hallway: %d of 40 standing, %.0f%% talking, %.0f%% talking on the way%n", standing, modes[CrowdMode.TALK.ordinal()] / 480D, modes[CrowdMode.STROLL.ordinal()] / 480D);
        check(standing >= 24 && standing <= 32 && modes[CrowdMode.TALK.ordinal()] > 480 * 10 && modes[CrowdMode.STROLL.ordinal()] > 480 * 2, "a hallway");

        /* Crossing routes */
        CrowdInput crossing = street();
        crossing.paths.clear();
        crossing.paths.add(new CrowdPath(List.of(new double[] {-20, 64, 0}, new double[] {20, 64, 0}), false, true));
        crossing.paths.add(new CrowdPath(List.of(new double[] {0, 64, -20}, new double[] {0, 64, 20}), false, true));
        crossing.switchChance = 0.5D;
        CrowdTimeline town = new CrowdTimeline();
        int turns = 0;
        int[] routes = new int[40];
        for (int tick = 0; tick < 1500; tick++)
        {
            town.seek(tick, (i) -> crossing, Ground.FLAT);
            for (CrowdAgent agent : town.getAgents())
            {
                if (tick > 0 && routes[agent.index] != agent.route) turns += 1;
                routes[agent.index] = agent.route;
            }
        }
        System.out.println("crossing: " + turns + " turns");
        check(turns > 15, "they take the other route");
    }

    /** Two crowds on the same street. */
    private static void mingling()
    {
        double[] worst = new double[3];

        for (int mingle = 0; mingle < 3; mingle++)
        {
            CrowdInput a = street();
            CrowdInput b = square(12);
            List<CrowdTimeline.Member> members = List.of(new CrowdTimeline.Member((i) -> a, Ground.FLAT), new CrowdTimeline.Member((i) -> b, Ground.FLAT));
            CrowdTimeline timeline = new CrowdTimeline(2);
            CrowdTimeline jump = new CrowdTimeline(2);
            int close = 0;
            int mixed = 0;

            a.mingle = b.mingle = mingle;
            a.talkChance = b.talkChance = 1D;
            b.areas.clear();
            b.areas.add(new CrowdArea(CrowdArea.BOUNDS, 30, 64, 3, 12, 6, 1, 0, 0));

            for (int tick = 0; tick <= 1600; tick++)
            {
                timeline.seek(tick, members);

                java.util.Map<Integer, java.util.Set<Integer>> groups = new java.util.HashMap<>();

                for (int c = 0; c < 2; c++)
                {
                    for (CrowdAgent agent : timeline.getAgents(c))
                    {
                        if (agent.group != 0) groups.computeIfAbsent(agent.group, (k) -> new java.util.HashSet<>()).add(agent.crowd);
                    }
                }

                for (java.util.Set<Integer> group : groups.values()) if (group.size() > 1) mixed += 1;

                for (CrowdAgent x : timeline.getAgents(0))
                {
                    for (CrowdAgent y : timeline.getAgents(1)) if (Math.hypot(x.x - y.x, x.z - y.z) < 0.35D) close += 1;
                }
            }

            worst[mingle] = close;
            System.out.printf("mingling %d: %d times too close, %d ticks of talks between crowds%n", mingle, close, mixed);
            check(mingle == CrowdInput.MINGLE_TALK ? mixed > 200 : mixed == 0, "talks between crowds only when they are on");

            jump.seek(1600, members);
            jump.seek(333, members);
            jump.seek(1201, members);
            timeline.seek(1201, members);
            same(timeline.getAgents(0), jump.getAgents(0));
            same(timeline.getAgents(1), jump.getAgents(1));
        }

        check(worst[1] < worst[0] * 0.2D, "they step around each other");
    }

    private static void same(List<CrowdAgent> a, List<CrowdAgent> b)
    {
        check(a.size() == b.size(), "as many");

        for (int i = 0; i < a.size(); i++)
        {
            CrowdAgent x = a.get(i);
            CrowdAgent y = b.get(i);

            check(x.x == y.x && x.y == y.y && x.z == y.z && x.yaw == y.yaw && x.headYaw == y.headYaw && x.fade == y.fade && x.mode == y.mode && x.random == y.random && x.generation == y.generation, "the same however it got there");
        }
    }

    /** Every behavior with every option on, played and jumped around in. */
    private static void everything()
    {
        java.util.Random random = new java.util.Random(4L);

        for (int run = 0; run < 72; run++)
        {
            int behavior = run % 6;
            CrowdInput base = run % 12 < 6 ? street() : square(10);
            base.behavior = behavior;
            base.pathEnds = random.nextInt(4);
            base.hurry = random.nextDouble();
            base.contact = random.nextInt(2);
            base.direction = random.nextInt(3);
            base.leaveChance = random.nextDouble();
            base.reactChance = random.nextDouble();
            base.switchChance = 0.5D;
            base.company = random.nextDouble();
            base.count = 1 + random.nextInt(50);
            base.columns = 1 + random.nextInt(6);
            base.stops.add(new double[] {0, 12, 0.8D});
            base.areas.add(new CrowdArea(CrowdArea.FOCUS, 10, 64, 0, 1, 1, 1, 0, 15));
            base.areas.add(new CrowdArea(CrowdArea.AVOID, 25, 64, 2, 2, 2, 1, 0, 0, true));

            IntFunction<CrowdInput> inputs = (tick) ->
            {
                CrowdInput input = new CrowdInput();

                input.behavior = base.behavior;
                input.pathEnds = base.pathEnds;
                input.hurry = base.hurry;
                input.contact = base.contact;
                input.direction = base.direction;
                input.leaveChance = base.leaveChance;
                input.reactChance = base.reactChance;
                input.switchChance = base.switchChance;
                input.company = base.company;
                input.columns = base.columns;
                input.count = tick > 500 && tick < 640 ? base.count / 2 : base.count;
                input.seed = 5;
                input.gather = tick > 300 && tick < 420;
                input.panic = tick > 700 && tick < 760;
                input.paths.addAll(base.paths);
                input.areas.addAll(base.areas);
                input.stops.addAll(base.paths.isEmpty() ? List.of() : base.stops);

                return input;
            };
            CrowdTimeline played = new CrowdTimeline();
            CrowdTimeline jumped = new CrowdTimeline();

            for (int tick = 0; tick <= 1000; tick++)
            {
                played.seek(tick, inputs, Ground.FLAT);

                for (CrowdAgent agent : played.getAgents())
                {
                    check(Double.isFinite(agent.x + agent.z + agent.yaw + agent.headYaw + agent.headPitch) && Math.abs(agent.x) < 1000D, "somewhere sane, behavior " + behavior);
                }
            }

            jumped.seek(1000, inputs, Ground.FLAT);
            same(played.getAgents(), jumped.getAgents());
            jumped.seek(130, inputs, Ground.FLAT);
            jumped.seek(765, inputs, Ground.FLAT);
            played.seek(765, inputs, Ground.FLAT);
            same(played.getAgents(), jumped.getAgents());
        }
    }

    private static void changingCount()
    {
        CrowdTimeline timeline = new CrowdTimeline();
        IntFunction<CrowdInput> inputs = (t) ->
        {
            CrowdInput input = street();
            input.count = t < 100 ? 10 : t < 200 ? 60 : 5;
            return input;
        };
        timeline.seek(150, inputs, Ground.FLAT);
        check(timeline.getAgents().size() == 60, "more NPCs");
        timeline.seek(300, inputs, Ground.FLAT);
        check(timeline.getAgents().size() == 5, "less NPCs");
        timeline.seek(150, inputs, Ground.FLAT);
        check(timeline.getAgents().size() == 60 && timeline.getLog(0, 59).getSize() > 0, "and back again");

        CrowdInput none = new CrowdInput();
        timeline.reset();
        timeline.seek(10, (t) -> none, Ground.FLAT);
        check(timeline.getAgents().isEmpty(), "an empty crowd");
    }

    private static void speed()
    {
        CrowdInput input = street();
        input.count = 100;
        CrowdTimeline timeline = new CrowdTimeline();
        long start = System.nanoTime();
        timeline.seek(6000, (t) -> input, Ground.FLAT);
        System.out.printf("speed: 100 NPCs, 5 minutes of film in %d ms%n", (System.nanoTime() - start) / 1000000L);
    }
}
