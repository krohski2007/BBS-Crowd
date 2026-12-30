package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntFunction;

/** Checks the fights, see {@link SimulationTest}. */
public class FightTest
{
    private static int checks;

    private static void check(boolean condition, String message)
    {
        checks += 1;

        if (!condition) throw new AssertionError(message);
    }

    static FightInput input(int style, int outcome, int first, int second)
    {
        FightInput input = new FightInput();
        double half = style == FightInput.BATTLE ? 12D : style == FightInput.BRAWL ? 3D : 11D;

        input.style = style;
        input.outcome = outcome;
        input.seed = 7;
        input.sides[0].x = -half;
        input.sides[1].x = half;
        input.sides[0].count = first;
        input.sides[1].count = second;
        input.covers = style == FightInput.SHOOTOUT ? 10 : 0;

        return input;
    }

    private static double[] state(FightSimulation fight)
    {
        List<Fighter> all = new ArrayList<>(fight.sides.get(0));

        all.addAll(fight.sides.get(1));

        double[] state = new double[all.size() * 5];

        for (int i = 0; i < all.size(); i++)
        {
            Fighter fighter = all.get(i);

            state[i * 5] = fighter.x;
            state[i * 5 + 1] = fighter.z;
            state[i * 5 + 2] = fighter.yaw;
            state[i * 5 + 3] = fighter.mode.ordinal() + fighter.take * 100;
            state[i * 5 + 4] = fighter.fade;
        }

        return state;
    }

    private static int[] scenario(String name, IntFunction<FightInput> inputs, int ticks, int winner)
    {
        FightSimulation fight = new FightSimulation();
        Timeline timeline = new Timeline(List.of(fight));
        double[][] seen = new double[ticks + 1][];
        TreeMap<String, Integer> modes = new TreeMap<>();
        double jump = 0D;
        int total = 0;
        int inside = 0;
        int blows = 0;
        double away = 0D;
        int over = -1;
        int shots = 0;
        int exposed = 0;

        for (int tick = 0; tick <= ticks; tick++)
        {
            timeline.seek(tick, inputs, Ground.FLAT);
            seen[tick] = state(fight);

            int[] up = new int[2];

            for (List<Fighter> side : fight.sides)
            {
                for (Fighter fighter : side)
                {
                    check(Double.isFinite(fighter.x) && Double.isFinite(fighter.z) && Float.isFinite(fighter.yaw), name + ": broken fighter at " + tick);

                    if (fighter.hiddenUntil != 0) continue;

                    if (!fighter.down) up[fighter.side] += 1;

                    total += 1;
                    modes.merge(fighter.mode.name(), 1, Integer::sum);
                    jump = Math.max(jump, Math.hypot(fighter.x - fighter.prevX, fighter.z - fighter.prevZ));

                    if (fighter.shotTick == tick) shots += 1;
                    if (fighter.mode == CrowdMode.CHARGE) exposed += 1;

                    if (fighter.mode == CrowdMode.ATTACK && tick == fighter.modeStart + fighter.weapon.contact && fighter.opponent < fight.sides.get(1 - fighter.side).size())
                    {
                        Fighter foe = fight.sides.get(1 - fighter.side).get(fighter.opponent);

                        blows += 1;
                        away += Math.abs(Math.hypot(foe.x - fighter.x, foe.z - fighter.z) - fighter.weapon.reach);

                        /* Whatever the other one does has to be under way right now */
                        check(foe.hiddenUntil != 0 || foe.down || foe.mode == CrowdMode.BLOCK || foe.mode == CrowdMode.DODGE || foe.mode == CrowdMode.HURT, name + ": a blow at " + tick + " without an answer: " + foe.mode);
                    }

                    if (fighter.down) continue;

                    for (Fighter other : side)
                    {
                        if (other.index < fighter.index && other.hiddenUntil == 0 && !other.down && Math.hypot(other.x - fighter.x, other.z - fighter.z) < 0.35D) inside += 1;
                    }
                }
            }

            if (over < 0 && tick > 5 && (up[0] == 0 || up[1] == 0)) over = tick;
        }

        for (int tick : new int[] {ticks / 2, 5, ticks - 3, ticks / 3, 0, ticks})
        {
            timeline.seek(tick, inputs, Ground.FLAT);

            double[] state = state(fight);

            for (int i = 0; i < state.length; i++) check(state[i] == seen[tick][i], name + ": scrubbing to " + tick + " is different");
        }

        int[] left = new int[2];

        for (int i = 0; i < 2; i++)
        {
            for (Fighter fighter : fight.sides.get(i)) if (fighter.hiddenUntil == 0 && !fighter.down) left[i] += 1;
        }

        int all = total;
        StringBuilder shares = new StringBuilder();

        modes.forEach((mode, count) -> shares.append(' ').append(mode.toLowerCase()).append(' ').append(Math.round(count * 100F / all)));
        System.out.printf("%s: %d and %d left, one side down at %d, %d blows %.2f off, %d shots, inside each other %.1f%%, furthest step %.2f |%s%n", name, left[0], left[1], over, blows, away / Math.max(1, blows), shots, inside * 100D / total, jump, shares);

        check(jump < 1.2D, name + ": someone jumps");
        check(inside < total * 0.05D, name + ": they stand in each other");

        if (winner >= 0)
        {
            check(left[winner] > 0, name + ": nobody left who won");
            check(left[1 - winner] == 0, name + ": the wrong ones are still standing");
        }

        return left;
    }

    static int run()
    {
        scenario("battle", (t) -> input(FightInput.BATTLE, FightInput.ENDLESS, 40, 40), 2400, -1);
        scenario("battle, first wins", (t) -> input(FightInput.BATTLE, FightInput.FIRST_WINS, 40, 40), 2400, 0);
        scenario("battle, few win", (t) -> input(FightInput.BATTLE, FightInput.SECOND_WINS, 50, 12), 3600, 1);
        scenario("battle, open", (t) -> input(FightInput.BATTLE, FightInput.OPEN, 30, 30), 2400, -1);
        scenario("brawl", (t) -> input(FightInput.BRAWL, FightInput.ENDLESS, 2, 2), 2400, -1);
        scenario("brawl, one against three", (t) -> input(FightInput.BRAWL, FightInput.FIRST_WINS, 1, 3), 3000, 0);
        scenario("brawl, one against one", (t) -> input(FightInput.BRAWL, FightInput.SECOND_WINS, 1, 1), 3000, 1);
        scenario("shootout", (t) -> input(FightInput.SHOOTOUT, FightInput.ENDLESS, 6, 6), 2400, -1);
        scenario("shootout, second wins", (t) -> input(FightInput.SHOOTOUT, FightInput.SECOND_WINS, 6, 6), 3600, 1);
        scenario("shootout in the open", (t) ->
        {
            FightInput input = input(FightInput.SHOOTOUT, FightInput.ENDLESS, 5, 5);

            input.covers = 0;

            return input;
        }, 1200, -1);
        scenario("wait, fight, retreat", (t) ->
        {
            FightInput input = input(FightInput.BATTLE, FightInput.ENDLESS, 25, 25);

            input.fighting = t > 100;
            input.sides[1].retreat = t > 700 && t < 1100;

            return input;
        }, 1400, -1);
        scenario("already fighting", (t) ->
        {
            FightInput input = input(FightInput.BATTLE, FightInput.ENDLESS, 25, 25);

            input.warmup = 200;

            return input;
        }, 400, -1);
        scenario("changing", (t) -> input(FightInput.BATTLE, FightInput.ENDLESS, t < 200 ? 10 : t < 400 ? 40 : 3, t < 300 ? 20 : 0), 600, -1);

        long start = System.nanoTime();
        FightSimulation big = new FightSimulation();

        new Timeline(List.of(big)).seek(2400, (t) -> input(FightInput.BATTLE, FightInput.ENDLESS, 100, 100), Ground.FLAT);
        System.out.printf("speed: 200 fighters, 2 minutes of film in %d ms%n", (System.nanoTime() - start) / 1000000L);

        return checks;
    }
}
