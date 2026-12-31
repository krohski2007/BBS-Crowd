package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets some run away and others go after them, one tick at a time.
 *
 * <p>Everyone goes the way the first one has gone, so they take the same doors and alleys, and nobody
 * ever gets stuck. That way is a route, or what a replay leaves behind.</p>
 */
public final class ChaseSimulation implements Act<ChaseInput>
{
    public static final int MAX_COPS = 40;
    public static final int MAX_CARS = 12;
    public static final int MAX_RUNNERS = 10;

    /** How many get out of the cars when it's over */
    private static final int OFFICERS = 2;
    private static final int GETTING_OUT = 3;

    private static final int FOLLOWING = 0;
    private static final int SURROUNDING = 1;

    private record State(List<CrowdAgent> runners, List<CrowdAgent> cops, List<TrafficCar> cars, TrafficCar getaway, double progress, double speed, int caughtAt, int restartAt, boolean parked)
    {}

    public List<CrowdAgent> runners = new ArrayList<>();
    /** The ones on foot, and after them those who sit in the cars until it's over */
    public List<CrowdAgent> cops = new ArrayList<>();
    public List<TrafficCar> cars = new ArrayList<>();
    /** What the one who runs away drives, or null */
    public TrafficCar getaway;

    private final List<ModeLog> runnerLogs = new ArrayList<>();
    private final List<ModeLog> copLogs = new ArrayList<>();
    private final double[] sample = new double[5];

    private ChaseInput input;
    private Ground ground;
    private int tick;

    /** How far the first one has got, and how fast that is, in blocks per tick */
    private double progress;
    private double speed;
    private int caughtAt;
    private int restartAt;
    /** Whether the cars have been told where to stop */
    private boolean parked;

    /* Act */

    @Override
    public void introduce(Surroundings out)
    {
        for (List<CrowdAgent> agents : List.of(this.runners, this.cops))
        {
            for (CrowdAgent agent : agents)
            {
                if (agent.hiddenUntil != 0 || agent.fade < 0.3F) continue;

                double speed = Math.hypot(agent.velocityX, agent.velocityZ);

                out.obstacles.add(new Obstacle(agent.x, agent.y, agent.z, speed < 1.0E-4D ? 1D : agent.velocityX / speed, speed < 1.0E-4D ? 0D : agent.velocityZ / speed, 0.3D, 0.3D, speed, false));
            }
        }

        for (TrafficCar car : this.cars) this.introduce(out, car, this.input.carLength, this.input.carWidth);

        if (this.getaway != null) this.introduce(out, this.getaway, this.input.runnerLength, this.input.runnerWidth);

        if (this.input == null) return;

        if (this.getaway != null) this.look(out, this.getaway.x, this.getaway.y, this.getaway.z, this.getaway.fade);
        else if (!this.runners.isEmpty()) this.look(out, this.runners.get(0).x, this.runners.get(0).y, this.runners.get(0).z, this.runners.get(0).fade);
        else if (!this.cars.isEmpty()) this.look(out, this.cars.get(0).x, this.cars.get(0).y, this.cars.get(0).z, this.cars.get(0).fade);
    }

    private void look(Surroundings out, double x, double y, double z, float fade)
    {
        if (fade > 0.5F) out.areas.add(new CrowdArea(CrowdArea.FOCUS, x, y + 1.4D, z, 1D, 1D, 1D, 0D, 16D, true));
    }

    private void introduce(Surroundings out, TrafficCar car, double length, double width)
    {
        if (car.fade < 0.3F) return;

        double yaw = Math.toRadians(car.yaw);

        out.obstacles.add(new Obstacle(car.x, car.y, car.z, -Math.sin(yaw), Math.cos(yaw), length / 2D, width / 2D, car.speed, true, true));
    }

    public boolean isCaught()
    {
        return this.caughtAt != 0;
    }

    public ModeLog getLog(boolean cop, int index)
    {
        return (cop ? this.copLogs : this.runnerLogs).get(index);
    }

    @Override
    public void log(int tick)
    {
        log(tick, this.runners, this.runnerLogs);
        log(tick, this.cops, this.copLogs);
    }

    private static void log(int tick, List<CrowdAgent> agents, List<ModeLog> logs)
    {
        while (logs.size() < agents.size()) logs.add(new ModeLog());

        for (int i = 0; i < agents.size(); i++) logs.get(i).put(tick, agents.get(i).mode, agents.get(i).stride, -1);
    }

    @Override
    public void clear()
    {
        this.runners.clear();
        this.cops.clear();
        this.cars.clear();
        this.runnerLogs.clear();
        this.copLogs.clear();
        this.getaway = null;
    }

    @Override
    public Object save()
    {
        List<TrafficCar> cars = new ArrayList<>();

        for (TrafficCar car : this.cars) cars.add(car.copy());

        return new State(CrowdAct.copy(this.runners), CrowdAct.copy(this.cops), cars, this.getaway == null ? null : this.getaway.copy(), this.progress, this.speed, this.caughtAt, this.restartAt, this.parked);
    }

    @Override
    public void restore(Object state)
    {
        State saved = (State) state;

        this.runners = CrowdAct.copy(saved.runners());
        this.cops = CrowdAct.copy(saved.cops());
        this.cars = new ArrayList<>();
        this.getaway = saved.getaway() == null ? null : saved.getaway().copy();
        this.progress = saved.progress();
        this.speed = saved.speed();
        this.caughtAt = saved.caughtAt();
        this.restartAt = saved.restartAt();
        this.parked = saved.parked();

        for (TrafficCar car : saved.cars()) this.cars.add(car.copy());
    }

    @Override
    public void start(ChaseInput input, Ground ground)
    {
        this.runners.clear();
        this.cops.clear();
        this.cars.clear();
        this.getaway = null;
        this.input = input;
        this.ground = ground;
        this.tick = 0;
        this.speed = 0D;
        this.caughtAt = this.restartAt = 0;
        this.parked = false;

        if (input.path == null) return;

        /* With enough of the way behind it for everyone else to stand on */
        this.progress = input.hasTrail() ? input.trail : input.path.closed ? 0D : Math.min(input.path.getLength() * 0.5D, this.getTail());
        this.resize(true);
    }

    @Override
    public void step(int tick, ChaseInput input, Ground ground)
    {
        this.input = input;
        this.ground = ground;
        this.tick = tick;

        for (List<CrowdAgent> agents : List.of(this.runners, this.cops))
        {
            for (CrowdAgent agent : agents)
            {
                agent.prevX = agent.x;
                agent.prevY = agent.y;
                agent.prevZ = agent.z;
                agent.prevYaw = agent.yaw;
                agent.prevHeadYaw = agent.headYaw;
                agent.prevHeadPitch = agent.headPitch;
                agent.prevFade = agent.fade;
            }
        }

        for (TrafficCar car : this.cars) car.keep();

        if (this.getaway != null) this.getaway.keep();
        if (input.path == null) return;

        this.resize(false);
        this.lead();

        for (CrowdAgent agent : this.runners) this.run(agent);

        if (this.getaway != null) this.drive(this.getaway, this.progress, 0D, input.runnerLength, 0D);

        for (CrowdAgent agent : this.cops) this.pursue(agent);

        this.park();

        for (TrafficCar car : this.cars)
        {
            if (car.detour != null)
            {
                this.leaveRoad(car);

                continue;
            }

            double base = this.getCarGap() + input.carLength / 2D + car.index * (input.carLength + 2D);

            this.drive(car, this.progress - base, this.getSway(car.index, 0.35D), input.carLength, 0.35D);
        }
    }

    /* How far everyone is behind */

    private int getRows()
    {
        return (Math.min(MAX_COPS, this.input.cops) + 2) / 3;
    }

    private double getCarGap()
    {
        double front = this.input.drives ? this.input.runnerLength / 2D : 0D;
        double gap = this.isCaught() ? Math.min(this.input.gap, this.input.cops > 0 ? 6D : 4.5D) : this.input.gap;

        return front + gap + (this.input.cops > 0 && !this.isCaught() ? this.getRows() * 1.2D + 2.5D : 0D);
    }

    private double getTail()
    {
        return this.getCarGap() + this.input.cars * (this.input.carLength + 2D) + 1D;
    }

    private double getSway(int index, double wide)
    {
        return Math.sin(this.tick * 0.045D + index * 2.4D) * wide;
    }

    private void resize(boolean start)
    {
        int runners = this.input.hasTrail() || this.input.drives ? 0 : Math.max(0, Math.min(MAX_RUNNERS, this.input.runners));
        int cops = Math.max(0, Math.min(MAX_COPS, this.input.cops));
        int cars = Math.max(0, Math.min(MAX_CARS, this.input.cars));
        int officers = Math.min(cars, GETTING_OUT) * OFFICERS;

        while (this.runners.size() > runners) this.runners.remove(this.runners.size() - 1);
        while (this.runners.size() < runners) this.runners.add(this.create(this.runners.size(), 0, this.progress - this.runners.size() * 0.9D));

        if (this.cops.size() != cops + officers) this.cops.clear();

        while (this.cops.size() < cops + officers)
        {
            int index = this.cops.size();
            CrowdAgent agent = this.create(index, 1, this.progress - this.getCopGap(index));

            if (index >= cops)
            {
                /* Still in the car */
                agent.hiddenUntil = Integer.MAX_VALUE;
                agent.fade = agent.prevFade = 0F;
            }

            this.cops.add(agent);
        }

        while (this.cars.size() > cars) this.cars.remove(this.cars.size() - 1);

        while (this.cars.size() < cars)
        {
            TrafficCar car = new TrafficCar();

            car.index = this.cars.size();
            car.distance = this.progress - this.getCarGap() - this.input.carLength / 2D - car.index * (this.input.carLength + 2D);
            this.cars.add(car);
            this.place(car, 0D, this.input.carLength, true);
        }

        boolean drives = this.input.drives && !this.input.hasTrail();

        if (!drives) this.getaway = null;
        else if (this.getaway == null)
        {
            this.getaway = new TrafficCar();
            this.getaway.index = MAX_CARS;
            this.getaway.distance = this.progress;
            this.place(this.getaway, 0D, this.input.runnerLength, true);
        }
    }

    private double getCopGap(int index)
    {
        return this.input.gap + index / 3 * 1.2D + (CrowdAgent.mix(index * 31L + this.input.seed) >>> 40 & 255L) / 255D * 0.7D;
    }

    private CrowdAgent create(int index, int team, double at)
    {
        CrowdAgent agent = new CrowdAgent();

        agent.index = index;
        agent.crowd = team;
        agent.random = CrowdAgent.mix(this.input.seed * 0x9E3779B97F4A7C15L + (index + team * 1000L) * 0xD1B54A32D192ED03L + 53L);
        agent.pace = agent.random(0.92D, 1.08D);
        agent.lane = team == 0 ? (index % 2 * 2 - 1) * (index == 0 ? 0D : 0.55D) : (index % 3 - 1) * 1D + agent.random(-0.2D, 0.2D);
        agent.distance = at;
        agent.fade = agent.prevFade = this.getFade(at, this.input.speed / 20D, at < -0.4D ? 0F : 1F);
        this.stand(agent, at, true);
        agent.modeStart = this.tick;

        return agent;
    }

    /* The one in front */

    private void lead()
    {
        CrowdPath path = this.input.path;

        if (this.input.hasTrail())
        {
            double before = this.progress;

            this.progress = this.input.trail;
            this.speed = Math.max(0D, Math.min(2D, this.progress - before));
            this.caughtAt = !this.input.caught ? 0 : this.caughtAt == 0 ? this.tick : this.caughtAt;

            return;
        }

        boolean over = !path.closed && this.input.ending == ChaseInput.CAUGHT && this.progress >= path.getLength() - this.speed * 6D - 0.6D;

        if (this.input.caught || over)
        {
            if (this.caughtAt == 0) this.caughtAt = this.tick;
        }
        else
        {
            this.caughtAt = 0;
        }

        /* Never at quite the same speed */
        double wanted = this.input.running && this.caughtAt == 0 ? this.input.speed / 20D * (1D + Math.sin(this.tick * 0.031D) * 0.07D) : 0D;
        double step = this.input.drives ? 0.012D : 0.03D;

        if (wanted == 0D) step *= 1.6D;

        this.speed += Math.max(-step, Math.min(step, wanted - this.speed));
        this.progress += this.speed;

        if (path.closed) return;

        /* Everyone is gone: once more from the start */
        if (this.progress > path.getLength() + this.getTail() + 4D)
        {
            if (this.restartAt == 0) this.restartAt = this.tick + 30;

            if (this.tick >= this.restartAt)
            {
                this.restartAt = 0;

                double way = -this.progress;

                this.progress = 0D;

                for (CrowdAgent agent : this.runners) this.back(agent, way);
                for (CrowdAgent agent : this.cops) this.back(agent, way);
                for (TrafficCar car : this.cars)
                {
                    car.detour = null;
                    car.distance += way;
                    this.place(car, 0D, this.input.carLength, true);
                }

                if (this.getaway != null)
                {
                    this.getaway.distance = 0D;
                    this.place(this.getaway, 0D, this.input.runnerLength, true);
                }
            }
        }
    }

    private void back(CrowdAgent agent, double way)
    {
        agent.distance += way;
        agent.fade = agent.prevFade = 0F;
        this.stand(agent, agent.distance, true);
    }

    /**
     * They come and go at the ends of the route; a replay has no such ends.
     *
     * @param now how much of it is there already: nobody who has come goes away again before the end
     */
    private float getFade(double at, double speed, float now)
    {
        CrowdPath path = this.input.path;

        if (this.input.hasTrail() || path.closed) return 1F;

        double pace = Math.max(speed, 0.08D) * Math.max(1, this.input.fadeTicks);
        double left = this.input.ending == ChaseInput.CAUGHT ? Double.MAX_VALUE : path.getLength() - at;

        return (float) Math.max(0D, Math.min(1D, Math.min(Math.max(now, (at + 0.4D) / pace), left / pace)));
    }

    /* On foot */

    /**
     * Get to a place along the way.
     *
     * @param fresh right there, without going
     */
    private void stand(CrowdAgent agent, double at, boolean fresh)
    {
        CrowdPath path = this.input.path;

        Driving.sampleBeyond(path, path.closed ? path.wrap(at) : at, this.sample);

        double x = this.sample[0];
        double y = this.sample[1];
        double z = this.sample[2];
        double dirX = this.sample[3];
        double dirZ = this.sample[4];
        double middle = this.ground.find(x, y, z);
        double lane = agent.lane;
        double floor = Double.NaN;

        /* As far off to the side as there is room */
        for (int i = 0; i < 3 && Double.isNaN(floor); i++)
        {
            double nx = x - dirZ * lane;
            double nz = z + dirX * lane;

            floor = this.ground.find(nx, Double.isNaN(middle) ? y : middle, nz);

            if (!Double.isNaN(floor) && !Double.isNaN(middle) && Math.abs(floor - middle) > 1.1D) floor = Double.NaN;
            if (Double.isNaN(floor)) lane = i == 1 ? 0D : lane * 0.5D;
        }

        x -= dirZ * lane;
        z += dirX * lane;

        if (Double.isNaN(floor)) floor = Double.isNaN(middle) ? y : middle;

        if (fresh)
        {
            agent.x = agent.prevX = x;
            agent.y = agent.prevY = floor;
            agent.z = agent.prevZ = z;
            agent.yaw = agent.prevYaw = agent.headYaw = agent.prevHeadYaw = (float) Driving.getYaw(dirX, dirZ);
            agent.velocityX = agent.velocityZ = 0D;

            return;
        }

        /* Smoothly, as the way isn't always */
        double dx = x - agent.x;
        double dz = z - agent.z;
        double distance = Math.hypot(dx, dz);
        double most = Math.max(0.1D, this.speed * 1.6D + 0.12D);
        double scale = distance > most ? most / distance : 1D;

        this.move(agent, agent.x + dx * scale * 0.7D, floor, agent.z + dz * scale * 0.7D);
    }

    private void move(CrowdAgent agent, double x, double floor, double z)
    {
        agent.velocityX = x - agent.x;
        agent.velocityZ = z - agent.z;
        agent.x = x;
        agent.y += Math.max(-0.7D, Math.min(0.6D, floor - agent.y));
        agent.z = z;
    }

    private void setMode(CrowdAgent agent, CrowdMode mode, double pace)
    {
        agent.modeTicks += 1;

        if (mode != agent.mode && (agent.modeTicks >= 5 || this.tick <= 1))
        {
            agent.mode = mode;
            agent.modeTicks = 0;
            agent.modeStart = this.tick;
        }

        if (agent.mode.moving) agent.stride = Math.round(Math.max(0.04D, pace) * 50D) / 50F;
    }

    private void turn(CrowdAgent agent, double yaw, double head)
    {
        agent.yaw += (float) Math.max(-28D, Math.min(28D, Driving.wrap(yaw - agent.yaw) * 0.4D));
        agent.headYaw += (float) (Driving.wrap(head - agent.headYaw) * 0.35D);
        agent.headYaw = agent.yaw + (float) Math.max(-75D, Math.min(75D, Driving.wrap(agent.headYaw - agent.yaw)));
    }

    private static CrowdMode getMode(double speed)
    {
        return speed < 0.025D ? CrowdMode.IDLE : speed < 0.15D ? CrowdMode.WALK : CrowdMode.RUN;
    }

    private void run(CrowdAgent agent)
    {
        agent.distance += Math.max(0D, this.progress - agent.index * 0.9D - agent.distance);
        agent.fade = this.getFade(agent.distance, this.speed, agent.fade);

        double lane = agent.lane;

        agent.lane += this.getSway(agent.index, 0.3D);
        this.stand(agent, agent.distance, false);
        agent.lane = lane;

        double pace = Math.hypot(agent.velocityX, agent.velocityZ);
        double yaw = pace > 0.02D ? Driving.getYaw(agent.velocityX, agent.velocityZ) : agent.yaw;

        if (this.isCaught() && this.speed < 0.03D)
        {
            this.setMode(agent, CrowdMode.SURRENDER, 0D);
            this.turn(agent, agent.yaw, agent.yaw + this.getSway(agent.index, 25D));

            return;
        }

        this.setMode(agent, this.speed > 0.2D && agent.getTrait(3) < 0.5D ? CrowdMode.PANIC : getMode(this.speed), this.speed);

        /* Are they still there? */
        boolean back = this.speed > 0.05D && Math.floorMod(this.tick + agent.index * 23, 64) < 13;

        this.turn(agent, yaw, back ? yaw + (agent.index % 2 == 0 ? 75D : -75D) : yaw);
    }

    private double[] getRunner()
    {
        if (this.getaway != null) return new double[] {this.getaway.x, this.getaway.y, this.getaway.z};
        if (!this.runners.isEmpty()) return new double[] {this.runners.get(0).x, this.runners.get(0).y, this.runners.get(0).z};

        Star star = this.input.stars.isEmpty() ? null : this.input.stars.get(0);

        if (star != null) return new double[] {star.x(), star.y(), star.z()};

        Driving.sampleBeyond(this.input.path, this.progress, this.sample);

        return new double[] {this.sample[0], this.sample[1], this.sample[2]};
    }

    private void pursue(CrowdAgent agent)
    {
        int cops = Math.min(MAX_COPS, this.input.cops);
        boolean officer = agent.index >= cops;

        if (officer && !this.ride(agent, (agent.index - cops) / OFFICERS, (agent.index - cops) % OFFICERS)) return;

        double[] runner = this.getRunner();
        double toX = runner[0] - agent.x;
        double toZ = runner[2] - agent.z;

        if (officer || this.isCaught() && this.tick - this.caughtAt > 2)
        {
            this.surround(agent, runner, toX, toZ);

            return;
        }

        if (agent.purpose == SURROUNDING)
        {
            /* It goes on */
            agent.purpose = FOLLOWING;
            agent.distance = Math.min(agent.distance, this.progress - 1D);
        }

        double left = this.progress - this.getCopGap(agent.index) - agent.distance;
        double pace = Math.max(0D, Math.min(Math.max(this.speed * 1.3D, 0.3D), left * 0.1D + this.speed * 0.98D));

        if (left <= 0.02D && this.speed < 0.02D) pace = 0D;

        agent.distance += Math.min(pace, Math.max(0D, left));
        agent.fade = this.getFade(agent.distance, Math.max(pace, this.speed), agent.fade);
        this.stand(agent, agent.distance, false);

        double moved = Math.hypot(agent.velocityX, agent.velocityZ);
        CrowdMode mode = getMode(moved);

        this.setMode(agent, mode == CrowdMode.IDLE ? CrowdMode.READY : mode, moved);

        double yaw = moved > 0.03D ? Driving.getYaw(agent.velocityX, agent.velocityZ) : Driving.getYaw(toX, toZ);

        this.turn(agent, yaw, Driving.getYaw(toX, toZ));
    }

    /** In the car until it's over; returns whether it's out of it. */
    private boolean ride(CrowdAgent agent, int index, int seat)
    {
        TrafficCar car = index < this.cars.size() ? this.cars.get(index) : null;

        if (!this.isCaught())
        {
            if (agent.hiddenUntil == 0)
            {
                /* Back in, before it goes on */
                agent.fade = Math.max(0F, agent.fade - 0.25F);

                if (agent.fade <= 0F) agent.hiddenUntil = Integer.MAX_VALUE;
            }

            return false;
        }

        if (agent.hiddenUntil == 0)
        {
            agent.fade = Math.min(1F, agent.fade + 0.2F);

            return true;
        }

        if (car == null || car.speed > 0.02D || car.fade < 1F || this.tick < this.caughtAt + 8 + seat * 5) return false;

        double yaw = Math.toRadians(car.yaw);
        double side = (seat == 0 ? -1D : 1D) * (this.input.carWidth / 2D + 0.35D);

        agent.hiddenUntil = 0;
        agent.x = agent.prevX = car.x + Math.cos(yaw) * side;
        agent.z = agent.prevZ = car.z + Math.sin(yaw) * side;

        double floor = this.ground.find(agent.x, car.y, agent.z);

        agent.y = agent.prevY = Double.isNaN(floor) ? car.y : floor;
        agent.yaw = agent.prevYaw = agent.headYaw = agent.prevHeadYaw = car.yaw;
        agent.velocityX = agent.velocityZ = 0D;
        agent.fade = 0.2F;
        agent.born = agent.modeStart = this.tick;
        agent.mode = CrowdMode.IDLE;

        return true;
    }

    /** All around whoever has been caught, on the side they have come from first. */
    private void surround(CrowdAgent agent, double[] runner, double toX, double toZ)
    {
        double distance = Math.max(0.01D, Math.hypot(toX, toZ));

        if (agent.purpose != SURROUNDING)
        {
            agent.purpose = SURROUNDING;
            agent.stuck = 0;
        }

        int count = Math.max(1, this.cops.size());
        CrowdPath path = this.input.path;

        Driving.sampleBeyond(path, path.closed ? path.wrap(this.progress) : this.progress, this.sample);

        double back = Math.atan2(-this.sample[4], -this.sample[3]);
        double turn = ((agent.index % 2 == 0 ? 1D : -1D) * (agent.index + 1) / 2D) * Math.min(0.75D, 4.6D / count);
        double radius = (this.getaway != null ? this.input.runnerLength / 2D + 1.4D : 2.4D) + agent.index % 3 * 0.35D;
        double x = runner[0] + Math.cos(back + turn) * radius;
        double z = runner[2] + Math.sin(back + turn) * radius;
        TrafficCar shield = this.getShield(agent);

        if (shield != null)
        {
            /* Behind the car it came in, over the hood */
            double yaw = Math.toRadians(shield.yaw);
            double side = (runner[0] - shield.x) * Math.cos(yaw) + (runner[2] - shield.z) * Math.sin(yaw) > 0D ? -1D : 1D;
            double out = this.input.carWidth / 2D + 0.5D;
            double coverX = shield.x + Math.cos(yaw) * side * out - Math.sin(yaw) * 0.9D;
            double coverZ = shield.z + Math.sin(yaw) * side * out + Math.cos(yaw) * 0.9D;

            if (!Double.isNaN(this.ground.step(coverX, agent.y, coverZ)))
            {
                x = coverX;
                z = coverZ;
                radius = 0D;
            }
        }

        double dx = x - agent.x;
        double dz = z - agent.z;
        double left = Math.hypot(dx, dz);
        boolean near = left < (agent.mode.moving ? 0.25D : 0.7D) || agent.stuck > 30;
        double pace = near ? 0D : Math.min(left, distance > 5D ? 0.27D : 0.14D);

        if (!near)
        {
            double stepX = dx / left * pace;
            double stepZ = dz / left * pace;

            /* Not through the one in the middle, and not through the cars */
            if (distance < radius * 0.8D)
            {
                stepX -= toX / distance * pace * 0.9D;
                stepZ -= toZ / distance * pace * 0.9D;
            }

            for (TrafficCar car : this.cars) this.push(agent, car, this.input.carLength, this.input.carWidth, pace);

            if (this.getaway != null) this.push(agent, this.getaway, this.input.runnerLength, this.input.runnerWidth, pace);

            stepX += this.pushX;
            stepZ += this.pushZ;
            this.pushX = this.pushZ = 0D;

            double floor = this.ground.step(agent.x + stepX, agent.y, agent.z + stepZ);

            if (Double.isNaN(floor))
            {
                /* Good enough */
                this.move(agent, agent.x, agent.y, agent.z);
                near = true;
            }
            else
            {
                this.move(agent, agent.x + stepX, floor, agent.z + stepZ);
            }
        }
        else
        {
            this.move(agent, agent.x, agent.y, agent.z);
        }

        agent.stuck = near ? agent.stuck : Math.hypot(agent.velocityX, agent.velocityZ) < pace * 0.35D ? agent.stuck + 1 : 0;
        this.setMode(agent, near ? CrowdMode.AIM : getMode(pace), pace);

        double yaw = Driving.getYaw(toX, toZ);

        this.turn(agent, near ? yaw : Driving.getYaw(agent.velocityX, agent.velocityZ), yaw);
    }

    /** The car someone hides behind: every other one who gets out of a car does, once those stand all over the place. */
    private TrafficCar getShield(CrowdAgent agent)
    {
        int officer = agent.index - Math.min(MAX_COPS, this.input.cops);

        if (officer < 0 || officer % OFFICERS == 0 || this.input.scatter <= 0D || officer / OFFICERS >= this.cars.size()) return null;

        return this.cars.get(officer / OFFICERS);
    }

    private double pushX;
    private double pushZ;

    /** Along the side of a car instead of through it. */
    private void push(CrowdAgent agent, TrafficCar car, double length, double width, double pace)
    {
        double yaw = Math.toRadians(car.yaw);
        double dx = agent.x - car.x;
        double dz = agent.z - car.z;
        double along = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
        double side = dx * Math.cos(yaw) + dz * Math.sin(yaw);
        double reach = width / 2D + 0.45D;

        if (Math.abs(along) > length / 2D + 0.45D || Math.abs(side) > reach) return;

        double sign = side < 0D ? -1D : 1D;
        double out = Math.min(pace * 1.6D, (reach - Math.abs(side)) * 0.6D);

        this.pushX += Math.cos(yaw) * sign * out;
        this.pushZ += Math.sin(yaw) * sign * out;
    }

    /* On wheels */

    private void place(TrafficCar car, double side, double length, boolean fresh)
    {
        Driving.place(car, this.input.path, side, length, false, this.ground, fresh, this.sample);

        car.fade = this.getFade(car.distance, Math.max(car.speed, this.speed), fresh ? this.tick < 2 && car.distance > -0.4D ? 1F : 0F : car.fade);

        if (fresh) car.prevFade = car.fade;
    }

    private void drive(TrafficCar car, double target, double side, double length, double wide)
    {
        double left = target - car.distance;
        double before = car.speed;
        double wanted = Math.max(0D, Math.min(Math.max(this.speed * 1.35D, 0.25D), left * 0.09D + this.speed * 0.98D));

        if (car == this.getaway) car.speed = this.speed;
        else car.speed += Math.max(-0.035D, Math.min(0.016D, wanted - car.speed));

        if (car.speed < 0.004D) car.speed = 0D;

        /* Never into the one in front */
        if (car != this.getaway) car.speed = Math.min(car.speed, Math.max(0D, left + 1.2D));

        car.distance += car.speed;

        if (car == this.getaway) car.distance = target;

        car.way += car.speed;
        car.drift += (side - car.drift) * 0.05D * Math.min(1D, car.speed * 8D);
        this.place(car, car.drift, length, false);

        double change = (car.speed - before) * 400D;

        car.brake += ((change < -0.8D || car.speed < 0.01D ? 1F : 0F) - car.brake) * 0.4F;
        car.pitch += (float) Math.max(-3.5D, Math.min(2.4D, change * 0.32D));
    }

    /* Where the cars stop */

    /** Around whoever has been caught, as soon as it's clear where that is. */
    private void park()
    {
        if (this.input.scatter <= 0D || !this.isCaught())
        {
            if (this.parked && !this.isCaught()) this.unpark();

            this.parked = false;

            return;
        }

        /* A replay stops wherever it stops */
        if (this.parked || this.input.hasTrail() && this.speed > 0.04D && this.tick < this.caughtAt + 40) return;

        double brakes = (this.input.drives ? 0.012D : 0.03D) * 1.6D;
        double at = this.progress + (this.input.hasTrail() ? 0D : this.speed * this.speed / brakes / 2D);
        double keep = this.getaway != null ? this.input.runnerLength / 2D + 2.4D : 3.7D;
        Parking parking = new Parking(this.input.path, at, keep, this.input.carLength, this.input.carWidth, this.input.scatter, this.input.seed, this.ground);

        this.parked = true;

        for (TrafficCar car : this.cars)
        {
            if (car.detour != null) continue;

            CrowdPath way = parking.find(car);

            if (way == null) continue;

            car.detour = way;
            car.detourFrom = car.distance;
            car.detourTo = Double.NaN;
            car.distance = 0D;
        }
    }

    /** It goes on after all. */
    private void unpark()
    {
        Parking parking = new Parking(this.input.path, this.progress, 0D, this.input.carLength, this.input.carWidth, this.input.scatter, this.input.seed, this.ground);

        for (TrafficCar car : this.cars)
        {
            if (car.detour == null) continue;

            car.detourFrom = this.input.path.project(car.x, car.z);
            car.detourTo = parking.goBack(car);
            car.distance = 0D;
        }
    }

    private void leaveRoad(TrafficCar car)
    {
        boolean back = !Double.isNaN(car.detourTo);
        double left = car.detour.getLength() - car.distance;
        double before = car.speed;
        /* On the brakes as late as it gets */
        double wanted = back ? Math.max(0.2D, this.speed * 1.2D) : Math.min(0.62D, Math.sqrt(Math.max(0D, left - 0.05D) * 2D * 0.024D));

        for (TrafficCar other : this.cars)
        {
            /* Those in front go first */
            if (other.index >= car.index || other.speed < 0.01D) continue;

            double yaw = Math.toRadians(car.yaw);
            double dx = other.x - car.x;
            double dz = other.z - car.z;
            double ahead = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
            double side = Math.abs(dx * Math.cos(yaw) + dz * Math.sin(yaw));

            if (ahead > 0D && side < this.input.carWidth + 0.4D) wanted = Math.min(wanted, Math.max(0.05D, (ahead - this.input.carLength - 1D) * 0.12D + other.speed));
        }

        car.speed += Math.max(-0.045D, Math.min(0.018D, wanted - car.speed));

        if (left < 0.08D && !back) car.speed = 0D;

        car.speed = Math.max(0D, Math.min(car.speed, Math.max(0D, left)));
        car.distance += car.speed;
        car.way += car.speed;
        Driving.place(car, car.detour, 0D, this.input.carLength, false, this.ground, false, this.sample);
        car.fade = this.getFade(car.detourFrom + car.distance, Math.max(car.speed, 0.1D), car.fade);

        double change = (car.speed - before) * 400D;

        car.brake += ((change < -0.8D || car.speed < 0.01D ? 1F : 0F) - car.brake) * 0.4F;
        car.pitch += (float) Math.max(-4.5D, Math.min(2.4D, change * 0.32D));

        if (back && left <= car.speed + 0.05D)
        {
            /* And on along the road */
            car.distance = car.detourTo;
            car.drift = 0D;
            car.detour = null;
        }
    }
}
