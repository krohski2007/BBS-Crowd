package krohski.bbscrowd.sim;

import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.function.IntFunction;

/** Checks how people come and go through doors, fear, and those who surround somebody. */
public class DoorTest
{
    /** A hallway along Z, with a floor behind its walls, too. Doors are closed. */
    private static final Ground HALL = new Ground()
    {
        private boolean isWall(double x, double z)
        {
            return Math.abs(Math.abs(x) - 2.7D) < 0.4D || Math.abs(z) > 26D;
        }

        @Override
        public double step(double x, double y, double z)
        {
            return this.isWall(x, z) ? Double.NaN : y;
        }

        @Override
        public double find(double x, double y, double z)
        {
            return this.isWall(x, z) ? Double.NaN : 0D;
        }
    };

    static void run()
    {
        hallway(true, CrowdInput.HALL);
        hallway(false, CrowdInput.HALL);
        hallway(true, CrowdInput.WALK);
        fear(Fear.RANDOM);
        fear(Fear.ALL);
        fans();
    }

    private static CrowdInput create(int behavior, int count)
    {
        CrowdInput input = new CrowdInput();

        input.behavior = behavior;
        input.modern = true;
        input.count = count;
        input.seed = 5;
        input.pathWidth = 4D;
        input.pathEnds = CrowdInput.END_FADE;
        input.company = 0.5D;
        input.talkChance = 0.3D;

        return input;
    }

    private static void hallway(boolean doors, int behavior)
    {
        IntFunction<CrowdInput> inputs = (t) ->
        {
            CrowdInput input = create(behavior, 24);

            input.paths.add(new CrowdPath(List.of(new double[] {0D, 0D, -20D}, new double[] {0D, 0D, 20D}), false, false));
            input.density = t < 40 ? 0D : t < 200 ? (t - 40) / 160D : t < 700 ? 1D : 0D;
            input.leaveChance = 0.3D;

            if (doors)
            {
                for (int z = -12; z <= 12; z += 8)
                {
                    input.doors.add(new Door(2.7D, 0D, z, 1D, 0D, 1.4D, true));
                    input.doors.add(new Door(-2.7D, 0D, z + 3, -1D, 0D, 1.4D, true));
                }
            }

            return input;
        };
        CrowdSimulation crowd = CrowdAct.create(1).get(0).simulation;
        CrowdAct act = CrowdAct.create(1).get(0);
        Timeline timeline = new Timeline(List.of(act));
        int[] counts = new int[4];
        int bad = 0;
        int came = 0;
        int through = 0;
        int open = 0;
        double furthest = 0D;
        String half = null;

        crowd = act.simulation;

        for (int tick = 0; tick <= 1500; tick++)
        {
            timeline.seek(tick, inputs, HALL);

            int there = 0;

            for (CrowdAgent agent : crowd.agents)
            {
                if (agent.hiddenUntil != 0) continue;

                there += 1;
                SimulationTest.check(Double.isFinite(agent.x) && Double.isFinite(agent.yaw), "broken in a hallway");

                if (agent.fade > 0F && agent.prevFade > 0F) furthest = Math.max(furthest, Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ));
                if (agent.through) through += 1;

                /* Nobody shows up or disappears where one can see it */
                if (agent.prevFade == 0F && agent.fade > 0F || agent.leaving && agent.fade > 0F && agent.fade < agent.prevFade && agent.prevFade == 1F)
                {
                    came += 1;

                    if (Math.abs(agent.x) < 2.8D && Math.abs(agent.z) < 20D)
                    {
                        bad += 1;
                        System.out.println("SIGHT " + tick + " agent " + agent.index + " at " + agent.x + ", " + agent.z + " purpose " + agent.purpose + " door " + agent.door + " leaving " + agent.leaving + " stuck " + agent.stuck + " outside " + agent.outside + " dir " + agent.direction + " outro " + agent.outro + " dist " + agent.distance + " friend " + agent.friend);
                    }
                }

                if (!agent.through && Math.abs(Math.abs(agent.x) - 2.7D) < 0.35D) SimulationTest.check(false, "somebody is in the wall at " + agent.x);
            }

            for (int i = 0; i < crowd.getDoors().size(); i++) if (crowd.isOpen(i)) open += 1;

            if (tick == 39) counts[0] = there;
            if (tick == 420) counts[1] = there;
            if (tick == 690) counts[2] = there;
            if (tick == 1500) counts[3] = there;
            if (tick == 611) half = describe(crowd);
        }

        timeline.seek(100, inputs, HALL);
        timeline.seek(611, inputs, HALL);
        SimulationTest.check(describe(crowd).equals(half), "not the same hallway the second time");
        System.out.println(String.format(Locale.ROOT, "%s, %s: %d, %d, %d and %d there, %d came or went, %d of them in plain sight, doors open for %d ticks, furthest step %.2f", behavior == CrowdInput.HALL ? "hallway" : "street", doors ? "doors" : "no doors", counts[0], counts[1], counts[2], counts[3], came, bad, open, furthest));
        SimulationTest.check(counts[0] == 0 && counts[3] == 0, "an empty hallway isn't empty");
        SimulationTest.check(counts[1] > 14, "nobody comes");
        SimulationTest.check(bad == 0, "people come out of thin air");
        SimulationTest.check(furthest < 0.45D, "a jump in the hallway");
        SimulationTest.check(!doors || open > 0 && through > 0, "nobody uses the doors");
    }

    private static void fear(int surrender)
    {
        IntFunction<CrowdInput> inputs = (t) ->
        {
            CrowdInput input = create(CrowdInput.WANDER, 30);

            input.radius = 7D;
            input.surrender = surrender;

            if (t > 100 && t < 400) input.areas.add(new CrowdArea(CrowdArea.FEAR, 0D, 0D, 0D, 5D, 5D, 1D, 0D, 5D, true));

            return input;
        };
        CrowdAct act = CrowdAct.create(1).get(0);
        Timeline timeline = new Timeline(List.of(act));
        TreeMap<String, Integer> modes = new TreeMap<>();
        int later = 0;

        for (int tick = 0; tick <= 700; tick++)
        {
            timeline.seek(tick, inputs, Ground.FLAT);

            for (CrowdAgent agent : act.getAgents())
            {
                if (tick > 180 && tick < 400) modes.merge(agent.mode.id, 1, Integer::sum);
                if (tick == 700 && agent.fear != Fear.NONE) later += 1;
            }
        }

        System.out.println("fear, " + (surrender == Fear.ALL ? "all of them" : "everyone differently") + ": " + modes + ", " + later + " still afraid later");
        SimulationTest.check(modes.containsKey("surrender"), "nobody is afraid");
        SimulationTest.check(later == 0, "they never calm down");
    }

    private static void fans()
    {
        for (int k = 0; k < 2; k++)
        {
            boolean modern = k == 1;
            IntFunction<CrowdInput> inputs = (t) ->
            {
                CrowdInput input = create(CrowdInput.WANDER, 30);

                input.modern = modern;
                input.radius = 10D;
                input.starFollow = true;
                input.starRange = 25D;
                input.stars.add(new Star(8D, 0D, 0D, 0D, 0D));

                return input;
            };
            CrowdAct act = CrowdAct.create(1).get(0);
            Timeline timeline = new Timeline(List.of(act));

            for (int tick = 0; tick <= 400; tick++) timeline.seek(tick, inputs, Ground.FLAT);

            double sum = 0D;
            double smallest = 10D;
            int walking = 0;

            for (CrowdAgent agent : act.getAgents())
            {
                double best = 10D;

                for (CrowdAgent other : act.getAgents()) if (other != agent) best = Math.min(best, Math.hypot(agent.x - other.x, agent.z - other.z));

                sum += best;
                smallest = Math.min(smallest, best);

                if (agent.mode.moving) walking += 1;
            }

            System.out.println(String.format(Locale.ROOT, "fans%s: %.2f blocks to the next one, %.2f at least, %d still walking", modern ? ", with more room" : "", sum / 30D, smallest, walking));
        }
    }

    private static String describe(CrowdSimulation crowd)
    {
        StringBuilder out = new StringBuilder();

        for (CrowdAgent agent : crowd.agents) out.append(agent.x).append(',').append(agent.z).append(',').append(agent.fade).append(',').append(agent.mode).append(';');

        return out.toString();
    }
}
