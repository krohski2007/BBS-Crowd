package krohski.bbscrowd.sim;

import java.util.ArrayList;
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

        for (int i = 0; i < 6; i++)
        {
            int number = i;
            Ground ground = i < 4 ? Ground.FLAT : new Room(i == 4 ? 7D : 5D, i == 4);
            FightSimulation fight = run("police " + i, 1500, ground, (t) ->
            {
                FightInput input = create(4 + number % 3, 5, number + 20);

                input.surrender = number % 2;
                input.police = number == 3 ? t > 500 ? 1D : 0D : 1D;

                return input;
            });
            int cuffed = 0, led = 0, away = 0, still = 0;

            for (List<Fighter> side : fight.sides)
            {
                for (Fighter fighter : side)
                {
                    if (fighter.arrest == Raid.LED) led += 1;
                    else if (fighter.arrest == Raid.CUFFED) cuffed += 1;
                    else if (fighter.hiddenUntil != 0) away += 1;
                    else still += 1;
                }
            }

            System.out.println("raid " + i + ": " + fight.raid.cars.size() + " cars, " + fight.raid.officers.size() + " officers, " + led + " taken away, " + cuffed + " cuffed, " + away + " got away, " + still + " still there");
            SimulationTest.check(led + cuffed > 0, "nobody arrested");
            SimulationTest.check(still <= 1, "some of them are still at it");
        }

        roads();
        door();
        fear();
    }

    /** The police cars stop in front of the fight, wherever the road goes. */
    private static void roads()
    {
        double[][][] roads = {
            {{-46D, 8D}, {-30D, 4D}, {-16D, 0D}, {0D, 0D}, {18D, 0D}, {46D, -9D}},
            {{-10D, 0D}, {0D, 0D}, {50D, 0D}},
            {{-40D, 7D}, {40D, 7D}},
            {{-40D, 25D}, {40D, 25D}},
            {{0D, 40D}, {0D, 12D}}
        };

        for (int i = 0; i < roads.length; i++)
        {
            List<double[]> points = new ArrayList<>();

            for (double[] point : roads[i]) points.add(new double[] {point[0], 0D, point[1]});

            CrowdPath road = new CrowdPath(points, false, true);
            int number = i;
            IntFunction<FightInput> inputs = (t) ->
            {
                FightInput input = create(5, 5, number + 4);

                input.police = 1D;
                input.road = road;

                return input;
            };
            FightSimulation fight = new FightSimulation();
            Timeline timeline = new Timeline(List.of(fight));
            double closest = 100D;
            int parked = 0;
            int hit = 0;
            int caught = 0;

            for (int tick = 0; tick <= 1300; tick++)
            {
                timeline.seek(tick, inputs, Ground.FLAT);

                for (TrafficCar car : fight.raid.cars)
                {
                    if (tick <= car.hiddenUntil) continue;

                    closest = Math.min(closest, Math.hypot(car.x, car.z));

                    if (car.speed < 0.02D) continue;

                    double yaw = Math.toRadians(car.yaw);

                    for (List<Fighter> side : fight.sides)
                    {
                        for (Fighter fighter : side)
                        {
                            double x = fighter.x - car.x;
                            double z = fighter.z - car.z;

                            if (fighter.hiddenUntil == 0 && Math.abs(-Math.sin(yaw) * x + Math.cos(yaw) * z) < Raid.LENGTH / 2D && Math.abs(Math.cos(yaw) * x + Math.sin(yaw) * z) < Raid.WIDTH / 2D) hit += 1;
                        }
                    }
                }
            }

            for (TrafficCar car : fight.raid.cars) if (car.speed < 0.02D) parked += 1;
            for (List<Fighter> side : fight.sides) for (Fighter fighter : side) if (fighter.arrest >= Raid.CUFFED) caught += 1;

            System.out.println(String.format(Locale.ROOT, "road %d: %d cars, %d parked, closest %.1f, %d ticks inside somebody, %d caught", i, fight.raid.cars.size(), parked, closest, hit, caught));
            SimulationTest.check(!fight.raid.cars.isEmpty() && parked == fight.raid.cars.size(), "police cars that never park");
            SimulationTest.check(hit < 5 && closest > 3D, "a police car drives through the fight");
            SimulationTest.check(caught > 2, "the police doesn't get there");
        }
    }

    /** Out of a room with a door that is shut, as far as the ground knows. */
    private static void door()
    {
        Ground hall = new Ground()
        {
            private boolean isFree(double x, double z)
            {
                return Math.abs(z) < 3D || Math.abs(x - 9.5D) < 1.5D && z > 4D && z < 7D;
            }

            @Override
            public double step(double x, double y, double z)
            {
                return this.isFree(x, z) ? y : Double.NaN;
            }

            @Override
            public double find(double x, double y, double z)
            {
                return this.isFree(x, z) ? 0D : 6D;
            }

            @Override
            public boolean isCovered(double x, double y, double z)
            {
                return true;
            }
        };
        FightSimulation fight = new FightSimulation();
        Timeline timeline = new Timeline(List.of(fight));
        int open = 0;

        for (int tick = 0; tick <= 700; tick++)
        {
            timeline.seek(tick, (t) ->
            {
                FightInput input = create(4, 4, 6);

                input.police = t >= 100 ? 1D : 0D;
                input.doors.add(new Door(9.5D, 0D, 3.5D, 0D, 1D, 1.5D, true));

                return input;
            }, hall);

            if (fight.isOpen(0)) open += 1;

            for (Fighter officer : fight.raid.officers)
            {
                if (officer.hiddenUntil != 0) continue;

                SimulationTest.check(officer.y == 0D, "an officer on the roof");
                SimulationTest.check(Math.hypot(officer.x - officer.prevX, officer.z - officer.prevZ) < 0.5D, "an officer jumps");
            }
        }

        int inside = 0;

        for (Fighter officer : fight.raid.officers) if (Math.abs(officer.z) < 3D) inside += 1;

        System.out.println("police through a door: " + fight.raid.cars.size() + " cars, " + inside + " of " + fight.raid.officers.size() + " got in, open for " + open + " ticks");
        SimulationTest.check(fight.raid.cars.isEmpty() && inside == fight.raid.officers.size() && open > 20 && open < 150, "the police can't get through a door");
    }

    /** Somebody frightening walks into a fight, and away again. */
    private static void fear()
    {
        for (int surrender : new int[] {Fear.RANDOM, Fear.ALL})
        {
            for (int style : new int[] {FightInput.BRAWL, FightInput.BATTLE})
            {
                TreeMap<String, Integer> afraid = new TreeMap<>();
                FightSimulation fight = new FightSimulation();
                Timeline timeline = new Timeline(List.of(fight));
                double furthest = 0D;
                int later = 0;

                for (int tick = 0; tick <= 900; tick++)
                {
                    timeline.seek(tick, (t) ->
                    {
                        FightInput input = create(6, 6, 9);

                        input.style = style;
                        input.moves = input.spread = style == FightInput.BRAWL;
                        input.surrender = surrender;
                        if (t > 200 && t < 420) input.areas.add(new CrowdArea(CrowdArea.FEAR, 0D, 0D, 0D, 9D, 9D, 9D, 0D, 0D, true));

                        return input;
                    }, Ground.FLAT);

                    for (List<Fighter> side : fight.sides)
                    {
                        for (Fighter fighter : side)
                        {
                            if (fighter.hiddenUntil != 0) continue;

                            furthest = Math.max(furthest, Math.hypot(fighter.x - fighter.prevX, fighter.z - fighter.prevZ));
                            if (tick == 380) afraid.merge(fighter.mode.id, 1, Integer::sum);
                            if (tick == 900 && fighter.fear > Fear.UNAWARE) later += 1;
                        }
                    }
                }

                System.out.println(String.format(Locale.ROOT, "fear in a %s, %s: %s, %d still afraid later, furthest step %.2f", style == FightInput.BRAWL ? "brawl" : "battle", surrender == Fear.ALL ? "all of them" : "everyone differently", afraid, later, furthest));
                SimulationTest.check(later == 0, "they never get over it");
                SimulationTest.check(furthest < 0.62D, "somebody jumps out of fear");
            }
        }
    }

    /** A yard with walls around, with a wide gate or a narrow door. */
    private record Room(double half, boolean gate) implements Ground
    {
        private boolean isWall(double x, double z)
        {
            return Math.max(Math.abs(x), Math.abs(z)) > this.half && !(x > 0D && Math.abs(z) < (this.gate ? 3D : 0.8D)) && Math.max(Math.abs(x), Math.abs(z)) < this.half + 30D;
        }

        @Override
        public double step(double x, double y, double z)
        {
            return this.isWall(x, z) ? Double.NaN : y;
        }

        @Override
        public double find(double x, double y, double z)
        {
            return this.isWall(x, z) ? 5D : 0D;
        }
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
        return run(name, length, Ground.FLAT, inputs);
    }

    static FightSimulation run(String name, int length, Ground ground, IntFunction<FightInput> inputs)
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
            timeline.seek(tick, inputs, ground);

            for (List<Fighter> side : fight.sides)
            {
                for (Fighter fighter : side)
                {
                    if (fighter.hiddenUntil != 0) continue;

                    double step = Math.hypot(fighter.x - fighter.prevX, fighter.z - fighter.prevZ);

                    SimulationTest.check(Double.isFinite(fighter.x) && Double.isFinite(fighter.yaw), "a broken fighter in " + name);
                    furthest = Math.max(furthest, step);
                    modes.merge(fighter.mode.id, 1, Integer::sum);
                    total += 1;

                    if (fighter.bond == Brawl.FREE) continue;

                    Fighter mate = (fighter.mateSide == 2 ? fight.raid.officers : fight.sides.get(fighter.mateSide)).get(fighter.mate);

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

        timeline.seek(3, inputs, ground);
        timeline.seek(length / 2 + 7, inputs, ground);
        SimulationTest.check(describe(fight).equals(half), "not the same brawl the second time: " + name);
        timeline.seek(length, inputs, ground);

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
