package krohski.bbscrowd.sim;

import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.function.IntFunction;

/** Checks the brawls that came with 0.5: everything two people do together, fear, and the police. */
public class BrawlTest
{
    static void run()
    {
        int[][] sizes = {{6, 6}, {4, 3}, {1, 1}, {3, 1}, {8, 5}};

        for (int k = 0; k < sizes.length; k++)
        {
            for (int spread = 0; spread < 2; spread++)
            {
                int[] size = sizes[k];
                int number = k;
                boolean wide = spread == 1;

                run(size[0] + " against " + size[1] + (wide ? ", spread" : ", on one heap"), 1600, (t) ->
                {
                    FightInput input = create(size[0], size[1], number);

                    input.spread = wide;
                    input.outcome = number == 1 ? FightInput.FIRST_WINS : number == 4 ? FightInput.OPEN : FightInput.ENDLESS;

                    return input;
                });
            }
        }

        run("told to start", 900, (t) ->
        {
            FightInput input = create(5, 5, 3);

            input.fighting = t > 300;

            return input;
        });
    }

    static FightInput create(int a, int b, int seed)
    {
        FightInput input = new FightInput();

        input.style = FightInput.BRAWL;
        input.moves = true;
        input.spread = true;
        input.seed = seed;
        input.sides[0].z = -3D;
        input.sides[1].z = 3D;
        input.sides[0].count = a;
        input.sides[1].count = b;
        input.width = 6D;

        return input;
    }

    static FightSimulation run(String name, int length, IntFunction<FightInput> inputs)
    {
        FightSimulation fight = new FightSimulation();
        Timeline timeline = new Timeline(List.of(fight));
        TreeMap<String, Integer> modes = new TreeMap<>();
        String half = null;
        double furthest = 0D;
        double apart = 0D;
        int total = 0;
        int close = 0;
        int asked = 0;

        for (int tick = 0; tick <= length; tick++)
        {
            timeline.seek(tick, inputs, Ground.FLAT);

            for (List<Fighter> side : fight.sides)
            {
                for (Fighter fighter : side)
                {
                    if (fighter.hiddenUntil != 0) continue;

                    double step = Math.hypot(fighter.x - fighter.prevX, fighter.z - fighter.prevZ);

                    SimulationTest.check(Double.isFinite(fighter.x) && Double.isFinite(fighter.yaw), "a broken fighter in " + name);
                    if (step > 0.5D && step > furthest) System.out.println("JUMP " + name + " " + tick + " side " + fighter.side + " " + fighter.index + " " + fighter.mode + " step " + step + " bond " + fighter.bond + " wasdown " + fighter.down + " push " + Math.hypot(fighter.pushX, fighter.pushZ) + " " + fighter.pushFrom + "-" + fighter.pushUntil + " v " + Math.hypot(fighter.velocityX, fighter.velocityZ));
                    furthest = Math.max(furthest, step);
                    modes.merge(fighter.mode.id, 1, Integer::sum);
                    total += 1;

                    if (fighter.bond == Brawl.FREE) continue;

                    Fighter mate = fight.sides.get(fighter.mateSide).get(fighter.mate);

                    SimulationTest.check(mate.bond == fighter.bond && mate.mate == fighter.index && mate.mateSide == fighter.side, "only one of them holds on in " + name + " at " + tick);

                    if (fighter.bond == Brawl.GRABBING && tick > fighter.bondFrom + 8) apart = Math.max(apart, Math.abs(Math.hypot(fighter.x - mate.x, fighter.z - mate.z) - 0.82D));
                }
            }

            /* How crowded it is */
            for (Fighter fighter : fight.sides.get(0))
            {
                for (Fighter other : fight.sides.get(0))
                {
                    if (other.index >= fighter.index || other.down || fighter.down) continue;

                    asked += 1;

                    if (Math.hypot(other.x - fighter.x, other.z - fighter.z) < 1.6D) close += 1;
                }
            }

            if (tick == length / 2 + 7) half = describe(fight);
        }

        timeline.seek(3, inputs, Ground.FLAT);
        timeline.seek(length / 2 + 7, inputs, Ground.FLAT);
        SimulationTest.check(describe(fight).equals(half), "not the same brawl the second time: " + name);

        StringBuilder list = new StringBuilder();
        int all = total;

        modes.forEach((mode, count) -> list.append(' ').append(mode).append(' ').append(Math.round(count * 1000F / all) / 10F));
        System.out.println(String.format(Locale.ROOT, "brawl, %s: furthest step %.2f, collars %.2f off, friends close %.0f%% |%s", name, furthest, apart, close * 100F / Math.max(1, asked), list));
        SimulationTest.check(furthest < 0.62D, "somebody jumps in " + name + ": " + furthest);

        return fight;
    }

    static String describe(FightSimulation fight)
    {
        StringBuilder out = new StringBuilder();

        for (List<Fighter> side : fight.sides)
        {
            for (Fighter fighter : side) out.append(fighter.x).append(',').append(fighter.z).append(',').append(fighter.yaw).append(',').append(fighter.mode).append(',').append(fighter.fade).append(';');
        }

        return out.toString();
    }
}
