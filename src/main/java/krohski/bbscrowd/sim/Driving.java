package krohski.bbscrowd.sim;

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
