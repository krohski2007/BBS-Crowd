package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Drives the cars, one tick at a time. Just like a crowd, the next state depends on nothing but the
 * previous one and the input.
 *
 * <p>Everyone follows the one in front in the same lane, slows down for corners and for whoever is
 * on the road, and takes turns with the others where routes cross.</p>
 */
public final class TrafficSimulation implements Act<TrafficInput>
{
    public static final int MAX_CARS = 100;

    /* In blocks per second */
    private static final double ACCELERATION = 3.2D;
    private static final double BRAKING = 4.5D;
    private static final double EMERGENCY = 14D;
    /** How much sideways force people take a corner with */
    private static final double CORNERING = 4D;
    /** For how long one route has a crossing to itself while others wait */
    private static final int TURN = 90;

    /** Where two routes cross: the piece of each, and whose turn it is */
    private static class Crossing
    {
        final int a, b;
        final double fromA, toA, fromB, toB;

        Crossing(int a, double fromA, double toA, int b, double fromB, double toB)
        {
            this.a = a;
            this.b = b;
            this.fromA = fromA;
            this.toA = toA;
            this.fromB = fromB;
            this.toB = toB;
        }

        double from(int route)
        {
            return route == this.a ? this.fromA : this.fromB;
        }

        double to(int route)
        {
            return route == this.a ? this.toA : this.toB;
        }
    }

    private record State(List<TrafficCar> cars, int[] holders, int[] since, List<CrowdAgent> people)
    {}

    /** Someone on the road, or a wreck: how far along the route, how far to the side, where that is going to be, and its size */
    private record Person(double at, double side, double next, double length, double width)
    {}

    /**
     * Stripes to cross a road on.
     *
     * @param dirX the way the route goes, together with {@code dirZ}
     * @param entry the way someone drives who has to stop in front of it; 0 for both
     * @param crossing the crossing it belongs to, or -1 when it's on its own
     * @param lit whether it has a light
     */
    public record Zebra(int route, double at, double x, double y, double z, double dirX, double dirZ, int entry, int crossing, boolean lit)
    {}

    /** How long cars wait for people without a light, in ticks */
    private static final int PATIENCE = 80;

    /** Half of how wide the stripes are, and how far in front of them cars stop */
    public static final double STRIPES = 1.4D;
    public static final double STOP_LINE = 1D;

    public List<TrafficCar> cars = new ArrayList<>();
    public final TrafficStops stops = new TrafficStops();
    public final List<Zebra> zebras = new ArrayList<>();

    /** Which route may use a crossing, or -1, and since when */
    private int[] holders = new int[0];
    private int[] since = new int[0];

    private final double[] sample = new double[5];
    private final double[] other = new double[5];
    private final double[] place = new double[5];

    private TrafficInput input;
    private Ground ground;
    private int tick;

    private Surroundings surroundings = Surroundings.NONE;

    private List<Crossing> crossings = new ArrayList<>();
    private double[] crossingKey = new double[0];
    private final List<List<Person>> people = new ArrayList<>();

    /* Act */

    @Override
    public void tell(TrafficInput input)
    {
        this.input = input;
    }

    @Override
    public void meet(Surroundings surroundings)
    {
        this.surroundings = surroundings;
    }

    @Override
    public void introduce(Surroundings out)
    {
        for (TrafficCar car : this.cars)
        {
            if (car.hiddenUntil != 0 || car.fade < 0.3F) continue;

            TrafficInput.Kind kind = this.getKind(car);
            double yaw = Math.toRadians(car.yaw);

            out.obstacles.add(new Obstacle(car.x, car.y, car.z, -Math.sin(yaw), Math.cos(yaw), kind.length() / 2D, kind.width() / 2D, car.speed, true));

            if (car.isWreck() && !car.towed)
            {
                /* First they jump back, and then they come to have a look */
                if (this.tick - car.wreckTick < 25) out.areas.add(new CrowdArea(CrowdArea.DANGER, car.x, car.y, car.z, 1D, 1D, 1D, 0D, 6D, true));
                else out.areas.add(new CrowdArea(CrowdArea.FOCUS, car.x, car.y + 1D, car.z, 1D, 1D, 1D, 0D, 18D, true));
            }
        }

        if (this.input == null) return;

        for (Zebra zebra : this.zebras)
        {
            out.signals.add(new Signal(zebra.x(), zebra.y(), zebra.z(), -zebra.dirZ(), zebra.dirX(), this.input.getHalfWidth(), STRIPES, this.mayWalk(zebra, this.tick)));
        }

        this.stops.introduce(out);
    }

    @Override
    public void log(int tick)
    {
        this.stops.log(tick);
    }

    @Override
    public void clear()
    {
        this.cars.clear();
        this.surroundings = Surroundings.NONE;
        this.holders = new int[0];
        this.since = new int[0];
        this.crossingKey = new double[0];
        this.crossings.clear();
        this.zebras.clear();
        this.stops.clear();
    }

    @Override
    public Object save()
    {
        return new State(copy(this.cars), this.holders.clone(), this.since.clone(), CrowdAct.copy(this.stops.people));
    }

    @Override
    public void restore(Object state)
    {
        State saved = (State) state;

        this.cars = copy(saved.cars());
        this.holders = saved.holders().clone();
        this.since = saved.since().clone();
        this.stops.people = CrowdAct.copy(saved.people());
    }

    private static List<TrafficCar> copy(List<TrafficCar> cars)
    {
        List<TrafficCar> list = new ArrayList<>(cars.size());

        for (TrafficCar car : cars) list.add(car.copy());

        return list;
    }

    @Override
    public void start(TrafficInput input, Ground ground)
    {
        this.cars.clear();
        this.input = input;
        this.ground = ground;
        this.tick = 0;
        this.findCrossings();
        this.findZebras();
        this.resize();

        if (!input.paths.isEmpty()) this.stops.step(0, input, ground, this.cars);
    }

    @Override
    public void step(int tick, TrafficInput input, Ground ground)
    {
        this.input = input;
        this.ground = ground;
        this.tick = tick;
        this.findCrossings();
        this.findZebras();

        for (TrafficCar car : this.cars)
        {
            car.keep();
        }

        this.resize();

        if (input.paths.isEmpty()) return;

        this.findPeople();
        this.takeTurns();
        this.haveAccidents();

        double[] wishes = new double[this.cars.size()];

        /* What everyone does is decided before anyone moves */
        for (int i = 0; i < wishes.length; i++)
        {
            if (this.cars.get(i).hiddenUntil == 0) wishes[i] = this.accelerate(this.cars.get(i));
        }

        for (int i = 0; i < wishes.length; i++)
        {
            TrafficCar car = this.cars.get(i);

            if (car.hiddenUntil != 0) this.arrive(car);
            else this.drive(car, wishes[i]);
        }

        this.stops.step(tick, input, ground, this.cars);
    }

    /* Coming and going */

    private void resize()
    {
        int count = this.input.paths.isEmpty() || this.input.kinds.isEmpty() ? 0 : Math.max(0, Math.min(MAX_CARS, this.input.count));

        while (this.cars.size() > count) this.cars.remove(this.cars.size() - 1);

        while (this.cars.size() < count)
        {
            TrafficCar car = new TrafficCar();

            car.index = this.cars.size();
            car.random = CrowdAgent.mix(this.input.seed * 0x9E3779B97F4A7C15L + car.index * 0xD1B54A32D192ED03L + 11L);
            this.roll(car);

            if (this.isAway(car))
            {
                car.fade = car.prevFade = 0F;
                car.hiddenUntil = this.tick + 1 + car.index % 40;
                this.cars.add(car);

                continue;
            }

            /* Spread over the whole road, as if they had been driving for a while */
            boolean found = false;

            for (int i = 0; i < 24 && !found; i++)
            {
                double length = this.getPath(car).getLength();
                double half = this.getKind(car).length() / 2D;

                car.distance = length <= half * 2D ? length / 2D : car.random(this.getPath(car).closed ? 0D : half, this.getPath(car).closed ? length : length - half);
                found = this.isFree(car, 2D + i * -0.02D) && !this.isOnCrossing(car);

                if (!found) this.pickLane(car);
            }

            this.cars.add(car);

            if (found)
            {
                car.speed = Math.min(this.getTopSpeed(car) * 0.8D, this.getCornerSpeed(car, car.distance)) / 20D;
                this.put(car, true);
            }
            else
            {
                /* It's full: this one comes in when there is room */
                car.fade = car.prevFade = 0F;
                car.hiddenUntil = this.tick + 1;
            }
        }
    }

    private void roll(TrafficCar car)
    {
        int total = 0;

        for (TrafficInput.Kind kind : this.input.kinds) total += Math.max(0, kind.weight());

        double at = car.random() * total;

        car.kind = 0;

        for (int i = 0; i < this.input.kinds.size(); i++)
        {
            at -= Math.max(0, this.input.kinds.get(i).weight());

            if (at < 0D)
            {
                car.kind = i;

                break;
            }
        }

        car.pace = 1D + car.random(-1D, 1D) * this.input.speedVariation;
        this.pickLane(car);
    }

    private void pickLane(TrafficCar car)
    {
        double total = 0D;

        for (CrowdPath path : this.input.paths) total += path.getLength();

        double at = car.random() * total;

        car.route = this.input.paths.size() - 1;

        for (int i = 0; i < this.input.paths.size(); i++)
        {
            at -= this.input.paths.get(i).getLength();

            if (at < 0D)
            {
                car.route = i;

                break;
            }
        }

        car.direction = car.random() < 0.5D || this.input.oneWay ? 1 : -1;
        car.lane = (int) (car.random() * Math.max(1, this.input.lanes));

        double room = Math.max(0D, this.input.laneWidth - this.getKind(car).width() - 0.5D) / 2D;

        car.drift = car.random(-1D, 1D) * (this.getKind(car).bike() ? room : Math.min(0.12D, room));
    }

    /** Whether it's one of those that stay in the garage at night. */
    private boolean isAway(TrafficCar car)
    {
        return this.input.night && (CrowdAgent.mix(car.index * 0x9E3779B97F4A7C15L + this.input.seed + 733L) >>> 40) / (double) (1 << 24) >= this.input.nightShare;
    }

    /** Somebody else drives in from the end of the road, as soon as there is room. */
    private void arrive(TrafficCar car)
    {
        car.fade = car.prevFade = 0F;

        if (this.tick < car.hiddenUntil) return;

        if (this.isAway(car))
        {
            car.hiddenUntil = this.tick + 30;

            return;
        }

        /* Not this lane? Then maybe another one */
        this.pickLane(car);

        CrowdPath path = this.getPath(car);
        double half = this.getKind(car).length() / 2D;

        if (path.closed) car.distance = car.random(0D, path.getLength());
        else car.distance = car.direction > 0 ? half * 0.2D : path.getLength() - half * 0.2D;

        if (this.input.stop || !this.isFree(car, 3D))
        {
            car.hiddenUntil = this.tick + 4 + (int) car.random(0D, 8D);

            return;
        }

        TrafficCar leader = this.getLeader(car);
        double speed = Math.min(this.getTopSpeed(car), this.getCornerSpeed(car, car.distance)) / 20D;

        if (leader != null) speed = Math.min(speed, leader.speed + Math.max(0D, this.getGap(car, leader) - 3D) * 0.02D);

        car.hiddenUntil = 0;
        car.speed = speed;
        car.way = 0D;
        car.waiting = 0;
        car.aside = 0F;
        this.forget(car);
        this.put(car, true);
    }

    private void leave(TrafficCar car)
    {
        car.fade = 0F;
        this.forget(car);
        car.generation += 1;
        this.roll(car);
        /* One tick longer than it takes, for the last bit of it to go */
        car.hiddenUntil = this.tick + 2 + (int) car.random(0D, 25D);
    }

    private boolean isFree(TrafficCar car, double margin)
    {
        CrowdPath path = this.getPath(car);

        for (TrafficCar other : this.cars)
        {
            if (other == car || other.hiddenUntil != 0 || !this.isSameLane(car, other)) continue;

            double distance = Math.abs(other.distance - car.distance);

            if (path.closed) distance = Math.min(distance, path.getLength() - distance);
            if (distance < (this.getKind(car).length() + this.getKind(other).length()) / 2D + this.input.gap * 0.7D + margin) return false;
        }

        return true;
    }

    /* Looking ahead */

    private TrafficInput.Kind getKind(TrafficCar car)
    {
        return this.input.kinds.get(Math.min(car.kind, this.input.kinds.size() - 1));
    }

    private CrowdPath getPath(TrafficCar car)
    {
        if (car.route >= this.input.paths.size()) car.route = this.input.paths.size() - 1;

        return this.input.paths.get(car.route);
    }

    private boolean isSameLane(TrafficCar a, TrafficCar b)
    {
        return a.route == b.route && a.direction == b.direction && a.lane == b.lane;
    }

    private double getTopSpeed(TrafficCar car)
    {
        return Math.max(0D, this.input.speed * car.pace * (this.input.rain ? 0.78D : 1D));
    }

    /** To the right of the way the route goes. */
    private double getOffset(TrafficCar car)
    {
        int lanes = Math.max(1, this.input.lanes);
        int lane = Math.min(car.lane, lanes - 1);

        /* Over to the edge for those with a siren */
        double aside = car.aside * (Math.max(0D, this.input.laneWidth - this.getKind(car).width()) / 2D + 0.7D);

        if (this.input.oneWay)
        {
            double middle = (lane - (lanes - 1) / 2D) * this.input.laneWidth;

            return middle + car.drift * (1D - car.aside) + aside * (middle < 0D ? -1D : 1D);
        }

        double offset = (lane + 0.5D) * this.input.laneWidth + car.drift * (1D - car.aside) + aside;

        /* Those who come the other way have their right on the other side */
        return offset * car.direction * (this.input.keepLeft ? -1D : 1D);
    }

    /** How fast the corner at this place can be taken, in blocks per second. */
    private double getCornerSpeed(TrafficCar car, double at)
    {
        CrowdPath path = this.getPath(car);

        Driving.sampleBeyond(path, at - 1.6D, this.sample);
        Driving.sampleBeyond(path, at + 1.6D, this.other);

        double turn = Math.abs(Math.atan2(this.sample[3] * this.other[4] - this.sample[4] * this.other[3], this.sample[3] * this.other[3] + this.sample[4] * this.other[4]));

        return turn < 0.01D ? 1000D : Math.max(1.6D, Math.sqrt(CORNERING * 3.2D / turn));
    }

    private double getGap(TrafficCar car, TrafficCar leader)
    {
        CrowdPath path = this.getPath(car);
        double distance = (leader.distance - car.distance) * car.direction;

        if (path.closed && distance < 0D) distance += path.getLength();

        return distance - (this.getKind(car).length() + this.getKind(leader).length()) / 2D;
    }

    private TrafficCar getLeader(TrafficCar car)
    {
        TrafficCar leader = null;
        CrowdPath path = this.getPath(car);
        double best = Double.MAX_VALUE;

        for (TrafficCar other : this.cars)
        {
            if (other == car || other.hiddenUntil != 0 || other.isWreck() || !this.isSameLane(car, other)) continue;

            double distance = (other.distance - car.distance) * car.direction;

            if (path.closed && distance < 0D) distance += path.getLength();

            if (distance > 0D && distance < best || distance == 0D && other.index < car.index && best > 0D)
            {
                best = distance;
                leader = other;
            }
        }

        return leader;
    }

    /** How hard to accelerate behind something that is this far ahead, the way people do it. */
    private static double follow(double speed, double wanted, double gap, double other, double still)
    {
        double free = wanted <= 0.01D ? -BRAKING : ACCELERATION * (1D - Math.pow(speed / wanted, 4D));

        if (gap > 200D) return Math.max(-BRAKING, free);

        double keep = still + Math.max(0D, speed * 0.9D + speed * (speed - other) / (2D * Math.sqrt(ACCELERATION * BRAKING)));
        double ratio = keep / Math.max(0.05D, gap);

        return Math.max(-EMERGENCY, Math.min(free, ACCELERATION * (1D - Math.pow(Math.min(1D, speed / Math.max(0.1D, wanted)), 4D) - ratio * ratio)));
    }

    /** What to do with the pedals, in blocks per second squared. */
    private double accelerate(TrafficCar car)
    {
        double speed = car.speed * 20D;
        double top = this.getTopSpeed(car);
        double half = this.getKind(car).length() / 2D;
        CrowdPath path = this.getPath(car);

        if (car.isWreck()) return 0D;
        if (this.input.stop) return Math.max(-BRAKING * 1.6D, -speed * 20D);

        /* Looks at the phone, or whatever it is that keeps it from braking */
        if (car.rams) return 0D;

        if (this.isPassed(car)) top *= 0.3D;

        /* Corners: slow enough in time */
        double look = Math.min(40D, speed * speed / (2D * BRAKING * 0.6D) + 3D);

        for (double ahead = 0D; ahead <= look; ahead += 1.5D)
        {
            double corner = this.getCornerSpeed(car, car.distance + ahead * car.direction);

            top = Math.min(top, Math.sqrt(corner * corner + 2D * BRAKING * 0.6D * ahead));
        }

        TrafficCar leader = this.getLeader(car);
        double result = follow(speed, top, leader == null ? 1000D : this.getGap(car, leader), leader == null ? 0D : leader.speed * 20D, this.input.gap);

        /* People on the road */
        double side = this.getOffset(car);
        double reach = this.getKind(car).width() / 2D + 0.15D;

        for (Person person : this.people.get(car.route))
        {
            double ahead = (person.at() - car.distance) * car.direction;

            if (path.closed && ahead < 0D) ahead += path.getLength();

            ahead -= half + person.length();

            if (ahead < -half - person.length() || ahead > 30D) continue;
            if (Math.abs(person.side() - side) > reach + person.width() && Math.abs(person.next() - side) > reach + person.width()) continue;

            result = Math.min(result, follow(speed, top, Math.max(0.05D, ahead), 0D, 1.3D));
        }

        /* Crossings that are somebody else's */
        for (int i = 0; i < this.crossings.size(); i++)
        {
            Crossing crossing = this.crossings.get(i);

            if (crossing.a != car.route && crossing.b != car.route) continue;

            double line = this.getLine(crossing, car);

            if (this.input.lights || line < -0.2D || line > 40D || this.mayPass(i, car, line, speed)) continue;

            result = Math.min(result, follow(speed, top, Math.max(0.05D, line), 0D, 0.8D));
        }

        result = Math.min(result, this.mindStripes(car, speed, top));
        result = Math.min(result, this.letPeopleOff(car, speed, top));

        /* Nobody drives into an explosion */
        for (List<CrowdArea> areas : List.of(this.input.areas, this.surroundings.areas))
        {
            for (CrowdArea area : areas)
            {
                if (area.type != CrowdArea.DANGER) continue;

                double dx = area.x - car.x;
                double dz = area.z - car.z;
                double distance = Math.hypot(dx, dz);
                double yaw = Math.toRadians(car.yaw);

                if (distance < area.radius + half && dx * -Math.sin(yaw) + dz * Math.cos(yaw) > 0D)
                {
                    result = Math.min(result, Math.max(-EMERGENCY, -speed * 20D));
                }
            }
        }

        return result;
    }

    /* Lights, stripes and stops */

    public TrafficInput getInput()
    {
        return this.input;
    }

    /** The height of the floor, for whatever stands next to the road. */
    public double findFloor(double x, double y, double z)
    {
        double floor = this.ground == null ? Double.NaN : this.ground.find(x, y, z);

        return Double.isNaN(floor) || Math.abs(floor - y) > 4D ? y : floor;
    }

    /** Where the stripes are: around crossings with lights, and wherever somebody has put them. */
    private void findZebras()
    {
        this.zebras.clear();

        if (this.input.lights)
        {
            for (int i = 0; i < this.crossings.size(); i++)
            {
                Crossing crossing = this.crossings.get(i);

                for (int route : new int[] {crossing.a, crossing.b})
                {
                    this.addZebra(route, crossing.from(route) - STRIPES - 0.3D, 1, i, true);
                    this.addZebra(route, crossing.to(route) + STRIPES + 0.3D, -1, i, true);
                }
            }
        }

        for (TrafficInput.Spot spot : this.input.spots)
        {
            if (spot.type() == TrafficInput.CROSSWALK && spot.active() && spot.route() < this.input.paths.size()) this.addZebra(spot.route(), spot.at(), 0, -1, spot.option());
        }
    }

    private void addZebra(int route, double at, int entry, int crossing, boolean lit)
    {
        CrowdPath path = this.input.paths.get(route);

        if (!path.closed && (at < STRIPES || at > path.getLength() - STRIPES)) return;

        path.sample(at, this.sample);
        this.zebras.add(new Zebra(route, path.wrap(at), this.sample[0], this.sample[1], this.sample[2], this.sample[3], this.sample[4], entry, crossing, lit));
    }

    /** The light for those who drive: one of those in {@link Lights}, or -1 when there is none. */
    public int getLight(Zebra zebra, int tick)
    {
        if (!zebra.lit()) return -1;
        if (zebra.crossing() < 0) return Lights.getSingle(tick, this.input.greenTicks);
        if (zebra.crossing() >= this.crossings.size()) return Lights.GREEN;

        return Lights.get(tick, this.input.greenTicks, this.crossings.get(zebra.crossing()).a == zebra.route());
    }

    public boolean mayWalk(Zebra zebra, int tick)
    {
        if (!zebra.lit()) return this.isSafe(zebra);
        if (zebra.crossing() < 0) return Lights.mayWalkSingle(tick, this.input.greenTicks);

        return zebra.crossing() < this.crossings.size() && Lights.mayWalk(tick, this.input.greenTicks, this.crossings.get(zebra.crossing()).a == zebra.route());
    }

    /** From the front of the car to where it has to stop. */
    private double getStopLine(Zebra zebra, TrafficCar car)
    {
        CrowdPath path = this.getPath(car);
        double line = (zebra.at() - car.distance) * car.direction;

        if (path.closed && line < -path.getLength() / 2D) line += path.getLength();

        return line - STRIPES - STOP_LINE - this.getKind(car).length() / 2D;
    }

    /** No light: only when everyone who comes has stopped, or is far enough away to do that. */
    private boolean isSafe(Zebra zebra)
    {
        for (TrafficCar car : this.cars)
        {
            if (car.hiddenUntil != 0 || car.route != zebra.route() || car.isWreck()) continue;

            double line = this.getStopLine(zebra, car);

            /* It has been waiting for long enough, so now it's its turn */
            if ((car.waiting > PATIENCE - 10 || this.tick < car.goUntil) && line > -STRIPES * 2D - this.getKind(car).length() && line < 1.5D) return false;
            if (car.speed < 0.03D) continue;

            double speed = car.speed * 20D;

            if (line > -this.getKind(car).length() - STRIPES * 2D - STOP_LINE && line < speed * speed / 6D + speed * 0.3D) return false;
        }

        return true;
    }

    /** Whether somebody wants to cross there, or is at it. */
    private boolean isUsed(Zebra zebra, boolean waiting)
    {
        double half = this.input.getHalfWidth();

        for (List<Obstacle> obstacles : List.of(this.surroundings.obstacles, this.input.obstacles))
        {
            for (Obstacle other : obstacles)
            {
                if (other.vehicle()) continue;

                double dx = other.x() - zebra.x();
                double dz = other.z() - zebra.z();
                double along = Math.abs(dx * zebra.dirX() + dz * zebra.dirZ());
                double across = Math.abs(dx * -zebra.dirZ() + dz * zebra.dirX());

                if (along < STRIPES + 0.8D && across < half + (waiting ? 2D : 0.1D) && Math.abs(other.y() - zebra.y()) < 3D) return true;
            }
        }

        return false;
    }

    /** Red lights, and people at the stripes. */
    private double mindStripes(TrafficCar car, double speed, double top)
    {
        double result = Double.MAX_VALUE;

        for (Zebra zebra : this.zebras)
        {
            if (zebra.route() != car.route || zebra.entry() != 0 && zebra.entry() != car.direction) continue;

            double line = this.getStopLine(zebra, car);

            if (line < -0.7D || line > 45D) continue;

            boolean stops;

            if (!zebra.lit())
            {
                boolean committed = line < speed * speed / (EMERGENCY * 0.9D);

                /* It has let enough people go first */
                if (car.waiting >= PATIENCE && !this.isUsed(zebra, false)) car.goUntil = this.tick + 70;

                stops = this.tick >= car.goUntil && this.isUsed(zebra, car.waiting < PATIENCE) && (!committed || speed < 0.5D) || this.tick < car.goUntil && speed < 0.5D && this.isUsed(zebra, false);
            }
            else
            {
                int light = this.getLight(zebra, this.tick);

                stops = light == Lights.RED || light == Lights.YELLOW && line > speed * speed / (BRAKING * 1.7D);

                if (!stops && zebra.crossing() >= 0) stops = !this.isCleared(this.crossings.get(zebra.crossing()), car, line);
            }

            if (stops) result = Math.min(result, follow(speed, top, Math.max(0.05D, line), 0D, 0.35D));
        }

        return result;
    }

    /** Green alone isn't enough: the others have to be gone, and there has to be a way out again. */
    private boolean isCleared(Crossing crossing, TrafficCar car, double line)
    {
        double speed = car.speed * 20D;

        if (speed > 1D && line < speed * speed / (EMERGENCY * 0.8D)) return true;

        for (TrafficCar other : this.cars)
        {
            if (other.route != car.route && this.isOn(crossing, other)) return false;
        }

        TrafficCar leader = this.getLeader(car);

        if (leader != null && leader.speed < 0.05D)
        {
            double size = crossing.to(car.route) - crossing.from(car.route) + STRIPES * 4D + STOP_LINE + 0.6D;

            return this.getGap(car, leader) > line + size + this.getKind(car).length() || this.getGap(car, leader) < line;
        }

        return true;
    }

    private boolean isOnSide(TrafficCar car, TrafficInput.Spot spot)
    {
        return this.input.oneWay || this.getOffset(car) * spot.side() >= 0D;
    }

    /** Stop where people wait, for as long as it takes them. */
    private double letPeopleOff(TrafficCar car, double speed, double top)
    {
        if (car.dwellUntil != 0)
        {
            if (this.tick < car.dwellUntil) return Math.max(-BRAKING, -speed * 20D);

            car.dwellUntil = 0;
        }

        double result = Double.MAX_VALUE;
        int carries = this.getKind(car).carries();

        if (carries == TrafficInput.NOBODY || car.fade < 1F) return result;

        for (int i = 0; i < this.input.spots.size(); i++)
        {
            TrafficInput.Spot spot = this.input.spots.get(i);

            if (spot.type() != TrafficInput.STOP || spot.route() != car.route || !this.isOnSide(car, spot)) continue;

            double line = (spot.at() - car.distance) * car.direction;

            if (this.getPath(car).closed && line < -this.getPath(car).getLength() / 2D) line += this.getPath(car).getLength();

            if (car.served == i + 1)
            {
                if (Math.abs(line) > 16D) car.served = 0;

                continue;
            }

            if (!spot.active() || line < -0.8D || line > 45D || carries == TrafficInput.SOMEONE && !(spot.option() && car.getTrait(17) < 0.45D)) continue;
            if (line < speed * speed / (EMERGENCY * 0.8D) - 0.3D && speed > 1D) continue;

            result = Math.min(result, follow(speed, top, Math.max(0.05D, line + 0.25D), 0D, 0.25D));

            if (line < 0.9D && speed < 0.4D)
            {
                car.served = i + 1;
                car.dwellFrom = this.tick;
                car.dwellUntil = this.tick + Math.max(20, spot.ticks());
            }
        }

        return result;
    }

    /** Whether someone with a siren is right behind it, or comes the other way. */
    private boolean isPassed(TrafficCar car)
    {
        boolean passed = false;
        double yaw = Math.toRadians(car.yaw);

        for (List<Obstacle> obstacles : List.of(this.surroundings.obstacles, this.input.obstacles))
        {
            for (Obstacle other : obstacles)
            {
                if (!other.siren() || other.speed() < 0.05D) continue;

                double dx = other.x() - car.x;
                double dz = other.z() - car.z;
                double along = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
                double across = dx * Math.cos(yaw) + dz * Math.sin(yaw);
                double same = other.dirX() * -Math.sin(yaw) + other.dirZ() * Math.cos(yaw);
                /* Until it's past, which it is on the other end when it comes the other way */
                boolean near = same > 0D ? along > -34D && along < 7D : along < 34D && along > -7D;

                if (near && Math.abs(across) < this.input.getHalfWidth() * 2D + 2D && Math.abs(same) > 0.5D) passed = true;
            }
        }

        car.aside += ((passed ? 1F : 0F) - car.aside) * 0.07F;

        if (car.aside < 0.002F) car.aside = 0F;

        return passed;
    }

    /* Accidents */

    private void forget(TrafficCar car)
    {
        car.crash = 0;
        car.rams = false;
        car.wreckTick = 0;
        car.towed = false;
        car.slideX = car.slideZ = 0D;
        car.spin = 0F;
        car.served = 0;
        car.dwellUntil = 0;
        car.goUntil = 0;
    }

    private double getAhead(TrafficCar car, double at)
    {
        CrowdPath path = this.getPath(car);
        double ahead = (at - car.distance) * car.direction;

        if (path.closed && ahead < 0D) ahead += path.getLength();

        return ahead - this.getKind(car).length() / 2D;
    }

    /** Someone gets it at every spot that is on, and the next one doesn't brake in time. */
    private void haveAccidents()
    {
        for (TrafficCar car : this.cars)
        {
            if (car.crash == 0) continue;

            TrafficInput.Spot spot = car.crash <= this.input.spots.size() ? this.input.spots.get(car.crash - 1) : null;

            if (spot != null && spot.type() == TrafficInput.CRASH && spot.active()) continue;

            if (car.isWreck()) car.towed = true;
            else this.forget(car);
        }

        for (int i = 0; i < this.input.spots.size(); i++)
        {
            TrafficInput.Spot spot = this.input.spots.get(i);

            if (spot.type() != TrafficInput.CRASH || !spot.active()) continue;

            TrafficCar first = null;
            double best = 200D;

            for (TrafficCar car : this.cars)
            {
                if (car.crash == i + 1 && car.hiddenUntil == 0 && !car.rams && !car.towed)
                {
                    first = car;
                    best = -1D;
                }
                else if (best >= 0D && car.crash == 0 && car.hiddenUntil == 0 && car.route == spot.route() && car.speed > 0.08D && car.dwellUntil == 0 && this.isOnSide(car, spot))
                {
                    double ahead = this.getAhead(car, spot.at());

                    if (ahead > 0.5D && ahead / car.speed < best)
                    {
                        best = ahead / car.speed;
                        first = car;
                    }
                }
            }

            if (first == null || first.isWreck()) continue;

            first.crash = i + 1;

            double ahead = this.getAhead(first, spot.at());

            if (ahead > 0.4D && ahead < 60D && first.speed > 0.02D) continue;

            /* Bang */
            TrafficCar next = null;
            double closest = 22D;

            for (TrafficCar car : this.cars)
            {
                if (car == first || car.hiddenUntil != 0 || car.isWreck() || car.speed < 0.06D || !this.isSameLane(car, first)) continue;

                double gap = this.getGap(car, first);

                if (gap >= 0D && gap < closest)
                {
                    closest = gap;
                    next = car;
                }
            }

            if (next != null)
            {
                next.crash = i + 1;
                next.rams = true;
            }

            double sign = first.getTrait(31) < 0.5D ? -1D : 1D;

            this.wreck(first, first.speed, (float) (sign * (4D + first.getTrait(32) * 6D)), sign * 0.25D);
        }

        /* Those who hit something, on purpose or because it slides into them */
        for (TrafficCar car : this.cars)
        {
            if (car.hiddenUntil != 0 || car.isWreck()) continue;

            for (TrafficCar other : this.cars)
            {
                if (!other.isWreck() || other.towed || other.fade < 0.9F) continue;

                boolean slides = Math.hypot(other.slideX, other.slideZ) > 0.03D;

                if (!car.rams && !slides || !this.touch(car, other, 0.02D)) continue;

                double yaw = Math.toRadians(car.yaw);
                double sign = other.spin < 0F ? 1D : -1D;

                /* What one of them loses, the other one gets */
                other.slideX += -Math.sin(yaw) * car.speed * 0.45D;
                other.slideZ += Math.cos(yaw) * car.speed * 0.45D;
                other.spin += (float) (-sign * car.speed * 14D);
                car.crash = other.crash;
                this.wreck(car, car.speed * 0.4D, (float) (sign * car.speed * 9D), sign * 0.1D);

                break;
            }

            if (car.rams && car.speed < 0.02D) car.rams = false;
        }
    }

    private boolean touch(TrafficCar a, TrafficCar b, double margin)
    {
        TrafficInput.Kind ka = this.getKind(a);
        TrafficInput.Kind kb = this.getKind(b);

        return Driving.touch(a, ka.length(), ka.width(), b, kb.length(), kb.width(), margin);
    }

    /** @param aside how much of its speed it goes off to the side with */
    private void wreck(TrafficCar car, double speed, float spin, double aside)
    {
        double yaw = Math.toRadians(car.yaw);

        car.wreckTick = Math.max(1, this.tick);
        car.rams = false;
        car.dwellUntil = 0;
        car.slideX = (-Math.sin(yaw) + Math.cos(yaw) * aside) * speed;
        car.slideZ = (Math.cos(yaw) + Math.sin(yaw) * aside) * speed;
        car.spin = spin;
        car.speed = 0D;
    }

    /** Slides on until it lies still. */
    private void slide(TrafficCar car)
    {
        double speed = Math.hypot(car.slideX, car.slideZ);
        CrowdPath path = this.getPath(car);

        car.x += car.slideX;
        car.z += car.slideZ;
        car.way += speed * 0.3D;
        car.yaw += car.spin;
        car.slideX *= 0.89D;
        car.slideZ *= 0.89D;
        car.spin *= 0.89F;

        if (speed < 0.004D) car.slideX = car.slideZ = 0D;
        if (Math.abs(car.spin) < 0.05F) car.spin = 0F;

        car.distance = path.project(car.x, car.z);
        path.sample(car.distance, this.sample);

        double floor = Driving.getFloor(this.ground, car.x, car.y, car.z, this.ground == Ground.FLAT ? car.y : this.sample[1]);

        car.y += Math.max(-0.3D, Math.min(0.3D, floor - car.y)) * 0.5D;

        /* It jumps when it's hit, and stays down on one side */
        double jolt = Math.max(0D, 1D - (this.tick - car.wreckTick) / 9D);

        car.pitch += (float) ((-jolt * 5D + (car.getTrait(33) < 0.5D ? -1.6D : 0.8D)) - car.pitch) * 0.4F;
        car.roll += (float) ((car.spin * 0.7D + (car.getTrait(34) - 0.5D) * 5D) - car.roll) * 0.3F;
        car.steer += (float) ((car.getTrait(35) - 0.5D) * 50D - car.steer) * 0.3F;
        car.brake = this.tick / 8 % 2 == 0 ? 1F : 0F;

        if (car.towed)
        {
            car.fade = Math.max(0F, car.fade - 1F / Math.max(1, this.input.fadeTicks));

            if (car.fade <= 0F) this.leave(car);
        }
        else
        {
            car.fade = Math.min(1F, car.fade + 0.1F);
        }
    }

    /* Crossings */

    /** From the front of the car to where a crossing starts; negative when it's already on it. */
    private double getLine(Crossing crossing, TrafficCar car)
    {
        double start = car.direction > 0 ? crossing.from(car.route) : crossing.to(car.route);
        double line = (start - car.distance) * car.direction;
        CrowdPath path = this.getPath(car);

        if (path.closed)
        {
            double size = crossing.to(car.route) - crossing.from(car.route);

            if (line < -size - this.getKind(car).length()) line += path.getLength();
        }

        return line - this.getKind(car).length() / 2D;
    }

    private boolean isOn(Crossing crossing, TrafficCar car)
    {
        if (car.hiddenUntil != 0 || crossing.a != car.route && crossing.b != car.route) return false;

        double line = this.getLine(crossing, car);
        double size = crossing.to(car.route) - crossing.from(car.route);

        return line <= 0D && line > -size - this.getKind(car).length();
    }

    private boolean isOnCrossing(TrafficCar car)
    {
        for (Crossing crossing : this.crossings)
        {
            if (crossing.a != car.route && crossing.b != car.route) continue;

            double line = this.getLine(crossing, car);

            /* Or too close to it to stop when it isn't its turn */
            if (this.isOn(crossing, car) || line > 0D && line < 7D) return true;
        }

        return false;
    }

    private boolean mayPass(int index, TrafficCar car, double line, double speed)
    {
        Crossing crossing = this.crossings.get(index);

        if (this.holders[index] != car.route) return false;
        if (this.isCommitted(car, line)) return true;

        if (this.tick - this.since[index] > TURN && this.isWanted(crossing, crossing.a == car.route ? crossing.b : crossing.a)) return false;

        /* Not without a way off it again */
        TrafficCar leader = this.getLeader(car);

        if (leader != null && leader.speed < 0.05D)
        {
            double size = crossing.to(car.route) - crossing.from(car.route);

            return this.getGap(car, leader) > line + size + this.getKind(car).length();
        }

        return true;
    }

    /** Too close and too fast to stop in front of the crossing. */
    private boolean isCommitted(TrafficCar car, double line)
    {
        double speed = car.speed * 20D;

        return line < speed * speed / (EMERGENCY * 0.8D);
    }

    private boolean isWanted(Crossing crossing, int route)
    {
        for (TrafficCar car : this.cars)
        {
            if (car.hiddenUntil != 0 || car.route != route) continue;

            double line = this.getLine(crossing, car);

            if (line > -0.5D && line < 6D + car.speed * 40D) return true;
        }

        return false;
    }

    private void takeTurns()
    {
        for (int i = 0; i < this.crossings.size(); i++)
        {
            Crossing crossing = this.crossings.get(i);
            boolean a = false;
            boolean b = false;

            for (TrafficCar car : this.cars)
            {
                if (!this.isOn(crossing, car) && !this.isComing(i, crossing, car)) continue;

                if (car.route == crossing.a) a = true;
                else b = true;
            }

            int holder = this.holders[i];

            if (holder == crossing.a && a || holder == crossing.b && b) continue;

            if (a != b)
            {
                /* Somebody is on it who shouldn't be, so let them off */
                this.hold(i, a ? crossing.a : crossing.b);

                continue;
            }

            boolean wantsA = this.isWanted(crossing, crossing.a);
            boolean wantsB = this.isWanted(crossing, crossing.b);
            boolean over = this.tick - this.since[i] > TURN;

            if (holder == crossing.a && wantsA && !(over && wantsB)) continue;
            if (holder == crossing.b && wantsB && !(over && wantsA)) continue;

            int next = wantsA && !(wantsB && holder == crossing.a) ? crossing.a : wantsB ? crossing.b : -1;

            if (next != holder) this.hold(i, next);
            else if (over) this.since[i] = this.tick;
        }
    }

    /** Whether it was let through, and can't be stopped any more. */
    private boolean isComing(int index, Crossing crossing, TrafficCar car)
    {
        if (car.hiddenUntil != 0 || this.holders[index] != car.route) return false;

        double line = this.getLine(crossing, car);

        return line > 0D && line < 20D && this.isCommitted(car, line);
    }

    private void hold(int index, int route)
    {
        this.holders[index] = route;
        this.since[index] = this.tick;
    }

    /** Only when the roads have moved: they rarely do. */
    private void findCrossings()
    {
        double[] key = this.getRoadKey();

        if (Arrays.equals(key, this.crossingKey)) return;

        this.crossingKey = key;
        this.crossings = new ArrayList<>();

        double range = this.input.getHalfWidth() * 2D - 0.3D;

        for (int a = 0; a < this.input.paths.size(); a++)
        {
            for (int b = a + 1; b < this.input.paths.size(); b++)
            {
                this.findCrossings(a, b, range);
            }
        }

        if (this.holders.length != this.crossings.size())
        {
            this.holders = new int[this.crossings.size()];
            this.since = new int[this.crossings.size()];
            Arrays.fill(this.holders, -1);
        }
    }

    private double[] getRoadKey()
    {
        int size = 0;

        for (CrowdPath path : this.input.paths) size += path.getSamples() * 2;

        double[] key = new double[size + 1];
        int i = 0;

        key[i++] = this.input.getHalfWidth();

        for (CrowdPath path : this.input.paths)
        {
            for (int j = 0; j < path.getSamples(); j++)
            {
                key[i++] = path.getX(j);
                key[i++] = path.getZ(j);
            }
        }

        return key;
    }

    private void findCrossings(int a, int b, double range)
    {
        CrowdPath first = this.input.paths.get(a);
        CrowdPath second = this.input.paths.get(b);
        double from = -1D;
        double low = 0D;
        double high = 0D;
        int steps = Math.max(2, (int) Math.ceil(first.getLength()));

        for (int i = 0; i <= steps; i++)
        {
            double at = first.getLength() * i / steps;

            first.sample(at, this.sample);

            double other = second.project(this.sample[0], this.sample[2]);

            second.sample(other, this.other);

            boolean near = Math.hypot(this.sample[0] - this.other[0], this.sample[2] - this.other[2]) < range / 2D + 0.6D && Math.abs(this.sample[1] - this.other[1]) < 3D;

            if (near && from < 0D)
            {
                from = at;
                low = high = other;
            }

            if (near)
            {
                low = Math.min(low, other);
                high = Math.max(high, other);
            }

            if (from >= 0D && (!near || i == steps))
            {
                low = this.extend(second, first, low, -0.5D, range);
                high = this.extend(second, first, high, 0.5D, range);

                /* Roads that run along each other for long don't cross, someone just drew them that way */
                if (at - from < 30D && high - low < 30D)
                {
                    this.crossings.add(new Crossing(a, from - 0.8D, at + 0.8D, b, low - 0.8D, high + 0.8D));
                }

                from = -1D;
            }
        }
    }

    /** Go on along the other route for as long as it's near the first one. */
    private double extend(CrowdPath path, CrowdPath first, double at, double step, double range)
    {
        for (int i = 0; i < 100; i++)
        {
            double next = at + step;

            if (next < 0D || next > path.getLength()) break;

            path.sample(next, this.sample);
            first.sample(first.project(this.sample[0], this.sample[2]), this.other);

            if (Math.hypot(this.sample[0] - this.other[0], this.sample[2] - this.other[2]) >= range / 2D + 0.6D) break;

            at = next;
        }

        return at;
    }

    /* People */

    private void findPeople()
    {
        this.people.clear();

        for (CrowdPath path : this.input.paths)
        {
            List<Person> list = new ArrayList<>();
            double reach = this.input.getHalfWidth() + 1.5D;

            for (List<Obstacle> obstacles : List.of(this.surroundings.obstacles, this.input.obstacles))
            {
                for (Obstacle obstacle : obstacles)
                {
                    double at = path.project(obstacle.x(), obstacle.z());

                    path.sample(at, this.sample);

                    double dx = obstacle.x() - this.sample[0];
                    double dz = obstacle.z() - this.sample[2];

                    if (Math.hypot(dx, dz) > reach || Math.abs(obstacle.y() - this.sample[1]) > 4D) continue;

                    /* Those with a siren go past, so only the ones that cross are in the way */
                    if (obstacle.siren() && Math.abs(obstacle.dirX() * this.sample[3] + obstacle.dirZ() * this.sample[4]) > 0.6D) continue;

                    double side = dx * -this.sample[4] + dz * this.sample[3];
                    double going = (obstacle.dirX() * -this.sample[4] + obstacle.dirZ() * this.sample[3]) * obstacle.speed();

                    list.add(new Person(at, side, side + going * 14D, obstacle.vehicle() ? obstacle.halfWidth() : 0D, obstacle.vehicle() ? obstacle.halfLength() : 0.3D));
                }
            }

            /* Wrecks take up more than their lane */
            for (TrafficCar car : this.cars)
            {
                if (!car.isWreck() || car.hiddenUntil != 0) continue;

                double at = path.project(car.x, car.z);

                path.sample(at, this.sample);

                double dx = car.x - this.sample[0];
                double dz = car.z - this.sample[2];
                double yaw = Math.toRadians(car.yaw);
                double length = this.getKind(car).length() / 2D;
                double width = this.getKind(car).width() / 2D;
                double along = Math.abs(-Math.sin(yaw) * this.sample[3] + Math.cos(yaw) * this.sample[4]);
                double across = Math.sqrt(Math.max(0D, 1D - along * along));
                double side = dx * -this.sample[4] + dz * this.sample[3];

                if (Math.hypot(dx, dz) > reach + length) continue;

                list.add(new Person(at, side, side, length * along + width * across + 0.3D, length * across + width * along));
            }

            this.people.add(list);
        }

        for (List<Person> list : this.people)
        {
            Collections.sort(list, Comparator.comparingDouble(Person::at));
        }
    }

    /* Driving */

    private void drive(TrafficCar car, double acceleration)
    {
        if (car.isWreck())
        {
            this.slide(car);

            return;
        }

        double before = car.speed;

        car.speed = Math.max(0D, car.speed + acceleration / 400D);

        if (car.speed < 0.002D && acceleration <= 0D) car.speed = 0D;

        CrowdPath path = this.getPath(car);

        car.distance += car.speed * car.direction;
        car.way += car.speed;
        car.waiting = car.speed < 0.01D ? car.waiting + 1 : 0;

        if (path.closed) car.distance = path.wrap(car.distance);

        double change = (car.speed - before) * 400D;

        car.brake += ((change < -0.6D || car.speed < 0.01D ? 1F : 0F) - car.brake) * 0.4F;
        this.put(car, false);

        /* The nose goes down when it brakes; the weight of it comes on top of the slope from put() */
        float lean = (float) Math.max(-3.2D, Math.min(2.2D, change * 0.32D));

        car.pitch += lean;

        float fade = 1F;

        if (!path.closed)
        {
            double gone = car.direction > 0 ? car.distance : path.getLength() - car.distance;
            double left = path.getLength() - gone;
            double pace = Math.max(car.speed, 0.08D) * Math.max(1, this.input.fadeTicks);

            fade = (float) Math.max(0D, Math.min(1D, Math.min((gone + 0.4D) / pace, left / pace)));

            /* Those that wait near the end don't stay half gone */
            fade = Math.min(fade, car.fade + 1F / Math.max(1, this.input.fadeTicks));

            if (left <= 0.01D)
            {
                this.leave(car);

                return;
            }
        }

        car.fade = fade;
    }

    private void put(TrafficCar car, boolean fresh)
    {
        TrafficInput.Kind kind = this.getKind(car);

        Driving.place(car, this.getPath(car), this.getOffset(car), kind.length(), kind.bike(), this.ground, fresh, this.place);
    }
}
