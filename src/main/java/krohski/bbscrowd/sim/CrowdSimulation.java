package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Moves the NPCs, one tick at a time.
 *
 * <p>The next state depends on nothing but the previous one and the input, and all the chance
 * comes from the seed. That is what makes every take of a film show the same crowd.</p>
 */
public class CrowdSimulation
{
    public static final int MAX_AGENTS = 300;

    private static final int WANDERING = 1;
    private static final int GATHERING = 2;
    private static final int PANICKING = 3;

    private static final double BODY = 0.3D;
    private static final int MODE_HOLD = 6;

    public List<CrowdAgent> agents = new ArrayList<>();

    /* The wish of every NPC for this tick */
    private double[] wishX = new double[0];
    private double[] wishZ = new double[0];
    private double[] face = new double[0];
    private double[] limit = new double[0];
    private CrowdMode[] wishMode = new CrowdMode[0];

    /* Who talks with whom */
    private int[] groupSize = new int[0];
    private int[] groupRank = new int[0];

    /* Neighbours are looked up through a hash of the cells they are in */
    private int[] heads = new int[0];
    private int[] nexts = new int[0];
    private int[] cellX = new int[0];
    private int[] cellZ = new int[0];
    private double cellSize = 2D;

    private final double[] sample = new double[5];
    private final double[] pair = new double[2];

    private CrowdInput input;
    private Ground ground;
    /** The floor in the middle of the route, where an NPC is being placed */
    private double street = Double.NaN;
    private int tick;

    /** Place everyone for the very first tick. */
    public void start(CrowdInput input, Ground ground)
    {
        this.agents.clear();
        this.input = input;
        this.ground = ground;
        this.tick = 0;
        this.resize();
    }

    /** Move everyone from the previous tick into the given one. */
    public void step(int tick, CrowdInput input, Ground ground)
    {
        this.input = input;
        this.ground = ground;
        this.tick = tick;

        this.resize();

        int size = this.agents.size();

        for (CrowdAgent agent : this.agents)
        {
            agent.prevX = agent.x;
            agent.prevY = agent.y;
            agent.prevZ = agent.z;
            agent.prevYaw = agent.yaw;
            agent.prevHeadYaw = agent.headYaw;
            agent.prevHeadPitch = agent.headPitch;
        }

        this.prepare(size);

        for (int i = 0; i < size; i++)
        {
            this.decide(i, this.agents.get(i));
        }

        for (int i = 0; i < size; i++)
        {
            CrowdAgent agent = this.agents.get(i);

            this.move(i, agent);
            this.look(i, agent);
        }
    }

    /* Setting up */

    private void resize()
    {
        int count = Math.max(0, Math.min(MAX_AGENTS, this.input.count));

        while (this.agents.size() > count)
        {
            this.agents.remove(this.agents.size() - 1);
        }

        while (this.agents.size() < count)
        {
            this.agents.add(this.spawn(this.agents.size(), count));
        }
    }

    private CrowdAgent spawn(int index, int count)
    {
        CrowdAgent agent = new CrowdAgent();

        agent.index = index;
        agent.random = CrowdAgent.mix(this.input.seed * 0x632BE59BD9B4E019L + index * 0x9E3779B97F4A7C15L + 1L);
        agent.pace = 1D + agent.random(-1D, 1D) * this.input.speedVariation;
        agent.lane = this.input.twoWay ? agent.random(0.08D, 1D) : agent.random(-1D, 1D);
        agent.direction = this.input.twoWay && agent.random() < 0.5D ? -1 : 1;
        agent.talkAfter = this.tick + (int) agent.random(0D, 120D);

        double bestX = this.input.x;
        double bestY = this.input.y;
        double bestZ = this.input.z;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (int i = 0; i < 32; i++)
        {
            /* Spread evenly at first, then anywhere there is room */
            this.street = Double.NaN;

            double y = this.pickPlace(agent, i < 6 ? (index + agent.random()) / count : agent.random());
            double x = this.pair[0];
            double z = this.pair[1];
            double floor = this.ground.find(x, y, z);

            /* An NPC keeps to its lane. When that is inside of a house, it starts closer to the middle */
            for (int j = 1; j >= 0 && !Double.isNaN(this.street) && this.isOffStreet(floor); j--)
            {
                x = this.sample[0] + (x - this.sample[0]) * 0.5D * j;
                z = this.sample[2] + (z - this.sample[2]) * 0.5D * j;
                floor = this.ground.find(x, y, z);
            }

            double score = Math.min(this.getClearance(x, z), this.input.spacing * 1.5D);

            if (Double.isNaN(floor)) score -= 100D;
            if (this.isAvoided(x, z, BODY)) score -= 50D;
            if (!this.isInBounds(x, z)) score -= 20D;

            if (score > bestScore)
            {
                bestScore = score;
                bestX = x;
                bestY = Double.isNaN(floor) ? y : floor;
                bestZ = z;
            }

            if (score >= this.input.spacing)
            {
                break;
            }
        }

        if (!this.isInBounds(bestX, bestZ))
        {
            this.getClosestBounds(bestX, bestZ).clamp(bestX, bestZ, BODY, this.pair);
            bestX = this.pair[0];
            bestZ = this.pair[1];
        }

        agent.x = agent.prevX = agent.homeX = bestX;
        agent.y = agent.prevY = bestY;
        agent.z = agent.prevZ = agent.homeZ = bestZ;

        double yaw = agent.random(-180D, 180D);

        if (this.follows())
        {
            CrowdPath path = this.getPath(agent);

            agent.distance = path.project(bestX, bestZ);
            path.sample(agent.distance, this.sample);
            yaw = getYaw(this.sample[3] * agent.direction, this.sample[4] * agent.direction);
        }

        agent.yaw = agent.prevYaw = (float) yaw;
        agent.headYaw = agent.prevHeadYaw = agent.yaw;

        return agent;
    }

    /** Whether this floor belongs to something next to the route, like the roof of a house. */
    private boolean isOffStreet(double floor)
    {
        return Double.isNaN(floor) || Math.abs(floor - this.street) > 2D;
    }

    /** Writes a place to stand into {@link #pair}, and returns the height to look for a floor at. */
    private double pickPlace(CrowdAgent agent, double fraction)
    {
        if (this.follows())
        {
            double total = 0D;

            for (CrowdPath path : this.input.paths) total += path.getLength();

            double at = fraction * total;

            for (int i = 0; i < this.input.paths.size(); i++)
            {
                CrowdPath path = this.input.paths.get(i);

                if (at <= path.getLength() || i == this.input.paths.size() - 1)
                {
                    agent.route = i;
                    path.sample(at, this.sample);

                    double offset = agent.lane * this.input.pathWidth / 2D * agent.direction;

                    this.pair[0] = this.sample[0] - this.sample[4] * offset;
                    this.pair[1] = this.sample[2] + this.sample[3] * offset;
                    this.street = this.ground.find(this.sample[0], this.sample[1], this.sample[2]);

                    return this.sample[1];
                }

                at -= path.getLength();
            }
        }

        return this.pickRandom(agent);
    }

    /** A random place NPCs are allowed at. */
    private double pickRandom(CrowdAgent agent)
    {
        double total = 0D;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.BOUNDS) total += area.halfX * area.halfZ;
        }

        if (total > 0D)
        {
            double at = agent.random() * total;
            CrowdArea picked = null;

            for (CrowdArea area : this.input.areas)
            {
                if (area.type != CrowdArea.BOUNDS) continue;

                picked = area;
                at -= area.halfX * area.halfZ;

                if (at <= 0D) break;
            }

            double lx = agent.random(-1D, 1D) * Math.max(0D, picked.halfX - BODY);
            double lz = agent.random(-1D, 1D) * Math.max(0D, picked.halfZ - BODY);

            this.pair[0] = picked.globalX(lx, lz);
            this.pair[1] = picked.globalZ(lx, lz);

            return picked.y;
        }

        double angle = agent.random(0D, Math.PI * 2D);
        double distance = Math.sqrt(agent.random()) * this.input.radius;

        this.pair[0] = this.input.x + Math.cos(angle) * distance;
        this.pair[1] = this.input.z + Math.sin(angle) * distance;

        return this.input.y;
    }

    private double getClearance(double x, double z)
    {
        double best = Double.MAX_VALUE;

        for (CrowdAgent agent : this.agents)
        {
            best = Math.min(best, Math.hypot(agent.x - x, agent.z - z));
        }

        return best;
    }

    private void prepare(int size)
    {
        if (this.wishX.length < size)
        {
            this.wishX = new double[size];
            this.wishZ = new double[size];
            this.face = new double[size];
            this.limit = new double[size];
            this.wishMode = new CrowdMode[size];
            this.nexts = new int[size];
            this.cellX = new int[size];
            this.cellZ = new int[size];
            this.groupRank = new int[size];
            this.groupSize = new int[size + 1];
            this.heads = new int[Math.max(16, Integer.highestOneBit(size) * 4)];
        }

        this.cellSize = Math.max(2.5D, this.input.spacing);

        Arrays.fill(this.heads, -1);
        Arrays.fill(this.groupSize, 0);

        for (int i = 0; i < size; i++)
        {
            CrowdAgent agent = this.agents.get(i);

            this.cellX[i] = (int) Math.floor(agent.x / this.cellSize);
            this.cellZ[i] = (int) Math.floor(agent.z / this.cellSize);

            int slot = this.hash(this.cellX[i], this.cellZ[i]);

            this.nexts[i] = this.heads[slot];
            this.heads[slot] = i;

            if (agent.group > size)
            {
                /* The one who started this talk is gone from the crowd */
                agent.group = 0;
            }

            if (agent.group > 0)
            {
                this.groupRank[i] = this.groupSize[agent.group];
                this.groupSize[agent.group] += 1;
            }
        }
    }

    private int hash(int x, int z)
    {
        int hash = x * 73856093 ^ z * 19349663;

        return (hash ^ (hash >>> 15)) & (this.heads.length - 1);
    }

    /* Deciding */

    private boolean follows()
    {
        return this.input.behavior == CrowdInput.WALK && !this.input.paths.isEmpty();
    }

    private CrowdPath getPath(CrowdAgent agent)
    {
        return this.input.paths.get(Math.floorMod(agent.route, this.input.paths.size()));
    }

    private void decide(int i, CrowdAgent agent)
    {
        this.wishX[i] = 0D;
        this.wishZ[i] = 0D;
        this.face[i] = Double.NaN;
        this.limit[i] = 0D;
        this.wishMode[i] = CrowdMode.IDLE;

        boolean flees = this.findDanger(agent);

        if (flees)
        {
            agent.panicUntil = this.tick + 50 + (int) agent.random(0D, 60D);
        }

        if (this.input.panic || this.tick < agent.panicUntil)
        {
            this.leaveGroup(agent);
            this.panic(i, agent, flees);
        }
        else
        {
            if (agent.purpose == PANICKING)
            {
                /* Calmed down: find the way back from wherever it ran to */
                agent.purpose = 0;
                agent.hasTarget = false;

                if (this.follows())
                {
                    agent.distance = this.getPath(agent).project(agent.x, agent.z);
                }
            }

            if (this.input.gather)
            {
                if (agent.purpose != GATHERING) this.leaveGroup(agent);

                this.gather(i, agent);
            }
            else if (!this.talk(i, agent))
            {
                if (agent.purpose == GATHERING)
                {
                    agent.purpose = 0;
                    agent.hasTarget = false;

                    if (this.follows())
                    {
                        agent.distance = this.getPath(agent).project(agent.x, agent.z);
                    }
                }

                this.behave(i, agent);
            }
        }

        if (this.wishMode[i].moving)
        {
            this.goAround(i, agent);
        }

        this.keepDistance(i, agent);
    }

    /** Whether there is danger nearby; remembers the closest one as the thing to run from. */
    private boolean findDanger(CrowdAgent agent)
    {
        double best = Double.MAX_VALUE;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type != CrowdArea.DANGER) continue;

            double distance = Math.hypot(agent.x - area.x, agent.z - area.z);

            if (distance < area.radius && distance < best)
            {
                best = distance;
                agent.fleeX = area.x;
                agent.fleeZ = area.z;
                agent.flees = true;
            }
        }

        return best != Double.MAX_VALUE;
    }

    private void panic(int i, CrowdAgent agent, boolean flees)
    {
        boolean reached = Math.hypot(agent.targetX - agent.x, agent.targetZ - agent.z) < 1D;

        if (agent.purpose != PANICKING)
        {
            agent.purpose = PANICKING;
            agent.hasTarget = false;
            agent.flees = flees;
        }

        if (!agent.hasTarget || reached || this.tick >= agent.retarget)
        {
            if (agent.flees && this.tick < agent.panicUntil)
            {
                double angle = Math.atan2(agent.z - agent.fleeZ, agent.x - agent.fleeX) + agent.random(-0.6D, 0.6D);

                agent.targetX = agent.x + Math.cos(angle) * 8D;
                agent.targetZ = agent.z + Math.sin(angle) * 8D;
                agent.retarget = this.tick + (int) agent.random(12D, 28D);
            }
            else
            {
                if (this.hasBounds())
                {
                    this.pickRandom(agent);
                }
                else
                {
                    double angle = agent.random(0D, Math.PI * 2D);
                    double distance = agent.random(6D, 16D);

                    this.pair[0] = agent.x + Math.cos(angle) * distance;
                    this.pair[1] = agent.z + Math.sin(angle) * distance;
                }

                agent.targetX = this.pair[0];
                agent.targetZ = this.pair[1];
                agent.retarget = this.tick + (int) agent.random(25D, 70D);
            }

            agent.hasTarget = true;
        }

        this.goTo(i, agent, agent.targetX, agent.targetZ, this.input.runSpeed, CrowdMode.PANIC);
    }

    private void gather(int i, CrowdAgent agent)
    {
        CrowdArea place = null;
        double best = Double.MAX_VALUE;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type != CrowdArea.GATHER) continue;

            double distance = Math.hypot(agent.x - area.x, agent.z - area.z);

            if (distance < best)
            {
                best = distance;
                place = area;
            }
        }

        double centerX = place == null ? this.input.x : place.x;
        double centerZ = place == null ? this.input.z : place.z;

        if (agent.purpose != GATHERING || !agent.hasTarget)
        {
            /* Around the middle rather than on it: that is where the thing to look at is */
            double angle = agent.random(0D, Math.PI * 2D);
            double distance = Math.sqrt(agent.random(0.2D, 1D));
            double halfX = place == null ? this.input.radius * 0.6D : place.halfX;
            double halfZ = place == null ? this.input.radius * 0.6D : place.halfZ;
            double lx = Math.cos(angle) * distance * halfX;
            double lz = Math.sin(angle) * distance * halfZ;

            agent.purpose = GATHERING;
            agent.hasTarget = true;
            agent.targetX = place == null ? centerX + lx : place.globalX(lx, lz);
            agent.targetZ = place == null ? centerZ + lz : place.globalZ(lx, lz);
        }

        double left = Math.hypot(agent.targetX - agent.x, agent.targetZ - agent.z);

        if (left > (agent.mode == CrowdMode.WATCH ? 1.2D : 0.35D) && agent.stuck < 20)
        {
            this.goTo(i, agent, agent.targetX, agent.targetZ, this.getCruise(), this.getCruiseMode());
        }
        else
        {
            this.wishMode[i] = CrowdMode.WATCH;
            this.face[i] = getYaw(centerX - agent.x, centerZ - agent.z);
        }
    }

    private void behave(int i, CrowdAgent agent)
    {
        if (this.input.behavior == CrowdInput.STAND)
        {
            double away = Math.hypot(agent.homeX - agent.x, agent.homeZ - agent.z);

            if (away > (agent.mode.moving ? 0.25D : 0.9D))
            {
                this.goTo(i, agent, agent.homeX, agent.homeZ, this.input.walkSpeed * 0.8D, CrowdMode.WALK);
            }

            return;
        }

        if (this.tick < agent.idleUntil)
        {
            return;
        }

        if (!this.input.run && agent.random() < this.input.stopChance * 0.004D)
        {
            agent.idleUntil = this.tick + (int) agent.random(35D, 130D);

            return;
        }

        if (this.hasBounds() && !this.isInBounds(agent.x, agent.z))
        {
            CrowdArea area = this.getClosestBounds(agent.x, agent.z);

            area.clamp(agent.x, agent.z, BODY * 2D, this.pair);
            this.goTo(i, agent, this.pair[0], this.pair[1], this.getCruise(), this.getCruiseMode());

            return;
        }

        if (this.follows()) this.follow(i, agent);
        else this.wander(i, agent);
    }

    private void follow(int i, CrowdAgent agent)
    {
        CrowdPath path = this.getPath(agent);

        path.sample(agent.distance, this.sample);

        double dx = agent.x - this.sample[0];
        double dz = agent.z - this.sample[2];

        if (Math.hypot(dx, dz) > this.input.pathWidth / 2D + 4D)
        {
            agent.distance = path.project(agent.x, agent.z);
        }
        else
        {
            /* How far it really got, so nobody runs ahead of their own feet when held up */
            agent.distance = path.wrap(agent.distance + dx * this.sample[3] + dz * this.sample[4]);
        }

        double length = path.getLength();

        if (!path.closed)
        {
            boolean end = agent.direction > 0 ? agent.distance >= length - 0.3D : agent.distance <= 0.3D;

            if (end && this.input.pathEnds == CrowdInput.END_RESTART && length > 2D)
            {
                this.restart(agent, path);
            }
            else if (end)
            {
                agent.direction = -agent.direction;
                agent.turnCooldown = this.tick + 30;
            }
        }

        double ahead = agent.distance + agent.direction * (1.2D + this.getCruise() * 0.25D);

        path.sample(ahead, this.sample);

        if (this.hasBounds() && !this.isInBounds(this.sample[0], this.sample[2]) && this.tick >= agent.turnCooldown)
        {
            agent.direction = -agent.direction;
            agent.turnCooldown = this.tick + 30;
            path.sample(agent.distance + agent.direction * 1.5D, this.sample);
        }

        double offset = agent.lane * this.input.pathWidth / 2D * agent.direction;

        this.goTo(i, agent, this.sample[0] - this.sample[4] * offset, this.sample[2] + this.sample[3] * offset, this.getCruise(), this.getCruiseMode());
    }

    private void restart(CrowdAgent agent, CrowdPath path)
    {
        agent.distance = agent.direction > 0 ? 0.31D : path.getLength() - 0.31D;
        path.sample(agent.distance, this.sample);

        double offset = agent.lane * this.input.pathWidth / 2D * agent.direction;
        double x = this.sample[0] - this.sample[4] * offset;
        double z = this.sample[2] + this.sample[3] * offset;
        double floor = this.ground.find(x, this.sample[1], z);

        this.street = this.ground.find(this.sample[0], this.sample[1], this.sample[2]);

        if (this.isOffStreet(floor))
        {
            x = this.sample[0];
            z = this.sample[2];
            floor = this.street;
        }

        agent.x = agent.prevX = x;
        agent.y = agent.prevY = Double.isNaN(floor) ? this.sample[1] : floor;
        agent.z = agent.prevZ = z;
        agent.yaw = agent.prevYaw = (float) getYaw(this.sample[3] * agent.direction, this.sample[4] * agent.direction);
        agent.headYaw = agent.prevHeadYaw = agent.yaw;
    }

    private void wander(int i, CrowdAgent agent)
    {
        if (agent.purpose != WANDERING)
        {
            agent.purpose = WANDERING;
            agent.hasTarget = false;
        }

        if (agent.hasTarget && Math.hypot(agent.targetX - agent.x, agent.targetZ - agent.z) < 0.6D)
        {
            agent.hasTarget = false;

            if (!this.input.run && agent.random() < this.input.stopChance)
            {
                agent.idleUntil = this.tick + (int) agent.random(30D, 140D);

                return;
            }
        }

        if (!agent.hasTarget)
        {
            for (int j = 0; j < 6; j++)
            {
                this.pickRandom(agent);

                if (!this.isAvoided(this.pair[0], this.pair[1], BODY)) break;
            }

            agent.targetX = this.pair[0];
            agent.targetZ = this.pair[1];
            agent.hasTarget = true;
        }

        this.goTo(i, agent, agent.targetX, agent.targetZ, this.getCruise(), this.getCruiseMode());
    }

    private double getCruise()
    {
        return this.input.run ? this.input.runSpeed : this.input.walkSpeed;
    }

    private CrowdMode getCruiseMode()
    {
        return this.input.run ? CrowdMode.RUN : CrowdMode.WALK;
    }

    private void goTo(int i, CrowdAgent agent, double x, double z, double speed, CrowdMode mode)
    {
        double dx = x - agent.x;
        double dz = z - agent.z;
        double distance = Math.hypot(dx, dz);
        double pace = speed / 20D * agent.pace;

        if (distance < 1.0E-4D || pace <= 1.0E-5D)
        {
            return;
        }

        this.wishX[i] = dx / distance * Math.min(pace, distance);
        this.wishZ[i] = dz / distance * Math.min(pace, distance);
        this.limit[i] = pace;
        this.wishMode[i] = mode;
    }

    /* Talking */

    private void leaveGroup(CrowdAgent agent)
    {
        if (agent.group != 0)
        {
            agent.group = 0;
            agent.talkAfter = this.tick + 80 + (int) (agent.random(60D, 420D) * (1.3D - this.input.talkChance));
            agent.idleUntil = this.tick;
        }
    }

    private boolean talk(int i, CrowdAgent agent)
    {
        if (agent.group != 0 && (this.tick >= agent.talkUntil || this.groupSize[agent.group] < 2 || agent.stuck > 25))
        {
            this.leaveGroup(agent);
        }

        if (agent.group == 0)
        {
            boolean ready = this.input.talkChance > 0D && !this.input.run && this.tick >= agent.talkAfter && (this.tick + agent.index) % 10 == 0;

            if (!ready || agent.random() >= this.input.talkChance * 0.5D || !this.startTalking(i, agent))
            {
                return false;
            }
        }

        double left = Math.hypot(agent.slotX - agent.x, agent.slotZ - agent.z);

        if (left > (agent.mode.moving ? 0.12D : 0.45D))
        {
            this.goTo(i, agent, agent.slotX, agent.slotZ, this.input.walkSpeed * 0.7D, CrowdMode.WALK);

            return true;
        }

        int size = Math.max(1, this.groupSize[agent.group]);
        long turn = CrowdAgent.mix(agent.group * 7919L + this.tick / 55 + this.input.seed);

        this.face[i] = getYaw(agent.groupX - agent.x, agent.groupZ - agent.z);
        this.wishMode[i] = Math.floorMod(turn, size) == this.groupRank[i] ? CrowdMode.TALK : CrowdMode.IDLE;

        return true;
    }

    private boolean startTalking(int i, CrowdAgent agent)
    {
        int found = -1;
        double best = 2.2D;

        for (int cx = this.cellX[i] - 1; cx <= this.cellX[i] + 1; cx++)
        {
            for (int cz = this.cellZ[i] - 1; cz <= this.cellZ[i] + 1; cz++)
            {
                for (int j = this.heads[this.hash(cx, cz)]; j != -1; j = this.nexts[j])
                {
                    if (j == i || this.cellX[j] != cx || this.cellZ[j] != cz) continue;

                    CrowdAgent other = this.agents.get(j);
                    double distance = Math.hypot(other.x - agent.x, other.z - agent.z);

                    if (distance >= best || Math.abs(other.y - agent.y) > 1D || this.tick < other.panicUntil) continue;

                    boolean joins = other.group != 0 && this.groupSize[other.group] < this.input.talkGroup && other.talkUntil - this.tick > 40;
                    boolean starts = other.group == 0 && this.tick >= other.talkAfter && this.groupSize[agent.index + 1] == 0;

                    if (joins || starts)
                    {
                        found = j;
                        best = distance;
                    }
                }
            }
        }

        if (found == -1 || this.input.talkGroup < 2)
        {
            return false;
        }

        CrowdAgent other = this.agents.get(found);

        if (other.group != 0)
        {
            return this.join(i, agent, other);
        }

        double angle = Math.atan2(agent.z - other.z, agent.x - other.x);
        int group = agent.index + 1;
        int until = this.tick + (int) agent.random(this.input.talkMin, Math.max(this.input.talkMin + 1, this.input.talkMax));
        double x = (agent.x + other.x) / 2D;
        double z = (agent.z + other.z) / 2D;

        this.takeSlot(agent, group, until, x, z, angle);
        this.takeSlot(other, group, until, x, z, angle + Math.PI);
        this.groupRank[i] = 0;
        this.groupRank[found] = 1;
        this.groupSize[group] = 2;

        return true;
    }

    private boolean join(int i, CrowdAgent agent, CrowdAgent other)
    {
        double base = Math.atan2(agent.z - other.groupZ, agent.x - other.groupX);

        for (int attempt = 0; attempt < 6; attempt++)
        {
            double angle = base + (attempt % 2 == 0 ? 1 : -1) * ((attempt + 1) / 2) * 0.7D;
            double x = other.groupX + Math.cos(angle) * this.getTalkDistance();
            double z = other.groupZ + Math.sin(angle) * this.getTalkDistance();
            boolean free = true;

            for (CrowdAgent member : this.agents)
            {
                if (member.group == other.group && Math.hypot(member.slotX - x, member.slotZ - z) < 0.65D)
                {
                    free = false;

                    break;
                }
            }

            if (free)
            {
                this.takeSlot(agent, other.group, other.talkUntil, other.groupX, other.groupZ, angle);
                this.groupRank[i] = this.groupSize[other.group];
                this.groupSize[other.group] += 1;

                return true;
            }
        }

        return false;
    }

    private double getTalkDistance()
    {
        return 0.7D;
    }

    private void takeSlot(CrowdAgent agent, int group, int until, double x, double z, double angle)
    {
        agent.group = group;
        agent.talkUntil = until;
        agent.groupX = x;
        agent.groupZ = z;
        agent.slotX = x + Math.cos(angle) * this.getTalkDistance();
        agent.slotZ = z + Math.sin(angle) * this.getTalkDistance();
        agent.idleUntil = 0;
        agent.stuck = 0;
    }

    /* Moving */

    private boolean hasBounds()
    {
        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.BOUNDS) return true;
        }

        return false;
    }

    private boolean isInBounds(double x, double z)
    {
        boolean bounded = false;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type != CrowdArea.BOUNDS) continue;
            if (area.contains(x, z, 0D)) return true;

            bounded = true;
        }

        return !bounded;
    }

    private CrowdArea getClosestBounds(double x, double z)
    {
        CrowdArea closest = null;
        double best = Double.MAX_VALUE;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type != CrowdArea.BOUNDS) continue;

            area.clamp(x, z, 0D, this.pair);

            double distance = Math.hypot(this.pair[0] - x, this.pair[1] - z);

            if (distance < best)
            {
                best = distance;
                closest = area;
            }
        }

        return closest;
    }

    private boolean isAvoided(double x, double z, double margin)
    {
        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.AVOID && area.contains(x, z, margin)) return true;
        }

        return false;
    }

    /** Turn the wish along the side of a forbidden box when it leads into one. */
    private void goAround(int i, CrowdAgent agent)
    {
        double speed = Math.hypot(this.wishX[i], this.wishZ[i]);

        if (speed <= 1.0E-6D) return;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type != CrowdArea.AVOID) continue;

            double dx = this.wishX[i] / speed;
            double dz = this.wishZ[i] / speed;

            if (!area.contains(agent.x + dx * 0.9D, agent.z + dz * 0.9D, BODY + 0.1D)) continue;

            double lx = area.localX(agent.x, agent.z);
            double lz = area.localZ(agent.x, agent.z);
            boolean side = area.halfX - Math.abs(lx) < area.halfZ - Math.abs(lz);
            double ldx = side ? 0D : (lx < 0D ? -1D : 1D);
            double ldz = side ? (lz < 0D ? -1D : 1D) : 0D;

            this.wishX[i] = (area.globalX(ldx, ldz) - area.x) * speed;
            this.wishZ[i] = (area.globalZ(ldx, ldz) - area.z) * speed;
        }
    }

    private void keepDistance(int i, CrowdAgent agent)
    {
        boolean moving = this.wishMode[i].moving;
        double wish = Math.hypot(this.wishX[i], this.wishZ[i]);
        double dirX = wish <= 1.0E-6D ? 0D : this.wishX[i] / wish;
        double dirZ = wish <= 1.0E-6D ? 0D : this.wishZ[i] / wish;
        double personal = moving ? this.input.spacing : Math.min(0.6D, this.input.spacing);
        double force = moving ? this.limit[i] * 0.9D : 0.02D;
        double range = moving ? Math.max(1.7D, personal) : personal;
        double pushX = 0D;
        double pushZ = 0D;

        for (int cx = this.cellX[i] - 1; cx <= this.cellX[i] + 1; cx++)
        {
            for (int cz = this.cellZ[i] - 1; cz <= this.cellZ[i] + 1; cz++)
            {
                for (int j = this.heads[this.hash(cx, cz)]; j != -1; j = this.nexts[j])
                {
                    if (j == i || this.cellX[j] != cx || this.cellZ[j] != cz) continue;

                    CrowdAgent other = this.agents.get(j);

                    if (agent.group != 0 && agent.group == other.group) continue;

                    double dx = agent.x - other.x;
                    double dz = agent.z - other.z;
                    double distance = Math.hypot(dx, dz);

                    if (distance >= range || Math.abs(agent.y - other.y) > 1.5D) continue;

                    if (distance < 1.0E-4D)
                    {
                        /* Right on top of each other: any direction, as long as they differ */
                        dx = i < j ? 1D : -1D;
                        dz = 0.3D;
                        distance = 1D;
                    }

                    if (distance < personal)
                    {
                        double strength = (1D - distance / personal) * force * 1.6D;

                        pushX += dx / distance * strength;
                        pushZ += dz / distance * strength;
                    }

                    if (moving)
                    {
                        double front = -(dx * dirX + dz * dirZ) / distance;
                        double along = other.velocityX * dirX + other.velocityZ * dirZ;

                        if (front > 0.5D && along < wish * 0.6D)
                        {
                            /* Someone in the way: pass on the side they leave free, or on the right */
                            double side = dx * -dirZ + dz * dirX;
                            double sign = Math.abs(side) < 0.15D ? 1D : Math.signum(side);
                            double strength = (1D - distance / range) * force * front * sign;

                            pushX += -dirZ * strength;
                            pushZ += dirX * strength;
                        }
                    }
                }
            }
        }

        this.wishX[i] += pushX;
        this.wishZ[i] += pushZ;

        double max = moving ? this.limit[i] : 0.03D;
        double speed = Math.hypot(this.wishX[i], this.wishZ[i]);

        if (speed > max)
        {
            this.wishX[i] *= max / speed;
            this.wishZ[i] *= max / speed;
        }
    }

    private void move(int i, CrowdAgent agent)
    {
        double grip = this.wishMode[i].moving ? 0.3D : 0.5D;

        agent.velocityX += (this.wishX[i] - agent.velocityX) * grip;
        agent.velocityZ += (this.wishZ[i] - agent.velocityZ) * grip;

        double x = agent.x + agent.velocityX;
        double z = agent.z + agent.velocityZ;

        if (this.isAvoided(x, z, BODY))
        {
            for (CrowdArea area : this.input.areas)
            {
                if (area.type == CrowdArea.AVOID && area.contains(x, z, BODY))
                {
                    area.eject(x, z, BODY, this.pair);

                    /* Slides along the side, but comes out gradually when the box was put on top of it */
                    double dx = this.pair[0] - agent.x;
                    double dz = this.pair[1] - agent.z;
                    double distance = Math.hypot(dx, dz);
                    double max = Math.max(0.15D, this.limit[i]);
                    double scale = distance > max ? max / distance : 1D;

                    x = agent.x + dx * scale;
                    z = agent.z + dz * scale;
                }
            }
        }

        if (!this.isInBounds(x, z) && this.isInBounds(agent.x, agent.z))
        {
            this.getClosestBounds(x, z).clamp(x, z, 0.001D, this.pair);
            x = this.pair[0];
            z = this.pair[1];
        }

        double floor = this.ground.step(x, agent.y, z);

        if (Double.isNaN(floor))
        {
            double floorX = this.ground.step(x, agent.y, agent.z);
            double floorZ = this.ground.step(agent.x, agent.y, z);

            if (!Double.isNaN(floorX) && (Double.isNaN(floorZ) || Math.abs(agent.velocityX) >= Math.abs(agent.velocityZ)))
            {
                z = agent.z;
                floor = floorX;
            }
            else if (!Double.isNaN(floorZ))
            {
                x = agent.x;
                floor = floorZ;
            }
            else
            {
                x = agent.x;
                z = agent.z;
                floor = agent.y;
            }
        }

        double moved = Math.hypot(x - agent.x, z - agent.z);

        agent.velocityX = x - agent.x;
        agent.velocityZ = z - agent.z;
        agent.x = x;
        agent.y += Math.max(-0.6D, Math.min(0.5D, floor - agent.y));
        agent.z = z;

        this.checkStuck(i, agent, moved);
        this.updateMode(i, agent);
    }

    private void checkStuck(int i, CrowdAgent agent, double moved)
    {
        if (!this.wishMode[i].moving || moved > this.limit[i] * 0.3D)
        {
            agent.stuck = 0;

            return;
        }

        agent.stuck += 1;

        if (agent.stuck == 15 && agent.group == 0 && agent.purpose != GATHERING)
        {
            agent.hasTarget = false;

            if (this.follows() && this.tick >= agent.turnCooldown)
            {
                if (this.input.twoWay) agent.direction = -agent.direction;

                agent.turnCooldown = this.tick + 40;
            }

            if (agent.purpose == PANICKING)
            {
                /* Cornered: any way out will do */
                agent.flees = false;
                agent.retarget = 0;
            }
            else
            {
                agent.idleUntil = this.tick + (int) agent.random(5D, 30D);
            }

            agent.stuck = 0;
        }
    }

    private void updateMode(int i, CrowdAgent agent)
    {
        CrowdMode mode = this.wishMode[i];

        if (mode.moving && mode != CrowdMode.PANIC && agent.stuck > 8)
        {
            mode = CrowdMode.IDLE;
        }

        agent.modeTicks += 1;

        if (mode != agent.mode && (agent.modeTicks >= MODE_HOLD || mode == CrowdMode.PANIC || this.tick <= 1))
        {
            agent.mode = mode;
            agent.modeTicks = 0;
        }

        if (agent.mode.moving && this.limit[i] > 0D)
        {
            agent.stride = Math.round(this.limit[i] * 200D) / 200F;
        }
    }

    /* Looking */

    private void look(int i, CrowdAgent agent)
    {
        double speed = Math.hypot(agent.velocityX, agent.velocityZ);
        double target = agent.yaw;

        if (agent.mode.moving && speed > 0.01D) target = getYaw(agent.velocityX, agent.velocityZ);
        else if (!Double.isNaN(this.face[i])) target = this.face[i];

        double turn = wrap(target - agent.yaw);
        double max = agent.mode == CrowdMode.PANIC ? 32D : 16D;

        agent.yaw += (float) Math.max(-max, Math.min(max, turn * 0.35D));

        if (this.tick >= agent.glanceUntil)
        {
            this.glance(agent);
        }

        boolean listening = agent.group != 0 && !agent.mode.moving;
        double pitch = agent.glancePitch;

        if (listening && agent.mode == CrowdMode.IDLE)
        {
            /* A nod every now and then */
            double nod = Math.sin(this.tick * 0.45D + agent.index);

            if (Math.floorMod(this.tick / 14 + agent.index, 4) == 0) pitch += Math.max(0D, nod) * 14D;
        }

        double head = agent.yaw + (listening ? agent.glanceYaw * 0.3D : agent.glanceYaw);

        agent.headYaw += (float) (wrap(head - agent.headYaw) * 0.22D);
        agent.headYaw = agent.yaw + (float) Math.max(-70D, Math.min(70D, wrap(agent.headYaw - agent.yaw)));
        agent.headPitch += (float) ((pitch - agent.headPitch) * 0.25D);
    }

    private void glance(CrowdAgent agent)
    {
        double chance;
        double angle;
        double min;
        double max;

        switch (agent.mode)
        {
            case PANIC -> { chance = 0.7D; angle = 60D; min = 6D; max = 18D; }
            case WALK, RUN -> { chance = 0.3D; angle = 42D; min = 15D; max = 50D; }
            case WATCH -> { chance = 0.5D; angle = 16D; min = 20D; max = 60D; }
            default -> { chance = 0.65D; angle = 55D; min = 18D; max = 70D; }
        }

        boolean looks = agent.random() < chance;

        agent.glanceYaw = looks ? (float) agent.random(-angle, angle) : 0F;
        agent.glancePitch = looks ? (float) agent.random(-10D, 12D) : 0F;
        agent.glanceUntil = this.tick + (int) agent.random(min, max);
    }

    /** Minecraft's yaw for looking in this direction, in degrees. */
    private static double getYaw(double dx, double dz)
    {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static double wrap(double angle)
    {
        angle = (angle + 180D) % 360D;

        return angle < 0D ? angle + 180D : angle - 180D;
    }
}
