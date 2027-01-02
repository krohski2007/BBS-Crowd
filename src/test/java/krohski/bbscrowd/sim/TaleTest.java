package krohski.bbscrowd.sim;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** Checks what came with 0.6: markets and taverns, riders, giants, and magic. */
public class TaleTest
{
    static void run()
    {
        market();
        waiters();
        battles();
        mugs();
    }

    private static void check(boolean condition, String message)
    {
        SimulationTest.check(condition, message);
    }

    /* Places */

    private static CrowdInput createMarket()
    {
        CrowdInput input = new CrowdInput();

        input.behavior = CrowdInput.WANDER;
        input.modern = true;
        input.count = 20;
        input.seed = 4;
        input.walkSpeed = 1.6D;
        input.areas.add(new CrowdArea(CrowdArea.BOUNDS, 0D, 0D, 0D, 7.5D, 11D, 1D, 0D, 0D, false));

        for (int i = 0; i < 3; i++)
        {
            input.places.add(new Place(Place.STALL, i + 1, 1D, -4.4D, 0D, -4.4D + i * 4.4D, 0D, 1D));
            input.places.add(new Place(Place.STALL, i + 4, 1D, 4.4D, 0D, -4.4D + i * 4.4D, 0D, -1D));
        }

        input.places.add(new Place(Place.TABLE, 1, 1D, 0D, 0D, 8D, 1D, 0D));
        input.places.add(new Place(Place.BAR, 1, 1D, 0D, 0D, -9D, 1D, 0D));
        input.places.add(new Place(Place.CAMPFIRE, 1, 0.5D, 14D, 0D, 0D, 1D, 0D));

        for (Place place : input.places) input.areas.add(place.getFootprint());

        return input;
    }

    private static void market()
    {
        /* The front of a stall on the left looks to the right */
        Place left = createMarket().places.get(0);

        check(left.globalX(0D, -1D) > left.x + 0.9D, "a stall that is turned to the street has its front there");

        IntFunction<CrowdInput> input = (t) ->
        {
            CrowdInput market = createMarket();

            market.panic = t >= 1400 && t < 1500;
            market.toast = t >= 900 && t < 960;

            return market;
        };
        CrowdAct act = CrowdAct.create(1).get(0);
        Timeline timeline = new Timeline(List.of(act));
        Map<CrowdMode, Integer> modes = new EnumMap<>(CrowdMode.class);
        int bought = 0;
        int away = 0;

        for (int t = 0; t <= 2600; t++)
        {
            timeline.seek(t, input, Ground.FLAT);

            int toasting = 0;

            for (CrowdAgent agent : act.residents.agents)
            {
                if (agent.hiddenUntil != 0) continue;

                modes.merge(agent.mode, 1, Integer::sum);
                check(Double.isFinite(agent.x + agent.z + agent.yaw + agent.headYaw + agent.fade), "everyone in the market is somewhere");

                if (t > 920 && t < 940 && (agent.mode == CrowdMode.SIT_TOAST || agent.mode == CrowdMode.TOAST)) toasting += 1;
                if (t == 1499 && Math.hypot(agent.x, agent.z) > 14D) away += 1;
            }

            if (t == 930) check(toasting >= 7, "all of them raise their mugs: " + toasting);

            for (CrowdAgent agent : act.getAgents())
            {
                if (agent.mode == CrowdMode.BUY && agent.modeStart == t)
                {
                    CrowdAgent seller = act.residents.agents.get((agent.shop - 1) * Place.SEATS);

                    bought += 1;
                    check(seller.mode == CrowdMode.OFFER && seller.modeStart == t, "whoever sells hands it over at the same time");
                }

                /* Nobody walks through a stall */
                for (Place place : act.residents.places)
                {
                    if (agent.hiddenUntil == 0 && t > 40 && !input.apply(t).panic && agent.mode != CrowdMode.PANIC && t < 1400) check(!place.getFootprint().contains(agent.x, agent.z, -0.35D), "nobody is inside of a stall");
                }
            }
        }

        int talking = modes.getOrDefault(CrowdMode.SIT_TALK, 0);
        int drinking = modes.getOrDefault(CrowdMode.SIT_DRINK, 0) + modes.getOrDefault(CrowdMode.SIT_TOAST, 0);

        check(talking > drinking, "they talk more than they drink: " + talking + " and " + drinking);
        check(bought >= 8, "people buy something: " + bought);
        check(away > 6, "they run when there is a panic: " + away);

        for (CrowdAgent agent : act.residents.agents)
        {
            if (agent.hiddenUntil == 0) check(agent.purpose == 0, "and come back when it's over");
        }

        String after = describe(act.getAgents()) + describe(act.residents.agents);

        timeline.seek(613, input, Ground.FLAT);
        timeline.seek(2600, input, Ground.FLAT);
        check(after.equals(describe(act.getAgents()) + describe(act.residents.agents)), "the market is the same after going back");
        System.out.println("market: " + bought + " times something is bought, " + modes);
    }

    /** Somebody waves, and a while later there are four mugs on the table. */
    private static void waiters()
    {
        IntFunction<CrowdInput> input = (t) ->
        {
            CrowdInput tavern = new CrowdInput();
            Place bar = new Place(Place.BAR, 1, 0.9D, 0D, 0D, 5.2D, 1D, 0D);

            bar.waiters = 2;
            tavern.behavior = CrowdInput.WANDER;
            tavern.modern = true;
            tavern.count = 5;
            tavern.seed = 9;
            tavern.walkSpeed = 1.5D;
            tavern.panic = t >= 2000 && t < 2100;
            tavern.areas.add(new CrowdArea(CrowdArea.BOUNDS, 0D, 0D, 0D, 5.5D, 5.5D, 1D, 0D, 0D, false));
            tavern.places.add(bar);
            tavern.places.add(new Place(Place.TABLE, 1, 0.9D, -2.6D, 0D, 0.6D, 1D, 0D));
            tavern.places.add(new Place(Place.TABLE, 1, 0.9D, 2.6D, 0D, 0.6D, 1D, 0D));
            tavern.places.add(new Place(Place.BARREL, 1, 1D, 2.4D, 0D, -3.4D, 1D, 0D));

            for (Place place : tavern.places) tavern.areas.add(place.getFootprint());

            return tavern;
        };
        CrowdAct act = CrowdAct.create(1).get(0);
        Timeline timeline = new Timeline(List.of(act));
        Map<CrowdMode, Integer> starts = new EnumMap<>(CrowdMode.class);

        for (int t = 0; t <= 5000; t++)
        {
            timeline.seek(t, input, Ground.FLAT);

            for (CrowdAgent agent : act.residents.agents)
            {
                if (agent.hiddenUntil != 0) continue;
                if (agent.modeStart == t) starts.merge(agent.mode, 1, Integer::sum);
                if (act.residents.getRole(agent.index) != Place.Role.WAITER) continue;

                check(t == 0 || Math.hypot(agent.x - agent.prevX, agent.z - agent.prevZ) < 0.35D, "no waiter jumps");

                if (agent.mode == CrowdMode.SERVE || agent.mode == CrowdMode.TAKE_ORDER)
                {
                    Place table = act.residents.places.get(agent.shop - 1);

                    check(Math.hypot(agent.x - table.x, agent.z - table.z) < 2.3D, "waiters serve at a table");
                }
            }
        }

        int orders = starts.getOrDefault(CrowdMode.TAKE_ORDER, 0);
        int served = starts.getOrDefault(CrowdMode.SERVE, 0);

        check(orders >= 8 && served >= 8 && Math.abs(orders - served) <= 3, "what is ordered is brought: " + orders + " and " + served);
        check(starts.getOrDefault(CrowdMode.POUR, 0) >= served, "and poured before that");
        System.out.println("waiters: " + orders + " orders, " + starts.get(CrowdMode.POUR) + " times something is poured, " + served + " times it is brought");
    }

    private static String describe(List<? extends CrowdAgent> agents)
    {
        StringBuilder builder = new StringBuilder();

        for (CrowdAgent agent : agents) builder.append(agent.x).append(' ').append(agent.y).append(' ').append(agent.z).append(' ').append(agent.yaw).append(' ').append(agent.mode).append(agent.modeStart).append('\n');

        return builder.toString();
    }

    /* Battles */

    private static FightInput createBattle(int seed, Consumer<FightInput> setup)
    {
        FightInput input = new FightInput();

        input.seed = seed;
        input.moves = true;
        input.width = 16D;
        input.sides[0].x = -14D;
        input.sides[1].x = 14D;
        input.sides[0].count = input.sides[1].count = 18;
        setup.accept(input);

        return input;
    }

    private static class Sum
    {
        Map<CrowdMode, Integer> modes = new EnumMap<>(CrowdMode.class);
        int[] spells = new int[6];
        double hop, gait;
        int mounted, unhorsed, smashes, risen;
        int[] left = new int[2];

        int get(CrowdMode mode)
        {
            return this.modes.getOrDefault(mode, 0);
        }
    }

    private static Sum fight(String name, int ticks, Ground ground, Consumer<FightInput> setup)
    {
        Sum sum = new Sum();

        for (int seed = 0; seed < 5; seed++)
        {
            int number = seed;
            IntFunction<FightInput> input = (t) -> createBattle(number * 13 + 1, setup);
            FightSimulation fight = new FightSimulation();
            Timeline timeline = new Timeline(List.of(fight));

            for (int t = 0; t <= ticks; t++)
            {
                timeline.seek(t, input, ground);

                for (int s = 0; s < 2; s++)
                {
                    for (Fighter fighter : fight.getSide(s))
                    {
                        check(Double.isFinite(fighter.x + fighter.y + fighter.z + fighter.yaw + fighter.hop + fighter.gallop + fighter.horseX), name + ": everyone is somewhere");
                        check(Math.abs(fighter.x) < 90D && Math.abs(fighter.z) < 90D, name + ": nobody leaves, but " + fighter.x + " " + fighter.z);

                        if (fighter.hiddenUntil != 0) continue;

                        double moved = Math.hypot(fighter.x - fighter.prevX, fighter.z - fighter.prevZ);

                        check(moved < 1.1D || t == 0, name + ": nobody jumps, but " + moved + " as " + fighter.mode);
                        check(!(fighter.mounted && fighter.down), name + ": nobody lies on a horse");
                        sum.modes.merge(fighter.mode, 1, Integer::sum);
                        sum.hop = Math.max(sum.hop, fighter.hop);

                        if (fighter.mounted) sum.mounted += 1;
                        if (fighter.mounted) sum.gait = Math.max(sum.gait, fighter.gait * 20D);
                        if (fighter.horseUntil == t + Legion.RUNAWAY) sum.unhorsed += 1;
                        if (fighter.boss && fighter.mode == CrowdMode.ATTACK && fighter.modeStart == t) sum.smashes += 1;
                        if (fighter.mode == CrowdMode.RISE && fighter.modeStart == t) sum.risen += 1;
                        if (fighter.weapon == Weapon.STAFF && fighter.mode == CrowdMode.SHOOT && fighter.modeStart == t) sum.spells[fighter.spell] += 1;
                        if (fighter.mode == CrowdMode.FROZEN) check(moved < 0.35D, name + ": ice doesn't walk");
                    }
                }
            }

            for (int s = 0; s < 2; s++) sum.left[s] += fight.standing[s];

            String after = describe(fight.getSide(0)) + describe(fight.getSide(1));

            timeline.seek(ticks / 3, input, ground);
            timeline.seek(ticks, input, ground);
            check(after.equals(describe(fight.getSide(0)) + describe(fight.getSide(1))), name + ": the same after going back");
        }

        StringBuilder spells = new StringBuilder();

        for (int i = 1; i < 6; i++) spells.append(' ').append(sum.spells[i]);

        System.out.println(name + ": left " + sum.left[0] + " and " + sum.left[1] + ", " + sum.unhorsed + " fell off their horse, " + sum.smashes + " smashes, " + sum.risen + " got up again, spells" + spells);

        return sum;
    }

    private static void battles()
    {
        Sum riders = fight("riders against foot", 700, Ground.FLAT, (input) ->
        {
            input.outcome = FightInput.OPEN;
            input.sides[0].riders = 1D;
        });

        check(riders.get(CrowdMode.MOUNT_HIT) > 50 && riders.unhorsed > 0 && riders.gait > 7D, "riders charge, hit, and fall");

        Sum losing = fight("riders who lose", 1300, Ground.FLAT, (input) ->
        {
            input.outcome = FightInput.SECOND_WINS;
            input.sides[0].riders = 0.5D;
        });

        check(losing.left[0] == 0 && losing.left[1] > 0, "riders lose when they have to");

        /* Walls all around, which horses have to turn away from */
        Ground yard = new Ground()
        {
            @Override
            public double step(double x, double y, double z)
            {
                return Math.abs(x) < 18D && Math.abs(z) < 12D ? y : Double.NaN;
            }

            @Override
            public double find(double x, double y, double z)
            {
                return this.step(x, y, z);
            }
        };

        fight("riders in a yard", 600, yard, (input) -> input.sides[0].riders = input.sides[1].riders = 0.6D);

        Sum giant = fight("a giant who loses", 1500, Ground.FLAT, (input) ->
        {
            input.outcome = FightInput.FIRST_WINS;
            input.sides[1].count = 1;
            input.sides[1].bosses = 1;
            input.sides[0].count = 22;
        });

        check(giant.left[1] == 0 && giant.left[0] > 0, "a giant falls in the end");
        check(giant.smashes >= 15 && giant.hop > 1D && giant.risen > 0, "but not without sending some of them flying");
        check(giant.get(CrowdMode.ROAR) == 56 * 5, "it roars once, and for as long as that takes");

        Sum winner = fight("a giant who wins", 1500, Ground.FLAT, (input) ->
        {
            input.outcome = FightInput.SECOND_WINS;
            input.sides[1].count = 1;
            input.sides[1].bosses = 1;
        });

        check(winner.left[0] == 0 && winner.left[1] == 5, "a giant wins when it has to: " + winner.left[0] + " " + winner.left[1]);

        Sum magic = fight("magic", 900, Ground.FLAT, (input) -> input.sides[0].mages = input.sides[1].mages = 0.4D);

        for (int i = 1; i < 6; i++) check(magic.spells[i] > 0, "every spell is cast now and then");

        check(magic.get(CrowdMode.FROZEN) > 0, "ice freezes");

        for (int i = 1; i <= 3; i++)
        {
            int spell = i;
            Sum only = fight("only spell " + i, 500, Ground.FLAT, (input) ->
            {
                input.sides[0].mages = input.sides[1].mages = 1D;
                input.sides[0].magic = input.sides[1].magic = spell;
            });

            for (int j = 1; j < 6; j++) check((only.spells[j] > 0) == (j == spell), "only the spell that is set");
        }

        fight("everything", 700, Ground.FLAT, (input) ->
        {
            for (FightInput.Side side : input.sides)
            {
                side.riders = 0.3D;
                side.mages = 0.3D;
                side.bosses = 1;
            }
        });
    }

    /* Bottles and stools */

    private static void mugs()
    {
        int thrown = 0, hit = 0;

        for (int seed = 0; seed < 5; seed++)
        {
            int number = seed;
            FightSimulation fight = new FightSimulation();
            Timeline timeline = new Timeline(List.of(fight));

            for (int t = 0; t <= 700; t++)
            {
                timeline.seek(t, (at) -> createBattle(number * 7 + 2, (input) ->
                {
                    input.style = FightInput.BRAWL;
                    input.things = input.spread = true;
                    input.width = 5D;
                    input.sides[0].x = -2.6D;
                    input.sides[1].x = 2.6D;
                    input.sides[0].count = input.sides[1].count = 4;
                }), Ground.FLAT);

                for (int s = 0; s < 2; s++)
                {
                    for (Fighter fighter : fight.getSide(s))
                    {
                        if (fighter.tossed == 0 || fighter.shotTick != t) continue;

                        thrown += 1;

                        if (fighter.shotHits) hit += 1;

                        check(fighter.mode == CrowdMode.TOSS, "whoever throws something does so");
                    }
                }
            }
        }

        check(thrown > 40 && hit > 15 && hit < thrown, "things fly, and some of them hit: " + hit + " of " + thrown);
        System.out.println("tavern: " + thrown + " things thrown, " + hit + " of them hit");
    }
}
