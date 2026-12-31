package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** People who wait at the stops of a road, get on, and get off again. */
public class TrafficStops
{
    /** How many places there are for those who get off, at every stop */
    private static final int RIDERS = 6;

    /* What they are up to */
    private static final int COMING = 0;
    private static final int WAITING = 1;
    private static final int BOARDING = 2;
    private static final int LEAVING = 3;
    private static final int GONE = 4;

    public List<CrowdAgent> people = new ArrayList<>();

    private final List<ModeLog> logs = new ArrayList<>();
    private final double[] sample = new double[5];

    private TrafficInput input;
    private Ground ground;
    private int tick;
    private int key;

    public ModeLog getLog(int index)
    {
        return this.logs.get(index);
    }

    public void log(int tick)
    {
        while (this.logs.size() < this.people.size()) this.logs.add(new ModeLog());

        for (int i = 0; i < this.people.size(); i++)
        {
            CrowdAgent agent = this.people.get(i);

            this.logs.get(i).put(tick, agent.mode, agent.stride, -1);
        }
    }

    public void clear()
    {
        this.people.clear();
        this.logs.clear();
        this.key = 0;
    }

    /** They go around the crowd, and the crowd around them. */
    public void introduce(Surroundings out)
    {
        for (CrowdAgent agent : this.people)
        {
            if (agent.hiddenUntil == 0) out.obstacles.add(new Obstacle(agent.x, agent.y, agent.z, 1D, 0D, 0.3D, 0.3D, 0D, false));
        }
    }

    public void step(int tick, TrafficInput input, Ground ground, List<TrafficCar> cars)
    {
        this.tick = tick;
        this.input = input;
        this.ground = ground;

        int key = 1;

        for (TrafficInput.Spot spot : input.spots)
        {
            if (spot.type() == TrafficInput.STOP) key = key * 31 + spot.people() + 1;
        }

        if (key != this.key || tick == 0)
        {
            this.key = key;
            this.fill();
        }

        for (CrowdAgent agent : this.people)
        {
            agent.prevX = agent.x;
            agent.prevY = agent.y;
            agent.prevZ = agent.z;
            agent.prevYaw = agent.yaw;
            agent.prevHeadYaw = agent.headYaw;
            agent.prevHeadPitch = agent.headPitch;
            agent.prevFade = agent.fade;
            agent.prevCover = agent.cover;

            TrafficInput.Spot spot = agent.route < input.spots.size() ? input.spots.get(agent.route) : null;

            if (spot != null) this.step(agent, spot, cars);
        }
    }

    private void fill()
    {
        this.people.clear();

        for (int i = 0; i < this.input.spots.size(); i++)
        {
            TrafficInput.Spot spot = this.input.spots.get(i);

            if (spot.type() != TrafficInput.STOP) continue;

            for (int j = 0; j < spot.people() + RIDERS; j++)
            {
                CrowdAgent agent = new CrowdAgent();

                agent.index = this.people.size();
                agent.crowd = 31;
                agent.route = i;
                agent.slot = j;
                agent.random = CrowdAgent.mix(this.input.seed * 0x9E3779B97F4A7C15L + agent.index * 0xD1B54A32D192ED03L + 41L);
                agent.pace = agent.random(0.85D, 1.15D);
                agent.purpose = j < spot.people() ? WAITING : GONE;
                agent.hiddenUntil = j < spot.people() ? 0 : Integer.MAX_VALUE;
                agent.fade = agent.prevFade = j < spot.people() ? 1F : 0F;

                double[] place = this.getPlace(spot, agent);

                this.put(agent, place[0], spot.y(), place[1], place[2]);
                this.people.add(agent);
            }
        }
    }

    private void put(CrowdAgent agent, double x, double y, double z, double yaw)
    {
        double floor = this.ground.find(x, y, z);

        agent.x = agent.prevX = x;
        agent.y = agent.prevY = Double.isNaN(floor) ? y : floor;
        agent.z = agent.prevZ = z;
        agent.yaw = agent.prevYaw = agent.headYaw = agent.prevHeadYaw = (float) yaw;
        agent.velocityX = agent.velocityZ = 0D;
        agent.cover = agent.prevCover = this.input.rain && this.hasUmbrella(agent) ? 1F : 0F;
    }

    private boolean hasUmbrella(CrowdAgent agent)
    {
        return agent.getTrait(5) < 0.6D;
    }

    /** Where someone waits, and which way it faces: in rows along the road, looking for the bus. */
    private double[] getPlace(TrafficInput.Spot spot, CrowdAgent agent)
    {
        CrowdPath path = this.input.paths.get(Math.min(spot.route(), this.input.paths.size() - 1));

        path.sample(spot.at(), this.sample);

        double dirX = this.sample[3];
        double dirZ = this.sample[4];
        double sign = spot.side() < 0D ? -1D : 1D;
        double outX = -dirZ * sign;
        double outZ = dirX * sign;
        double edge = this.sample[0] * outX + this.sample[2] * outZ + this.input.getHalfWidth() + 0.8D;
        double back = Math.max(0D, edge - (spot.x() * outX + spot.z() * outZ));
        double along = (agent.slot % 4 - 1.5D) * 1.05D + (agent.getTrait(1) - 0.5D) * 0.4D;
        double out = back + agent.slot / 4 * 1D + (agent.getTrait(2) - 0.5D) * 0.35D;

        return new double[] {spot.x() + dirX * along + outX * out, spot.z() + dirZ * along + outZ * out, Driving.getYaw(-outX, -outZ) + (agent.getTrait(3) - 0.5D) * 70D, dirX, dirZ, outX, outZ};
    }

    /** Next to the car, where it opens. */
    private double[] getDoor(TrafficCar car, double[] place, boolean front)
    {
        TrafficInput.Kind kind = this.input.kinds.get(Math.min(car.kind, this.input.kinds.size() - 1));
        double yaw = Math.toRadians(car.yaw);
        double along = kind.length() * (kind.carries() == TrafficInput.PASSENGERS ? front ? 0.42D : 0D : front ? 0.02D : -0.12D);
        double out = kind.width() / 2D + 0.32D;

        return new double[] {car.x - Math.sin(yaw) * along + place[5] * out, car.z + Math.cos(yaw) * along + place[6] * out};
    }

    private TrafficCar getCar(List<TrafficCar> cars, int spot)
    {
        for (TrafficCar car : cars)
        {
            if (car.hiddenUntil == 0 && car.dwellUntil != 0 && car.served == spot + 1) return car;
        }

        return null;
    }

    private void step(CrowdAgent agent, TrafficInput.Spot spot, List<TrafficCar> cars)
    {
        double[] place = this.getPlace(spot, agent);
        TrafficCar car = this.getCar(cars, agent.route);
        boolean rider = agent.slot >= spot.people();

        if (agent.hiddenUntil != 0)
        {
            agent.fade = agent.prevFade = 0F;

            if (rider)
            {
                int turn = agent.slot - spot.people();

                if (agent.hiddenUntil == Integer.MAX_VALUE && car != null && this.tick == car.dwellFrom + 1)
                {
                    int count = this.input.kinds.get(car.kind).carries() == TrafficInput.PASSENGERS ? 2 + (int) (car.getTrait(21) * 4D) : 1 + (int) (car.getTrait(21) * 1.4D);

                    if (turn < count) agent.hiddenUntil = this.tick + 10 + turn * 14;
                }

                if (this.tick < agent.hiddenUntil || agent.hiddenUntil == Integer.MAX_VALUE) return;

                if (car == null)
                {
                    agent.hiddenUntil = Integer.MAX_VALUE;

                    return;
                }

                double[] door = this.getDoor(car, place, false);

                agent.hiddenUntil = 0;
                agent.purpose = LEAVING;
                agent.born = agent.modeStart = this.tick;
                agent.direction = agent.random() < 0.5D ? 1 : -1;
                agent.lane = agent.random(0D, 1.6D);
                this.put(agent, door[0], car.y, door[1], Driving.getYaw(place[5], place[6]));
                agent.targetX = door[0] + place[5] * (1.2D + agent.lane);
                agent.targetZ = door[1] + place[6] * (1.2D + agent.lane);
                agent.hasTarget = true;
            }
            else
            {
                if (this.tick < agent.hiddenUntil) return;

                /* Somebody else walks up to it */
                agent.hiddenUntil = 0;
                agent.purpose = COMING;
                agent.born = agent.modeStart = this.tick;
                agent.leaveUntil = this.tick + 200;

                double way = agent.random() < 0.5D ? 8D : -8D;

                this.put(agent, place[0] + place[3] * way, spot.y(), place[1] + place[4] * way, Driving.getYaw(-place[3] * way, -place[4] * way));
            }
        }

        boolean covered = this.input.rain && this.hasUmbrella(agent) && !this.ground.isCovered(agent.x, agent.y, agent.z);

        agent.cover = Math.max(0F, Math.min(1F, agent.cover + (covered ? 0.12F : -0.12F)));

        switch (agent.purpose)
        {
            case COMING ->
            {
                agent.fade = Math.min(1F, agent.fade + 0.06F);

                if (this.walk(agent, place[0], place[1], 0.2D) || this.tick > agent.leaveUntil) agent.purpose = WAITING;
            }
            case BOARDING ->
            {
                if (car == null)
                {
                    /* Missed it */
                    agent.purpose = COMING;
                    agent.leaveUntil = this.tick + 200;

                    break;
                }

                if (this.tick < agent.talkAfter)
                {
                    this.stand(agent, place);

                    break;
                }

                double[] door = this.getDoor(car, place, true);

                car.dwellUntil = Math.max(car.dwellUntil, Math.min(car.dwellFrom + 300, this.tick + 12));

                if (this.walk(agent, door[0], door[1], 0.35D) || agent.fade < 1F)
                {
                    agent.fade = Math.max(0F, agent.fade - 0.2F);

                    if (agent.fade <= 0F)
                    {
                        agent.generation += 1;
                        agent.hiddenUntil = this.tick + 60 + (int) agent.random(0D, 220D);
                    }
                }
            }
            case LEAVING ->
            {
                boolean there = this.walk(agent, agent.targetX, agent.targetZ, 0.3D);

                if (agent.hasTarget)
                {
                    agent.fade = Math.min(1F, agent.fade + 0.2F);

                    if (there)
                    {
                        agent.hasTarget = false;
                        agent.leaveUntil = this.tick + 160;
                        agent.targetX = agent.x + place[3] * agent.direction * 10D;
                        agent.targetZ = agent.z + place[4] * agent.direction * 10D;
                    }
                }
                else if (there || Math.hypot(agent.targetX - agent.x, agent.targetZ - agent.z) < 2D || this.tick > agent.leaveUntil || agent.fade < 1F)
                {
                    agent.fade = Math.max(0F, agent.fade - 0.05F);

                    if (agent.fade <= 0F)
                    {
                        agent.generation += 1;
                        agent.purpose = GONE;
                        agent.hiddenUntil = Integer.MAX_VALUE;
                    }
                }
            }
            default ->
            {
                this.stand(agent, place);

                if (car != null && this.tick == car.dwellFrom + 1 && agent.getTrait(13) < 0.75D)
                {
                    agent.purpose = BOARDING;
                    /* After those who get off */
                    agent.talkAfter = this.tick + 24 + agent.slot * 9;
                }
            }
        }
    }

    private void stand(CrowdAgent agent, double[] place)
    {
        agent.velocityX = agent.velocityZ = 0D;
        this.setMode(agent, CrowdMode.IDLE);
        this.turn(agent, place[2]);

        if (this.tick >= agent.glanceUntil)
        {
            /* Is it coming? */
            agent.glanceYaw = agent.random() < 0.5D ? 0F : (float) agent.random(-60D, 60D);
            agent.glanceUntil = this.tick + (int) agent.random(20D, 80D);
        }
    }

    private void setMode(CrowdAgent agent, CrowdMode mode)
    {
        agent.modeTicks += 1;

        if (mode != agent.mode && agent.modeTicks > 3)
        {
            agent.mode = mode;
            agent.modeTicks = 0;
            agent.modeStart = this.tick;
        }
    }

    private void turn(CrowdAgent agent, double yaw)
    {
        agent.yaw += (float) Math.max(-18D, Math.min(18D, Driving.wrap(yaw - agent.yaw) * 0.35D));
        agent.headYaw += (float) (Driving.wrap(agent.yaw + agent.glanceYaw - agent.headYaw) * 0.25D);
        agent.headYaw = agent.yaw + (float) Math.max(-70D, Math.min(70D, Driving.wrap(agent.headYaw - agent.yaw)));
    }

    /** One step towards a place; returns whether it's there. */
    private boolean walk(CrowdAgent agent, double x, double z, double near)
    {
        double dx = x - agent.x;
        double dz = z - agent.z;
        double distance = Math.hypot(dx, dz);

        if (distance < near)
        {
            agent.velocityX = agent.velocityZ = 0D;

            return true;
        }

        double pace = Math.min(distance, 0.095D * agent.pace);
        double stepX = dx / distance * pace;
        double stepZ = dz / distance * pace;

        for (CrowdAgent other : this.people)
        {
            if (other == agent || other.hiddenUntil != 0) continue;

            double ox = agent.x - other.x;
            double oz = agent.z - other.z;
            double between = Math.hypot(ox, oz);

            if (between > 0.6D || between < 1.0E-4D) continue;

            stepX += ox / between * (0.6D - between) * 0.12D;
            stepZ += oz / between * (0.6D - between) * 0.12D;
        }

        agent.velocityX += (stepX - agent.velocityX) * 0.4D;
        agent.velocityZ += (stepZ - agent.velocityZ) * 0.4D;
        agent.x += agent.velocityX;
        agent.z += agent.velocityZ;

        double floor = this.ground.step(agent.x, agent.y, agent.z);

        if (!Double.isNaN(floor)) agent.y += Math.max(-0.6D, Math.min(0.5D, floor - agent.y));

        agent.stride = Math.round(0.095D * agent.pace * 200D) / 200F;
        agent.glanceYaw = 0F;
        this.setMode(agent, CrowdMode.WALK);
        this.turn(agent, Driving.getYaw(dx, dz));

        return false;
    }
}
