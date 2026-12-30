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

    private record State(List<TrafficCar> cars, int[] holders, int[] since)
    {}

    /** Someone on the road: how far along the route, how far to the side, and where that is going to be */
    private record Person(double at, double side, double next)
    {}

    public List<TrafficCar> cars = new ArrayList<>();

    /** Which route may use a crossing, or -1, and since when */
    private int[] holders = new int[0];
    private int[] since = new int[0];

    private final double[] sample = new double[5];
    private final double[] other = new double[5];
    private final double[] place = new double[5];

    private TrafficInput input;
    private Ground ground;
    private int tick;

    private List<Obstacle> obstacles = List.of();
    private List<CrowdArea> areas = List.of();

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
    public void meet(List<Obstacle> obstacles, List<CrowdArea> areas)
    {
        this.obstacles = obstacles;
        this.areas = areas;
    }

    @Override
    public void addObstacles(List<Obstacle> out)
    {
        for (TrafficCar car : this.cars)
        {
            if (car.hiddenUntil != 0 || car.fade < 0.3F) continue;

            TrafficInput.Kind kind = this.getKind(car);
            double yaw = Math.toRadians(car.yaw);

            out.add(new Obstacle(car.x, car.y, car.z, -Math.sin(yaw), Math.cos(yaw), kind.length() / 2D, kind.width() / 2D, car.speed, true));
        }
    }

    @Override
    public void log(int tick)
    {}

    @Override
    public void clear()
    {
        this.cars.clear();
        this.obstacles = List.of();
        this.areas = List.of();
        this.holders = new int[0];
        this.since = new int[0];
        this.crossingKey = new double[0];
        this.crossings.clear();
    }

    @Override
    public Object save()
    {
        return new State(copy(this.cars), this.holders.clone(), this.since.clone());
    }

    @Override
    public void restore(Object state)
    {
        State saved = (State) state;

        this.cars = copy(saved.cars());
        this.holders = saved.holders().clone();
        this.since = saved.since().clone();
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
        this.resize();
    }

    @Override
    public void step(int tick, TrafficInput input, Ground ground)
    {
        this.input = input;
        this.ground = ground;
        this.tick = tick;
        this.findCrossings();

        for (TrafficCar car : this.cars)
        {
            car.prevX = car.x;
            car.prevY = car.y;
            car.prevZ = car.z;
            car.prevYaw = car.yaw;
            car.prevPitch = car.pitch;
            car.prevRoll = car.roll;
            car.prevWay = car.way;
            car.prevSteer = car.steer;
            car.prevBrake = car.brake;
            car.prevFade = car.fade;
        }

        this.resize();

        if (input.paths.isEmpty()) return;

        this.findPeople();
        this.takeTurns();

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

    /** Somebody else drives in from the end of the road, as soon as there is room. */
    private void arrive(TrafficCar car)
    {
        car.fade = car.prevFade = 0F;

        if (this.tick < car.hiddenUntil) return;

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
        this.put(car, true);
    }

    private void leave(TrafficCar car)
    {
        car.fade = 0F;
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
        return Math.max(0D, this.input.speed * car.pace);
    }

    /** To the right of the way the route goes. */
    private double getOffset(TrafficCar car)
    {
        int lanes = Math.max(1, this.input.lanes);
        int lane = Math.min(car.lane, lanes - 1);

        if (this.input.oneWay) return (lane - (lanes - 1) / 2D) * this.input.laneWidth + car.drift;

        double offset = (lane + 0.5D) * this.input.laneWidth + car.drift;

        /* Those who come the other way have their right on the other side */
        return offset * car.direction * (this.input.keepLeft ? -1D : 1D);
    }

    /** A place along a route, which goes straight on past its ends. */
    private static void sampleBeyond(CrowdPath path, double at, double[] out)
    {
        path.sample(at, out);

        if (path.closed) return;

        double over = at < 0D ? at : at > path.getLength() ? at - path.getLength() : 0D;

        out[0] += out[3] * over;
        out[2] += out[4] * over;
    }

    /** How fast the corner at this place can be taken, in blocks per second. */
    private double getCornerSpeed(TrafficCar car, double at)
    {
        CrowdPath path = this.getPath(car);

        sampleBeyond(path, at - 1.6D, this.sample);
        sampleBeyond(path, at + 1.6D, this.other);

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
            if (other == car || other.hiddenUntil != 0 || !this.isSameLane(car, other)) continue;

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

        if (this.input.stop) return Math.max(-BRAKING * 1.6D, -speed * 20D);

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
        double reach = this.getKind(car).width() / 2D + 0.45D;

        for (Person person : this.people.get(car.route))
        {
            double ahead = (person.at() - car.distance) * car.direction;

            if (path.closed && ahead < 0D) ahead += path.getLength();

            ahead -= half;

            if (ahead < -half || ahead > 30D) continue;
            if (Math.abs(person.side() - side) > reach && Math.abs(person.next() - side) > reach) continue;

            result = Math.min(result, follow(speed, top, Math.max(0.05D, ahead), 0D, 1.3D));
        }

        /* Crossings that are somebody else's */
        for (int i = 0; i < this.crossings.size(); i++)
        {
            Crossing crossing = this.crossings.get(i);

            if (crossing.a != car.route && crossing.b != car.route) continue;

            double line = this.getLine(crossing, car);

            if (line < -0.2D || line > 40D || this.mayPass(i, car, line, speed)) continue;

            result = Math.min(result, follow(speed, top, Math.max(0.05D, line), 0D, 0.8D));
        }

        /* Nobody drives into an explosion */
        for (List<CrowdArea> areas : List.of(this.input.areas, this.areas))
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

            for (List<Obstacle> obstacles : List.of(this.obstacles, this.input.obstacles))
            {
                for (Obstacle obstacle : obstacles)
                {
                    double at = path.project(obstacle.x(), obstacle.z());

                    path.sample(at, this.sample);

                    double dx = obstacle.x() - this.sample[0];
                    double dz = obstacle.z() - this.sample[2];

                    if (Math.hypot(dx, dz) > reach || Math.abs(obstacle.y() - this.sample[1]) > 4D) continue;

                    double side = dx * -this.sample[4] + dz * this.sample[3];
                    double going = (obstacle.dirX() * -this.sample[4] + obstacle.dirZ() * this.sample[3]) * obstacle.speed();

                    list.add(new Person(at, side, side + going * 14D));
                }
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

    /** Put it on the road where it has got to, on all of its wheels. */
    private void put(TrafficCar car, boolean fresh)
    {
        CrowdPath path = this.getPath(car);
        TrafficInput.Kind kind = this.getKind(car);
        double axle = kind.length() * 0.31D;
        double side = this.getOffset(car);

        this.getPlace(path, car.distance + axle * car.direction, side, this.place);

        double frontX = this.place[0];
        double frontZ = this.place[2];
        double front = this.place[1];

        this.getPlace(path, car.distance - axle * car.direction, side, this.place);

        double backX = this.place[0];
        double backZ = this.place[2];
        double back = this.place[1];

        front = this.getFloor(frontX, fresh ? front : car.frontY, frontZ, front);
        back = this.getFloor(backX, fresh ? back : car.backY, backZ, back);

        car.frontY = fresh ? front : car.frontY + Math.max(-0.35D, Math.min(0.35D, front - car.frontY)) * 0.6D;
        car.backY = fresh ? back : car.backY + Math.max(-0.35D, Math.min(0.35D, back - car.backY)) * 0.6D;

        float yaw = (float) Math.toDegrees(Math.atan2(-(frontX - backX), frontZ - backZ));

        car.x = (frontX + backX) / 2D;
        car.y = (car.frontY + car.backY) / 2D;
        car.z = (frontZ + backZ) / 2D;
        car.pitch = (float) Math.toDegrees(Math.atan2(car.frontY - car.backY, axle * 2D));

        /* How sharp the corner is, looking a bit further than the front wheels */
        sampleBeyond(path, car.distance + (axle + 1.2D) * car.direction, this.sample);

        double ahead = Math.toDegrees(Math.atan2(-this.sample[3] * car.direction, this.sample[4] * car.direction));
        float turn = (float) Math.max(-32D, Math.min(32D, wrap(ahead - yaw) * 1.5D));
        double rate = fresh ? 0D : Math.toRadians(wrap(yaw - car.yaw)) * 20D;
        double force = rate * car.speed * 20D;
        float roll = (float) (kind.bike() ? Math.toDegrees(Math.atan2(force, 9.8D)) * 1.1D : -force * 0.7D);

        car.steer += (turn - car.steer) * (fresh ? 1F : 0.3F);
        car.roll += (Math.max(-38F, Math.min(38F, roll)) - car.roll) * 0.25F;
        /* Kept from jumping from one end of the circle to the other, as it is blended with the last one */
        car.yaw = fresh ? yaw : car.yaw + (float) wrap(yaw - car.yaw);

        if (fresh)
        {
            car.prevX = car.x;
            car.prevY = car.y;
            car.prevZ = car.z;
            car.prevYaw = car.yaw;
            car.prevPitch = car.pitch;
            car.prevRoll = car.roll = 0F;
            car.prevSteer = car.steer;
            car.prevWay = car.way;
        }
    }

    private void getPlace(CrowdPath path, double at, double side, double[] out)
    {
        sampleBeyond(path, path.closed ? path.wrap(at) : at, out);

        out[0] += -out[4] * side;
        out[2] += out[3] * side;
    }

    private double getFloor(double x, double from, double z, double fallback)
    {
        if (this.ground == Ground.FLAT) return fallback;

        /* What the route says counts when the road goes over or under something */
        double floor = this.ground.find(x, Math.abs(from - fallback) > 2.5D ? fallback : from, z);

        return Double.isNaN(floor) || Math.abs(floor - fallback) > 4D ? fallback : floor;
    }

    private static double wrap(double angle)
    {
        angle = (angle + 180D) % 360D;

        return angle < 0D ? angle + 180D : angle - 180D;
    }
}
