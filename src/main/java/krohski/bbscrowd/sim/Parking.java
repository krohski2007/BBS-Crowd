package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds places for cars that stop in a hurry around someone, and a way to each of them.
 *
 * <p>It tries a number of places and takes the best one a car can really get to: on the ground, not
 * through walls, and without turning on the spot. Out in the open they end up all over the place, in
 * a street across the lanes, and in an alley there is nothing left but one behind the other.</p>
 */
public final class Parking
{
    private static final int TRIES = 90;
    /** The tightest corner a car can take, in radians per block */
    private static final double TURN = 0.34D;
    /** A curb is fine, a wall isn't */
    private static final double STEP = 1.05D;

    private final CrowdPath road;
    private final Ground ground;
    private final double length;
    private final double width;
    private final double scatter;
    private final long seed;

    /* Who they're here for */
    private double x, y, z;
    private final double backX, backZ;
    private final double at;
    /** Nothing on wheels gets closer than this */
    private final double keep;

    private final List<TrafficCar> parked = new ArrayList<>();
    private final Map<Long, Double> floors = new HashMap<>();
    private final double[] sample = new double[5];
    private double cost;
    private double sharpest;

    /**
     * @param at how far along the road the one is who has been stopped
     * @param scatter from 0, which is in line, to 1
     */
    public Parking(CrowdPath road, double at, double keep, double length, double width, double scatter, long seed, Ground ground)
    {
        this.road = road;
        this.at = at;
        this.keep = keep;
        this.length = length;
        this.width = width;
        this.scatter = Math.max(0D, Math.min(1D, scatter));
        this.seed = seed;
        this.ground = ground;

        Driving.sampleBeyond(road, road.closed ? road.wrap(at) : at, this.sample);

        this.x = this.sample[0];
        this.z = this.sample[2];

        double floor = ground.find(this.x, this.sample[1], this.z);

        this.y = Double.isNaN(floor) ? this.sample[1] : floor;
        this.backX = -this.sample[3];
        this.backZ = -this.sample[4];
    }

    /** It's about somebody next to the road, and not on it. */
    public Parking around(double x, double y, double z)
    {
        this.x = x;
        this.y = y;
        this.z = z;

        return this;
    }

    /** A way from where the car is to its place, or null when there is none for it. */
    public CrowdPath find(TrafficCar car)
    {
        CrowdAgent dice = new CrowdAgent();
        CrowdPath best = null;
        TrafficCar place = null;
        double score = Double.MAX_VALUE;

        dice.random = CrowdAgent.mix(this.seed * 0x9E3779B97F4A7C15L + car.index * 0xD1B54A32D192ED03L + 71L);

        for (int i = 0; i < TRIES * 2; i++)
        {
            /* Somewhere around, or when there is no room for that, somewhere on the road */
            if (i == TRIES && best != null) break;

            TrafficCar spot = i < TRIES ? this.pickAround(car.index, dice) : this.pickBehind(car.index, dice, (i - TRIES) / (double) TRIES);

            this.cost = dice.random() * 2.5D - this.scatter * this.getOdds(spot);

            if (Double.isNaN(this.stand(spot.x, spot.z, spot.yaw, Double.NaN))) continue;

            CrowdPath path = this.connect(car, spot, dice.random(0.6D, 1.4D));

            if (path != null && this.cost < score)
            {
                score = this.cost;
                best = path;
                place = spot;
            }
        }

        if (place != null) this.parked.add(place);

        return best;
    }

    /** How much better it looks for not standing the way of the road, nor the way another one does. */
    private double getOdds(TrafficCar spot)
    {
        double odds = Math.min(65D, Math.abs(Driving.wrap(spot.yaw - Driving.getYaw(-this.backX, -this.backZ)))) / 65D * 7D;
        double other = 90D;

        for (TrafficCar car : this.parked) other = Math.min(other, Math.abs(Driving.wrap(spot.yaw - car.yaw)));

        return odds + Math.min(45D, other) / 45D * 5D;
    }

    private TrafficCar pickAround(int index, CrowdAgent dice)
    {
        TrafficCar spot = new TrafficCar();
        double wide = 22D + 118D * this.scatter;
        double side = dice.random() < 0.5D ? -1D : 1D;
        /* The first one cuts them off, the others stay on the side they come from */
        double angle = Math.toRadians(side * (index == 0 && this.scatter > 0.35D ? dice.random(45D, wide) : dice.random(0D, wide * 0.72D)));
        double far = this.keep + this.length * 0.5D + index * (2.6D - this.scatter * 1.5D) + dice.random(0D, 3.2D);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        spot.x = this.x + (this.backX * cos - this.backZ * sin) * far;
        spot.z = this.z + (this.backZ * cos + this.backX * sin) * far;

        double facing = Driving.getYaw(this.x - spot.x, this.z - spot.z);
        double turn = 8D + 62D * this.scatter;

        spot.yaw = (float) (facing + dice.random(-turn, turn));

        return spot;
    }

    private TrafficCar pickBehind(int index, CrowdAgent dice, double despair)
    {
        TrafficCar spot = new TrafficCar();
        double way = this.at - this.keep - this.length * 0.5D - index * (this.length + 1.3D) - dice.random(0D, 1.5D + despair * 4D);
        double side = dice.random(-1.7D, 1.7D) * (1D - despair * 0.6D);

        Driving.sampleBeyond(this.road, this.road.closed ? this.road.wrap(way) : way, this.sample);
        spot.x = this.sample[0] - this.sample[4] * side;
        spot.z = this.sample[2] + this.sample[3] * side;
        spot.yaw = (float) (Driving.getYaw(this.sample[3], this.sample[4]) + dice.random(-1D, 1D) * (4D + 20D * this.scatter) * (1D - despair));

        return spot;
    }

    /**
     * Whether a car fits here.
     *
     * @param last how high it was a moment ago
     * @return how high it stands, or NaN when it doesn't
     */
    private double stand(double x, double z, double degrees, double last)
    {
        double yaw = Math.toRadians(degrees);
        double dirX = -Math.sin(yaw);
        double dirZ = Math.cos(yaw);
        double dx = this.x - x;
        double dz = this.z - z;
        /* From the one in the middle to the side of the car */
        double along = Math.max(0D, Math.abs(dx * dirX + dz * dirZ) - this.length / 2D);
        double across = Math.max(0D, Math.abs(-dx * dirZ + dz * dirX) - this.width / 2D);

        if (Math.hypot(along, across) < this.keep) return Double.NaN;

        double middle = this.getFloor(x, z);

        if (Double.isNaN(middle) || !Double.isNaN(last) && Math.abs(middle - last) > STEP) return Double.NaN;

        for (int i = 0; i < 6; i++)
        {
            double forward = (i / 2 - 1) * (this.length / 2D);
            double right = (i % 2 * 2 - 1) * (this.width / 2D + 0.1D);
            double floor = this.getFloor(x + dirX * forward - dirZ * right, z + dirZ * forward + dirX * right);

            if (Double.isNaN(floor) || Math.abs(floor - middle) > STEP) return Double.NaN;

            this.cost += Math.abs(floor - middle) * 0.12D;
        }

        TrafficCar here = new TrafficCar();

        here.x = x;
        here.z = z;
        here.yaw = (float) degrees;

        for (TrafficCar other : this.parked)
        {
            if (Math.hypot(other.x - x, other.z - z) < this.length * 1.6D && Driving.touch(here, this.length, this.width, other, this.length, this.width, -0.2D)) return Double.NaN;
        }

        return middle;
    }

    private double getFloor(double x, double z)
    {
        if (this.ground == Ground.FLAT) return this.y;

        long key = (long) Math.floor(x) << 32 ^ (long) Math.floor(z) & 0xffffffffL;
        Double floor = this.floors.get(key);

        if (floor == null)
        {
            floor = this.ground.find(x, this.y, z);
            this.floors.put(key, floor);
        }

        return floor;
    }

    /** Along the road for as long as it's far, and then in one turn to the place. */
    private CrowdPath connect(TrafficCar car, TrafficCar spot, double bend)
    {
        List<double[]> points = new ArrayList<>();
        double reach = Math.hypot(spot.x - this.x, spot.z - this.z);
        double leave = this.at - reach - 11D * bend;
        double yaw = Math.toRadians(car.yaw);
        double fromX = car.x;
        double fromZ = car.z;
        double fromDirX = -Math.sin(yaw);
        double fromDirZ = Math.cos(yaw);

        points.add(new double[] {car.x, car.y, car.z});

        if (leave > car.distance + 1.5D)
        {
            for (double way = car.distance + 1.5D; way < leave; way += 1D)
            {
                Driving.sampleBeyond(this.road, this.road.closed ? this.road.wrap(way) : way, this.sample);

                double drift = car.drift * Math.max(0D, 1D - (way - car.distance) / 10D);

                points.add(new double[] {this.sample[0] - this.sample[4] * drift, this.sample[1], this.sample[2] + this.sample[3] * drift});
                fromX = points.get(points.size() - 1)[0];
                fromZ = points.get(points.size() - 1)[2];
                fromDirX = this.sample[3];
                fromDirZ = this.sample[4];
            }

            for (double[] point : points)
            {
                for (TrafficCar other : this.parked)
                {
                    /* Someone has blocked the road */
                    if (Math.hypot(other.x - point[0], other.z - point[2]) < this.width + 0.6D) return null;
                }
            }
        }

        double end = Math.toRadians(spot.yaw);
        double toDirX = -Math.sin(end);
        double toDirZ = Math.cos(end);
        double distance = Math.hypot(spot.x - fromX, spot.z - fromZ);
        double pull = Math.max(1.5D, distance * (0.3D + 0.14D * bend));

        if (!this.curve(points, fromX, fromZ, fromDirX, fromDirZ, spot.x, spot.z, toDirX, toDirZ, pull, true)) return null;

        CrowdPath path = new CrowdPath(points, false, false);
        double need = car.speed * car.speed / 0.05D;

        /* It has to be able to stop in time */
        if (path.getLength() < need) this.cost += (need - path.getLength()) * 3D;

        this.cost += path.getLength() * 0.05D;

        return path;
    }

    private boolean curve(List<double[]> points, double x1, double z1, double dirX1, double dirZ1, double x2, double z2, double dirX2, double dirZ2, double pull, boolean check)
    {
        int count = Math.max(4, (int) Math.ceil(Math.hypot(x2 - x1, z2 - z1) * 1.25D / 0.6D));
        double lastX = x1;
        double lastZ = z1;
        double lastYaw = Driving.getYaw(dirX1, dirZ1);
        double floor = check ? this.getFloor(x1, z1) : points.get(points.size() - 1)[1];
        double sharpest = 0D;

        for (int i = 1; i <= count; i++)
        {
            double t = i / (double) count;
            double u = 1D - t;
            double a = u * u * u, b = 3D * u * u * t, c = 3D * u * t * t, d = t * t * t;
            double px = a * x1 + b * (x1 + dirX1 * pull) + c * (x2 - dirX2 * pull) + d * x2;
            double pz = a * z1 + b * (z1 + dirZ1 * pull) + c * (z2 - dirZ2 * pull) + d * z2;
            double step = Math.hypot(px - lastX, pz - lastZ);

            if (step < 1.0E-3D) continue;

            double yaw = Driving.getYaw(px - lastX, pz - lastZ);

            double turn = Math.toRadians(Math.abs(Driving.wrap(yaw - lastYaw))) / step;

            sharpest = Math.max(sharpest, turn);

            if (check)
            {
                if (turn > TURN && i > 1) return false;

                double next = this.stand(px, pz, yaw, floor);

                if (Double.isNaN(next)) return false;

                floor = next;
            }

            points.add(new double[] {px, floor, pz});
            lastX = px;
            lastZ = pz;
            lastYaw = yaw;
        }

        this.cost += sharpest * 3D;
        this.sharpest = sharpest;

        return true;
    }

    /** From wherever it stands back onto the road, as soon as it gets there without turning on the spot; returns where that is. */
    public double goBack(TrafficCar car)
    {
        double from = this.road.project(car.x, car.z);
        double yaw = Math.toRadians(car.yaw);
        double best = Double.MAX_VALUE;
        double found = from;

        for (double ahead = 7D; ahead < 34D; ahead += 3D)
        {
            List<double[]> points = new ArrayList<>();

            points.add(new double[] {car.x, car.y, car.z});
            Driving.sampleBeyond(this.road, this.road.closed ? this.road.wrap(from + ahead) : from + ahead, this.sample);
            this.curve(points, car.x, car.z, -Math.sin(yaw), Math.cos(yaw), this.sample[0], this.sample[2], this.sample[3], this.sample[4], Math.hypot(this.sample[0] - car.x, this.sample[2] - car.z) * 0.42D, false);

            if (this.sharpest >= best - 0.01D) continue;

            best = this.sharpest;
            found = from + ahead;
            car.detour = new CrowdPath(points, false, false);

            if (best < 0.25D) break;
        }

        return found;
    }
}
