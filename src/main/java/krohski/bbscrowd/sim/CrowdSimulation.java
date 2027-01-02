package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Moves the NPCs, one tick at a time.
 *
 * <p>The next state depends on nothing but the previous one and the input, and all the chance
 * comes from the seed. That is what makes every take of a film show the same crowd.</p>
 */
public final class CrowdSimulation
{
    public static final int MAX_AGENTS = 300;

    private static final int WANDERING = 1;
    private static final int GATHERING = 2;
    private static final int PANICKING = 3;
    private static final int GOING_HOME = 4;
    private static final int MARCHING = 5;
    private static final int SURROUNDING = 6;
    private static final int SHELTERING = 7;
    private static final int AFRAID = 8;
    private static final int SHOPPING = 9;

    private static final double BODY = 0.3D;
    private static final int MODE_HOLD = 6;

    public List<CrowdAgent> agents = new ArrayList<>();

    /** Which one of the crowds in a film this is */
    private final int id;
    /** This crowd and the ones it minds, always in the same order, and where this one starts in there */
    private final List<CrowdAgent> everyone = new ArrayList<>();
    private List<CrowdSimulation> crowds = List.of(this);
    private int offset;

    /* The wish of every NPC for this tick */
    private double[] wishX = new double[0];
    private double[] wishZ = new double[0];
    private double[] face = new double[0];
    private double[] limit = new double[0];
    /** Goes exactly where it is told, without gathering speed */
    private boolean[] exact = new boolean[0];
    /** Who to look at, or -1 */
    private int[] watched = new int[0];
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
    private final CrowdSpots spots = new CrowdSpots();
    private final CrowdHall hall = new CrowdHall();
    private final Wayfinder wayfinder = new Wayfinder();
    private final double[] corner = new double[2];

    /** Whether there is somebody at a place who sells, see {@link Residents} */
    public IntPredicate served = (place) -> true;

    private CrowdInput input;
    private Ground ground;
    /** The floor in the middle of the route, where an NPC is being placed */
    private double street = Double.NaN;
    private int tick;

    public CrowdSimulation()
    {
        this(0);
    }

    public CrowdSimulation(int id)
    {
        this.id = id;
    }

    /** What this crowd is told next, for the others to know when they are ahead of it. */
    public void tell(CrowdInput input)
    {
        this.input = input;
    }

    /** @param crowds the crowds that share a place, with this one among them */
    public void setCrowds(List<CrowdSimulation> crowds)
    {
        this.crowds = crowds;
    }

    /** The number an NPC is known by to all crowds. */
    private static int getNumber(CrowdAgent agent)
    {
        return agent.crowd * MAX_AGENTS + agent.index;
    }

    /** The NPC with this number, if it's around. */
    private CrowdAgent find(int number)
    {
        if (number < 0) return null;

        int crowd = number / MAX_AGENTS;
        int index = number % MAX_AGENTS;

        if (crowd >= this.crowds.size()) return null;

        List<CrowdAgent> agents = this.crowds.get(crowd).agents;

        return index >= agents.size() || agents.get(index).hiddenUntil != 0 ? null : agents.get(index);
    }

    /** Whether it can be talked to by this crowd. */
    private boolean mingles(CrowdAgent agent)
    {
        if (agent.crowd == this.id) return true;

        CrowdInput input = this.crowds.get(agent.crowd).input;

        return this.input.mingle == CrowdInput.MINGLE_TALK && input != null && input.mingle == CrowdInput.MINGLE_TALK && input.talkChance > 0D && input.behavior <= CrowdInput.WANDER && !input.gather && !input.panic;
    }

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
            agent.prevFade = agent.fade;
            agent.prevCover = agent.cover;
        }

        if (this.input.behavior == CrowdInput.HALL) this.hall.update(this.input, size - this.countWalkers(size), ground);

        for (CrowdAgent agent : this.agents)
        {
            this.comeAndGo(agent);
            this.holdUmbrella(agent);
        }

        this.prepare(size);

        if (this.input.behavior == CrowdInput.HALL)
        {
            this.hall.update(this.input, size - this.countWalkers(size), ground);
        }

        if (this.input.behavior == CrowdInput.QUEUE)
        {
            this.serve();
        }

        for (int i = 0; i < size; i++)
        {
            if (this.agents.get(i).hiddenUntil == 0) this.decide(i, this.agents.get(i));
        }

        for (int i = 0; i < size; i++)
        {
            CrowdAgent agent = this.agents.get(i);

            if (agent.hiddenUntil != 0) continue;

            if (!this.input.obstacles.isEmpty()) this.mind(i, agent);
            if (!this.input.signals.isEmpty()) this.waitToCross(i, agent);

            for (Star star : this.input.stars) this.makeWay(i, agent, star.x(), star.y(), star.z(), star.velocityX(), star.velocityZ());

            this.move(i, agent);
            this.look(i, agent);
        }
    }

    /** Get out of the way of cars, wait for them at the side of the road, and walk around fighters. */
    private void mind(int i, CrowdAgent agent)
    {
        for (Obstacle other : this.input.obstacles)
        {
            double dx = agent.x - other.x();
            double dz = agent.z - other.z();
            double reach = other.halfLength() + 2D + other.speed() * 30D;

            if (dx * dx + dz * dz > reach * reach || Math.abs(agent.y - other.y()) > 2.5D) continue;

            if (!other.vehicle())
            {
                double distance = Math.max(0.01D, Math.hypot(dx, dz));

                if (distance < 1.1D)
                {
                    double push = (1.1D - distance) * 0.12D;

                    this.wishX[i] += dx / distance * push;
                    this.wishZ[i] += dz / distance * push;
                }

                /* Those who run right through the middle of everything */
                if (other.speed() > 0.14D) this.makeWay(i, agent, other.x(), other.y(), other.z(), other.dirX() * other.speed(), other.dirZ() * other.speed());

                continue;
            }

            /* The place next to the car: along it, and to its side */
            double along = dx * other.dirX() + dz * other.dirZ();
            double side = dx * -other.dirZ() + dz * other.dirX();
            double sign = side < 0D ? -1D : 1D;
            double width = other.halfWidth() + BODY + 0.25D;
            double front = other.halfLength() + BODY + 0.3D;

            if (Math.abs(side) < width)
            {
                if (Math.abs(along) < front || along > 0D && along < front + other.speed() * 24D && other.speed() > 0.02D)
                {
                    /* On the road in front of it: quickly to the closest side */
                    double hurry = Math.max(this.limit[i], other.speed() > 0.02D ? this.input.runSpeed / 20D : 0.05D);
                    double back = Math.abs(along) < front && other.speed() <= 0.02D ? Math.signum(along) * 0.4D : 0D;

                    this.wishX[i] = (-other.dirZ() * sign + other.dirX() * back) * hurry;
                    this.wishZ[i] = (other.dirX() * sign + other.dirZ() * back) * hurry;
                    this.limit[i] = hurry;

                    if (this.wishMode[i].moving) continue;

                    this.wishMode[i] = hurry > this.input.walkSpeed / 20D * 1.4D ? CrowdMode.RUN : CrowdMode.WALK;
                }
            }
            else if (Math.abs(side) < width + 1D)
            {
                double inward = (this.wishX[i] * -other.dirZ() + this.wishZ[i] * other.dirX()) * -sign;

                if (inward <= 0D) continue;

                if (Math.abs(along) < front)
                {
                    /* Right next to it: along the side, but not into it */
                    this.wishX[i] += -other.dirZ() * sign * inward;
                    this.wishZ[i] += other.dirX() * sign * inward;
                }
                else if (along > 0D && other.speed() > 0.02D && along < front + other.speed() * 36D)
                {
                    /* About to step in front of it: let it pass */
                    this.wishX[i] = 0D;
                    this.wishZ[i] = 0D;
                    this.face[i] = getYaw(-dx, -dz);

                    if (this.wishMode[i] != CrowdMode.PANIC) this.wishMode[i] = CrowdMode.IDLE;
                }
            }
        }
    }

    /** Let someone through who isn't going to walk around anybody. */
    private void makeWay(int i, CrowdAgent agent, double x, double y, double z, double velocityX, double velocityZ)
    {
        double dx = agent.x - x;
        double dz = agent.z - z;
        double distance = Math.hypot(dx, dz);
        double speed = Math.hypot(velocityX, velocityZ);

        if (distance > 1.2D + speed * 22D || Math.abs(agent.y - y) > 2.5D) return;

        double stepX = 0D;
        double stepZ = 0D;

        if (distance < 0.95D)
        {
            double push = (0.95D - distance) * 0.3D;

            stepX = (distance < 0.01D ? 1D : dx / distance) * push;
            stepZ = (distance < 0.01D ? 0D : dz / distance) * push;
        }

        if (speed > 0.03D)
        {
            double dirX = velocityX / speed;
            double dirZ = velocityZ / speed;
            double along = dx * dirX + dz * dirZ;
            double side = dx * -dirZ + dz * dirX;

            if (along > -0.2D && along < 1D + speed * 20D && Math.abs(side) < 0.95D)
            {
                /* To the side it is on already, unless it's right in the middle */
                double sign = Math.abs(side) < 0.12D ? (CrowdAgent.mix(agent.index + 5L) & 1L) * 2D - 1D : Math.signum(side);
                double hurry = Math.max(this.input.walkSpeed / 20D, speed * 0.75D) * Math.min(1D, (0.95D - Math.abs(side)) * 2.5D);

                stepX += -dirZ * sign * hurry;
                stepZ += dirX * sign * hurry;

                /* And not towards it at the same time */
                double against = this.wishX[i] * dirX + this.wishZ[i] * dirZ;

                if (against < 0D)
                {
                    this.wishX[i] -= dirX * against * 0.8D;
                    this.wishZ[i] -= dirZ * against * 0.8D;
                }
            }
        }

        double step = Math.hypot(stepX, stepZ);

        if (step < 0.004D) return;

        this.exact[i] = false;
        this.wishX[i] += stepX;
        this.wishZ[i] += stepZ;

        double wish = Math.hypot(this.wishX[i], this.wishZ[i]);
        double max = Math.max(this.limit[i], Math.max(this.input.walkSpeed / 20D, speed));

        if (wish > max)
        {
            this.wishX[i] *= max / wish;
            this.wishZ[i] *= max / wish;
        }

        if (step > 0.03D && !this.wishMode[i].moving)
        {
            this.limit[i] = Math.max(0.03D, Math.min(max, wish));
            this.wishMode[i] = step > this.input.walkSpeed / 20D * 1.6D ? CrowdMode.RUN : CrowdMode.WALK;
        }
    }

    /** At the stripes, until it's their turn. */
    private void waitToCross(int i, CrowdAgent agent)
    {
        for (Signal signal : this.input.signals)
        {
            double dx = agent.x - signal.x();
            double dz = agent.z - signal.z();
            double along = dx * signal.dirX() + dz * signal.dirZ();
            double side = dx * -signal.dirZ() + dz * signal.dirX();

            if (Math.abs(side) > signal.halfWidth() + 1.5D || Math.abs(along) > signal.halfLength() + 3D || Math.abs(agent.y - signal.y()) > 3D) continue;

            double inward = -(this.wishX[i] * signal.dirX() + this.wishZ[i] * signal.dirZ()) * Math.signum(along);
            double wish = Math.hypot(this.wishX[i], this.wishZ[i]);

            if (Math.abs(along) <= signal.halfLength())
            {
                /* On the road already: get off it before the cars come */
                if (!signal.walk() && this.wishMode[i] == CrowdMode.WALK && wish > 1.0E-4D)
                {
                    this.limit[i] = this.input.runSpeed / 20D * 0.8D * agent.pace;
                    this.wishX[i] *= this.limit[i] / wish;
                    this.wishZ[i] *= this.limit[i] / wish;
                    this.wishMode[i] = CrowdMode.RUN;
                }

                continue;
            }

            /* Those who come later stop behind the others */
            double line = signal.halfLength() + 0.35D + agent.getTrait(7) * 1.5D;

            if (signal.walk() || this.wishMode[i] == CrowdMode.PANIC || Math.abs(along) > line || inward < wish * 0.35D || wish < 1.0E-4D) continue;

            this.wishX[i] = 0D;
            this.wishZ[i] = 0D;
            this.wishMode[i] = CrowdMode.IDLE;
            this.face[i] = getYaw(-signal.dirX() * Math.signum(along), -signal.dirZ() * Math.signum(along));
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
        agent.crowd = this.id;
        agent.random = CrowdAgent.mix(this.input.seed * 0x632BE59BD9B4E019L + index * 0x9E3779B97F4A7C15L + 1L);
        this.roll(agent);
        this.place(agent, index, count);

        if (this.input.behavior == CrowdInput.QUEUE)
        {
            int lines = Math.max(1, this.input.paths.size());

            agent.route = index % lines;
            agent.slot = index / lines;
            this.stand(agent, agent.slot);
        }
        else if (this.input.behavior == CrowdInput.PARADE)
        {
            agent.slot = index;
            this.march(-1, agent);
        }
        else if (this.stands(agent))
        {
            this.settle(agent, count);
        }
        else
        {
            this.findFriend(agent);

            if (agent.friend >= 0) this.join(agent, this.agents.get(agent.friend));
        }

        if (this.isAway(agent))
        {
            agent.fade = agent.prevFade = 0F;
            agent.hiddenUntil = this.tick + 1;
        }

        if (this.input.rain && this.hasUmbrella(agent)) agent.cover = agent.prevCover = 1F;

        return agent;
    }

    /** Straight into its place in the hallway. */
    private void settle(CrowdAgent agent, int count)
    {
        this.hall.update(this.input, count - this.countWalkers(count), this.ground);

        int place = agent.index - this.countWalkers(agent.index);
        double x = this.hall.getX(place);
        double z = this.hall.getZ(place);
        double floor = this.ground.find(x, this.input.paths.get(0).getY(0), z);

        this.put(agent, x, Double.isNaN(floor) ? agent.y : floor, z, this.hall.getYaw(place));
    }

    /** Next to its friend, going the same way. */
    private void join(CrowdAgent agent, CrowdAgent friend)
    {
        agent.route = friend.route;
        agent.direction = friend.direction;
        agent.distance = friend.distance;
        agent.haste = friend.haste;
        agent.pace = friend.pace;
        this.getPath(friend).sample(friend.distance, this.sample);

        double side = (agent.lane < 0D || friend.lane > 0.55D ? -1D : 1D) * 0.72D * friend.direction;
        double x = friend.x - this.sample[4] * side;
        double z = friend.z + this.sample[3] * side;
        double floor = this.ground.find(x, friend.y, z);

        this.put(agent, x, Double.isNaN(floor) ? friend.y : floor, z, friend.yaw);
    }

    /** The character of someone new. */
    private void roll(CrowdAgent agent)
    {
        agent.pace = 1D + agent.random(-1D, 1D) * this.input.speedVariation;
        agent.lane = this.input.direction == CrowdInput.BOTH_WAYS ? agent.random(0.08D, 1D) : agent.random(-1D, 1D);
        agent.direction = this.pickDirection(agent);
        agent.haste = agent.random();
        agent.talkAfter = this.tick + (int) agent.random(0D, 120D);
        agent.chatAfter = this.tick + (int) agent.random(0D, 100D);
        agent.born = this.tick;
    }

    private int pickDirection(CrowdAgent agent)
    {
        return switch (this.input.direction)
        {
            case CrowdInput.FORWARD -> 1;
            case CrowdInput.BACKWARD -> -1;
            default -> agent.random() < 0.5D ? -1 : 1;
        };
    }

    private void place(CrowdAgent agent, int index, int count)
    {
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

            double score = Math.min(this.getClearance(agent, x, z), this.input.spacing * 1.5D);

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

        double yaw = agent.random(-180D, 180D);

        if (this.follows())
        {
            CrowdPath path = this.getPath(agent);

            agent.distance = path.project(bestX, bestZ);
            path.sample(agent.distance, this.sample);
            yaw = getYaw(this.sample[3] * agent.direction, this.sample[4] * agent.direction);
        }

        CrowdArea focus = this.getFocus(bestX, bestZ);

        if (focus != null && this.input.behavior == CrowdInput.STAND)
        {
            yaw = getYaw(focus.x - bestX, focus.z - bestZ);
        }

        agent.homeX = bestX;
        agent.homeZ = bestZ;
        this.put(agent, bestX, bestY, bestZ, yaw);
    }

    /** Into another place, without a way there. */
    private void put(CrowdAgent agent, double x, double y, double z, double yaw)
    {
        agent.x = agent.prevX = x;
        agent.y = agent.prevY = y;
        agent.z = agent.prevZ = z;
        agent.yaw = agent.prevYaw = (float) yaw;
        agent.headYaw = agent.prevHeadYaw = agent.yaw;
        agent.velocityX = agent.velocityZ = 0D;
        agent.stuck = 0;
        agent.outside = 0;
    }

    /* Coming and going */

    /** Whether it's one of those who stay at home at night. */
    private boolean isAway(CrowdAgent agent)
    {
        return this.isAsleep(agent) || this.isLeftOut(agent);
    }

    /** The ones who are together come and go together, and this is their number. */
    private int getParty(CrowdAgent agent)
    {
        return this.stands(agent) ? MAX_AGENTS + this.hall.getFirst(agent.index - this.countWalkers(agent.index)) : agent.index >> 1;
    }

    private double getPartyTrait(CrowdAgent agent, int which)
    {
        return (CrowdAgent.mix(this.getParty(agent) * 0x9E3779B97F4A7C15L + this.input.seed * 31L + which * 0xD1B54A32D192ED03L + 77L) >>> 11) * 0x1.0p-53D;
    }

    /** Whether it's more people than there are supposed to be. */
    private boolean isLeftOut(CrowdAgent agent)
    {
        return this.input.density < 1D && this.input.behavior != CrowdInput.QUEUE && this.input.behavior != CrowdInput.PARADE && this.getPartyTrait(agent, 1) >= this.input.density;
    }

    /** One after the other, within their party. */
    private int getTurn(CrowdAgent agent)
    {
        return this.stands(agent) ? agent.index - this.countWalkers(agent.index) - this.hall.getFirst(agent.index - this.countWalkers(agent.index)) : agent.index & 1;
    }

    private boolean isAsleep(CrowdAgent agent)
    {
        return this.input.night && this.input.behavior != CrowdInput.QUEUE && this.input.behavior != CrowdInput.PARADE
            && (CrowdAgent.mix((agent.index >> 1) * 0x9E3779B97F4A7C15L + this.input.seed + 401L) >>> 40) / (double) (1 << 24) >= this.input.nightShare;
    }

    private boolean hasUmbrella(CrowdAgent agent)
    {
        return this.input.behavior != CrowdInput.PARADE && agent.getTrait(5) < this.input.umbrellas;
    }

    private void holdUmbrella(CrowdAgent agent)
    {
        boolean wanted = this.input.rain && this.hasUmbrella(agent) && !this.isCovered(agent.x, agent.y, agent.z);

        if (wanted ? agent.cover < 1F : agent.cover > 0F) agent.cover = Math.max(0F, Math.min(1F, agent.cover + (wanted ? 0.12F : -0.12F)));
    }

    private boolean isCovered(double x, double y, double z)
    {
        return this.ground.isCovered(x, y, z);
    }

    private void comeAndGo(CrowdAgent agent)
    {
        boolean away = this.isAway(agent);

        if (agent.hiddenUntil != 0)
        {
            if (away)
            {
                agent.waited = agent.waited || this.isLeftOut(agent);

                return;
            }

            if (agent.waited)
            {
                /* Not all of them out of the same door at the same moment */
                agent.waited = false;
                agent.hiddenUntil = this.tick + (int) (this.getPartyTrait(agent, 2) * 110D) + this.getTurn(agent) * (9 + (int) (agent.getTrait(50) * 9D));

                return;
            }

            CrowdAgent friend = agent.friend < 0 || agent.friend >= this.agents.size() ? null : this.agents.get(agent.friend);

            /* Friends come together */
            if (this.tick >= agent.hiddenUntil && (friend == null || friend.hiddenUntil == 0))
            {
                agent.hiddenUntil = 0;
                this.arrive(agent);

                if (friend != null && this.follows() && !friend.leaving && !this.input.modern) this.join(agent, friend);
            }

            return;
        }

        /* Behind a door it has to be quick */
        float step = 1F / Math.max(1, agent.door != 0 ? Math.min(5, this.input.fadeTicks) : this.input.fadeTicks);

        if (this.input.modern)
        {
            if (!away) agent.goAt = 0;
            else if (agent.goAt == 0) agent.goAt = this.tick + 1 + (int) (this.getPartyTrait(agent, 3) * 110D) + this.getTurn(agent) * (6 + (int) (agent.getTrait(51) * 8D));
        }

        /* Not all of them at once */
        if (!this.input.modern && away && !agent.leaving && (this.tick * 7 + agent.index * 31) % 160 < 7) agent.leaving = true;

        if (agent.leaving)
        {
            agent.fade = Math.max(0F, agent.fade - step);

            if (agent.fade <= 0F)
            {
                agent.leaving = false;
                agent.way = null;
                agent.purpose = 0;
                agent.hasTarget = false;
                agent.group = 0;
                agent.door = 0;
                agent.doorOut = agent.through = false;
                agent.goAt = agent.outro = 0;
                agent.fear = Fear.NONE;
                agent.shop = agent.shopSince = agent.bought = 0;
                agent.generation += 1;
                agent.hiddenUntil = this.tick + (this.input.behavior == CrowdInput.QUEUE ? 4 : (int) agent.random(4D, 50D));
            }
        }
        else if (agent.fade < 1F && agent.purpose != MARCHING)
        {
            agent.fade = Math.min(1F, agent.fade + step);
        }
    }

    /** Somebody else, coming from where people come from. */
    private void arrive(CrowdAgent agent)
    {
        this.roll(agent);
        agent.fade = agent.prevFade = 0F;
        agent.mode = CrowdMode.WALK;
        agent.modeTicks = 0;
        agent.modeStart = this.tick;
        agent.idleUntil = agent.panicUntil = agent.talkUntil = agent.bumpUntil = agent.chatUntil = 0;
        agent.stares = false;

        if (this.input.behavior == CrowdInput.QUEUE)
        {
            this.stand(agent, agent.slot + 1.2D);

            return;
        }

        if (this.input.modern && this.comeIn(agent)) return;

        if (this.stands(agent))
        {
            /* From a bit further down the hallway */
            this.settle(agent, this.agents.size());

            double back = agent.random() < 0.5D ? -2.5D : 2.5D;
            CrowdPath path = this.input.paths.get(0);

            for (CrowdPath other : this.input.paths)
            {
                other.sample(other.project(agent.x, agent.z), this.sample);

                if (Math.hypot(this.sample[0] - agent.x, this.sample[2] - agent.z) < this.input.pathWidth) path = other;
            }

            path.sample(path.project(agent.x, agent.z) + back, this.sample);
            this.put(agent, this.sample[0], agent.y, this.sample[2], agent.yaw);

            return;
        }

        if (this.follows())
        {
            agent.route = (int) (agent.random() * this.input.paths.size());
            this.restart(agent, this.getPath(agent));

            return;
        }

        if (this.input.behavior == CrowdInput.STAND)
        {
            this.place(agent, agent.index, Math.max(1, this.agents.size()));

            if (!this.pickWayOut(agent)) return;
        }
        else
        {
            this.pickRandom(agent);

            double x = this.pair[0];
            double z = this.pair[1];

            for (int i = 0; i < 12; i++)
            {
                this.pickRandom(agent);
                x = this.pair[0];
                z = this.pair[1];
                this.toEdge(x, z);

                if (!this.isAvoided(this.pair[0], this.pair[1], BODY) && !Double.isNaN(this.ground.find(this.pair[0], this.getLevel(), this.pair[1])))
                {
                    break;
                }
            }

            agent.purpose = WANDERING;
            agent.hasTarget = true;
            agent.targetX = x;
            agent.targetZ = z;
        }

        double floor = this.ground.find(this.pair[0], this.getLevel(), this.pair[1]);
        double x = this.pair[0];
        double z = this.pair[1];
        boolean stands = this.input.behavior == CrowdInput.STAND;

        this.put(agent, x, Double.isNaN(floor) ? agent.y : floor, z, getYaw((stands ? agent.homeX : agent.targetX) - x, (stands ? agent.homeZ : agent.targetZ) - z));
    }

    /* Doors */

    /** The door of those who are together: close to where they belong, but not always the same one. */
    private int pickDoor(CrowdAgent agent, double x, double z, int time)
    {
        List<Door> doors = this.input.doors;
        int best = -1;
        double score = Double.MAX_VALUE;

        for (int i = 0; i < doors.size(); i++)
        {
            Door door = doors.get(i);
            double distance = Math.hypot(door.x() - x, door.z() - z);
            double luck = (CrowdAgent.mix(this.getParty(agent) * 7919L + i * 104729L + time * 31L + this.input.seed) >>> 11) * 0x1.0p-53D;
            double value = distance * 0.5D + luck * 16D;

            if (value < score)
            {
                score = value;
                best = i;
            }
        }

        return best;
    }

    /** Through a door, or from around the corner; returns whether there is any such way. */
    private boolean comeIn(CrowdAgent agent)
    {
        boolean stands = this.stands(agent);
        double toX = this.input.x;
        double toZ = this.input.z;

        agent.outro = 0;

        if (stands)
        {
            this.settle(agent, this.agents.size());
            toX = agent.x;
            toZ = agent.z;
        }

        /* On a street some of them come down the road as well */
        boolean road = this.follows() && !stands && this.input.pathEnds == CrowdInput.END_FADE;

        if (!this.input.doors.isEmpty() && (!road || this.getPartyTrait(agent, 5 + agent.generation) < 0.6D))
        {
            if (this.follows() && !stands)
            {
                /* Somewhere along the way */
                int route = (int) (this.getPartyTrait(agent, 60 + agent.generation) * this.input.paths.size());
                CrowdPath path = this.input.paths.get(Math.min(route, this.input.paths.size() - 1));

                path.sample(path.getLength() * this.getPartyTrait(agent, 90 + agent.generation), this.sample);
                agent.route = Math.min(route, this.input.paths.size() - 1);
                toX = this.sample[0];
                toZ = this.sample[2];
            }

            int index = this.pickDoor(agent, toX, toZ, this.tick / 160);
            Door door = this.input.doors.get(index);

            agent.door = index + 1;
            agent.doorOut = false;
            agent.through = true;
            agent.purpose = 0;
            agent.hasTarget = false;
            this.put(agent, door.backX(), door.y(), door.backZ(), getYaw(-door.dirX(), -door.dirZ()));

            if (this.input.behavior == CrowdInput.STAND)
            {
                double x = agent.x;
                double z = agent.z;
                double y = agent.y;

                this.place(agent, agent.index, Math.max(1, this.agents.size()));
                this.put(agent, x, y, z, getYaw(-door.dirX(), -door.dirZ()));
            }

            return true;
        }

        if (!stands) return false;

        /* Down the whole hallway */
        CrowdPath path = this.getClosestPath(toX, toZ);
        boolean end = this.getPartyTrait(agent, 6 + this.tick / 200) < 0.5D;
        double beyond = this.getBeyond(path, end);

        this.sampleBeyond(path, end ? path.getLength() + beyond : -beyond);

        double side = (this.getTurn(agent) % 2 == 0 ? 0.4D : -0.4D) * Math.min(1D, this.input.pathWidth / 3D);
        double x = this.sample[0] - this.sample[4] * side;
        double z = this.sample[2] + this.sample[3] * side;
        double floor = this.ground.find(x, this.sample[1], z);

        this.put(agent, x, Double.isNaN(floor) ? agent.y : floor, z, getYaw(this.sample[3] * (end ? -1D : 1D), this.sample[4] * (end ? -1D : 1D)));

        return true;
    }

    private CrowdPath getClosestPath(double x, double z)
    {
        CrowdPath found = this.input.paths.get(0);
        double best = Double.MAX_VALUE;

        for (CrowdPath path : this.input.paths)
        {
            path.sample(path.project(x, z), this.sample);

            double distance = Math.hypot(this.sample[0] - x, this.sample[2] - z);

            if (distance < best)
            {
                best = distance;
                found = path;
            }
        }

        return found;
    }

    /**
     * Off to a door, or to where the route ends.
     *
     * @param told whether it's one too many
     */
    private boolean goOut(CrowdAgent agent, boolean told)
    {
        boolean stands = this.stands(agent);

        if (!this.input.doors.isEmpty())
        {
            int index = this.pickDoor(agent, agent.x, agent.z, 1000 + this.tick / 160);
            Door door = this.input.doors.get(index);

            this.leaveGroup(agent);
            agent.purpose = GOING_HOME;
            agent.door = index + 1;
            agent.doorOut = true;
            agent.targetX = door.frontX();
            agent.targetZ = door.frontZ();
            agent.leaveUntil = this.tick + 700;
            agent.stuck = 0;

            return true;
        }

        if (!this.follows() || !stands && !told) return false;

        CrowdPath path = stands ? this.getClosestPath(agent.x, agent.z) : this.getPath(agent);

        if (path.closed) return false;

        boolean end = stands ? this.getPartyTrait(agent, 7 + this.tick / 200) < 0.5D : agent.direction > 0;
        double beyond = this.getBeyond(path, end) + 0.5D;

        this.sampleBeyond(path, end ? path.getLength() + beyond : -beyond);
        this.leaveGroup(agent);
        agent.purpose = GOING_HOME;
        agent.targetX = this.sample[0];
        agent.targetZ = this.sample[2];
        agent.leaveUntil = this.tick + 900;
        agent.stuck = 0;

        return true;
    }

    /** Straight through, whatever the walls say. */
    private void passDoor(int i, CrowdAgent agent)
    {
        Door door = agent.door > 0 && agent.door <= this.input.doors.size() ? this.input.doors.get(agent.door - 1) : null;

        if (door == null)
        {
            agent.through = false;
            agent.door = 0;

            return;
        }

        double x = agent.doorOut ? door.backX() : door.frontX();
        double z = agent.doorOut ? door.backZ() : door.frontZ();

        if (Math.hypot(x - agent.x, z - agent.z) < 0.3D)
        {
            if (agent.doorOut) agent.leaving = true;
            else
            {
                agent.through = false;
                agent.door = 0;

                if (this.follows()) agent.distance = this.getPath(agent).project(agent.x, agent.z);
            }

            return;
        }

        this.headFor(i, agent, x, z, this.input.walkSpeed, CrowdMode.WALK);
    }

    /** For whoever draws it: which of the doors someone is walking through right now. */
    public boolean isOpen(int index)
    {
        if (this.input == null || index >= this.input.doors.size()) return false;

        Door door = this.input.doors.get(index);

        for (CrowdAgent agent : this.agents)
        {
            if (agent.door == index + 1 && agent.hiddenUntil == 0 && door.isClose(agent.x, agent.z)) return true;
        }

        return false;
    }

    public List<Door> getDoors()
    {
        return this.input == null ? List.of() : this.input.doors;
    }

    /* Afraid */

    /** Whether it's afraid of somebody, and what it does about that: see {@link Fear}. */
    private boolean cower(int i, CrowdAgent agent)
    {
        CrowdArea area = Fear.find(this.input.areas, agent.x, agent.y, agent.z);
        boolean was = agent.fear >= Fear.STARTLED;

        if (area == null && agent.fear == Fear.NONE) return false;

        Fear.update(agent, this.tick, area, this.input.surrender);

        if (agent.fear < Fear.STARTLED)
        {
            if (was) this.backToWork(agent);

            return false;
        }

        if (!was)
        {
            this.leaveGroup(agent);
            agent.purpose = AFRAID;
            agent.door = 0;
            agent.stuck = 0;
        }

        double dx = agent.x - agent.fearX;
        double dz = agent.z - agent.fearZ;
        double distance = Math.max(0.05D, Math.hypot(dx, dz));

        this.face[i] = getYaw(-dx, -dz);

        switch (agent.fear)
        {
            case Fear.STARTLED -> this.wishMode[i] = CrowdMode.STARTLE;
            case Fear.HANDS_UP, Fear.KNEEL, Fear.SIT -> this.wishMode[i] = CrowdMode.SURRENDER;
            case Fear.BACK_OFF ->
            {
                if (this.tick < agent.fearSince + 34 + (int) (agent.getTrait(36) * 30D)) this.headFor(i, agent, agent.x + dx / distance, agent.z + dz / distance, 1.2D, CrowdMode.BACK_OFF);
                else this.wishMode[i] = CrowdMode.SCARED;
            }
            case Fear.FLEE ->
            {
                if (distance < 11D + agent.getTrait(38) * 4D && agent.stuck < 12) this.goTo(i, agent, agent.x + dx / distance * 5D, agent.z + dz / distance * 5D, this.input.runSpeed, agent.getTrait(37) < 0.5D ? CrowdMode.PANIC : CrowdMode.RUN);
                else this.wishMode[i] = CrowdMode.SCARED;
            }
            default ->
            {
                /* Nothing to see here */
                double turn = agent.getTrait(39) < 0.5D ? 0.6D : -0.6D;

                this.goTo(i, agent, agent.x + (dx * Math.cos(turn) - dz * Math.sin(turn)) / distance * 3D, agent.z + (dz * Math.cos(turn) + dx * Math.sin(turn)) / distance * 3D, this.input.walkSpeed * 0.8D, CrowdMode.WALK);
            }
        }

        return true;
    }

    /** Those who surround somebody don't stand on each other's toes: around the circle to where there is room. */
    private boolean makeRoom(int i, CrowdAgent agent, Star star, double place)
    {
        double dx = agent.x - star.x();
        double dz = agent.z - star.z();
        double distance = Math.max(0.01D, Math.hypot(dx, dz));
        double around = 0D;
        double tight = 0D;

        for (CrowdAgent other : this.agents)
        {
            if (other == agent || other.hiddenUntil != 0 || other.purpose != SURROUNDING) continue;

            double ox = agent.x - other.x;
            double oz = agent.z - other.z;
            double gap = Math.hypot(ox, oz);

            if (gap > 1.25D || gap < 1.0E-4D) continue;

            double push = 1D - gap / 1.25D;

            around += (ox * -dz + oz * dx) / gap / distance * push;
            tight = Math.max(tight, push);
        }

        if (tight < (agent.mode.moving ? 0.1D : 0.24D) || Math.abs(around) < 0.05D) return false;

        double turn = Math.signum(around) * Math.min(0.6D, 0.8D / distance);
        double x = star.x() + (dx * Math.cos(turn) - dz * Math.sin(turn)) / distance * place;
        double z = star.z() + (dz * Math.cos(turn) + dx * Math.sin(turn)) / distance * place;

        this.headFor(i, agent, x, z, this.input.walkSpeed * 0.75D, CrowdMode.WALK);

        return true;
    }

    /** Writes the way out of an audience: a few steps back, away from what it watches. */
    private boolean pickWayOut(CrowdAgent agent)
    {
        CrowdArea focus = this.getFocus(agent.homeX, agent.homeZ);
        double dx = agent.homeX - (focus == null ? this.input.x : focus.x);
        double dz = agent.homeZ - (focus == null ? this.input.z : focus.z);
        double distance = Math.hypot(dx, dz);

        for (double way = 5D; way > 1D; way -= 1D)
        {
            this.pair[0] = agent.homeX + (distance < 0.01D ? way : dx / distance * way);
            this.pair[1] = agent.homeZ + (distance < 0.01D ? 0D : dz / distance * way);

            if (this.isInBounds(this.pair[0], this.pair[1]) && !this.isAvoided(this.pair[0], this.pair[1], BODY) && !this.isOffStreetFrom(agent.y))
            {
                return true;
            }
        }

        this.pair[0] = agent.homeX;
        this.pair[1] = agent.homeZ;

        return false;
    }

    private boolean isOffStreetFrom(double level)
    {
        double floor = this.ground.find(this.pair[0], level, this.pair[1]);

        return Double.isNaN(floor) || Math.abs(floor - level) > 2D;
    }

    /** The height to look for a floor at. */
    private double getLevel()
    {
        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.BOUNDS) return area.y;
        }

        return this.input.y;
    }

    /** Writes the end of the place NPCs are allowed at that is closest to the position. */
    private void toEdge(double x, double z)
    {
        if (this.hasBounds())
        {
            this.getClosestBounds(x, z).edge(x, z, BODY, this.pair);

            return;
        }

        double dx = x - this.input.x;
        double dz = z - this.input.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        this.pair[0] = this.input.x + dx / distance * this.input.radius;
        this.pair[1] = this.input.z + dz / distance * this.input.radius;
    }

    /** Whether it had enough and is on its way out. */
    private boolean goHome(int i, CrowdAgent agent)
    {
        if (agent.purpose != GOING_HOME)
        {
            boolean told = this.input.modern && agent.goAt != 0 && this.tick >= agent.goAt && !agent.leaving;

            if (!told && (this.input.leaveChance <= 0D || agent.leaving || agent.fade < 1F || agent.random() >= this.input.leaveChance * 0.0025D))
            {
                return false;
            }

            if (this.input.modern && this.goOut(agent, told || this.input.pathEnds != CrowdInput.END_FADE)) return true;

            if (this.follows() && !this.stands(agent))
            {
                /* It's on its way already */
                agent.leaving = !this.input.modern;

                return false;
            }

            if (this.stands(agent))
            {
                CrowdPath path = this.getPath(agent);

                path.sample(path.project(agent.x, agent.z) + (agent.random() < 0.5D ? -5D : 5D), this.sample);
                this.pair[0] = this.sample[0];
                this.pair[1] = this.sample[2];
            }
            else if (this.input.behavior == CrowdInput.STAND) this.pickWayOut(agent);
            else this.toEdge(agent.x, agent.z);

            this.leaveGroup(agent);
            agent.purpose = GOING_HOME;
            agent.targetX = this.pair[0];
            agent.targetZ = this.pair[1];
            agent.leaveUntil = this.tick + 240;
            agent.stuck = 0;
        }

        double left = Math.hypot(agent.targetX - agent.x, agent.targetZ - agent.z);

        if (agent.door != 0)
        {
            if (left < 0.55D || agent.stuck > 12 && left < 1.5D || this.tick >= agent.leaveUntil)
            {
                agent.through = true;
                agent.stuck = 0;
                this.passDoor(i, agent);

                return true;
            }

            this.goTo(i, agent, agent.targetX, agent.targetZ, this.getCruise(agent), this.getCruiseMode(agent));

            return true;
        }

        if (left <= this.getCruise(agent) / 20D * agent.pace * this.input.fadeTicks + 0.2D || this.tick >= agent.leaveUntil || agent.stuck > 12)
        {
            agent.leaving = true;
        }

        this.goTo(i, agent, agent.targetX, agent.targetZ, this.getCruise(agent), this.getCruiseMode(agent));

        return true;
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

            if (picked.round)
            {
                double angle = agent.random(0D, Math.PI * 2D);
                double distance = Math.sqrt(agent.random()) * Math.max(0D, picked.halfX - BODY);

                this.pair[0] = picked.x + Math.cos(angle) * distance;
                this.pair[1] = picked.z + Math.sin(angle) * distance;

                return picked.y;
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

    private double getClearance(CrowdAgent self, double x, double z)
    {
        double best = Double.MAX_VALUE;

        for (CrowdAgent agent : this.agents)
        {
            if (agent == self || agent.hiddenUntil != 0) continue;

            best = Math.min(best, Math.hypot(agent.x - x, agent.z - z));
        }

        return best;
    }

    private void prepare(int size)
    {
        this.everyone.clear();
        this.offset = 0;

        if (this.input.mingle == CrowdInput.MINGLE_OFF)
        {
            this.everyone.addAll(this.agents);
        }
        else
        {
            for (CrowdSimulation crowd : this.crowds)
            {
                if (crowd == this) this.offset = this.everyone.size();
                if (crowd == this || crowd.input != null && crowd.input.mingle != CrowdInput.MINGLE_OFF) this.everyone.addAll(crowd.agents);
            }
        }

        if (this.wishX.length < size)
        {
            this.wishX = new double[size];
            this.wishZ = new double[size];
            this.face = new double[size];
            this.limit = new double[size];
            this.exact = new boolean[size];
            this.watched = new int[size];
            this.wishMode = new CrowdMode[size];
        }

        int total = this.everyone.size();

        if (this.nexts.length < total)
        {
            this.nexts = new int[total];
            this.cellX = new int[total];
            this.cellZ = new int[total];
            this.groupRank = new int[total];
            this.heads = new int[Math.max(16, Integer.highestOneBit(total) * 4)];
        }

        if (this.groupSize.length < this.crowds.size() * MAX_AGENTS + 1)
        {
            this.groupSize = new int[this.crowds.size() * MAX_AGENTS + 1];
        }

        this.cellSize = Math.max(2.5D, this.input.spacing);

        Arrays.fill(this.heads, -1);
        Arrays.fill(this.groupSize, 0);

        for (int i = 0; i < total; i++)
        {
            CrowdAgent agent = this.everyone.get(i);

            /* Nobody can run into someone who isn't there */
            if (agent.hiddenUntil != 0) continue;

            this.cellX[i] = (int) Math.floor(agent.x / this.cellSize);
            this.cellZ[i] = (int) Math.floor(agent.z / this.cellSize);

            int slot = this.hash(this.cellX[i], this.cellZ[i]);

            this.nexts[i] = this.heads[slot];
            this.heads[slot] = i;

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
        return (this.input.behavior == CrowdInput.WALK || this.input.behavior == CrowdInput.HALL) && !this.input.paths.isEmpty();
    }

    /* Hallways */

    /** Whether this one walks through the hallway; the others stand in it. */
    private boolean isWalker(int index)
    {
        return this.input.behavior != CrowdInput.HALL || this.input.paths.isEmpty() || this.countWalkers(index + 1) > this.countWalkers(index);
    }

    /** How many of the first ones walk: spread over all of them, two in a row so they can go together. */
    private int countWalkers(int count)
    {
        double share = Math.max(0D, Math.min(1D, this.input.walkers));

        return (int) Math.floor(count / 2 * share + 1.0E-6D) * 2 + (count % 2 == 1 && Math.floor((count / 2 + 1) * share + 1.0E-6D) > Math.floor(count / 2 * share + 1.0E-6D) ? 1 : 0);
    }

    private boolean stands(CrowdAgent agent)
    {
        return this.input.behavior == CrowdInput.HALL && !this.isWalker(agent.index);
    }

    /** Stays with its group and takes part in the talk. */
    private void hangOut(int i, CrowdAgent agent)
    {
        int place = agent.index - this.countWalkers(agent.index);

        if (agent.purpose == GOING_HOME && !agent.leaving) agent.purpose = 0;

        double x = this.hall.getX(place);
        double z = this.hall.getZ(place);

        if (Math.hypot(x - agent.x, z - agent.z) > (agent.mode.moving ? 0.1D : 0.45D) && agent.stuck < 40)
        {
            this.goTo(i, agent, x, z, this.input.walkSpeed * 0.9D, CrowdMode.WALK);

            return;
        }

        int size = this.hall.getSize(place);
        int first = this.hall.getFirst(place);

        this.face[i] = this.hall.getYaw(place);

        if (size < 2)
        {
            this.chatter(i, agent);

            return;
        }

        /* One talks and the others listen; now and then nobody has anything to say */
        long turn = CrowdAgent.mix(first * 7919L + (this.tick + first * 13) / 60 + this.input.seed * 31L);
        int speaker = (int) Math.floorMod(turn, (long) size);
        boolean quiet = Math.floorMod(turn >> 16, 7L) == 0L;

        if (quiet) return;

        if (place - first == speaker)
        {
            int listener = (speaker + 1 + (int) Math.floorMod(turn >> 24, (long) (size - 1))) % size;

            this.wishMode[i] = CrowdMode.TALK;
            this.watched[i] = this.getStander(first + listener);
        }
        else
        {
            this.watched[i] = this.getStander(first + speaker);
        }
    }

    /** The NPC that has this place in the hallway. */
    private int getStander(int place)
    {
        /* Never far ahead, as walkers are at most all of the ones before it */
        for (int i = place; i < this.agents.size(); i++)
        {
            if (!this.isWalker(i) && i - this.countWalkers(i) == place) return this.agents.get(i).hiddenUntil != 0 ? -1 : getNumber(this.agents.get(i));
        }

        return -1;
    }

    /* Friends */

    private void findFriend(CrowdAgent agent)
    {
        agent.friend = -1;

        if (this.input.company <= 0D || agent.index % 2 == 0 || !this.follows() || agent.index > this.agents.size()) return;
        if ((CrowdAgent.mix(this.input.seed * 53L + agent.index * 193L) >>> 44) / (double) (1 << 20) >= this.input.company) return;
        if (!this.isWalker(agent.index) || !this.isWalker(agent.index - 1)) return;

        agent.friend = agent.index - 1;
    }

    /** Walks next to a friend; returns whether it has one. */
    private boolean accompany(int i, CrowdAgent agent)
    {
        CrowdAgent friend = agent.friend < 0 || agent.friend >= this.agents.size() ? null : this.agents.get(agent.friend);

        if (friend == null || this.input.company <= 0D || friend.purpose == PANICKING || Math.hypot(friend.x - agent.x, friend.z - agent.z) > 6D)
        {
            return false;
        }

        if (this.input.modern && (friend.purpose == GOING_HOME || friend.door != 0) && friend.hiddenUntil == 0)
        {
            /* Leaves the same way, on its own feet */
            if (!friend.doorOut && friend.door != 0) return false;
            if (this.goOut(agent, true)) return false;
        }

        if (friend.leaving && !agent.leaving) agent.leaving = true;

        CrowdPath path = this.getPath(friend);

        agent.route = friend.route;
        agent.direction = friend.direction;
        agent.distance = friend.distance;
        agent.haste = friend.haste;

        if (this.follow(friend)) path.sample(friend.distance, this.sample);
        else return false;

        double side = agent.lane < 0D || friend.lane > 0.55D ? -1D : 1D;
        double x = friend.x - this.sample[4] * side * 0.72D * friend.direction;
        double z = friend.z + this.sample[3] * side * 0.72D * friend.direction;

        if (friend.mode.moving)
        {
            x += friend.velocityX * 6D;
            z += friend.velocityZ * 6D;
        }

        double left = Math.hypot(x - agent.x, z - agent.z);

        if (friend.mode.moving || left > 0.5D)
        {
            double speed = Math.hypot(friend.velocityX, friend.velocityZ) * 20D;

            this.goTo(i, agent, x, z, Math.max(this.input.walkSpeed * 0.6D, speed) / agent.pace * Math.min(1.35D, 0.55D + left), this.getCruiseMode(friend));
            this.wishMode[i] = this.getTalkingMode(agent, 1);
        }
        else
        {
            this.face[i] = getYaw(friend.x - agent.x, friend.z - agent.z);
        }

        if (Math.floorMod(this.tick / 25 + agent.index, 3) != 0) this.watched[i] = getNumber(friend);

        return true;
    }

    private boolean follow(CrowdAgent agent)
    {
        return agent.hiddenUntil == 0 && this.follows() && this.isWalker(agent.index);
    }

    /** Two friends take turns talking as they go. */
    private CrowdMode getTalkingMode(CrowdAgent agent, int rank)
    {
        if (this.isHurried(agent)) return CrowdMode.RUN;

        long turn = CrowdAgent.mix(agent.index / 2 * 7919L + this.tick / 55 + this.input.seed);

        return Math.floorMod(turn, 5L) == rank || Math.floorMod(turn, 5L) == rank + 2 ? CrowdMode.STROLL : CrowdMode.WALK;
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
        this.exact[i] = false;
        this.watched[i] = -1;

        if (agent.through)
        {
            this.passDoor(i, agent);

            return;
        }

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

            if (this.cower(i, agent))
            {
                /* Can't think of anything else */
            }
            else if (this.isPushed(i, agent))
            {
                /* Stands there, and looks at who that was */
            }
            else if (this.input.behavior == CrowdInput.QUEUE)
            {
                this.queue(i, agent);
            }
            else if (this.input.behavior == CrowdInput.PARADE)
            {
                this.march(i, agent);
            }
            else if (this.surround(i, agent))
            {
                /* It's them! */
            }
            else if (!this.input.gather && this.shelter(i, agent))
            {
                /* Out of the rain */
            }
            else if (!this.input.places.isEmpty() && this.shop(i, agent))
            {
                /* How much is that? */
            }
            else if (!this.input.gather && this.stands(agent) && agent.purpose != GOING_HOME && !this.goHome(i, agent))
            {
                this.hangOut(i, agent);
            }
            else if (!this.input.gather && agent.purpose == 0 && this.accompany(i, agent))
            {
                /* Goes where the friend goes */
            }
            else if (!this.input.gather && this.goHome(i, agent))
            {
                /* Bye */
            }
            else if (this.input.gather)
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

        if (this.exact[i])
        {
            return;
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

        if (this.input.starFlee)
        {
            for (Star star : this.input.stars)
            {
                double distance = Math.hypot(agent.x - star.x(), agent.z - star.z());

                if (distance < this.input.starRange && distance < best && Math.abs(agent.y - star.y()) < 6D)
                {
                    best = distance;
                    agent.fleeX = star.x();
                    agent.fleeZ = star.z();
                    agent.flees = true;
                }
            }
        }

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

        if (place == null)
        {
            double half = this.input.radius * 0.5D;

            place = new CrowdArea(CrowdArea.GATHER, this.input.x, this.input.y, this.input.z, half, half, 1D, 0D, 0D, true);
        }

        /* Everyone has a spot of their own around the middle, in rings that get wider with the crowd */
        this.spots.update(place, this.agents.size(), this.input, this.ground, (x, z) -> this.isInBounds(x, z) && !this.isAvoided(x, z, BODY));

        if (agent.purpose != GATHERING || agent.slot < 0 || agent.slot >= this.spots.size())
        {
            agent.purpose = GATHERING;
            agent.slot = this.pickSpot(agent);
            agent.stuck = 0;
        }

        double targetX = this.spots.getX(agent.slot);
        double targetZ = this.spots.getZ(agent.slot);
        double left = Math.hypot(targetX - agent.x, targetZ - agent.z);

        if (left > (agent.mode.moving ? 0.3D : 0.9D) && agent.stuck < 30)
        {
            this.goTo(i, agent, targetX, targetZ, this.getCruise(agent), this.getCruiseMode(agent));

            return;
        }

        CrowdArea focus = this.getFocus(agent.x, agent.z);

        this.wishMode[i] = CrowdMode.WATCH;
        this.face[i] = getYaw((focus == null ? place.x : focus.x) - agent.x, (focus == null ? place.z : focus.z) - agent.z);
        this.chatter(i, agent);
    }

    private Star getStar(double x, double y, double z, double range)
    {
        Star found = null;

        for (Star star : this.input.stars)
        {
            double distance = Math.hypot(x - star.x(), z - star.z());

            if (distance < range && Math.abs(y - star.y()) < 6D)
            {
                range = distance;
                found = star;
            }
        }

        return found;
    }

    /** Come running to someone famous, and stay around them wherever they go. */
    private boolean surround(int i, CrowdAgent agent)
    {
        /* Those who have come don't give up that easily */
        Star star = !this.input.starFollow || agent.leaving ? null : this.getStar(agent.x, agent.y, agent.z, this.input.starRange * (agent.purpose == SURROUNDING ? 1.6D : 1D));

        if (star == null)
        {
            if (agent.purpose == SURROUNDING) this.backToWork(agent);

            return false;
        }

        if (agent.purpose != SURROUNDING)
        {
            this.leaveGroup(agent);
            agent.purpose = SURROUNDING;
            agent.stuck = 0;
        }

        double dx = agent.x - star.x();
        double dz = agent.z - star.z();
        double distance = Math.max(0.01D, Math.hypot(dx, dz));
        /* The more there are, the further back some of them stand */
        double place = this.input.modern ? Math.sqrt(4.4D + agent.getTrait(9) * this.agents.size() * 0.62D) : 2D + Math.sqrt(agent.getTrait(9)) * Math.sqrt(this.agents.size()) * 0.55D;

        if (this.input.modern && distance < place + 1.2D && this.makeRoom(i, agent, star, place)) return true;

        if (distance > place + (agent.mode.moving ? 0.15D : 0.8D) && agent.stuck < 12)
        {
            boolean runs = distance > place + 2.5D || star.speed() * 20D > this.input.walkSpeed * 0.9D;

            this.goTo(i, agent, star.x() + dx / distance * place, star.z() + dz / distance * place, runs ? Math.max(this.input.runSpeed, star.speed() * 22D) : this.input.walkSpeed, runs ? CrowdMode.RUN : CrowdMode.WALK);

            return true;
        }

        if (distance > place + 2.5D) agent.stuck = 0;

        this.wishMode[i] = CrowdMode.WATCH;
        this.face[i] = getYaw(-dx, -dz);
        this.chatter(i, agent);

        return true;
    }

    /** Whatever it was, it's over. */
    private void backToWork(CrowdAgent agent)
    {
        agent.purpose = 0;
        agent.hasTarget = false;
        agent.way = null;

        if (this.follows()) agent.distance = this.getPath(agent).project(agent.x, agent.z);
    }

    /** Wait below a roof until the rain is over; only for those without an umbrella. */
    private boolean shelter(int i, CrowdAgent agent)
    {
        if (agent.purpose == SHELTERING)
        {
            if (!this.input.rain)
            {
                this.backToWork(agent);
                agent.idleUntil = this.tick + (int) agent.random(5D, 60D);

                return false;
            }

            double left = Math.hypot(agent.targetX - agent.x, agent.targetZ - agent.z);

            if (left > (agent.mode.moving ? 0.3D : 0.8D))
            {
                if (agent.stuck > 20 || this.tick > agent.leaveUntil)
                {
                    this.backToWork(agent);
                    agent.shelterAfter = this.tick + 300;

                    return false;
                }

                this.goTo(i, agent, agent.targetX, agent.targetZ, this.input.runSpeed, CrowdMode.RUN);
            }
            else
            {
                this.chatter(i, agent);
            }

            return true;
        }

        int behavior = this.input.behavior;

        if (!this.input.rain || this.ground == Ground.FLAT || this.tick < agent.shelterAfter || agent.leaving || behavior != CrowdInput.WALK && behavior != CrowdInput.WANDER && behavior != CrowdInput.STAND || this.hasUmbrella(agent)) return false;

        /* Many of those who are on their way somewhere just go on */
        agent.shelterAfter = this.tick + 40 + (int) agent.random(0D, 60D);

        if (behavior == CrowdInput.WALK && agent.getTrait(6) < 0.45D) return false;

        double best = Double.MAX_VALUE;

        for (int j = 0; j < 14; j++)
        {
            double angle = agent.random(0D, Math.PI * 2D);
            double distance = agent.random(0D, behavior == CrowdInput.WALK ? 8D : 14D);
            double x = agent.x + Math.cos(angle) * distance;
            double z = agent.z + Math.sin(angle) * distance;

            if (distance >= best) continue;

            double floor = this.ground.find(x, agent.y, z);

            if (Double.isNaN(floor) || Math.abs(floor - agent.y) > 1.2D || !this.isCovered(x, floor, z) || !this.isInBounds(x, z) || this.isAvoided(x, z, BODY) || this.getClearance(agent, x, z) < 0.7D) continue;

            best = distance;
            agent.targetX = x;
            agent.targetZ = z;
        }

        if (best == Double.MAX_VALUE) return false;

        this.leaveGroup(agent);
        agent.purpose = SHELTERING;
        agent.leaveUntil = this.tick + 200;
        agent.stuck = 0;

        return true;
    }

    /** Look at what a stall has, and buy something. */
    private boolean shop(int i, CrowdAgent agent)
    {
        if (agent.purpose == SHOPPING)
        {
            Place place = agent.shop > this.input.places.size() ? null : this.input.places.get(agent.shop - 1);
            double[][] front = place == null ? null : place.getFront();

            if (front == null || agent.slot >= front.length || place.people <= 0D || this.input.gather || agent.leaving || agent.shopSince == 0 && (this.tick > agent.leaveUntil || agent.stuck > 20))
            {
                this.stopShopping(agent);

                return false;
            }

            double x = place.globalX(front[agent.slot][0], front[agent.slot][1]);
            double z = place.globalZ(front[agent.slot][0], front[agent.slot][1]);

            if (agent.shopSince == 0)
            {
                if (Math.hypot(x - agent.x, z - agent.z) > 0.2D)
                {
                    this.goTo(i, agent, x, z, this.input.walkSpeed, CrowdMode.WALK);

                    return true;
                }

                agent.shopSince = this.tick;
                agent.idleUntil = this.tick + 50 + (int) agent.random(0D, 110D);
            }

            this.face[i] = place.getYaw(0D, 1D);
            this.wishMode[i] = CrowdMode.BROWSE;

            if (agent.mode == CrowdMode.BUY)
            {
                int since = this.tick - agent.modeStart;

                this.wishMode[i] = CrowdMode.BUY;

                if (since >= Residents.HANDED) agent.bought = (place.type + 1) * 16 + place.goods;

                if (since >= Residents.TRADE)
                {
                    this.stopShopping(agent);

                    return false;
                }
            }
            else if (this.tick >= agent.idleUntil)
            {
                /* One after the other, and some only look */
                if (agent.bought != 0 || agent.getTrait(66) > 0.85D)
                {
                    this.stopShopping(agent);

                    return false;
                }

                if (this.served.test(agent.shop - 1) && this.isNext(agent)) this.wishMode[i] = CrowdMode.BUY;
            }

            return true;
        }

        if (this.tick < agent.shopAfter || agent.purpose != 0 && agent.purpose != WANDERING || agent.group != 0 || agent.leaving || agent.fade < 1F || this.input.gather || this.input.behavior != CrowdInput.WALK && this.input.behavior != CrowdInput.WANDER || this.isHurried(agent)) return false;

        boolean first = agent.shopAfter == 0;

        agent.shopAfter = this.tick + 20 + (int) agent.random(0D, 60D);

        /* Not all of them at the very beginning */
        if (agent.random() > (first ? 0.3D : 0.5D)) return false;

        double best = this.input.behavior == CrowdInput.WALK ? 7D : 14D;
        int place = -1;
        int slot = -1;

        for (int p = 0; p < this.input.places.size(); p++)
        {
            Place other = this.input.places.get(p);
            double[][] front = other.getFront();

            if (front.length == 0 || other.people <= 0D || Math.abs(other.y - agent.y) > 2D) continue;

            double distance = Math.hypot(other.x - agent.x, other.z - agent.z) * agent.random(0.6D, 1D);

            if (distance >= best) continue;

            for (int s = 0; s < front.length; s++)
            {
                if (this.isTaken(p + 1, s)) continue;

                best = distance;
                place = p;
                slot = s;

                break;
            }
        }

        if (place < 0) return false;

        agent.purpose = SHOPPING;
        agent.shop = place + 1;
        agent.slot = slot;
        agent.shopSince = 0;
        agent.leaveUntil = this.tick + 400;
        agent.stuck = 0;
        agent.way = null;

        return this.shop(i, agent);
    }

    private void stopShopping(CrowdAgent agent)
    {
        this.backToWork(agent);
        agent.shop = agent.shopSince = 0;
        agent.slot = -1;
        agent.shopAfter = this.tick + 300 + (int) agent.random(0D, 900D);
        agent.idleUntil = this.tick;
    }

    private boolean isTaken(int shop, int slot)
    {
        for (CrowdAgent other : this.agents)
        {
            if (other.hiddenUntil == 0 && other.purpose == SHOPPING && other.shop == shop && other.slot == slot) return true;
        }

        return false;
    }

    /** Nobody else is being served. */
    private boolean isNext(CrowdAgent agent)
    {
        for (CrowdAgent other : this.agents)
        {
            if (other != agent && other.hiddenUntil == 0 && other.purpose == SHOPPING && other.shop == agent.shop && (other.mode == CrowdMode.BUY || this.wishMode[other.index] == CrowdMode.BUY && other.index < agent.index && other.shopSince != 0)) return false;
        }

        return true;
    }

    /** The closest free spot, the ones in front first. */
    private int pickSpot(CrowdAgent agent)
    {
        int found = 0;
        double best = Double.MAX_VALUE;

        for (int i = 0; i < this.spots.size(); i++)
        {
            double cost = Math.hypot(this.spots.getX(i) - agent.x, this.spots.getZ(i) - agent.z) + this.spots.getRing(i) * 2.5D;

            if (cost >= best) continue;

            boolean free = true;

            for (CrowdAgent other : this.agents)
            {
                if (other != agent && other.purpose == GATHERING && other.slot == i)
                {
                    free = false;

                    break;
                }
            }

            if (free)
            {
                best = cost;
                found = i;
            }
        }

        return found;
    }

    /* Watching and waiting */

    /** The closest thing to look at. */
    private CrowdArea getFocus(double x, double z)
    {
        CrowdArea focus = null;
        double best = Double.MAX_VALUE;

        for (CrowdArea area : this.input.areas)
        {
            if (area.type != CrowdArea.FOCUS) continue;

            double distance = Math.hypot(x - area.x, z - area.z);

            if (distance <= area.radius && distance < best)
            {
                best = distance;
                focus = area;
            }
        }

        if (this.input.starLook)
        {
            Star star = this.getStar(x, this.input.y, z, Math.min(best, this.input.starRange));

            if (star != null) focus = star.toFocus(this.input.starRange);
        }

        return focus;
    }

    /** Now and then a remark to a neighbour, or a gesture of one's own. */
    private void chatter(int i, CrowdAgent agent)
    {
        if (this.tick < agent.chatUntil)
        {
            CrowdAgent other = this.find(agent.chatWith);

            if (other == null || Math.hypot(other.x - agent.x, other.z - agent.z) > 3D)
            {
                this.wishMode[i] = CrowdMode.REACT;
            }
            else
            {
                this.wishMode[i] = CrowdMode.TALK;
                this.watched[i] = agent.chatWith;

                /* Leaning over to the neighbour, but still turned to what is going on */
                double turn = wrap(getYaw(other.x - agent.x, other.z - agent.z) - (Double.isNaN(this.face[i]) ? agent.yaw : this.face[i]));

                if (!Double.isNaN(this.face[i])) this.face[i] += Math.max(-35D, Math.min(35D, turn * 0.4D));
            }

            return;
        }

        if (this.tick < agent.listenUntil)
        {
            this.watched[i] = agent.listenTo;

            return;
        }

        if (this.input.reactChance <= 0D || this.tick < agent.chatAfter || agent.random() >= this.input.reactChance * 0.03D)
        {
            return;
        }

        CrowdAgent neighbour = agent.random() < 0.6D ? this.findNeighbour(i, agent, 2.2D) : null;

        agent.chatUntil = this.tick + (int) agent.random(24D, 64D);
        agent.chatAfter = agent.chatUntil + (int) agent.random(40D, 200D);
        agent.chatWith = neighbour == null ? -1 : getNumber(neighbour);

        if (neighbour != null)
        {
            neighbour.listenTo = getNumber(agent);
            neighbour.listenUntil = agent.chatUntil - 6;
            neighbour.chatAfter = Math.max(neighbour.chatAfter, agent.chatUntil + 4);
        }
    }

    private CrowdAgent findNeighbour(int i, CrowdAgent agent, double range)
    {
        CrowdAgent found = null;
        double best = range;

        int self = this.offset + i;

        for (int cx = this.cellX[self] - 1; cx <= this.cellX[self] + 1; cx++)
        {
            for (int cz = this.cellZ[self] - 1; cz <= this.cellZ[self] + 1; cz++)
            {
                for (int j = this.heads[this.hash(cx, cz)]; j != -1; j = this.nexts[j])
                {
                    if (j == self || this.cellX[j] != cx || this.cellZ[j] != cz) continue;

                    CrowdAgent other = this.everyone.get(j);
                    double distance = Math.hypot(other.x - agent.x, other.z - agent.z);

                    if (distance >= best || !this.mingles(other) || other.mode.moving || this.tick < other.chatUntil || this.tick < other.listenUntil || Math.abs(other.y - agent.y) > 1.2D) continue;

                    found = other;
                    best = distance;
                }
            }
        }

        return found;
    }

    /* Being in a hurry */

    private boolean isHurried(CrowdAgent agent)
    {
        return this.input.run || agent.haste < this.input.hurry || this.input.rain && !this.hasUmbrella(agent) && this.input.behavior != CrowdInput.STAND;
    }

    /** Whether someone has just run into it. */
    private boolean isPushed(int i, CrowdAgent agent)
    {
        if (this.tick >= agent.bumpUntil)
        {
            return false;
        }

        CrowdAgent other = this.find(agent.bumper);

        if (other == null)
        {
            agent.bumpUntil = 0;

            return false;
        }

        this.wishMode[i] = CrowdMode.IDLE;
        this.face[i] = getYaw(other.x - agent.x, other.z - agent.z);
        this.watched[i] = agent.bumper;

        return true;
    }

    private void bump(CrowdAgent agent, CrowdAgent other, double dx, double dz)
    {
        if (this.tick < other.bumpAfter || this.tick < other.panicUntil || other.leaving) return;

        /* Those in a hurry themselves mostly don't care */
        boolean stops = !this.isHurried(other) || other.random() < 0.3D;

        other.bumpAfter = this.tick + 240 + (int) other.random(0D, 200D);

        if (!stops) return;

        this.leaveGroup(other);
        other.bumper = getNumber(agent);
        other.bumpUntil = this.tick + (int) other.random(35D, 75D);
        other.velocityX += dx * 0.09D;
        other.velocityZ += dz * 0.09D;
        agent.velocityX *= 0.45D;
        agent.velocityZ *= 0.45D;
    }

    /* Lines */

    /** Writes where the place in line is; places before the start of the route go on straight back. */
    private void getLinePlace(CrowdAgent agent, double slot)
    {
        double gap = Math.max(0.7D, this.input.spacing);

        if (this.input.paths.isEmpty())
        {
            this.sample[0] = this.input.x;
            this.sample[1] = this.input.y;
            this.sample[2] = this.input.z + slot * gap;
            this.sample[3] = 0D;
            this.sample[4] = -1D;

            return;
        }

        CrowdPath path = this.getPath(agent);
        boolean back = this.input.direction == CrowdInput.BACKWARD;
        double at = path.getLength() - slot * gap;

        this.sampleBeyond(path, back ? path.getLength() - at : at);

        if (back)
        {
            this.sample[3] = -this.sample[3];
            this.sample[4] = -this.sample[4];
        }
    }

    private void sampleBeyond(CrowdPath path, double at)
    {
        path.sample(at, this.sample);

        double over = path.closed ? 0D : at < 0D ? at : Math.max(0D, at - path.getLength());

        this.sample[0] += this.sample[3] * over;
        this.sample[2] += this.sample[4] * over;
    }

    private void stand(CrowdAgent agent, double slot)
    {
        this.getLinePlace(agent, slot);

        double x = this.sample[0];
        double z = this.sample[2];
        double floor = this.ground.find(x, this.sample[1], z);

        this.put(agent, x, Double.isNaN(floor) ? this.sample[1] : floor, z, getYaw(this.sample[3], this.sample[4]));
    }

    /** Lets the first one of every line through, and closes the gaps. */
    private void serve()
    {
        int lines = Math.max(1, this.input.paths.size());
        boolean next = this.input.queueTicks > 0 && this.tick % this.input.queueTicks == 0;

        for (int line = 0; line < lines; line++)
        {
            int size = 0;

            for (CrowdAgent agent : this.agents)
            {
                if (Math.floorMod(agent.route, lines) == line) size += 1;
            }

            boolean[] taken = new boolean[size + 1];
            boolean broken = false;

            for (CrowdAgent agent : this.agents)
            {
                if (Math.floorMod(agent.route, lines) != line) continue;

                if (agent.slot < 0 || agent.slot >= size || taken[agent.slot]) broken = true;
                else taken[agent.slot] = true;
            }

            if (broken)
            {
                /* The crowd has become smaller, or was something else before */
                List<CrowdAgent> order = new ArrayList<>();

                for (CrowdAgent agent : this.agents)
                {
                    if (Math.floorMod(agent.route, lines) == line) order.add(agent);
                }

                order.sort((a, b) -> a.slot != b.slot ? Integer.compare(a.slot, b.slot) : Integer.compare(a.index, b.index));

                for (int i = 0; i < order.size(); i++) order.get(i).slot = i;
            }

            if (!next || size < 2) continue;

            for (CrowdAgent agent : this.agents)
            {
                if (Math.floorMod(agent.route, lines) != line) continue;

                if (agent.slot == 0)
                {
                    agent.slot = size - 1;

                    if (agent.hiddenUntil == 0)
                    {
                        agent.purpose = GOING_HOME;
                        agent.leaving = true;
                        agent.targetX = agent.x;
                        agent.targetZ = agent.z;
                    }
                }
                else
                {
                    agent.slot -= 1;
                }
            }
        }
    }

    private void queue(int i, CrowdAgent agent)
    {
        if (agent.purpose == GOING_HOME)
        {
            /* Done: straight on, past the end of the line */
            this.getLinePlace(agent, 0D);
            this.goTo(i, agent, agent.x + this.sample[3] * 3D, agent.z + this.sample[4] * 3D, this.input.walkSpeed, CrowdMode.WALK);

            return;
        }

        /* Nobody stands exactly behind the other */
        long look = CrowdAgent.mix(agent.index * 31L + agent.generation * 7919L + 5L);
        double side = ((look & 1023L) / 1023D - 0.5D) * 0.24D;

        this.getLinePlace(agent, agent.slot + ((look >> 10 & 1023L) / 1023D - 0.5D) * 0.16D);

        double x = this.sample[0] - this.sample[4] * side;
        double z = this.sample[2] + this.sample[3] * side;
        double yaw = getYaw(this.sample[3], this.sample[4]);

        if (Math.hypot(x - agent.x, z - agent.z) > (agent.mode.moving ? 0.08D : 0.3D) && agent.stuck < 40)
        {
            this.goTo(i, agent, x, z, this.input.walkSpeed, CrowdMode.WALK);

            return;
        }

        this.face[i] = yaw;
        this.chatter(i, agent);
    }

    /** The place in a marching formation. @param i -1 when it is only being put there */
    private void march(int i, CrowdAgent agent)
    {
        double speed = (this.input.run ? this.input.runSpeed : this.input.walkSpeed) / 20D;
        int columns = Math.max(1, this.input.columns);
        int rows = (Math.max(1, this.agents.size()) + columns - 1) / columns;

        if (i < 0)
        {
            rows = (Math.max(1, this.input.count) + columns - 1) / columns;
            agent.distance = 0D;
        }
        else
        {
            agent.distance += speed;
        }

        int row = agent.index / columns;
        double side = (agent.index % columns - (columns - 1) / 2D) * Math.max(0.6D, this.input.spacing);
        double at = agent.distance + (rows - 1 - row) * this.input.rowGap;
        float fade = 1F;

        if (this.input.paths.isEmpty())
        {
            /* Nowhere to go: in step, on the spot */
            this.sample[0] = this.input.x;
            this.sample[1] = this.input.y;
            this.sample[2] = this.input.z + ((rows - 1) / 2D - row) * this.input.rowGap;
            this.sample[3] = 0D;
            this.sample[4] = 1D;
        }
        else
        {
            CrowdPath path = this.input.paths.get(0);
            boolean back = this.input.direction == CrowdInput.BACKWARD;
            double length = path.getLength();

            if (!path.closed)
            {
                double edge = Math.max(0.05D, speed * this.input.fadeTicks);

                at %= Math.max(length, rows * this.input.rowGap);
                fade = (float) Math.max(0D, Math.min(1D, Math.min(at, length - at) / edge));
            }

            path.sample(back ? length - at : at, this.sample);

            if (back)
            {
                this.sample[3] = -this.sample[3];
                this.sample[4] = -this.sample[4];
            }
        }

        double x = this.sample[0] - this.sample[4] * side;
        double z = this.sample[2] + this.sample[3] * side;
        double yaw = getYaw(this.sample[3], this.sample[4]);
        double way = Math.hypot(x - agent.x, z - agent.z);
        boolean jumps = i < 0 || agent.fade <= 0F || fade <= 0F || way > 6D;

        if (jumps)
        {
            double floor = this.ground.find(x, this.sample[1], z);

            this.put(agent, x, Double.isNaN(floor) ? this.sample[1] : floor, z, yaw);
            agent.purpose = MARCHING;
            agent.fade = fade;

            if (i < 0)
            {
                agent.prevFade = fade;

                return;
            }
        }
        else if (agent.purpose != MARCHING && way > 0.4D)
        {
            /* Back into line after running away */
            this.goTo(i, agent, x, z, this.input.runSpeed, CrowdMode.RUN);

            return;
        }

        agent.purpose = MARCHING;
        agent.fade = fade;
        this.exact[i] = true;
        this.wishX[i] = x - agent.x;
        this.wishZ[i] = z - agent.z;
        this.limit[i] = speed;
        this.face[i] = yaw;

        if (!this.input.paths.isEmpty() && speed > 0D)
        {
            this.wishMode[i] = this.input.run ? CrowdMode.RUN : CrowdMode.WALK;
        }
    }

    /* Everyday life */

    private void behave(int i, CrowdAgent agent)
    {
        if (this.input.behavior == CrowdInput.STAND)
        {
            double away = Math.hypot(agent.homeX - agent.x, agent.homeZ - agent.z);
            CrowdArea focus = this.getFocus(agent.x, agent.z);

            if (away > (agent.mode.moving ? 0.25D : 0.9D))
            {
                this.goTo(i, agent, agent.homeX, agent.homeZ, this.input.walkSpeed * 0.8D, CrowdMode.WALK);

                return;
            }

            if (focus != null)
            {
                this.wishMode[i] = CrowdMode.WATCH;
                this.face[i] = getYaw(focus.x - agent.x, focus.z - agent.z) + (CrowdAgent.mix(agent.index + 9L) & 15L) - 7.5D;
            }

            this.chatter(i, agent);

            return;
        }

        if (this.hasBounds() && !this.isInBounds(agent.x, agent.z))
        {
            CrowdArea area = this.getClosestBounds(agent.x, agent.z);

            area.clamp(agent.x, agent.z, BODY * 2D, this.pair);
            this.goTo(i, agent, this.pair[0], this.pair[1], this.getCruise(agent), this.getCruiseMode(agent));
            agent.outside += 1;

            if (agent.outside > 100)
            {
                /* No way back in, so it comes back as somebody else */
                agent.leaving = true;
            }

            return;
        }

        if (this.tick < agent.idleUntil)
        {
            Star star = this.input.starLook ? this.getStar(agent.x, agent.y, agent.z, Math.min(7D, this.input.starRange)) : null;

            if (star != null)
            {
                /* Turns around for that */
                this.face[i] = getYaw(star.x() - agent.x, star.z() - agent.z);
                this.wishMode[i] = CrowdMode.WATCH;
            }
            else if (agent.stares) this.face[i] = agent.stareYaw;

            return;
        }

        agent.stares = false;

        if (!this.isHurried(agent) && !agent.leaving && agent.random() < this.input.stopChance * 0.004D)
        {
            agent.idleUntil = this.tick + (int) agent.random(35D, 130D);

            return;
        }

        if (this.follows()) this.follow(i, agent);
        else this.wander(i, agent);
    }

    /** Around whatever stands on the route; returns whether it's doing that. */
    private boolean goRound(int i, CrowdAgent agent, CrowdPath path)
    {
        if (this.ground == Ground.FLAT) return false;

        Wayfinder.Blocked avoid = this.getBlocked();

        if (agent.way != null && !agent.detour) agent.way = null;

        if (agent.detour)
        {
            if (this.wayfinder.follow(agent, this.ground, avoid, this.corner))
            {
                this.headFor(i, agent, this.corner[0], this.corner[1], this.getCruise(agent), this.getCruiseMode(agent));

                return true;
            }

            agent.distance = path.project(agent.x, agent.z);
        }

        if (this.tick < agent.wayCheck || agent.leaving) return false;

        agent.wayCheck = this.tick + 7 + agent.index % 4;

        double lane = agent.lane * this.input.pathWidth / 2D * agent.direction;
        double length = path.getLength();
        double left = path.closed ? length : agent.direction > 0 ? length - agent.distance : agent.distance;

        path.sample(agent.distance + agent.direction * Math.min(3D, left), this.sample);

        if (this.wayfinder.isFree(agent.x, agent.y, agent.z, this.sample[0] - this.sample[4] * lane, this.sample[2] + this.sample[3] * lane, this.ground, avoid)) return false;

        /* Where it's free again, in its own lane or at least in the middle */
        for (double ahead = 3D; ahead < Math.min(25D, left); ahead += 1D)
        {
            for (double offset : new double[] {lane, 0D})
            {
                path.sample(agent.distance + agent.direction * ahead, this.sample);

                double x = this.sample[0] - this.sample[4] * offset;
                double z = this.sample[2] + this.sample[3] * offset;
                double floor = this.ground.find(x, this.sample[1], z);

                if (Double.isNaN(floor) || Math.abs(floor - this.sample[1]) > 2D || avoid != null && avoid.test(x, z)) continue;

                path.sample(agent.distance + agent.direction * Math.min(left, ahead + 1.5D), this.sample);

                if (!this.wayfinder.isFree(x, floor, z, this.sample[0] - this.sample[4] * offset, this.sample[2] + this.sample[3] * offset, this.ground, avoid)) continue;

                if (this.wayfinder.look(agent, this.tick, x, z, this.ground, avoid, true) && this.wayfinder.follow(agent, this.ground, avoid, this.corner))
                {
                    this.headFor(i, agent, this.corner[0], this.corner[1], this.getCruise(agent), this.getCruiseMode(agent));

                    return true;
                }

                return false;
            }
        }

        return false;
    }

    private Wayfinder.Blocked getBlocked()
    {
        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.AVOID) return (x, z) -> this.isAvoided(x, z, BODY);
        }

        return null;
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

        this.stopBy(agent);

        if (this.input.paths.size() > 1 && this.turnOff(agent, path))
        {
            path = this.getPath(agent);
            length = path.getLength();
        }

        if (!path.closed && this.input.pathEnds == CrowdInput.END_FADE)
        {
            double left = agent.direction > 0 ? length - agent.distance : agent.distance;

            double fading = this.getCruise(agent) / 20D * agent.pace * this.input.fadeTicks + 0.1D;

            if (this.input.modern && !agent.leaving)
            {
                /* On around the corner, as far as there is a floor */
                if (agent.outro == 0 && left <= Math.max(0.5D, fading * 0.5D)) agent.outro = this.tick + 1 + (int) (Math.max(0D, left + this.getBeyond(path, agent.direction > 0) - fading) / Math.max(0.01D, this.getCruise(agent) / 20D * agent.pace));
                if (agent.outro != 0 && this.tick >= agent.outro) agent.leaving = true;
            }
            else if (!agent.leaving && left <= fading)
            {
                agent.leaving = true;
            }
        }
        else if (!path.closed)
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

        if (this.goRound(i, agent, path)) return;

        double ahead = agent.distance + agent.direction * (1.2D + this.getCruise(agent) * 0.25D);

        if (agent.leaving || agent.outro != 0) this.sampleBeyond(path, ahead);
        else path.sample(ahead, this.sample);

        if (this.hasBounds() && !this.isInBounds(this.sample[0], this.sample[2]) && this.tick >= agent.turnCooldown)
        {
            agent.direction = -agent.direction;
            agent.turnCooldown = this.tick + 30;
            path.sample(agent.distance + agent.direction * 1.5D, this.sample);
        }

        double offset = agent.lane * this.input.pathWidth / 2D * agent.direction;

        this.headFor(i, agent, this.sample[0] - this.sample[4] * offset, this.sample[2] + this.sample[3] * offset, this.getCruise(agent), this.getCruiseMode(agent));

        if (this.input.company > 0D && agent.index % 2 == 0 && agent.index + 1 < this.agents.size() && this.wishMode[i] == CrowdMode.WALK)
        {
            CrowdAgent friend = this.agents.get(agent.index + 1);

            if (friend.friend == agent.index && friend.hiddenUntil == 0 && Math.hypot(friend.x - agent.x, friend.z - agent.z) < 2D)
            {
                this.wishMode[i] = this.getTalkingMode(agent, 0);

                if (Math.floorMod(this.tick / 25 + agent.index, 3) == 0) this.watched[i] = getNumber(friend);
            }
        }
    }

    /** Stops at the places people stop at, turned to their side of the street. */
    private void stopBy(CrowdAgent agent)
    {
        if (this.input.stops.isEmpty() || this.tick < agent.stopAfter || agent.leaving || this.isHurried(agent)) return;

        int route = Math.floorMod(agent.route, this.input.paths.size());

        for (double[] stop : this.input.stops)
        {
            if ((int) stop[0] != route || Math.abs(agent.distance - stop[1]) > 0.8D) continue;

            agent.stopAfter = this.tick + 160;

            if (agent.random() < stop[2])
            {
                double side = Math.signum(agent.lane * agent.direction);

                /* Not all on the same spot */
                this.getPath(agent).sample(stop[1], this.sample);
                agent.idleUntil = this.tick + (int) agent.random(50D, 160D);
                agent.stares = true;
                agent.stareYaw = (float) (getYaw(-this.sample[4] * side, this.sample[3] * side) + agent.random(-20D, 20D));
            }

            return;
        }
    }

    /** Whether it goes on along another route that comes by here. */
    private boolean turnOff(CrowdAgent agent, CrowdPath path)
    {
        if (this.input.switchChance <= 0D || agent.leaving || this.tick < agent.switchAfter || (this.tick + agent.index) % 5 != 0) return false;

        int size = this.input.paths.size();
        int current = Math.floorMod(agent.route, size);
        int first = 1 + (int) (agent.random() * (size - 1));

        path.sample(agent.distance, this.sample);

        double x = this.sample[0];
        double z = this.sample[2];

        for (int i = 0; i < size - 1; i++)
        {
            int route = (current + 1 + (first + i) % (size - 1)) % size;
            CrowdPath other = this.input.paths.get(route);
            double at = other.project(x, z);

            other.sample(at, this.sample);

            if (Math.hypot(this.sample[0] - x, this.sample[2] - z) > Math.max(1D, this.input.pathWidth / 2D)) continue;

            /* One decision for every crossing */
            agent.switchAfter = this.tick + 100;

            if (agent.random() >= this.input.switchChance) return false;

            double length = other.getLength();
            int direction = this.pickDirection(agent);

            if (!other.closed && (direction > 0 ? length - at : at) < 3D)
            {
                /* That way leads nowhere */
                if (this.input.direction != CrowdInput.BOTH_WAYS) return false;

                direction = -direction;
            }

            agent.route = route;
            agent.distance = at;
            agent.direction = direction;

            return true;
        }

        return false;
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

        double yaw = getYaw(this.sample[3] * agent.direction, this.sample[4] * agent.direction);
        double beyond = this.input.modern && this.input.pathEnds == CrowdInput.END_FADE ? this.getBeyond(path, agent.direction < 0) : 0D;

        agent.outro = 0;

        if (beyond > 0.5D)
        {
            double backX = x - this.sample[3] * agent.direction * beyond;
            double backZ = z - this.sample[4] * agent.direction * beyond;
            double back = this.ground.find(backX, this.sample[1], backZ);

            if (!Double.isNaN(back) && Math.abs(back - (Double.isNaN(floor) ? this.sample[1] : floor)) < 2.5D)
            {
                x = backX;
                z = backZ;
                floor = back;
            }
        }

        this.put(agent, x, Double.isNaN(floor) ? this.sample[1] : floor, z, yaw);
    }

    /** How far one can go on past the end of a route, in blocks. */
    private double getBeyond(CrowdPath path, boolean end)
    {
        if (this.ground == Ground.FLAT) return 0D;

        double[] at = new double[5];

        path.sample(end ? path.getLength() : 0D, at);

        double way = end ? 1D : -1D;
        double level = this.ground.find(at[0], at[1], at[2]);
        double beyond = 0D;

        for (double next = 1D; next <= 5D; next += 1D)
        {
            level = this.ground.step(at[0] + at[3] * way * next, Double.isNaN(level) ? at[1] : level, at[2] + at[4] * way * next);

            if (Double.isNaN(level)) break;

            beyond = next;
        }

        return beyond;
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

            if (!this.isHurried(agent) && agent.random() < this.input.stopChance)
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

        this.goTo(i, agent, agent.targetX, agent.targetZ, this.getCruise(agent), this.getCruiseMode(agent));
    }

    private double getCruise(CrowdAgent agent)
    {
        return this.isHurried(agent) ? this.input.runSpeed : this.input.walkSpeed;
    }

    private CrowdMode getCruiseMode(CrowdAgent agent)
    {
        return this.isHurried(agent) ? CrowdMode.RUN : CrowdMode.WALK;
    }

    /** Get to a place, around whatever is in between. */
    private void goTo(int i, CrowdAgent agent, double x, double z, double speed, CrowdMode mode)
    {
        this.wayfinder.steer(agent, this.tick, x, z, this.ground, this.getBlocked(), this.corner);
        this.headFor(i, agent, this.corner[0], this.corner[1], speed, mode);
    }

    private void headFor(int i, CrowdAgent agent, double x, double z, double speed, CrowdMode mode)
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
        if (agent.group != 0 && (agent.leaving || this.tick >= agent.talkUntil || this.groupSize[agent.group] < 2 || agent.stuck > 25))
        {
            this.leaveGroup(agent);
        }

        if (agent.group == 0)
        {
            boolean ready = this.input.talkChance > 0D && this.input.behavior != CrowdInput.HALL && !this.hasFriend(agent) && !this.isHurried(agent) && !agent.leaving && agent.fade >= 1F && this.tick >= agent.talkAfter && (this.tick + agent.index) % 10 == 0;

            /* An audience stays where it is, and whispers instead */
            if (ready && this.input.behavior == CrowdInput.STAND && this.getFocus(agent.x, agent.z) != null) ready = false;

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
        long turn = CrowdAgent.mix(agent.group * 7919L + this.tick / 55 + Math.round(agent.groupX * 32D));

        this.face[i] = getYaw(agent.groupX - agent.x, agent.groupZ - agent.z);
        this.wishMode[i] = Math.floorMod(turn, size) == this.groupRank[this.offset + i] ? CrowdMode.TALK : CrowdMode.IDLE;

        return true;
    }

    private boolean hasFriend(CrowdAgent agent)
    {
        List<CrowdAgent> agents = this.crowds.get(agent.crowd).agents;

        return agent.friend >= 0 || agent.index + 1 < agents.size() && agents.get(agent.index + 1).friend == agent.index;
    }

    private boolean startTalking(int i, CrowdAgent agent)
    {
        int found = -1;
        double best = 2.2D;

        int self = this.offset + i;

        for (int cx = this.cellX[self] - 1; cx <= this.cellX[self] + 1; cx++)
        {
            for (int cz = this.cellZ[self] - 1; cz <= this.cellZ[self] + 1; cz++)
            {
                for (int j = this.heads[this.hash(cx, cz)]; j != -1; j = this.nexts[j])
                {
                    if (j == self || this.cellX[j] != cx || this.cellZ[j] != cz) continue;

                    CrowdAgent other = this.everyone.get(j);
                    double distance = Math.hypot(other.x - agent.x, other.z - agent.z);

                    if (distance >= best || !this.mingles(other) || Math.abs(other.y - agent.y) > 1D || this.tick < other.panicUntil || this.isHurried(other) || other.leaving || this.hasFriend(other) || this.tick < other.bumpUntil) continue;

                    boolean joins = other.group != 0 && this.groupSize[other.group] < this.input.talkGroup && other.talkUntil - this.tick > 40;
                    boolean starts = other.group == 0 && this.tick >= other.talkAfter && this.groupSize[getNumber(agent) + 1] == 0;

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

        CrowdAgent other = this.everyone.get(found);

        if (other.group != 0)
        {
            return this.join(i, agent, other);
        }

        double angle = Math.atan2(agent.z - other.z, agent.x - other.x);
        int group = getNumber(agent) + 1;
        int until = this.tick + (int) agent.random(this.input.talkMin, Math.max(this.input.talkMin + 1, this.input.talkMax));
        double x = (agent.x + other.x) / 2D;
        double z = (agent.z + other.z) / 2D;

        this.takeSlot(agent, group, until, x, z, angle);
        this.takeSlot(other, group, until, x, z, angle + Math.PI);
        this.groupRank[this.offset + i] = 0;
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

            for (CrowdAgent member : this.everyone)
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
                this.groupRank[this.offset + i] = this.groupSize[other.group];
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

            if (area.round)
            {
                /* Along the circle, whichever way is shorter */
                double ox = agent.x - area.x;
                double oz = agent.z - area.z;
                double distance = Math.max(1.0E-4D, Math.hypot(ox, oz));
                double turn = dx * -oz + dz * ox < 0D ? -1D : 1D;

                this.wishX[i] = (-oz * turn + ox * 0.15D) / distance * speed;
                this.wishZ[i] = (ox * turn + oz * 0.15D) / distance * speed;

                continue;
            }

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
        boolean rude = moving && this.input.contact == CrowdInput.BUMP && this.isHurried(agent) && agent.group == 0;
        double pushX = 0D;
        double pushZ = 0D;

        int self = this.offset + i;

        for (int cx = this.cellX[self] - 1; cx <= this.cellX[self] + 1; cx++)
        {
            for (int cz = this.cellZ[self] - 1; cz <= this.cellZ[self] + 1; cz++)
            {
                for (int j = this.heads[this.hash(cx, cz)]; j != -1; j = this.nexts[j])
                {
                    if (j == self || this.cellX[j] != cx || this.cellZ[j] != cz) continue;

                    CrowdAgent other = this.everyone.get(j);

                    if (agent.group != 0 && agent.group == other.group) continue;
                    if (agent.crowd == other.crowd && (agent.friend == other.index || other.friend == agent.index)) continue;

                    double dx = agent.x - other.x;
                    double dz = agent.z - other.z;
                    double distance = Math.hypot(dx, dz);

                    if (distance >= range || Math.abs(agent.y - other.y) > 1.5D) continue;

                    if (distance < 1.0E-4D)
                    {
                        /* Right on top of each other: any direction, as long as they differ */
                        dx = self < j ? 1D : -1D;
                        dz = 0.3D;
                        distance = 1D;
                    }

                    if (rude)
                    {
                        double front = -(dx * dirX + dz * dirZ) / distance;

                        if (distance < 0.75D && front > 0.35D) this.bump(agent, other, -dx / distance, -dz / distance);
                        if (distance >= 0.45D) continue;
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
        double grip = this.exact[i] ? 1D : this.wishMode[i].moving ? 0.3D : 0.5D;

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

        /* The door will be open by then */
        if (agent.through && Double.isNaN(floor)) floor = agent.y;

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

            if (agent.outside > 0 && moved > this.limit[i] * 0.5D && this.isInBounds(agent.x, agent.z)) agent.outside -= 1;

            return;
        }

        agent.stuck += 1;

        if (agent.stuck == 15 && agent.group == 0 && agent.purpose != GATHERING && agent.purpose != GOING_HOME && this.input.behavior < CrowdInput.QUEUE)
        {
            agent.hasTarget = false;

            if (this.follows() && this.tick >= agent.turnCooldown)
            {
                if (this.input.pathEnds == CrowdInput.END_FADE) agent.outside += 34;
                else if (this.input.direction == CrowdInput.BOTH_WAYS) agent.direction = -agent.direction;

                if (agent.outside > 100)
                {
                    /* There is no getting through here */
                    agent.leaving = true;
                }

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

        if (agent.fear == Fear.STARTLED && agent.mode != mode) agent.modeTicks = MODE_HOLD;

        if (mode.moving && mode != CrowdMode.PANIC && agent.stuck > 8)
        {
            mode = CrowdMode.IDLE;
        }

        agent.modeTicks += 1;

        if (mode != agent.mode && (agent.modeTicks >= MODE_HOLD || mode == CrowdMode.PANIC || this.tick <= 1))
        {
            agent.mode = mode;
            agent.modeTicks = 0;
            agent.modeStart = this.tick;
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

        if (agent.mode.moving && agent.mode != CrowdMode.BACK_OFF && speed > 0.01D) target = getYaw(agent.velocityX, agent.velocityZ);
        else if (!Double.isNaN(this.face[i])) target = this.face[i];

        double turn = wrap(target - agent.yaw);
        double max = agent.mode == CrowdMode.PANIC ? 32D : 16D;

        agent.yaw += (float) Math.max(-max, Math.min(max, turn * 0.35D));

        if (this.tick >= agent.glanceUntil)
        {
            this.glance(agent);
        }

        if (this.stare(i, agent))
        {
            return;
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

    /** Turns the head to whom or what it pays attention to; returns whether there is anything. */
    private boolean stare(int i, CrowdAgent agent)
    {
        double yaw;
        double pitch;

        CrowdAgent other = agent.mode == CrowdMode.PANIC ? null : this.find(this.watched[i]);

        if (other != null)
        {
            yaw = getYaw(other.x - agent.x, other.z - agent.z);
            pitch = -Math.toDegrees(Math.atan2(other.y - agent.y, Math.max(0.5D, Math.hypot(other.x - agent.x, other.z - agent.z))));
        }
        else
        {
            CrowdArea focus = agent.mode == CrowdMode.PANIC || agent.group != 0 || agent.stares ? null : this.getFocus(agent.x, agent.z);

            if (focus == null && this.input.starLook && agent.mode != CrowdMode.PANIC && agent.getTrait(11) < 0.8D && Math.floorMod(this.tick / 40 + agent.index, 4) != 0)
            {
                /* That's worth a glance even in the middle of a talk */
                Star star = this.getStar(agent.x, agent.y, agent.z, Math.min(8D, this.input.starRange));

                if (star != null) focus = star.toFocus(8D);
            }

            /* Not everyone who walks by cares, and nobody looks all the time */
            if (focus == null || agent.mode.moving && ((CrowdAgent.mix(agent.index + agent.generation * 313L) >>> 20 & 3L) == 0L || Math.floorMod(this.tick / 30 + agent.index, 4) == 0))
            {
                return false;
            }

            if (!agent.mode.moving && Math.floorMod(this.tick / 35 + agent.index * 3, 9) == 0) return false;

            yaw = getYaw(focus.x - agent.x, focus.z - agent.z);
            pitch = -Math.toDegrees(Math.atan2(focus.y - agent.y - 1.6D, Math.max(0.5D, Math.hypot(focus.x - agent.x, focus.z - agent.z))));

            if (agent.mode.moving && Math.abs(wrap(yaw - agent.yaw)) > 100D) return false;
        }

        agent.headYaw += (float) (wrap(yaw - agent.headYaw) * 0.25D);
        agent.headYaw = agent.yaw + (float) Math.max(-75D, Math.min(75D, wrap(agent.headYaw - agent.yaw)));
        agent.headPitch += (float) ((Math.max(-50D, Math.min(45D, pitch)) - agent.headPitch) * 0.25D);

        return true;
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
            case WALK, RUN, STROLL -> { chance = 0.3D; angle = 42D; min = 15D; max = 50D; }
            case WATCH, REACT -> { chance = 0.5D; angle = 16D; min = 20D; max = 60D; }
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
