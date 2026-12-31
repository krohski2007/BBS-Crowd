package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * The police comes to end a brawl. They drive up with their sirens on, get out, and go for everyone
 * who is still at it. Some give up, some run, and some have to be brought down first. When it's over,
 * the first ones are led to the cars, and the others stay on their knees.
 */
final class Raid
{
    static final int MAX_CARS = 4;

    /* What someone does about the police */
    static final int UNAWARE = 0;
    static final int OBEYS = 1;
    static final int RUNS = 2;
    static final int RESISTS = 3;

    /* And how far they are with him */
    static final int WAITING = 1;
    static final int IN_HAND = 2;
    static final int CUFFED = 3;
    static final int LED = 4;

    /* An officer */
    private static final int COMING = 0;
    private static final int GOING = 1;
    private static final int CUFFING = 2;
    private static final int ESCORTING = 3;
    private static final int GUARDING = 4;

    static final double LENGTH = 4.25D;
    static final double WIDTH = 1.95D;
    private static final int CUFF_LENGTH = 44;
    private static final int GONE = Integer.MAX_VALUE / 2;

    private final FightSimulation fight;
    private final Brawl brawl;

    List<Fighter> officers = new ArrayList<>();
    List<TrafficCar> cars = new ArrayList<>();

    /** When they come, or 0 */
    private int called;
    private double last;
    private boolean here;
    private boolean noticed;
    /** The door they come through, when there is one */
    private Door entry;

    private final double[] sample = new double[5];

    Raid(FightSimulation fight, Brawl brawl)
    {
        this.fight = fight;
        this.brawl = brawl;
    }

    record State(List<Fighter> officers, List<TrafficCar> cars, int called, double last, boolean here, boolean noticed, Door entry)
    {}

    State save()
    {
        List<TrafficCar> cars = new ArrayList<>();

        for (TrafficCar car : this.cars) cars.add(car.copy());

        return new State(CrowdAct.copy(this.officers), cars, this.called, this.last, this.here, this.noticed, this.entry);
    }

    void restore(State state)
    {
        this.officers = CrowdAct.copy(state.officers());
        this.cars = new ArrayList<>();

        for (TrafficCar car : state.cars()) this.cars.add(car.copy());

        this.called = state.called();
        this.last = state.last();
        this.here = state.here();
        this.noticed = state.noticed();
        this.entry = state.entry();
    }

    void start()
    {
        this.officers.clear();
        this.cars.clear();
        this.called = 0;
        this.last = -1D;
        this.here = this.noticed = false;
        this.entry = null;
    }

    private int tick()
    {
        return this.fight.tick;
    }

    boolean isHere()
    {
        return this.here;
    }

    /* Coming */

    void prepare()
    {
        FightInput input = this.fight.input;
        /* Which brawls they come to is up to the seed, unless it's all or none of them */
        double luck = (CrowdAgent.mix(input.seed * 7919L + 101L) >>> 11) * 0x1.0p-53D * 0.999D;
        boolean wanted = input.police > luck && this.brawl.from != 0;

        if (!this.here)
        {
            if (!wanted) this.called = 0;
            else if (this.called == 0)
            {
                /* Told to come right now, or they come when somebody has called them */
                boolean now = this.last >= 0D && this.last <= luck;

                this.called = now ? this.tick() : this.brawl.from + 150 + (int) (Math.abs(CrowdAgent.mix(input.seed * 31L + 17L)) % 130L);
            }

            if (this.called != 0 && this.tick() >= this.called) this.arrive();
        }

        this.last = input.police;

        for (TrafficCar car : this.cars) car.keep();

        for (TrafficCar car : this.cars)
        {
            if (this.tick() < car.hiddenUntil) continue;

            car.fade = Math.min(1F, car.fade + 0.09F);
            Driving.rush(car, this.cars, LENGTH, WIDTH, 0D, this.fight.ground, this.sample);
        }
    }

    private void arrive()
    {
        FightInput input = this.fight.input;
        int people = 0;

        for (List<Fighter> side : this.fight.sides) people += side.size();

        int count = Math.max(1, Math.min(MAX_CARS, (people + 3) / 4));
        CrowdPath road = input.road;

        /* Nobody drives into a building, nor when they have been given a door */
        if (road == null && input.doors.isEmpty() && !this.fight.ground.isCovered(this.brawl.x, this.brawl.y, this.brawl.z)) road = this.findRoad(3, 44);


        this.here = true;

        if (road != null && road.getLength() > 15D)
        {
            double at = road.getLength();
            double keep = this.brawl.getRadius() + 2.2D;

            if (input.road != null)
            {
                /* The road may go on, or pass by some way off. They come from the end that's further away */
                at = road.project(this.brawl.x, this.brawl.z);

                if (at < road.getLength() - at)
                {
                    road = turn(road);
                    at = road.project(this.brawl.x, this.brawl.z);
                }

            }

            road.sample(at, this.sample);

            /* When it's too far from the road, they leave the cars there and walk the rest */
            boolean near = Math.hypot(this.sample[0] - this.brawl.x, this.sample[2] - this.brawl.z) < keep + 7D;
            Parking parking = new Parking(road, at, near ? Math.max(4.6D, keep) : 1D, LENGTH, WIDTH, 0.8D, input.seed + 3L, this.fight.ground);

            if (near) parking.around(this.brawl.x, this.brawl.y, this.brawl.z);

            for (int i = 0; i < count; i++)
            {
                TrafficCar car = new TrafficCar();

                car.index = i;
                Driving.place(car, road, 0D, LENGTH, false, this.fight.ground, true, this.sample);

                CrowdPath way = parking.find(car);

                if (way == null) continue;

                car.detour = way;
                car.detourTo = Double.NaN;
                car.distance = 0D;
                car.speed = 0.55D;
                car.fade = car.prevFade = 0F;
                car.hiddenUntil = this.tick() + this.cars.size() * 24;
                Driving.place(car, way, 0D, LENGTH, false, this.fight.ground, true, this.sample);
                this.cars.add(car);
            }
        }

        int officers = Math.max(2, (int) Math.ceil(people * 0.7D));

        if (!this.cars.isEmpty()) officers = Math.min(this.cars.size() * 4, Math.max(officers, this.cars.size() * 2));

        for (int i = 0; i < officers; i++)
        {
            Fighter officer = new Fighter();

            officer.index = i;
            officer.side = officer.crowd = 2;
            officer.random = CrowdAgent.mix(input.seed * 0x9E3779B97F4A7C15L + (i + 5000L) * 0xD1B54A32D192ED03L + 41L);
            officer.pace = officer.random(0.95D, 1.1D);
            /* Some keep their distance, and their gun up */
            officer.weapon = i % 4 == 3 ? Weapon.PISTOL : Weapon.FISTS;
            officer.fade = officer.prevFade = 0F;
            officer.hiddenUntil = GONE;
            officer.phase = COMING;
            officer.mode = CrowdMode.RUN;
            officer.modeStart = officer.born = this.tick();
            this.officers.add(officer);
        }

        if (this.cars.isEmpty()) this.walkIn();
    }

    /** The same road, the other way. */
    private static CrowdPath turn(CrowdPath road)
    {
        List<double[]> points = new ArrayList<>();
        double[] sample = new double[5];
        int count = Math.max(1, (int) Math.ceil(road.getLength() / 2D));

        for (int i = count; i >= 0; i--)
        {
            road.sample(road.getLength() * i / count, sample);
            points.add(new double[] {sample[0], sample[1], sample[2]});
        }

        return new CrowdPath(points, false, false);
    }

    /** Through a door, or from as far away as one can see from here. */
    private void walkIn()
    {
        FightInput input = this.fight.input;
        CrowdPath road = this.findRoad(0, 16);
        double[] from = {this.brawl.x, this.brawl.y, this.brawl.z};

        if (road != null)
        {
            road.sample(0D, this.sample);
            from = new double[] {this.sample[0], this.sample[1], this.sample[2]};
        }

        if (!input.doors.isEmpty())
        {
            double best = Double.MAX_VALUE;

            for (Door door : input.doors)
            {
                double distance = Math.hypot(door.x() - this.brawl.x, door.z() - this.brawl.z);

                if (distance < best)
                {
                    best = distance;
                    this.entry = door;
                    from = new double[] {door.backX(), door.y(), door.backZ()};
                }
            }
        }

        for (Fighter officer : this.officers)
        {
            /* One after another */
            officer.hiddenUntil = this.tick() + 1 + officer.index * 9;
            this.put(officer, from[0], from[1], from[2], FightSimulation.getYaw(this.brawl.x - from[0], this.brawl.z - from[2]));
        }
    }

    boolean isComingThrough(Door door)
    {
        if (!this.here || !this.cars.isEmpty()) return false;

        for (Fighter officer : this.officers)
        {
            if (officer.phase == COMING && this.tick() > officer.hiddenUntil - 14) return this.isEntry(door);
        }

        return false;
    }

    private boolean isEntry(Door door)
    {
        return this.entry != null && Math.hypot(door.x() - this.entry.x(), door.z() - this.entry.z()) < 0.5D;
    }

    /** What's in the way there is the door itself, so it goes straight through. */
    private void passDoor(Fighter officer)
    {
        double dx = this.entry.frontX() - officer.x;
        double dz = this.entry.frontZ() - officer.z;
        double distance = Math.hypot(dx, dz);
        double step = Math.min(distance, this.fight.input.runSpeed / 20D * 0.8D);

        if (distance > 1.0E-4D)
        {
            officer.x += dx / distance * step;
            officer.z += dz / distance * step;
            officer.yaw = officer.headYaw = (float) FightSimulation.getYaw(dx, dz);
        }

        officer.y = this.entry.y();
        officer.headPitch = 0F;
        officer.velocityX = officer.x - officer.prevX;
        officer.velocityZ = officer.z - officer.prevZ;
        this.fight.wishMode = CrowdMode.RUN;
        this.fight.updateMode(officer);

        if (distance - step < 0.05D) officer.phase = GOING;
    }

    private void put(Fighter officer, double x, double y, double z, double yaw)
    {
        double floor = this.fight.ground.find(x, y, z);

        officer.x = officer.prevX = x;
        officer.y = officer.prevY = Double.isNaN(floor) || Math.abs(floor - y) > 1.6D ? y : floor;
        officer.z = officer.prevZ = z;
        officer.yaw = officer.prevYaw = officer.headYaw = officer.prevHeadYaw = (float) yaw;
    }

    /**
     * The straight way here that goes back the furthest.
     *
     * @param half how wide it has to be on both sides, in blocks
     */
    private CrowdPath findRoad(int half, int far)
    {
        Ground ground = this.fight.ground;
        double best = 0D;
        double[] found = null;
        int first = (int) Math.floorMod(CrowdAgent.mix(this.fight.input.seed * 131L + 9L), 32L);
        double wide = half == 0 ? 0D : 1.3D;

        for (int i = 0; i < 32; i++)
        {
            double angle = (first + i * 11) % 32 * Math.PI / 16D;
            double dirX = Math.cos(angle);
            double dirZ = Math.sin(angle);
            double last = this.brawl.y;
            double way = 0D;

            for (double at = 1D; at <= far; at += 1D)
            {
                double x = this.brawl.x + dirX * at;
                double z = this.brawl.z + dirZ * at;
                double floor = ground.find(x, last, z);

                if (Double.isNaN(floor) || Math.abs(floor - last) > 1.05D) break;
                if (half > 0 && ground.isCovered(x, floor, z)) break;

                if (half > 0)
                {
                    double left = ground.find(x - dirZ * wide, floor, z + dirX * wide);
                    double right = ground.find(x + dirZ * wide, floor, z - dirX * wide);

                    if (Double.isNaN(left) || Double.isNaN(right) || Math.abs(left - floor) > 1.05D || Math.abs(right - floor) > 1.05D) break;
                }

                last = floor;
                way = at;
            }

            if (way > best + 0.5D)
            {
                best = way;
                found = new double[] {dirX, dirZ, last};
            }

            if (way >= far) break;
        }

        if (found == null || best < 3D) return null;

        return new CrowdPath(List.of(new double[] {this.brawl.x + found[0] * best, found[2], this.brawl.z + found[1] * best}, new double[] {this.brawl.x, this.brawl.y, this.brawl.z}), false, false);
    }

    /* The ones they're here for */

    /** Whether it's about the police now, and not about the brawl any more. */
    boolean decide(Fighter fighter)
    {
        if (!this.here || fighter.hiddenUntil != 0) return false;

        if (fighter.law == UNAWARE)
        {
            this.notice(fighter);

            if (fighter.law == UNAWARE) return false;
        }

        if (fighter.down || fighter.bond != Brawl.FREE) return false;

        if (fighter.arrest != 0)
        {
            this.submit(fighter);

            return true;
        }

        if (this.tick() < fighter.until && fighter.mode != CrowdMode.STARTLE) return false;

        switch (fighter.law)
        {
            case OBEYS ->
            {
                fighter.arrest = WAITING;
                fighter.foe = -1;
                fighter.reaction = null;

                if (fighter.fear < Fear.HANDS_UP || fighter.fear > Fear.SIT)
                {
                    double trait = fighter.getTrait(43);

                    fighter.fear = trait < 0.25D ? Fear.HANDS_UP : trait < 0.8D ? Fear.KNEEL : Fear.SIT;
                }

                this.submit(fighter);
            }
            case RUNS ->
            {
                if (fighter.fear == Fear.STARTLED && this.tick() < fighter.fearSince + Fear.STARTLE)
                {
                    this.fight.cower(fighter);

                    return true;
                }

                fighter.fear = Fear.FLEE;
                this.fight.cower(fighter);
                /* Some are faster than others */
                this.fight.limit *= fighter.getTrait(44) < 0.55D ? 0.78D : 1.05D;
                this.fight.wishX *= fighter.getTrait(44) < 0.55D ? 0.78D : 1.05D;
                this.fight.wishZ *= fighter.getTrait(44) < 0.55D ? 0.78D : 1.05D;

                if (Math.hypot(fighter.x - this.brawl.x, fighter.z - this.brawl.z) < 24D)
                {
                    fighter.leaving = false;
                    fighter.escaped = false;
                }
            }
            default ->
            {
                /* As long as there is somebody to fight with */
                Fighter foe = this.brawl.get(1 - fighter.side, fighter.foe);

                if (foe != null && foe.law != OBEYS && foe.law != RUNS) return false;

                Fighter officer = this.getNearest(fighter);

                fighter.foe = -1;
                this.fight.wishMode = CrowdMode.READY;

                if (officer != null) this.fight.face = FightSimulation.getYaw(officer.x - fighter.x, officer.z - fighter.z);
            }
        }

        return true;
    }

    private Fighter getNearest(Fighter fighter)
    {
        Fighter found = null;
        double best = Double.MAX_VALUE;

        for (Fighter officer : this.officers)
        {
            if (officer.hiddenUntil != 0) continue;

            double distance = Math.hypot(officer.x - fighter.x, officer.z - fighter.z);

            if (distance < best)
            {
                best = distance;
                found = officer;
            }
        }

        return found;
    }

    /** They're here! Those who are close see it first. */
    private void notice(Fighter fighter)
    {
        Fighter officer = this.getNearest(fighter);

        if (officer == null) return;

        double distance = Math.hypot(officer.x - fighter.x, officer.z - fighter.z);

        if (distance > 9D - fighter.getTrait(45) * 5D) return;

        double trait = fighter.getTrait(41);

        if (fighter.gaveUp) fighter.law = OBEYS;
        else if (this.fight.input.surrender == Fear.ALL) fighter.law = OBEYS;
        else fighter.law = trait < 0.46D ? OBEYS : trait < 0.76D ? RUNS : RESISTS;

        fighter.fearX = officer.x;
        fighter.fearZ = officer.z;
        fighter.fearSince = this.tick();
        fighter.fearUntil = Integer.MAX_VALUE;

        if (fighter.law == RUNS && fighter.bond == Brawl.FREE && !fighter.down)
        {
            fighter.fear = Fear.STARTLED;
            fighter.reaction = null;
            fighter.foe = -1;
            this.fight.begin(fighter, CrowdMode.STARTLE, 0, Fear.STARTLE);
        }
    }

    private void submit(Fighter fighter)
    {
        Fighter officer = this.brawl.get(2, fighter.officer);

        this.fight.face = Double.NaN;

        switch (fighter.arrest)
        {
            case WAITING, IN_HAND ->
            {
                /* Stays the way it is, so that nobody has to run around it */
                this.fight.wishMode = fighter.arrest == IN_HAND ? CrowdMode.CUFFED : CrowdMode.SURRENDER;
                fighter.take = fighter.arrest == IN_HAND ? -1 : Fear.getTake(fighter);

                if (fighter.arrest == IN_HAND && this.tick() >= fighter.arrestAt + CUFF_LENGTH)
                {
                    fighter.arrest = CUFFED;
                    fighter.officer = -1;
                }
            }
            case LED ->
            {
                if (officer == null || fighter.leaving) return;

                double left = Math.hypot(fighter.targetX - fighter.x, fighter.targetZ - fighter.z);

                if (left < 0.45D || this.tick() > fighter.arrestAt + 500)
                {
                    /* Mind your head */
                    fighter.leaving = true;
                    fighter.escaped = true;
                }
                else if (this.tick() > fighter.arrestAt + 14)
                {
                    this.fight.goTo(fighter.targetX, fighter.targetZ, fighter, 1.7D, CrowdMode.LED);
                }
                else this.fight.wishMode = CrowdMode.CUFFED;
            }
            default -> this.fight.wishMode = CrowdMode.CUFFED;
        }
    }

    /* The officers */

    void step()
    {
        if (!this.here) return;

        for (Fighter officer : this.officers)
        {
            officer.prevX = officer.x;
            officer.prevY = officer.y;
            officer.prevZ = officer.z;
            officer.prevYaw = officer.yaw;
            officer.prevHeadYaw = officer.headYaw;
            officer.prevHeadPitch = officer.headPitch;
            officer.prevFade = officer.fade;

            if (officer.hiddenUntil != 0 && !this.getOut(officer)) continue;

            officer.fade = Math.min(1F, officer.fade + 0.2F);

            if (officer.phase == COMING)
            {
                this.passDoor(officer);

                continue;
            }

            this.fight.wishX = this.fight.wishZ = 0D;
            this.fight.limit = this.fight.input.walkSpeed / 20D;
            this.fight.face = Double.NaN;
            this.fight.wishMode = CrowdMode.GUARD;

            if (officer.bond != Brawl.FREE) this.brawl.decide(officer);
            else if (this.tick() < officer.until) this.fight.wishMode = officer.mode;
            else this.patrol(officer);

            this.fight.keepDistance(officer);
            this.fight.move(officer);
            this.fight.updateMode(officer);
            this.fight.look(officer);
        }
    }

    private boolean getOut(Fighter officer)
    {
        if (this.cars.isEmpty())
        {
            if (this.tick() < officer.hiddenUntil) return false;
        }
        else
        {
            TrafficCar car = this.cars.get(officer.index % this.cars.size());
            int seat = officer.index / this.cars.size();

            if (this.tick() < car.hiddenUntil || car.speed > 0.02D || car.detour != null && car.distance < car.detour.getLength() - 0.2D) return false;
            if (car.waiting == 0) car.waiting = this.tick();
            if (this.tick() < car.waiting + 4 + seat * 7) return false;

            double yaw = Math.toRadians(car.yaw);
            double side = (seat % 2 == 0 ? -1D : 1D) * (WIDTH / 2D + 0.4D);
            double along = seat < 2 ? 0.3D : -0.8D;

            this.put(officer, car.x + Math.cos(yaw) * side - Math.sin(yaw) * along, car.y, car.z + Math.sin(yaw) * side + Math.cos(yaw) * along, car.yaw);
        }

        officer.hiddenUntil = 0;
        officer.phase = this.cars.isEmpty() && this.entry != null ? COMING : GOING;
        officer.born = officer.modeStart = this.tick();
        officer.mode = CrowdMode.READY;

        return true;
    }

    private Fighter getTarget(Fighter officer)
    {
        return this.brawl.get(officer.refoe, officer.foe);
    }

    private void patrol(Fighter officer)
    {
        if (officer.weapon == Weapon.PISTOL)
        {
            this.cover(officer);

            return;
        }

        Fighter target = this.getTarget(officer);

        if (officer.phase == CUFFING)
        {
            if (target == null || target.arrest != IN_HAND)
            {
                officer.phase = GOING;
                officer.foe = -1;
                target = null;
            }
            else
            {
                /* Behind the one who is on his knees */
                double yaw = Math.toRadians(target.yaw);

                this.brawl.stick(officer, target.x + Math.sin(yaw) * 0.72D, target.z - Math.cos(yaw) * 0.72D);
                this.fight.face = target.yaw;
                this.fight.wishMode = CrowdMode.CUFF;

                return;
            }
        }

        if (officer.phase == ESCORTING)
        {
            if (target == null || target.arrest != LED || target.hiddenUntil != 0)
            {
                officer.phase = GOING;
                officer.foe = -1;
                target = null;
            }
            else
            {
                double yaw = Math.toRadians(target.yaw);
                double speed = Math.hypot(target.velocityX, target.velocityZ);

                this.brawl.stick(officer, target.x + Math.sin(yaw) * 0.66D, target.z - Math.cos(yaw) * 0.66D);
                this.fight.face = target.yaw;
                this.fight.limit = Math.max(0.05D, speed);
                this.fight.wishMode = speed > 0.02D ? CrowdMode.ESCORT : CrowdMode.GUARD;

                return;
            }
        }

        if (target == null || !this.isWanted(target) || target.officer != officer.index)
        {
            target = this.pick(officer);

            if (target == null)
            {
                officer.foe = -1;

                if (!this.lead(officer)) this.guard(officer);

                return;
            }

            officer.foe = target.index;
            officer.refoe = target.side;
            target.officer = officer.index;
        }

        double dx = target.x - officer.x;
        double dz = target.z - officer.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        this.fight.face = FightSimulation.getYaw(dx, dz);

        if (target.arrest == WAITING)
        {
            double yaw = Math.toRadians(target.yaw);
            double backX = target.x + Math.sin(yaw) * 0.72D;
            double backZ = target.z - Math.cos(yaw) * 0.72D;

            if (Math.hypot(backX - officer.x, backZ - officer.z) < 0.35D || distance < 0.8D && officer.stuck > 8)
            {
                target.arrest = IN_HAND;
                target.arrestAt = this.tick();
                officer.phase = CUFFING;
                this.fight.wishMode = CrowdMode.CUFF;

                return;
            }

            boolean front = -dx * -Math.sin(yaw) + -dz * Math.cos(yaw) > 0D && distance < 2.5D;

            if (front)
            {
                double side = -dx * Math.cos(yaw) + -dz * Math.sin(yaw) < 0D ? -1D : 1D;

                backX = target.x + Math.cos(yaw) * side * 1.2D;
                backZ = target.z + Math.sin(yaw) * side * 1.2D;
            }

            this.fight.goTo(backX, backZ, officer, distance > 3D ? this.fight.input.runSpeed : 2.4D, distance > 3D ? CrowdMode.RUN : CrowdMode.WALK);

            return;
        }

        if (distance > 1.15D)
        {
            this.fight.goTo(target.x + target.velocityX * 4D, target.z + target.velocityZ * 4D, officer, this.fight.input.runSpeed * 1.12D, CrowdMode.RUN);

            return;
        }

        /* Has had it already */
        if (target.down || target.law == OBEYS && target.arrest == 0)
        {
            this.fight.wishMode = CrowdMode.READY;

            return;
        }

        /* Got him: to the ground, or by the arms */
        target.law = target.law == UNAWARE && this.fight.input.surrender == Fear.ALL ? OBEYS : target.law == UNAWARE ? RESISTS : target.law;
        target.leaving = target.escaped = false;
        this.brawl.letGo(target);
        target.reaction = null;

        if (Math.abs(target.y - officer.y) < 0.3D && officer.random() < 0.6D) this.brawl.hurl(officer, target);
        else this.brawl.hold(officer, target, 40 + (int) officer.random(0D, 20D));

        target.law = OBEYS;
        target.fear = target.getTrait(43) < 0.8D ? Fear.KNEEL : Fear.SIT;
    }

    /** Whether there is still something to do about him. */
    private boolean isWanted(Fighter fighter)
    {
        return fighter.hiddenUntil == 0 && !fighter.leaving && fighter.arrest <= WAITING && !(fighter.down && fighter.falls >= this.fight.getLastFall(fighter)) && (fighter.law != RUNS || Math.hypot(fighter.x - this.brawl.x, fighter.z - this.brawl.z) < 20D);
    }

    private Fighter pick(Fighter officer)
    {
        Fighter found = null;
        double best = Double.MAX_VALUE;

        for (List<Fighter> side : this.fight.sides)
        {
            for (Fighter fighter : side)
            {
                if (!this.isWanted(fighter) || this.isTaken(fighter, officer)) continue;

                double distance = Math.hypot(fighter.x - officer.x, fighter.z - officer.z);

                /* Those who wait can wait */
                if (fighter.arrest == WAITING) distance += 5D;
                if (distance < best)
                {
                    best = distance;
                    found = fighter;
                }
            }
        }

        return found;
    }

    private boolean isTaken(Fighter fighter, Fighter officer)
    {
        if (fighter.officer < 0 || fighter.officer == officer.index) return false;

        Fighter other = this.brawl.get(2, fighter.officer);

        return other != null && other.foe == fighter.index && other.refoe == fighter.side;
    }

    /** Nobody left to catch: off to the car with one of them. */
    private boolean lead(Fighter officer)
    {
        if (this.cars.isEmpty() || this.isGoingOn()) return false;

        int gone = 0;
        Fighter found = null;
        double best = Double.MAX_VALUE;

        for (List<Fighter> side : this.fight.sides)
        {
            for (Fighter fighter : side)
            {
                if (fighter.arrest == LED) gone += 1;
                if (fighter.arrest != CUFFED || fighter.hiddenUntil != 0 || this.tick() < fighter.arrestAt + CUFF_LENGTH + 30) continue;

                double distance = Math.hypot(fighter.x - officer.x, fighter.z - officer.z);

                if (distance < best)
                {
                    best = distance;
                    found = fighter;
                }
            }
        }

        /* Two in every car */
        if (found == null || gone >= this.cars.size() * 2) return false;

        double dx = found.x - officer.x;
        double dz = found.z - officer.z;

        if (best > 1D)
        {
            this.fight.face = FightSimulation.getYaw(dx, dz);
            this.fight.goTo(found.x, found.z, officer, 2.2D, CrowdMode.WALK);

            return true;
        }

        TrafficCar car = this.cars.get(gone % this.cars.size());
        double yaw = Math.toRadians(car.yaw);
        double side = gone / this.cars.size() % 2 == 0 ? 1D : -1D;

        found.arrest = LED;
        found.arrestAt = this.tick();
        found.officer = officer.index;
        found.targetX = car.x + Math.cos(yaw) * side * (WIDTH / 2D + 0.4D) + Math.sin(yaw) * 0.6D;
        found.targetZ = car.z + Math.sin(yaw) * side * (WIDTH / 2D + 0.4D) - Math.cos(yaw) * 0.6D;
        officer.foe = found.index;
        officer.refoe = found.side;
        officer.phase = ESCORTING;

        return true;
    }

    private boolean isGoingOn()
    {
        for (List<Fighter> side : this.fight.sides)
        {
            for (Fighter fighter : side) if (this.isWanted(fighter)) return true;
        }

        return false;
    }

    private Fighter getNearestSuspect(Fighter officer, boolean wanted)
    {
        Fighter found = null;
        double best = Double.MAX_VALUE;

        for (List<Fighter> side : this.fight.sides)
        {
            for (Fighter fighter : side)
            {
                if (fighter.hiddenUntil != 0 || fighter.arrest == LED || wanted && !this.isWanted(fighter)) continue;

                double distance = Math.hypot(fighter.x - officer.x, fighter.z - officer.z);

                if (distance < best)
                {
                    best = distance;
                    found = fighter;
                }
            }
        }

        return found;
    }

    /** Keeps an eye on those who are on their knees. */
    private void guard(Fighter officer)
    {
        List<Fighter> suspects = new ArrayList<>();

        for (List<Fighter> side : this.fight.sides)
        {
            for (Fighter fighter : side) if (fighter.hiddenUntil == 0 && fighter.arrest != LED) suspects.add(fighter);
        }

        /* One for each of them, as far as there are enough */
        Fighter suspect = suspects.isEmpty() ? null : suspects.get(officer.index % suspects.size());

        officer.phase = GUARDING;

        if (suspect == null) return;

        double dx = suspect.x - officer.x;
        double dz = suspect.z - officer.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        this.fight.face = FightSimulation.getYaw(dx, dz);

        if (distance > 3D) this.fight.goTo(suspect.x - dx / distance * 1.8D, suspect.z - dz / distance * 1.8D, officer, 2D, CrowdMode.WALK);
        else if (distance < 1.3D)
        {
            this.fight.wishX = -dx / distance * 0.04D;
            this.fight.wishZ = -dz / distance * 0.04D;
        }
    }

    /** With the gun, over the hood of the car. */
    private void cover(Fighter officer)
    {
        Fighter suspect = this.getNearestSuspect(officer, true);
        boolean over = suspect == null;

        if (over) suspect = this.getNearestSuspect(officer, false);

        double toX = officer.x;
        double toZ = officer.z;

        if (!this.cars.isEmpty())
        {
            TrafficCar car = this.cars.get(officer.index % this.cars.size());
            double yaw = Math.toRadians(car.yaw);
            double side = (this.brawl.x - car.x) * Math.cos(yaw) + (this.brawl.z - car.z) * Math.sin(yaw) > 0D ? -1D : 1D;

            toX = car.x + Math.cos(yaw) * side * (WIDTH / 2D + 0.5D) - Math.sin(yaw) * 0.9D;
            toZ = car.z + Math.sin(yaw) * side * (WIDTH / 2D + 0.5D) + Math.cos(yaw) * 0.9D;
        }
        else if (Math.hypot(this.brawl.x - officer.x, this.brawl.z - officer.z) > this.brawl.getRadius() + 2.5D)
        {
            toX = this.brawl.x;
            toZ = this.brawl.z;
        }

        double left = Math.hypot(toX - officer.x, toZ - officer.z);

        if (suspect != null) this.fight.face = FightSimulation.getYaw(suspect.x - officer.x, suspect.z - officer.z);

        if (left > (officer.mode.moving ? 0.2D : 0.7D) && officer.stuck < 20) this.fight.goTo(toX, toZ, officer, this.fight.input.runSpeed * 0.8D, CrowdMode.STEP);
        else this.fight.wishMode = over ? CrowdMode.READY : CrowdMode.AIM;
    }
}
