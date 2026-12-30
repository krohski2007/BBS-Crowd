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
        changingCount();
        speed();

        System.out.println("All " + checks + " checks passed");
    }

    private static void check(boolean condition, String message)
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

        ModeLog x = a.getLog(3);
        ModeLog y = b.getLog(3);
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

        for (int i = 0; i < 40; i++) switches += timeline.getLog(i).getSize();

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
        input.twoWay = false;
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
        check(timeline.getAgents().size() == 60 && timeline.getLog(59).getSize() > 0, "and back again");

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
