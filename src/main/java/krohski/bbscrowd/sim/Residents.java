package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Those who belong to the places of a crowd: they sit at tables and drink, play, and sell. Everyone
 * has a seat, which is also their number, so they don't count as part of the crowd.
 */
public class Residents
{
    /* Where they are at */
    private static final int SEATED = 0;
    private static final int OUT = 1;
    private static final int AWAY = 2;
    private static final int BACK = 3;
    private static final int IN = 4;
    private static final int WORKING = 5;

    /* What a waiter is at */
    private static final int FREE = 0;
    private static final int TO_ORDER = 1;
    private static final int LISTENING = 2;
    private static final int WITH_ORDER = 3;
    private static final int ORDERED = 4;
    private static final int LOADING = 5;
    private static final int TO_SERVE = 6;
    private static final int SERVING = 7;
    private static final int DONE = 8;

    /* How long that takes. The animations are as long */
    public static final int ORDER = 50;
    public static final int POUR = 60;
    public static final int LOAD = 40;
    public static final int SERVE = 48;
    /** When each of the four mugs changes places */
    public static final int FIRST_MUG = 8;
    public static final int NEXT_MUG = 8;

    public static final int DRINK = 40;
    public static final int TOAST = 50;
    /** How long handing something over takes, and when it changes hands */
    public static final int TRADE = 50;
    public static final int HANDED = 30;

    public List<CrowdAgent> agents = new ArrayList<>();
    public final List<Place> places = new ArrayList<>();

    private final Wayfinder wayfinder = new Wayfinder();
    private final double[] corner = new double[2];

    private CrowdInput input;
    private Ground ground;
    private int tick;

    /** What someone is there for, or null when there is no such seat. */
    public Place.Role getRole(int index)
    {
        Place.Seat seat = this.getSeat(index);

        return seat == null ? null : seat.role();
    }

    private Place.Seat getSeat(int index)
    {
        int place = index / Place.SEATS;
        int seat = index % Place.SEATS;

        return place >= this.places.size() || seat >= this.places.get(place).getSeats().length ? null : this.places.get(place).getSeats()[seat];
    }

    /** Whether whoever sells there is where they should be. */
    public boolean isOpen(int place)
    {
        int index = place * Place.SEATS;

        if (index >= this.agents.size()) return false;

        CrowdAgent agent = this.agents.get(index);

        return agent.hiddenUntil == 0 && agent.purpose == SEATED && !agent.hasTarget && agent.fear == Fear.NONE && (agent.mode == CrowdMode.SELL || agent.mode == CrowdMode.HAWK);
    }

    public void step(int tick, CrowdInput input, Ground ground, List<CrowdAgent> crowd)
    {
        this.tick = tick;
        this.input = input;
        this.ground = ground;
        this.places.clear();

        for (Place place : input.places)
        {
            double floor = ground.find(place.x, place.y, place.z);

            /* It's put where it is, apart from some steps up or down */
            if (!Double.isNaN(floor) && Math.abs(floor - place.y) < 1.6D) place.y = floor;

            this.places.add(place);
        }

        int size = this.places.size() * Place.SEATS;

        while (this.agents.size() > size) this.agents.remove(this.agents.size() - 1);
        while (this.agents.size() < size) this.agents.add(this.create(this.agents.size()));

        for (CrowdAgent agent : this.agents)
        {
            agent.prevX = agent.x;
            agent.prevY = agent.y;
            agent.prevZ = agent.z;
            agent.prevYaw = agent.yaw;
            agent.prevHeadYaw = agent.headYaw;
            agent.prevHeadPitch = agent.headPitch;
            agent.prevFade = agent.fade;

            Place.Seat seat = this.getSeat(agent.index);

            if (seat != null) this.step(agent, this.places.get(agent.index / Place.SEATS), seat, crowd);
        }
    }

    private CrowdAgent create(int index)
    {
        CrowdAgent agent = new CrowdAgent();
        Place.Seat seat = this.getSeat(index);

        agent.index = index;
        agent.crowd = -1;
        agent.born = this.tick;
        agent.random = CrowdAgent.mix(this.input.seed * 31L + index * 7919L + 0x51ED270BL);
        agent.pace = agent.random(0.9D, 1.1D);
        agent.hiddenUntil = 1;
        agent.fade = agent.prevFade = 0F;

        if (seat != null)
        {
            Place place = this.places.get(index / Place.SEATS);

            this.sit(agent, place, seat);
            agent.prevX = agent.x;
            agent.prevY = agent.y;
            agent.prevZ = agent.z;
            agent.yaw = agent.prevYaw = agent.headYaw = agent.prevHeadYaw = (float) place.getYaw(seat.faceX(), seat.faceZ());

            if (this.isThere(agent, place, seat))
            {
                agent.hiddenUntil = 0;
                agent.fade = agent.prevFade = this.tick == 0 ? 1F : 0F;
            }
        }

        return agent;
    }

    /** A seat may stay empty, but there is no stall without somebody who sells. */
    private boolean isThere(CrowdAgent agent, Place place, Place.Seat seat)
    {
        if (seat.role() == Place.Role.WAITER) return place.people > 0D && this.input.density > 0D && agent.index % Place.SEATS - 3 < place.waiters;
        if (seat.role() != Place.Role.SITTER && seat.role() != Place.Role.DRINKER) return place.people > 0D && this.input.density > 0D;

        return agent.getTrait(60) < place.people * this.input.density;
    }

    private void sit(CrowdAgent agent, Place place, Place.Seat seat)
    {
        agent.x = place.globalX(seat.x(), seat.z());
        agent.y = place.y;
        agent.z = place.globalZ(seat.x(), seat.z());
        agent.velocityX = agent.velocityZ = 0D;
        agent.purpose = SEATED;
    }

    private void step(CrowdAgent agent, Place place, Place.Seat seat, List<CrowdAgent> crowd)
    {
        boolean there = this.isThere(agent, place, seat);
        float fade = 1F / Math.max(1, this.input.fadeTicks);

        if (agent.hiddenUntil != 0)
        {
            if (!there) return;

            agent.hiddenUntil = 0;
            agent.born = this.tick;
            this.sit(agent, place, seat);
        }

        agent.fade = Math.max(0F, Math.min(1F, agent.fade + (there ? fade : -fade)));

        if (!there && agent.fade <= 0F)
        {
            agent.hiddenUntil = 1;
            agent.fear = Fear.NONE;
            agent.purpose = SEATED;

            return;
        }

        boolean flees = this.isInDanger(agent);

        if (flees || this.input.panic) agent.panicUntil = this.tick + 50 + (int) (agent.getTrait(61) * 50D);

        CrowdArea area = Fear.find(this.input.areas, agent.x, agent.y, agent.z);

        if (area != null || agent.fear != Fear.NONE) Fear.update(agent, this.tick, area, this.input.surrender);

        boolean afraid = agent.fear > Fear.STARTLED && agent.fear != Fear.PRETEND;
        boolean runs = this.tick < agent.panicUntil || agent.fear == Fear.FLEE;

        /* It takes some a moment to get it */
        if (runs || afraid)
        {
            if (agent.purpose == SEATED && (agent.hasTarget || this.input.panic && this.tick <= 1))
            {
                if (this.tick >= agent.retarget) agent.purpose = OUT;
            }
            else if (agent.purpose == SEATED)
            {
                agent.hasTarget = true;
                agent.retarget = this.tick + (int) (agent.getTrait(62) * 14D);
            }
            else if (agent.purpose == BACK || agent.purpose == IN || agent.purpose == WORKING) agent.purpose = AWAY;

            agent.task = FREE;
        }
        else if (agent.purpose == AWAY || agent.purpose == OUT) agent.purpose = BACK;
        else if (agent.purpose == SEATED) agent.hasTarget = false;

        double exitX = place.globalX(seat.exitX(), seat.exitZ());
        double exitZ = place.globalZ(seat.exitX(), seat.exitZ());

        switch (agent.purpose)
        {
            case OUT ->
            {
                if (this.walk(agent, exitX, exitZ, this.input.runSpeed * 0.8D, runs ? CrowdMode.PANIC : CrowdMode.RUN)) agent.purpose = AWAY;
            }
            case AWAY -> this.getAway(agent, runs);
            case BACK ->
            {
                this.wayfinder.steer(agent, this.tick, exitX, exitZ, this.ground, this::isBlocked, this.corner);

                if (Math.hypot(exitX - agent.x, exitZ - agent.z) < 0.35D) agent.purpose = IN;
                else this.walk(agent, this.corner[0], this.corner[1], this.input.walkSpeed, CrowdMode.WALK);

                /* There is no way, so nobody has to see it */
                if (agent.stuck > 60)
                {
                    agent.stuck = 0;
                    agent.fade = agent.prevFade = 0F;
                    this.sit(agent, place, seat);
                }
            }
            case IN ->
            {
                if (this.walk(agent, place.globalX(seat.x(), seat.z()), place.globalZ(seat.x(), seat.z()), this.input.walkSpeed, CrowdMode.WALK))
                {
                    this.sit(agent, place, seat);
                    agent.idleUntil = this.tick + 30;
                }
            }
            case WORKING -> this.goOn(agent, place, seat, crowd);
            default ->
            {
                /* The barrels are behind the one who pours */
                double side = agent.mode == CrowdMode.POUR && this.tick - agent.modeStart < POUR - 10 ? -1D : 1D;

                this.sit(agent, place, seat);
                this.turn(agent, place.getYaw(seat.faceX() * side, seat.faceZ() * side));

                if (agent.fear == Fear.STARTLED) this.setMode(agent, seat.role() == Place.Role.SITTER ? CrowdMode.SIT : CrowdMode.STARTLE);
                else this.behave(agent, place, seat, crowd);
            }
        }
    }

    /* Trouble */

    private boolean isInDanger(CrowdAgent agent)
    {
        if (this.input.starFlee)
        {
            for (Star star : this.input.stars)
            {
                if (Math.hypot(agent.x - star.x(), agent.z - star.z()) < this.input.starRange && Math.abs(agent.y - star.y()) < 6D)
                {
                    agent.fleeX = star.x();
                    agent.fleeZ = star.z();
                    agent.flees = true;

                    return true;
                }
            }
        }

        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.DANGER && Math.hypot(agent.x - area.x, agent.z - area.z) < area.radius)
            {
                agent.fleeX = area.x;
                agent.fleeZ = area.z;
                agent.flees = true;

                return true;
            }
        }

        return false;
    }

    private void getAway(CrowdAgent agent, boolean runs)
    {
        double fromX = agent.fear != Fear.NONE ? agent.fearX : agent.flees ? agent.fleeX : this.input.x;
        double fromZ = agent.fear != Fear.NONE ? agent.fearZ : agent.flees ? agent.fleeZ : this.input.z;
        double dx = agent.x - fromX;
        double dz = agent.z - fromZ;
        double distance = Math.max(0.05D, Math.hypot(dx, dz));

        if (!runs)
        {
            agent.velocityX = agent.velocityZ = 0D;
            this.turn(agent, Math.toDegrees(Math.atan2(dx, -dz)));
            this.setMode(agent, Fear.isGivingUp(agent.fear) ? CrowdMode.SURRENDER : CrowdMode.SCARED);

            return;
        }

        if (distance > 26D || agent.stuck > 14)
        {
            agent.velocityX = agent.velocityZ = 0D;
            agent.stuck = Math.min(agent.stuck, 15);
            this.turn(agent, Math.toDegrees(Math.atan2(dx, -dz)));
            this.setMode(agent, CrowdMode.SCARED);

            return;
        }

        double turn = (agent.getTrait(63) - 0.5D) * 1.5D;
        double x = agent.x + (dx * Math.cos(turn) - dz * Math.sin(turn)) / distance * 6D;
        double z = agent.z + (dz * Math.cos(turn) + dx * Math.sin(turn)) / distance * 6D;

        this.wayfinder.steer(agent, this.tick, x, z, this.ground, this::isBlocked, this.corner);
        this.walk(agent, this.corner[0], this.corner[1], this.input.runSpeed, CrowdMode.PANIC);
    }

    private boolean isBlocked(double x, double z)
    {
        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.AVOID && area.contains(x, z, 0.3D)) return true;
        }

        return false;
    }

    /** @return whether it's there */
    private boolean walk(CrowdAgent agent, double x, double z, double speed, CrowdMode mode)
    {
        double dx = x - agent.x;
        double dz = z - agent.z;
        double distance = Math.hypot(dx, dz);
        double pace = speed / 20D * agent.pace;

        if (distance <= 0.06D) return true;

        double step = Math.min(distance, pace);
        double toX = agent.x + dx / distance * step;
        double toZ = agent.z + dz / distance * step;
        double floor = this.ground.step(toX, agent.y, toZ);

        if (Double.isNaN(floor) && agent.purpose != IN && agent.purpose != OUT)
        {
            agent.velocityX = agent.velocityZ = 0D;
            agent.stuck += 1;
        }
        else
        {
            agent.velocityX = toX - agent.x;
            agent.velocityZ = toZ - agent.z;
            agent.x = toX;
            agent.z = toZ;
            agent.stuck = 0;

            if (!Double.isNaN(floor)) agent.y += Math.max(-0.6D, Math.min(0.5D, floor - agent.y));
        }

        agent.stride = Math.round(pace * 200D) / 200F;
        this.turn(agent, Math.toDegrees(Math.atan2(-dx, dz)));
        this.setMode(agent, mode);

        return step >= distance - 1.0E-6D && agent.stuck == 0;
    }

    /* At the table, and behind the counter */

    private void behave(CrowdAgent agent, Place place, Place.Seat seat, List<CrowdAgent> crowd)
    {
        switch (seat.role())
        {
            case SELLER, KEEPER -> this.sell(agent, crowd);
            case WAITER -> this.wait(agent, place, crowd);
            case MUSICIAN ->
            {
                this.setMode(agent, CrowdMode.STRUM);
                this.look(agent, agent.yaw + Math.sin(this.tick * 0.03D + agent.index) * 24D, 4D);
            }
            default -> this.drink(agent, place, seat);
        }
    }

    private void drink(CrowdAgent agent, Place place, Place.Seat seat)
    {
        boolean sits = seat.role() == Place.Role.SITTER;
        CrowdMode idle = sits ? CrowdMode.SIT : CrowdMode.MUG;
        CrowdMode toast = sits ? CrowdMode.SIT_TOAST : CrowdMode.TOAST;
        CrowdMode sip = sits ? CrowdMode.SIT_DRINK : CrowdMode.DRINK;
        int since = this.tick - agent.modeStart;

        if (agent.mode == toast && since < TOAST || agent.mode == sip && since < DRINK)
        {
            this.look(agent, agent.yaw, 0D);

            return;
        }

        int first = agent.index - agent.index % Place.SEATS;
        CrowdAgent waiter = this.getWaiter(first / Place.SEATS);

        if (waiter != null)
        {
            boolean mine = waiter.client == agent.index;
            double yaw = Math.toDegrees(Math.atan2(-(waiter.x - agent.x), waiter.z - agent.z));

            if (waiter.task == TO_ORDER && mine)
            {
                /* Over here! */
                this.setMode(agent, sits ? CrowdMode.SIT_CALL : CrowdMode.CALL);
                this.look(agent, yaw, 0D);

                return;
            }

            if (waiter.task == LISTENING || waiter.task == SERVING)
            {
                this.setMode(agent, waiter.task == LISTENING && mine ? sits ? CrowdMode.SIT_TALK : CrowdMode.MUG_TALK : idle);
                this.look(agent, yaw, -6D);

                /* And then they try it */
                agent.idleUntil = this.tick + (waiter.task == LISTENING ? 20 : 4) + (int) (agent.getTrait(68) * 50D);
                agent.task = waiter.task == SERVING && this.input.drink > 0D && agent.getTrait(69) < 0.7D ? 1 : 0;

                return;
            }
        }

        int cheers = this.getToast(first);

        if (cheers >= 0 && this.tick >= cheers + (int) (agent.getTrait(64) * 5D) && agent.mode != toast && since > 3)
        {
            this.setMode(agent, toast);
            agent.idleUntil = this.tick + TOAST + 20 + (int) agent.random(0D, 60D);

            return;
        }

        /* Only one of them at a table has the say, apart from two who have something of their own to talk about */
        if (this.tick >= agent.idleUntil || agent.mode == toast || agent.mode == sip || agent.mode.moving || !this.isAtTable(agent.mode))
        {
            double what = agent.random();
            boolean talks = isTalking(agent.mode);
            double thirst = agent.task == 1 ? 1D : this.input.drink * 0.75D;

            if (agent.mode == toast || agent.mode == sip || agent.mode.moving || !this.isAtTable(agent.mode))
            {
                /* What just came is for now */
                if (agent.task != 1 || agent.mode == sip) agent.idleUntil = this.tick + (int) agent.random(10D, 50D);
                if (agent.mode == sip) agent.task = 0;

                this.setMode(agent, idle);
            }
            else if (what < thirst)
            {
                this.setMode(agent, sip);
                agent.idleUntil = this.tick + DRINK;

                return;
            }
            else if (!talks && this.countTalkers(first) < (sits ? 2 : 1))
            {
                /* That's what they came for */
                this.setMode(agent, sits ? CrowdMode.SIT_TALK : CrowdMode.MUG_TALK);
                agent.idleUntil = this.tick + (int) agent.random(80D, 220D);
            }
            else
            {
                this.setMode(agent, idle);
                agent.idleUntil = this.tick + (int) agent.random(30D, 110D);
            }
        }

        CrowdArea show = this.getShow(agent);

        if (show != null && agent.getTrait(67) < 0.85D)
        {
            this.look(agent, Math.toDegrees(Math.atan2(-(show.x - agent.x), show.z - agent.z)), 0D);

            return;
        }

        CrowdAgent speaker = null;

        for (int i = first; i < Math.min(first + Place.SEATS, this.agents.size()); i++)
        {
            CrowdAgent other = this.agents.get(i);

            if (i != agent.index && other.hiddenUntil == 0 && other.purpose == SEATED && (speaker == null || isTalking(other.mode) && !isTalking(speaker.mode))) speaker = other;
        }

        if (speaker == null || Math.floorMod(this.tick / 34 + agent.index * 3, 7) == 0) this.look(agent, agent.yaw + (agent.getTrait(65) - 0.5D) * 40D, 12D);
        else this.look(agent, Math.toDegrees(Math.atan2(-(speaker.x - agent.x), speaker.z - agent.z)), 2D);
    }

    /** There is something better to look at than the others at the table. */
    private CrowdArea getShow(CrowdAgent agent)
    {
        for (CrowdArea area : this.input.areas)
        {
            if (area.type == CrowdArea.FOCUS && Math.hypot(area.x - agent.x, area.z - agent.z) < area.radius && Math.abs(area.y - agent.y) < 5D) return area;
        }

        return null;
    }

    private boolean isAtTable(CrowdMode mode)
    {
        return switch (mode)
        {
            case SIT, SIT_CALL, CALL, SIT_TALK, SIT_DRINK, SIT_TOAST, MUG, MUG_TALK, DRINK, TOAST -> true;
            default -> false;
        };
    }

    private static boolean isTalking(CrowdMode mode)
    {
        return mode == CrowdMode.SIT_TALK || mode == CrowdMode.MUG_TALK;
    }

    private int countTalkers(int first)
    {
        int count = 0;

        for (int i = first; i < Math.min(first + Place.SEATS, this.agents.size()); i++)
        {
            if (this.agents.get(i).hiddenUntil == 0 && isTalking(this.agents.get(i).mode)) count += 1;
        }

        return count;
    }

    /** When the whole table raises their mugs, or -1 when it isn't time for that. */
    private int getToast(int first)
    {
        /* Everyone at once, over and over, for as long as they are told to */
        if (this.input.toast) return this.tick - this.tick % 62 + (int) ((CrowdAgent.mix(first) & 7L));

        long seed = CrowdAgent.mix(first * 31L + this.input.seed + 17L);
        int period = 420 + (int) Math.floorMod(seed, 260L);
        int shift = (int) Math.floorMod(seed >> 20, (long) period);
        int at = this.tick - Math.floorMod(this.tick + shift, period);

        if (this.tick - at >= 8) return -1;

        /* The more they drink, the more often there is something to drink to */
        double chance = Math.floorMod(CrowdAgent.mix(seed + at * 7919L), 1000L) / 1000D;

        return chance < this.input.drink * 1.3D ? at : -1;
    }

    private void sell(CrowdAgent agent, List<CrowdAgent> crowd)
    {
        int place = agent.index / Place.SEATS + 1;
        CrowdAgent customer = null;

        for (CrowdAgent other : crowd)
        {
            if (other.hiddenUntil != 0 || other.shop != place || other.shopSince == 0) continue;

            if (other.mode == CrowdMode.BUY && this.tick - other.modeStart < TRADE)
            {
                if (agent.mode != CrowdMode.OFFER) this.setMode(agent, CrowdMode.OFFER);

                this.look(agent, Math.toDegrees(Math.atan2(-(other.x - agent.x), other.z - agent.z)), 4D);

                return;
            }

            if (customer == null) customer = other;
        }

        if (this.getRole(agent.index) == Place.Role.KEEPER && this.pour(agent, customer)) return;

        if (agent.mode == CrowdMode.OFFER || !(agent.mode == CrowdMode.SELL || agent.mode == CrowdMode.HAWK || agent.mode == CrowdMode.WIPE) || this.tick >= agent.idleUntil)
        {
            boolean loud = agent.mode != CrowdMode.HAWK && agent.random() < (customer == null ? this.getRole(agent.index) == Place.Role.KEEPER ? 0.2D : 0.62D : 0.35D);

            boolean wipes = !loud && customer == null && this.getRole(agent.index) == Place.Role.KEEPER && agent.mode != CrowdMode.WIPE && agent.random() < 0.6D;

            this.setMode(agent, loud ? CrowdMode.HAWK : wipes ? CrowdMode.WIPE : CrowdMode.SELL);
            agent.idleUntil = this.tick + (int) agent.random(60D, 160D);
        }

        if (customer != null) this.look(agent, Math.toDegrees(Math.atan2(-(customer.x - agent.x), customer.z - agent.z)), 4D);
        else this.look(agent, agent.yaw + Math.sin(this.tick * 0.021D + agent.index * 2D) * 38D, 0D);
    }

    /** First those who wait for a tray, and then whoever is at the counter. */
    private boolean pour(CrowdAgent agent, CrowdAgent customer)
    {
        int first = agent.index - agent.index % Place.SEATS;

        if (agent.mode == CrowdMode.POUR)
        {
            if (this.tick - agent.modeStart < POUR) return true;

            if (agent.client >= 0 && agent.client < this.agents.size() && this.agents.get(agent.client).task == ORDERED) this.begin(this.agents.get(agent.client), LOADING);

            this.setMode(agent, CrowdMode.SELL);
            agent.idleUntil = this.tick + 40;
        }

        for (int i = first; i < Math.min(first + Place.SEATS, this.agents.size()); i++)
        {
            CrowdAgent waiter = this.agents.get(i);

            if (this.getRole(i) != Place.Role.WAITER || waiter.hiddenUntil != 0 || waiter.task != ORDERED || this.tick < waiter.taskAt + 12) continue;

            agent.client = i;
            this.setMode(agent, CrowdMode.POUR);

            return true;
        }

        /* One for each customer. Their numbers start where those of the waiters end */
        int number = customer == null ? -1 : 100000 + customer.index * 1000 + customer.generation;

        if (customer == null || agent.client == number || customer.bought != 0 || this.tick < customer.shopSince + 14) return false;

        agent.client = number;
        this.setMode(agent, CrowdMode.POUR);

        return true;
    }

    /* Waiting on people */

    private void begin(CrowdAgent agent, int task)
    {
        agent.task = task;
        agent.taskAt = this.tick;
        agent.stuck = 0;
    }

    /** The one who is on the way to a place or there already. */
    private CrowdAgent getWaiter(int place)
    {
        for (int i = 0; i < this.agents.size(); i++)
        {
            CrowdAgent agent = this.agents.get(i);

            if (agent.purpose == WORKING && agent.shop == place + 1 && agent.hiddenUntil == 0 && this.getRole(i) == Place.Role.WAITER && (agent.task == TO_ORDER || agent.task == LISTENING || agent.task == SERVING)) return agent;
        }

        return null;
    }

    /** At the end of the counter: until somebody calls, or until the mugs are full. */
    private void wait(CrowdAgent agent, Place place, List<CrowdAgent> crowd)
    {
        if (agent.task == ORDERED)
        {
            this.setMode(agent, CrowdMode.TRAY_IDLE);
            /* At the one who pours */
            this.look(agent, Math.toDegrees(Math.atan2(-(place.globalX(0.2D, 0.72D) - agent.x), place.globalZ(0.2D, 0.72D) - agent.z)), 4D);

            /* Nobody there to fill them */
            if (this.tick > agent.taskAt + 500) this.begin(agent, FREE);

            return;
        }

        if (agent.task == LOADING)
        {
            this.setMode(agent, CrowdMode.LOAD);
            this.look(agent, agent.yaw, 12D);

            if (this.tick - agent.taskAt >= LOAD)
            {
                this.begin(agent, TO_SERVE);
                agent.purpose = WORKING;
            }

            return;
        }

        this.setMode(agent, CrowdMode.TRAY_IDLE);
        this.look(agent, agent.yaw + Math.sin(this.tick * 0.024D + agent.index) * 50D, 0D);

        if (agent.task != FREE) this.begin(agent, FREE);
        if (agent.taskAt == 0) agent.taskAt = this.tick - 100 + (agent.index % Place.SEATS - 3) * 90;
        if (this.tick < agent.taskAt + 70 + (int) (agent.getTrait(77) * 50D)) return;

        int last = agent.shop - 1;
        int best = -1;
        double score = Double.MAX_VALUE;

        for (int p = 0; p < this.places.size(); p++)
        {
            Place other = this.places.get(p);
            double distance = Math.hypot(other.x - place.x, other.z - place.z);

            if (other.getService() == null || distance > 20D || Math.abs(other.y - place.y) > 2D || this.isWaitedOn(p) || this.pickGuest(p, 0D) < 0) continue;

            double value = agent.random(0D, 6D) + distance * 0.2D + (p == last ? 8D : 0D);

            if (value < score)
            {
                score = value;
                best = p;
            }
        }

        if (best < 0)
        {
            agent.taskAt = this.tick - 40;

            return;
        }

        agent.shop = best + 1;
        agent.client = this.pickGuest(best, agent.random());
        agent.purpose = WORKING;
        this.begin(agent, TO_ORDER);
    }

    private boolean isWaitedOn(int place)
    {
        for (CrowdAgent agent : this.agents)
        {
            if (agent.task != FREE && agent.shop == place + 1 && agent.hiddenUntil == 0 && this.getRole(agent.index) == Place.Role.WAITER) return true;
        }

        return false;
    }

    /** One of those who sit there, or -1. */
    private int pickGuest(int place, double random)
    {
        int count = 0;

        for (int pass = 0; pass < 2; pass++)
        {
            int at = (int) (random * count);

            for (int i = place * Place.SEATS; i < Math.min((place + 1) * Place.SEATS, this.agents.size()); i++)
            {
                CrowdAgent agent = this.agents.get(i);

                if (agent.hiddenUntil != 0 || agent.purpose != SEATED || agent.fade < 1F) continue;

                if (pass == 0) count += 1;
                else if (at-- == 0) return i;
            }
        }

        return -1;
    }

    /** Between the counter and the tables. */
    private void goOn(CrowdAgent agent, Place place, Place.Seat seat, List<CrowdAgent> crowd)
    {
        Place target = agent.shop < 1 || agent.shop > this.places.size() ? null : this.places.get(agent.shop - 1);

        if (agent.task == WITH_ORDER || agent.task == DONE || target == null || target.getService() == null || agent.stuck > 50)
        {
            /* Back to the counter, and from there on it's the other one's turn */
            if (agent.task != WITH_ORDER && agent.task != DONE) this.begin(agent, DONE);

            if (this.carry(agent, place.globalX(seat.x(), seat.z()), place.globalZ(seat.x(), seat.z()), CrowdMode.TRAY_EMPTY, crowd) || agent.stuck > 50)
            {
                this.begin(agent, agent.task == WITH_ORDER ? ORDERED : FREE);
                agent.taskAt = this.tick;
                this.sit(agent, place, seat);
            }

            return;
        }

        boolean full = agent.task == TO_SERVE || agent.task == SERVING;

        if (agent.task == TO_ORDER || agent.task == TO_SERVE)
        {
            double x = 0D, z = 0D, best = Double.MAX_VALUE;

            /* The side that is closest to the counter */
            for (double[] spot : target.getService())
            {
                double sx = target.globalX(spot[0], spot[1]);
                double sz = target.globalZ(spot[0], spot[1]);
                double distance = Math.hypot(sx - place.x, sz - place.z);

                if (distance < best && !Double.isNaN(this.ground.step(sx, target.y, sz)))
                {
                    best = distance;
                    x = sx;
                    z = sz;
                }
            }

            if (best == Double.MAX_VALUE) agent.stuck = 100;
            else if (this.carry(agent, x, z, full ? CrowdMode.TRAY : CrowdMode.TRAY_EMPTY, crowd)) this.begin(agent, full ? SERVING : LISTENING);

            return;
        }

        int since = this.tick - agent.taskAt;

        agent.velocityX = agent.velocityZ = 0D;
        this.turn(agent, Math.toDegrees(Math.atan2(-(target.x - agent.x), target.z - agent.z)));
        this.setMode(agent, full ? CrowdMode.SERVE : CrowdMode.TAKE_ORDER);

        if (!full && agent.client >= 0 && agent.client < this.agents.size())
        {
            CrowdAgent guest = this.agents.get(agent.client);

            this.look(agent, Math.toDegrees(Math.atan2(-(guest.x - agent.x), guest.z - agent.z)), 10D);
        }

        if (since >= (full ? SERVE : ORDER)) this.begin(agent, full ? DONE : WITH_ORDER);
    }

    /** Walk there without bumping into anybody, as that would be a mess; returns whether it's there. */
    private boolean carry(CrowdAgent agent, double x, double z, CrowdMode mode, List<CrowdAgent> crowd)
    {
        if (Math.hypot(x - agent.x, z - agent.z) < 0.5D)
        {
            this.corner[0] = x;
            this.corner[1] = z;
        }
        else this.wayfinder.steer(agent, this.tick, x, z, this.ground, this::isBlocked, this.corner);

        double dx = this.corner[0] - agent.x;
        double dz = this.corner[1] - agent.z;
        double distance = Math.max(1.0E-4D, Math.hypot(dx, dz));
        double side = 0D;

        for (int pass = 0; pass < 2; pass++)
        {
            for (CrowdAgent other : pass == 0 ? crowd : this.agents)
            {
                if (other == agent || other.hiddenUntil != 0 || pass == 1 && other.purpose == SEATED) continue;

                double ox = other.x - agent.x;
                double oz = other.z - agent.z;
                double off = Math.hypot(ox, oz);
                double front = (ox * dx + oz * dz) / distance;

                if (off > 1.3D || off < 0.01D || front < 0D || Math.abs(other.y - agent.y) > 1.5D) continue;

                double across = (ox * -dz + oz * dx) / distance;

                side += (across > 0D ? -1D : 1D) * (1.3D - off);
            }
        }

        if (side != 0D && Math.hypot(x - agent.x, z - agent.z) > 0.5D)
        {
            side = Math.max(-0.8D, Math.min(0.8D, side));

            double aroundX = agent.x + dx / distance * 0.6D - dz / distance * side;
            double aroundZ = agent.z + dz / distance * 0.6D + dx / distance * side;

            if (!this.isBlocked(aroundX, aroundZ))
            {
                this.corner[0] = aroundX;
                this.corner[1] = aroundZ;
            }
        }

        this.walk(agent, this.corner[0], this.corner[1], Math.min(this.input.walkSpeed * 1.1D, 2.2D), mode);

        return Math.hypot(x - agent.x, z - agent.z) < 0.08D;
    }

    /* Moving */

    private void setMode(CrowdAgent agent, CrowdMode mode)
    {
        if (agent.mode == mode) return;

        agent.mode = mode;
        agent.modeStart = this.tick;
    }

    private void turn(CrowdAgent agent, double yaw)
    {
        double turn = wrap(yaw - agent.yaw);

        agent.yaw += (float) Math.max(-26D, Math.min(26D, turn * 0.45D));
        this.look(agent, agent.yaw, 0D);
    }

    private void look(CrowdAgent agent, double yaw, double pitch)
    {
        double way = Math.max(-62D, Math.min(62D, wrap(yaw - agent.yaw)));

        agent.headYaw += (float) (wrap(agent.yaw + way - agent.headYaw) * 0.14D);
        agent.headPitch += (float) ((pitch - agent.headPitch) * 0.14D);
    }

    private static double wrap(double angle)
    {
        return angle - Math.floor((angle + 180D) / 360D) * 360D;
    }
}
