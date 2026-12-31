package krohski.bbscrowd.sim;

import java.util.List;

/** What everything on wheels has in common: how it stands on a road, and whether it touches something else. */
public final class Driving
{
    private Driving()
    {}

    /** A place along a route, which goes straight on past its ends. */
    public static void sampleBeyond(CrowdPath path, double at, double[] out)
    {
        path.sample(at, out);

        if (path.closed) return;

        double over = at < 0D ? at : at > path.getLength() ? at - path.getLength() : 0D;

        out[0] += out[3] * over;
        out[2] += out[4] * over;
    }

    private static void getPlace(CrowdPath path, double at, double side, double[] out)
    {
        sampleBeyond(path, path.closed ? path.wrap(at) : at, out);

        out[0] += -out[4] * side;
        out[2] += out[3] * side;
    }

    public static double getFloor(Ground ground, double x, double from, double z, double fallback)
    {
        if (ground == Ground.FLAT) return fallback;

        /* What the route says counts when the road goes over or under something */
        double floor = ground.find(x, Math.abs(from - fallback) > 2.5D ? fallback : from, z);

        return Double.isNaN(floor) || Math.abs(floor - fallback) > 4D ? fallback : floor;
    }

    /**
     * Put it on the road where it has got to, on all of its wheels.
     *
     * @param side how far to the right of the route
     * @param sample somewhere to write to
     */
    public static void place(TrafficCar car, CrowdPath path, double side, double length, boolean bike, Ground ground, boolean fresh, double[] sample)
    {
        double axle = length * 0.31D;

        getPlace(path, car.distance + axle * car.direction, side, sample);

        double frontX = sample[0];
        double frontZ = sample[2];
        double front = sample[1];

        getPlace(path, car.distance - axle * car.direction, side, sample);

        double backX = sample[0];
        double backZ = sample[2];
        double back = sample[1];

        front = getFloor(ground, frontX, fresh ? front : car.frontY, frontZ, front);
        back = getFloor(ground, backX, fresh ? back : car.backY, backZ, back);

        car.frontY = fresh ? front : car.frontY + Math.max(-0.35D, Math.min(0.35D, front - car.frontY)) * 0.6D;
        car.backY = fresh ? back : car.backY + Math.max(-0.35D, Math.min(0.35D, back - car.backY)) * 0.6D;

        float yaw = (float) Math.toDegrees(Math.atan2(-(frontX - backX), frontZ - backZ));

        car.x = (frontX + backX) / 2D;
        car.y = (car.frontY + car.backY) / 2D;
        car.z = (frontZ + backZ) / 2D;
        car.pitch = (float) Math.toDegrees(Math.atan2(car.frontY - car.backY, axle * 2D));

        /* How sharp the corner is, looking a bit further than the front wheels */
        sampleBeyond(path, car.distance + (axle + 1.2D) * car.direction, sample);

        double ahead = Math.toDegrees(Math.atan2(-sample[3] * car.direction, sample[4] * car.direction));
        float turn = (float) Math.max(-32D, Math.min(32D, wrap(ahead - yaw) * 1.5D));
        double rate = fresh ? 0D : Math.toRadians(wrap(yaw - car.yaw)) * 20D;
        double force = rate * car.speed * 20D;
        float roll = (float) (bike ? Math.toDegrees(Math.atan2(force, 9.8D)) * 1.1D : -force * 0.7D);

        car.steer += (turn - car.steer) * (fresh ? 1F : 0.3F);
        car.roll += (Math.max(-38F, Math.min(38F, roll)) - car.roll) * 0.25F;
        /* Kept from jumping from one end of the circle to the other, as it is blended with the last one */
        car.yaw = fresh ? yaw : car.yaw + (float) wrap(yaw - car.yaw);

        if (fresh)
        {
            car.keep();
            car.prevRoll = car.roll = 0F;
        }
    }

    /**
     * As fast as possible along its {@link TrafficCar#detour}, and on the brakes as late as it gets.
     *
     * @param through how fast it still is at the end; 0 to stop there
     */
    public static void rush(TrafficCar car, List<TrafficCar> others, double length, double width, double through, Ground ground, double[] sample)
    {
        double left = car.detour.getLength() - car.distance;
        double before = car.speed;
        double wanted = through > 0D ? through : Math.min(0.62D, Math.sqrt(Math.max(0D, left - 0.05D) * 2D * 0.024D));

        for (TrafficCar other : others)
        {
            /* Those in front go first */
            if (other.index >= car.index || other.speed < 0.01D) continue;

            double yaw = Math.toRadians(car.yaw);
            double dx = other.x - car.x;
            double dz = other.z - car.z;
            double ahead = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
            double side = Math.abs(dx * Math.cos(yaw) + dz * Math.sin(yaw));

            if (ahead > 0D && side < width + 0.4D) wanted = Math.min(wanted, Math.max(0.05D, (ahead - length - 1D) * 0.12D + other.speed));
        }

        car.speed += Math.max(-0.045D, Math.min(0.018D, wanted - car.speed));

        if (left < 0.08D && through <= 0D) car.speed = 0D;

        car.speed = Math.max(0D, Math.min(car.speed, Math.max(0D, left)));
        car.distance += car.speed;
        car.way += car.speed;
        place(car, car.detour, 0D, length, false, ground, false, sample);

        double change = (car.speed - before) * 400D;

        car.brake += ((change < -0.8D || car.speed < 0.01D ? 1F : 0F) - car.brake) * 0.4F;
        car.pitch += (float) Math.max(-4.5D, Math.min(2.4D, change * 0.32D));
    }

    /** Whether two of them are in the same place, as turned boxes. */
    public static boolean touch(TrafficCar a, double lengthA, double widthA, TrafficCar b, double lengthB, double widthB, double margin)
    {
        double[][] axes = new double[4][];

        for (int i = 0; i < 2; i++)
        {
            double yaw = Math.toRadians((i == 0 ? a : b).yaw);

            axes[i * 2] = new double[] {-Math.sin(yaw), Math.cos(yaw)};
            axes[i * 2 + 1] = new double[] {Math.cos(yaw), Math.sin(yaw)};
        }

        for (double[] axis : axes)
        {
            double distance = Math.abs((a.x - b.x) * axis[0] + (a.z - b.z) * axis[1]);
            double reach = 0D;

            for (int i = 0; i < 2; i++)
            {
                reach += Math.abs(axes[i * 2][0] * axis[0] + axes[i * 2][1] * axis[1]) * ((i == 0 ? lengthA : lengthB) / 2D - margin);
                reach += Math.abs(axes[i * 2 + 1][0] * axis[0] + axes[i * 2 + 1][1] * axis[1]) * ((i == 0 ? widthA : widthB) / 2D - margin);
            }

            if (distance > reach) return false;
        }

        return true;
    }

    public static double getYaw(double dx, double dz)
    {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static double wrap(double angle)
    {
        angle = (angle + 180D) % 360D;

        return angle < 0D ? angle + 180D : angle - 180D;
    }
}
