package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A few people with their bare hands: they argue until somebody has had enough, pair off, and then
 * punch, kick, shove, grab each other by the collar, throw each other, and hold somebody so that a
 * friend can hit him.
 *
 * <p>Whatever two of them do together is agreed on when it starts, and is as long for one as for the
 * other. The ticks at which something lands are those of tools/brawl.py.</p>
 */
final class Brawl
{
    /* What two of them do together */
    static final int FREE = 0;
    static final int GRABBING = 1;
    static final int THROWING = 2;
    static final int HOLDING = 3;

    private static final int GRAB_LENGTH = 44;
    private static final int THROW_LENGTH = 28;
    private static final int SHOVE_CONTACT = 6;
    private static final int STUMBLE_LENGTH = 24;

    /** How far apart they want to be from the next pair */
    private static final double ROOM = 3.4D;

    private final FightSimulation fight;

    /** The tick the first blow falls, or 0 as long as it isn't known */
    int from;
    private boolean was;
    /* Where it all happens */
    double x, y, z;
    private double radius;

    private final List<Fighter> free = new ArrayList<>();
    private final List<double[]> pairs = new ArrayList<>();

    Brawl(FightSimulation fight)
    {
        this.fight = fight;
    }

    record State(int from, boolean was)
    {}

    State save()
    {
        return new State(this.from, this.was);
    }

    void restore(State state)
    {
        this.from = state.from();
        this.was = state.was();
    }

    void start()
    {
        this.from = 0;
        this.was = false;
    }

    private int tick()
    {
        return this.fight.tick;
    }

    /** @param side 2 for the police */
    Fighter get(int side, int index)
    {
        if (side < 0 || side > 2 || index < 0) return null;

        List<Fighter> fighters = side == 2 ? this.fight.raid.officers : this.fight.sides.get(side);

        return index < fighters.size() ? fighters.get(index) : null;
    }

    Fighter getMate(Fighter fighter)
    {
        return fighter.bond == FREE ? null : this.get(fighter.mateSide, fighter.mate);
    }

    boolean isOn()
    {
        return this.from != 0 && this.tick() >= this.from;
    }

    /** Someone who can fight, or at least go on with it in a moment. */
    private boolean isAble(Fighter fighter)
    {
        return fighter.hiddenUntil == 0 && !fighter.down && !fighter.leaving && !fighter.gaveUp && fighter.arrest == 0 && fighter.law != Raid.OBEYS && fighter.law != Raid.RUNS && fighter.fade >= 0.5F && fighter.fear < Fear.STARTLED;
    }

    /** Nothing going on that a blow would get in the way of. */
    private boolean isIdle(Fighter fighter)
    {
        return this.tick() >= fighter.until && fighter.reaction == null && fighter.bond == FREE && !fighter.down;
    }

    /* Every tick */

    /** Who fights whom, and how far it has come. */
    void prepare()
    {
        FightInput input = this.fight.input;

        this.x = (input.sides[0].x + input.sides[1].x) / 2D;
        this.y = (input.sides[0].y + input.sides[1].y) / 2D;
        this.z = (input.sides[0].z + input.sides[1].z) / 2D;

        if (!input.fighting)
        {
            this.from = 0;
        }
        else if (!this.was)
        {
            /* When it's on from the beginning they need some time to get there, otherwise it's now */
            boolean first = this.tick() <= 1 - input.warmup;

            this.from = this.tick() + (first && input.warmup == 0 ? 70 + (int) (Math.abs(CrowdAgent.mix(input.seed * 31L + 5L)) % 50L) : 1);
        }

        this.was = input.fighting;
        this.radius = 0D;

        int size = 0;

        for (List<Fighter> side : List.of(this.fight.sides.get(0), this.fight.sides.get(1), this.fight.raid.officers))
        {
            for (Fighter fighter : side)
            {
                if (fighter.hiddenUntil == 0 && fighter.side < 2) size += 1;

                Fighter mate = this.getMate(fighter);

                /* Whatever one of them is up to, it takes two */
                if (fighter.bond != FREE && (mate == null || mate.bond != fighter.bond || mate.hiddenUntil != 0 || this.tick() >= fighter.bondUntil)) this.release(fighter);
            }
        }

        this.radius = 1.6D + Math.sqrt(size) * (input.spread ? 1.15D : 0.6D);

        if (this.isOn()) this.pairUp();
    }

    /** How much room it takes, for those who watch. */
    double getRadius()
    {
        return this.radius;
    }

    private void release(Fighter fighter)
    {
        fighter.bond = FREE;
        fighter.mate = fighter.mateSide = -1;
        fighter.leads = false;
    }

    void letGo(Fighter fighter)
    {
        Fighter mate = this.getMate(fighter);

        if (mate != null) this.release(mate);

        this.release(fighter);
    }

    /** Everyone gets somebody, those who are left over help, and the rest waits for its turn. */
    private void pairUp()
    {
        List<List<Fighter>> sides = this.fight.sides;

        this.pairs.clear();

        for (int i = 0; i < 2; i++)
        {
            for (Fighter fighter : sides.get(i))
            {
                Fighter foe = this.get(1 - i, fighter.foe);

                if (fighter.foe < 0) continue;

                /* Who is on the ground is left alone, for as long as it doesn't take too long to get up */
                if (foe == null || !this.isAble(foe) && !(foe.down && foe.hiddenUntil == 0 && this.tick() < foe.downAt + 26) || !this.isAble(fighter) || !fighter.helper && foe.foe != fighter.index)
                {
                    fighter.foe = -1;
                    fighter.helper = false;
                }
            }
        }

        this.free.clear();

        for (Fighter fighter : sides.get(0)) if (fighter.foe < 0 && this.isAble(fighter)) this.free.add(fighter);

        for (Fighter fighter : this.free)
        {
            Fighter found = null;
            double best = Double.MAX_VALUE;

            for (Fighter other : sides.get(1))
            {
                if (!this.isAble(other) || other.foe >= 0 && !other.helper) continue;

                double distance = Math.hypot(other.x - fighter.x, other.z - fighter.z);

                if (distance < best)
                {
                    best = distance;
                    found = other;
                }
            }

            if (found == null) break;

            fighter.foe = found.index;
            found.foe = fighter.index;
            fighter.helper = found.helper = false;
        }

        /* Two against one, but not three */
        for (int i = 0; i < 2; i++)
        {
            for (Fighter fighter : sides.get(i))
            {
                fighter.idle = fighter.foe < 0 ? fighter.idle + 1 : 0;

                if (fighter.foe >= 0 || !this.isAble(fighter) || fighter.idle < 20 + fighter.getTrait(20) * 90D) continue;

                Fighter found = null;
                double best = Double.MAX_VALUE;

                for (Fighter other : sides.get(1 - i))
                {
                    if (!this.isAble(other) || other.foe < 0 || other.helper || this.isHelped(other)) continue;

                    double distance = Math.hypot(other.x - fighter.x, other.z - fighter.z);

                    if (distance < best)
                    {
                        best = distance;
                        found = other;
                    }
                }

                if (found != null)
                {
                    fighter.foe = found.index;
                    fighter.helper = true;
                    fighter.nextAttack = this.tick() + 30 + (int) fighter.random(0D, 40D);
                }
            }
        }

        for (Fighter fighter : sides.get(0))
        {
            Fighter foe = this.get(1, fighter.foe);

            if (foe == null || fighter.helper) continue;

            this.pairs.add(new double[] {(fighter.x + foe.x) / 2D, (fighter.z + foe.z) / 2D, fighter.index, foe.index});
        }
    }

    /** Whether somebody already helps against this one. */
    private boolean isHelped(Fighter fighter)
    {
        for (Fighter other : this.fight.sides.get(1 - fighter.side))
        {
            if (other.helper && other.foe == fighter.index) return true;
        }

        return false;
    }

    /* One of them */

    void decide(Fighter fighter)
    {
        FightInput input = this.fight.input;

        if (fighter.bond != FREE)
        {
            this.goOn(fighter);

            return;
        }

        if (this.tick() < fighter.until)
        {
            this.fight.act(fighter);

            return;
        }

        if (input.sides[fighter.side].retreat)
        {
            this.fight.retreat(fighter);

            return;
        }

        if (fighter.gaveUp || this.givesUp(fighter))
        {
            this.yield(fighter);

            return;
        }

        if (!this.isOn())
        {
            this.argue(fighter);

            return;
        }

        Star star = input.against == fighter.side + 1 ? this.fight.getStar(fighter) : null;

        if (star != null && (fighter.hunts || this.fight.standing[1 - fighter.side] == 0))
        {
            this.fight.goAfter(fighter, star);

            return;
        }

        if (this.fight.standing[1 - fighter.side] == 0)
        {
            this.fight.celebrate(fighter);

            return;
        }

        if (input.things && this.toss(fighter)) return;

        Fighter foe = this.get(1 - fighter.side, fighter.foe);

        if (foe == null) this.watch(fighter);
        else if (foe.down) this.taunt(fighter, foe);
        else if (fighter.helper) this.help(fighter, foe);
        else this.box(fighter, foe);
    }

    /** The last ones of those who are about to lose don't always wait for it. */
    private boolean givesUp(Fighter fighter)
    {
        FightInput input = this.fight.input;
        int count = this.fight.sides.get(fighter.side).size();

        if (input.outcome == FightInput.ENDLESS || input.outcome == FightInput.FIRST_WINS + fighter.side || count < 3 || !this.isOn()) return false;
        if (this.fight.standing[fighter.side] > Math.ceil(count * 0.34D) || this.fight.standing[1 - fighter.side] <= this.fight.standing[fighter.side]) return false;
        if (input.surrender != Fear.ALL && fighter.getTrait(21) > 0.65D) return false;

        fighter.gaveUp = true;
        fighter.fearSince = this.tick();
        fighter.fear = input.surrender == Fear.ALL || fighter.getTrait(22) < 0.6D ? fighter.getTrait(23) < 0.5D ? Fear.HANDS_UP : Fear.KNEEL : Fear.FLEE;
        fighter.fearUntil = Integer.MAX_VALUE;
        fighter.fearX = this.x;
        fighter.fearZ = this.z;

        return true;
    }

    private void yield(Fighter fighter)
    {
        this.fight.cower(fighter);
    }

    /* Before it starts */

    /** Face to face, the loudest ones in front. */
    private void argue(Fighter fighter)
    {
        FightInput input = this.fight.input;
        double dirX = this.fight.getDirX(fighter.side);
        double dirZ = this.fight.getDirZ(fighter.side);
        int row = fighter.index == 0 ? 0 : 1 + (fighter.index - 1) / 4;
        double across = fighter.index == 0 ? 0D : ((fighter.index - 1) % 4 - 1.5D) * 1.35D + (fighter.getTrait(24) - 0.5D) * 0.5D;
        double back = (fighter.index == 0 ? 0.62D : 0.75D + row * 0.95D + Math.abs(across) * -0.12D) + (fighter.getTrait(25) - 0.5D) * 0.35D * Math.min(1, fighter.index);
        double toX = this.x - dirX * back - dirZ * across;
        double toZ = this.z - dirZ * back + dirX * across;
        /* A friend who tries to hold the loud one back */
        Fighter loud = this.get(fighter.side, 0);
        int time = Math.floorMod(this.tick() + (int) input.seed * 37, 260) - fighter.side * 130;

        if (fighter.index == 1 && this.fight.sides.get(fighter.side).size() > 2 && time > 40 && time < 80 && this.isAble(loud) && loud.bond == FREE)
        {
            double yaw = Math.toRadians(loud.yaw);

            toX = loud.x + Math.sin(yaw) * 0.6D;
            toZ = loud.z - Math.cos(yaw) * 0.6D;

            if (Math.hypot(toX - fighter.x, toZ - fighter.z) < 0.35D && this.isIdle(loud))
            {
                this.hold(fighter, loud, 46);

                return;
            }
        }

        double distance = Math.hypot(toX - fighter.x, toZ - fighter.z);

        fighter.phase = 0;
        this.fight.face = FightSimulation.getYaw(this.x + dirX * 0.8D - fighter.x, this.z + dirZ * 0.8D - fighter.z);

        if (distance > (fighter.mode.moving ? 0.2D : 0.7D))
        {
            boolean far = distance > 6D;

            this.fight.goTo(toX, toZ, fighter, far ? input.runSpeed * 0.8D : input.walkSpeed * 0.8D, far ? CrowdMode.CHARGE : CrowdMode.WALK);

            return;
        }

        Fighter other = this.get(1 - fighter.side, 0);

        if (fighter.index == 0 && other != null && this.isAble(other) && this.isIdle(other) && this.tick() >= fighter.nextAttack)
        {
            double gap = Math.hypot(other.x - fighter.x, other.z - fighter.z);

            if (gap < 1.7D)
            {
                /* Not a blow yet */
                fighter.nextAttack = this.tick() + 60 + (int) fighter.random(0D, 60D);
                other.nextAttack = Math.max(other.nextAttack, this.tick() + 30 + (int) fighter.random(0D, 20D));
                this.shove(fighter, other, gap, 0.75D, false);

                return;
            }
        }

        /* Not all of them at once */
        boolean loudNow = fighter.index == 0 || CrowdAgent.mix(fighter.index * 131L + fighter.side * 7L + (this.tick() + fighter.index * 17) / 70 * 977L) % 5L < 2L;

        this.fight.wishMode = loudNow ? CrowdMode.ARGUE : CrowdMode.READY;
    }

    /* While it's going on */

    /** Whatever is there goes through the air: bottles, mugs, and now and then a stool. */
    private boolean toss(Fighter fighter)
    {
        if (fighter.tossAt == 0) fighter.tossAt = this.from + 12 + (int) (fighter.getTrait(80) * 110D);
        if (this.tick() < fighter.tossAt || !this.isIdle(fighter)) return false;

        Fighter foe = null;
        double best = Double.MAX_VALUE;

        for (Fighter other : this.fight.sides.get(1 - fighter.side))
        {
            if (!this.isAble(other) || !this.isIdle(other) || other.fade < 1F) continue;

            double distance = Math.hypot(other.x - fighter.x, other.z - fighter.z);

            if (distance < 0.8D || distance > 7.5D || Math.abs(other.y - fighter.y) > 1.5D) continue;

            /* Rather somebody who isn't right in front of it */
            double score = Math.abs(distance - 3.6D) + other.getTrait(81) * 2D;

            if (score < best)
            {
                best = score;
                foe = other;
            }
        }

        if (foe == null)
        {
            fighter.tossAt = this.tick() + 8;

            return false;
        }

        double what = fighter.random();

        fighter.tossed = what < 0.42D ? 1 : what < 0.76D ? 2 : 3;
        fighter.tossAt = this.tick() + 50 + (int) fighter.random(0D, 170D);
        fighter.opponent = foe.index;
        this.fight.face = FightSimulation.getYaw(foe.x - fighter.x, foe.z - fighter.z);
        this.fight.begin(fighter, CrowdMode.TOSS, 0, 18);
        this.fight.wishMode = CrowdMode.TOSS;

        return true;
    }

    /** It leaves the hand, and somebody gets it. */
    void letFly(Fighter fighter)
    {
        Fighter foe = this.get(1 - fighter.side, fighter.opponent);

        if (foe == null) return;

        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.1D, Math.hypot(dx, dz));
        int flight = Math.max(2, (int) Math.round(distance / 0.62D));
        double random = fighter.random();
        boolean able = this.isAble(foe) && this.isIdle(foe) && foe.until <= this.tick() + flight;
        boolean hits = able && random < 0.72D;

        this.fight.send(fighter, foe, flight, hits, 0.9D);
        fighter.shotFromY = fighter.y + 1.5D;

        if (hits)
        {
            fighter.shotY = foe.y + 1.45D;
            this.fight.answer(fighter, foe, fighter.random() < (fighter.tossed == 3 ? 0.55D : 0.2D) * this.fight.getLuck(foe.side) ? CrowdMode.FALL : CrowdMode.HURT, this.tick() + flight, dx / distance, dz / distance);
        }
        else if (able && random < 0.9D)
        {
            /* Ducks just in time */
            this.fight.answer(fighter, foe, CrowdMode.DODGE, this.tick() + flight, dx / distance, dz / distance);
        }
    }

    private void box(Fighter fighter, Fighter foe)
    {
        FightInput input = this.fight.input;
        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));
        double reach = 1.05D;

        this.fight.face = FightSimulation.getYaw(dx, dz);

        if (distance > reach + (fighter.mode.moving ? 0.12D : 0.45D))
        {
            boolean far = distance > 2.6D;

            /* The first ones are at it already, the others need a moment */
            if (this.tick() < this.from + fighter.index * 6)
            {
                this.fight.wishMode = CrowdMode.READY;

                return;
            }

            this.fight.goTo(foe.x - dx / distance * reach * 0.92D, foe.z - dz / distance * reach * 0.92D, fighter, far ? input.runSpeed : input.walkSpeed, far ? CrowdMode.CHARGE : CrowdMode.STEP);

            return;
        }

        if (distance < 0.72D)
        {
            this.fight.wishX = -dx / distance * 0.05D;
            this.fight.wishZ = -dz / distance * 0.05D;
        }

        if (this.tick() >= fighter.nextAttack && this.isIdle(foe) && this.isIdle(fighter) && Math.abs(foe.y - fighter.y) < 0.8D)
        {
            this.attack(fighter, foe, distance);

            return;
        }

        this.drift(fighter, foe, dx / distance, dz / distance);
    }

    /** Around each other, and away from everyone else, or all on one heap. */
    private void drift(Fighter fighter, Fighter foe, double dirX, double dirZ)
    {
        double way = (CrowdAgent.mix(fighter.index * 31L + this.tick() / 40) & 1L) == 0L ? 1D : -1D;
        double much = Math.floorMod(this.tick() + fighter.index * 7, 40) < 20 ? 0.03D : 0D;
        double middleX = (fighter.x + foe.x) / 2D;
        double middleZ = (fighter.z + foe.z) / 2D;
        double pushX = 0D;
        double pushZ = 0D;

        if (this.fight.input.spread)
        {
            for (double[] pair : this.pairs)
            {
                double dx = middleX - pair[0];
                double dz = middleZ - pair[1];
                double distance = Math.hypot(dx, dz);

                if (distance < 0.05D || distance > ROOM) continue;

                pushX += dx / distance * (1D - distance / ROOM) * 0.09D;
                pushZ += dz / distance * (1D - distance / ROOM) * 0.09D;
            }
        }

        double homeX = this.x - middleX;
        double homeZ = this.z - middleZ;
        double home = Math.hypot(homeX, homeZ);

        if (home > this.radius)
        {
            pushX += homeX / home * 0.03D;
            pushZ += homeZ / home * 0.03D;
        }

        this.fight.wishX += -dirZ * way * much + pushX;
        this.fight.wishZ += dirX * way * much + pushZ;
        this.fight.limit = 0.07D;

        if (Math.hypot(this.fight.wishX, this.fight.wishZ) > 0.028D) this.fight.wishMode = CrowdMode.STEP;
    }

    private void attack(Fighter fighter, Fighter foe, double distance)
    {
        double random = fighter.random();
        double pace = this.fight.getPace();
        boolean flat = Math.abs(foe.y - fighter.y) < 0.3D;

        if (random < 0.12D) this.shove(fighter, foe, distance, this.fight.input.spread && fighter.random() < 0.4D ? 3.1D : 1.9D, true);
        else if (random < 0.23D && flat && distance < 1.35D) this.grab(fighter, foe);
        else if (random < 0.31D && flat && distance < 1.35D) this.hurl(fighter, foe);
        else this.hit(fighter, foe, distance);

        /* Then it's somebody else's turn, or the same one's again */
        fighter.nextAttack = fighter.until + 1 + (fighter.random() < 0.42D ? 0 : (int) (fighter.random(6D, 34D) * (1.7D - pace * 1.3D)));
    }

    /** With a fist, a foot or a knee; what it does to the other one goes with it. */
    private void hit(Fighter fighter, Fighter foe, double distance)
    {
        double random = fighter.random();
        int take = random < 0.26D ? 0 : random < 0.52D ? 1 : random < 0.66D ? 2 : random < 0.79D ? 3 : random < 0.92D ? 4 : 5;
        double dx = (foe.x - fighter.x) / distance;
        double dz = (foe.z - fighter.z) / distance;
        int contact = this.tick() + 5;
        double lunge = Math.max(-0.1D, Math.min(0.5D, distance - (take == 2 ? 1.1D : take == 5 ? 0.75D : 0.95D)));

        this.fight.begin(fighter, CrowdMode.ATTACK, take, 12);
        fighter.opponent = foe.index;
        this.fight.push(fighter, dx * lunge, dz * lunge, this.tick() + 1, 4);

        double strong = take == 0 ? 0.35D : take == 1 || take == 3 ? 1.2D : 0.9D;
        double fatal = (0.05D + 0.2D * this.fight.getPace()) * strong * this.fight.getLuck(foe.side);
        CrowdMode reaction;

        if (fighter.random() < fatal) reaction = CrowdMode.FALL;
        else
        {
            random = fighter.random();
            reaction = random < 0.2D ? CrowdMode.BLOCK : random < 0.4D ? CrowdMode.DODGE : CrowdMode.HURT;
        }

        this.fight.answer(fighter, foe, reaction, contact, dx, dz);

        /* A hook turns the head, a kick folds them up */
        if (reaction == CrowdMode.HURT) foe.reactTake = take == 1 ? 2 : take == 2 || take == 4 || take == 5 ? 1 : 0;
        else if (reaction == CrowdMode.FALL) foe.reactTake = take == 1 ? 2 : take == 4 || take == 5 ? 1 : 0;

        if (take == 2 && reaction == CrowdMode.HURT) this.fight.push(foe, dx * 0.85D, dz * 0.85D, contact, 7);
        if (reaction == CrowdMode.HURT) foe.nextAttack = Math.max(foe.nextAttack, foe.until + (fighter.random() < 0.5D ? 14 : 2));
        else if (reaction != CrowdMode.FALL && fighter.random() < 0.65D) foe.nextAttack = foe.until + 1;
    }

    /** @param far how many blocks it sends them back */
    private void shove(Fighter fighter, Fighter foe, double distance, double far, boolean serious)
    {
        double dx = (foe.x - fighter.x) / distance;
        double dz = (foe.z - fighter.z) / distance;
        int contact = this.tick() + SHOVE_CONTACT;

        this.fight.begin(fighter, CrowdMode.SHOVE, 0, 16);
        fighter.opponent = foe.index;
        this.fight.push(fighter, dx * Math.max(0D, Math.min(0.6D, distance - 0.85D)), dz * Math.max(0D, Math.min(0.6D, distance - 0.85D)), this.tick() + 1, 5);

        boolean falls = serious && fighter.random() < 0.3D * this.fight.getLuck(foe.side);

        this.fight.answer(fighter, foe, falls ? CrowdMode.FALL : CrowdMode.STUMBLE, contact, dx, dz);
        foe.reactTake = falls ? 0 : far > 1.5D && fighter.random() < 0.45D ? 1 : 0;
        foe.reactAt = contact - 1;
        foe.until = foe.reactAt + (falls ? 24 : STUMBLE_LENGTH);
        foe.hitKind = Fighter.HIT_BLOCKED;
        this.fight.push(foe, dx * far, dz * far, contact, (int) Math.round(7D + far * 3D));

        /* And right back at them */
        if (serious) foe.nextAttack = foe.until + 1;
    }

    private void bind(Fighter leader, Fighter other, int bond, int length)
    {
        this.letGo(leader);
        this.letGo(other);

        leader.bond = other.bond = bond;
        leader.bondFrom = other.bondFrom = this.tick();
        leader.bondUntil = other.bondUntil = this.tick() + length;
        leader.mateSide = other.side;
        leader.mate = other.index;
        other.mateSide = leader.side;
        other.mate = leader.index;
        leader.leads = true;
        leader.reaction = other.reaction = null;
        leader.pushUntil = other.pushUntil = 0;
    }

    /** By the collar, and then three in the face. */
    private void grab(Fighter fighter, Fighter foe)
    {
        this.bind(fighter, foe, GRABBING, GRAB_LENGTH);
        this.fight.begin(fighter, CrowdMode.GRAB, 0, GRAB_LENGTH);
        this.fight.begin(foe, CrowdMode.GRABBED, 0, GRAB_LENGTH);
        fighter.opponent = foe.index;
        foe.opponent = fighter.index;
    }

    /** Over the hip, onto the back. */
    void hurl(Fighter fighter, Fighter foe)
    {
        this.bind(fighter, foe, THROWING, THROW_LENGTH);
        this.fight.begin(fighter, CrowdMode.THROW, 0, THROW_LENGTH);
        this.fight.begin(foe, CrowdMode.THROWN, 0, THROW_LENGTH);
        fighter.opponent = foe.index;
        foe.opponent = fighter.index;
    }

    void hold(Fighter fighter, Fighter other, int length)
    {
        this.bind(fighter, other, HOLDING, length);
        this.fight.begin(fighter, CrowdMode.HOLD, 0, 0);
        this.fight.begin(other, CrowdMode.HELD, 0, 0);
    }

    /** In the middle of something with somebody else. */
    private void goOn(Fighter fighter)
    {
        Fighter mate = this.getMate(fighter);
        int at = this.tick() - fighter.bondFrom;

        if (mate == null)
        {
            this.release(fighter);

            return;
        }

        this.fight.wishMode = fighter.mode;

        double dx = mate.x - fighter.x;
        double dz = mate.z - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        switch (fighter.bond)
        {
            case GRABBING ->
            {
                this.fight.face = FightSimulation.getYaw(dx, dz);

                if (fighter.leads) this.pull(fighter, mate, 0.82D);

                if (!fighter.leads && (at == 16 || at == 26 || at == 36))
                {
                    fighter.hitTick = this.tick();
                    fighter.hitKind = Fighter.HIT_LANDED;
                }

                if (!fighter.leads || at < GRAB_LENGTH - 1) return;

                /* And off they go */
                boolean falls = fighter.random() < 0.55D * this.fight.getLuck(mate.side);

                this.letGo(fighter);
                fighter.until = mate.until = this.tick();
                this.fight.answer(fighter, mate, falls ? CrowdMode.FALL : CrowdMode.STUMBLE, this.tick() + 1, dx / distance, dz / distance);
                mate.reactTake = falls && fighter.random() < 0.5D ? 2 : 0;
                mate.until = mate.reactAt + 24;
                mate.hitTick = -100;
                this.fight.push(mate, dx / distance * 1.1D, dz / distance * 1.1D, this.tick() + 1, 9);
            }
            case THROWING ->
            {
                if (fighter.leads)
                {
                    /* Who turns when is in the animation, too: see look() */
                    if (at < 8)
                    {
                        this.fight.face = FightSimulation.getYaw(dx, dz);
                        this.pull(fighter, mate, 0.78D);
                    }
                    else if (at == 8) this.fight.push(mate, -dx / distance * 1.8D, -dz / distance * 1.8D, this.tick(), 10);

                    return;
                }

                if (at < 8) this.fight.face = FightSimulation.getYaw(dx, dz);

                if (at == 19)
                {
                    fighter.hitTick = this.tick();
                    fighter.hitKind = Fighter.HIT_LANDED;
                }

                if (at >= THROW_LENGTH - 2)
                {
                    this.letGo(fighter);
                    fighter.down = true;
                    fighter.downAt = this.tick() - 8;
                    fighter.falls += 1;
                    fighter.take = 0;
                    fighter.foe = -1;
                    fighter.until = this.tick();
                }
            }
            default ->
            {
                if (fighter.leads)
                {
                    /* Right behind */
                    double yaw = Math.toRadians(mate.yaw);

                    this.fight.face = mate.yaw;
                    this.stick(fighter, mate.x + Math.sin(yaw) * 0.52D, mate.z - Math.cos(yaw) * 0.52D);
                    this.fight.wishMode = CrowdMode.HOLD;

                    if (at < fighter.bondUntil - fighter.bondFrom - 1) return;

                    /* Shaken off, or the other one has had enough */
                    if (fighter.side == 2)
                    {
                        /* All right, all right */
                        this.letGo(fighter);

                        return;
                    }

                    boolean friend = mate.side == fighter.side;
                    boolean falls = !friend && fighter.random() < 0.5D * this.fight.getLuck(mate.side);
                    double backX = Math.sin(yaw);
                    double backZ = -Math.cos(yaw);

                    this.letGo(fighter);
                    fighter.helper = false;
                    fighter.foe = -1;
                    fighter.idle = -60;

                    if (falls)
                    {
                        this.fight.answer(fighter, mate, CrowdMode.FALL, this.tick() + 1, -backX, -backZ);
                        mate.reactTake = 1;
                    }
                    else
                    {
                        this.fight.begin(fighter, CrowdMode.STUMBLE, 0, STUMBLE_LENGTH);
                        this.fight.push(fighter, backX * (friend ? 0.8D : 1.6D), backZ * (friend ? 0.8D : 1.6D), this.tick() + 1, 11);
                        mate.nextAttack = this.tick() + 6;
                    }

                    return;
                }

                /* Tries to get to the one in front */
                Fighter foe = mate.side == 2 ? null : mate.side == fighter.side ? this.get(1 - fighter.side, 0) : this.get(1 - fighter.side, fighter.foe);

                if (foe != null && foe != mate) this.fight.face = FightSimulation.getYaw(foe.x - fighter.x, foe.z - fighter.z);

                if (fighter.reaction != null && this.tick() >= fighter.reactAt)
                {
                    fighter.reaction = null;
                    this.fight.begin(fighter, CrowdMode.HELD_HURT, 0, 12);
                }

                this.fight.wishMode = this.tick() < fighter.until ? CrowdMode.HELD_HURT : CrowdMode.HELD;
            }
        }
    }

    /** Both of them, to where the arms of one reach the other. */
    private void pull(Fighter fighter, Fighter mate, double distance)
    {
        double dx = mate.x - fighter.x;
        double dz = mate.z - fighter.z;
        double now = Math.max(0.01D, Math.hypot(dx, dz));
        double off = (now - distance) * 0.5D;

        this.fight.wishX = dx / now * off * 0.6D;
        this.fight.wishZ = dz / now * off * 0.6D;
        this.fight.limit = 0.14D;
        mate.velocityX -= dx / now * off * 0.3D;
        mate.velocityZ -= dz / now * off * 0.3D;
    }

    void stick(Fighter fighter, double x, double z)
    {
        double dx = x - fighter.x;
        double dz = z - fighter.z;
        double scale = Math.min(0.55D, 0.22D / Math.max(0.01D, Math.hypot(dx, dz)));

        this.fight.wishX = dx * scale;
        this.fight.wishZ = dz * scale;
    }

    /** Get behind somebody's back, and hold him. */
    private void help(Fighter fighter, Fighter foe)
    {
        FightInput input = this.fight.input;
        Fighter friend = this.get(fighter.side, foe.foe);
        double yaw = Math.toRadians(foe.yaw);
        double backX = foe.x + Math.sin(yaw) * 0.62D;
        double backZ = foe.z - Math.cos(yaw) * 0.62D;
        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));
        double left = Math.hypot(backX - fighter.x, backZ - fighter.z);

        this.fight.face = FightSimulation.getYaw(dx, dz);

        if (left < 0.4D && this.isIdle(foe) && friend != null && this.isAble(friend) && this.tick() >= fighter.nextAttack)
        {
            this.hold(fighter, foe, 66 + (int) fighter.random(0D, 44D));
            friend.nextAttack = this.tick() + 14;

            return;
        }

        if (this.tick() < fighter.nextAttack || foe.bond != FREE)
        {
            /* Not yet: from a bit further away */
            double away = 2D;

            backX = foe.x + Math.sin(yaw) * away;
            backZ = foe.z - Math.cos(yaw) * away;
            left = Math.hypot(backX - fighter.x, backZ - fighter.z);
        }

        if (left > (fighter.mode.moving ? 0.15D : 0.6D))
        {
            /* Around, not through */
            double side = Math.signum((fighter.x - foe.x) * Math.cos(yaw) + (fighter.z - foe.z) * Math.sin(yaw));
            boolean front = (fighter.x - foe.x) * -Math.sin(yaw) + (fighter.z - foe.z) * Math.cos(yaw) > 0.1D;

            if (front)
            {
                backX = foe.x + Math.cos(yaw) * side * 1.5D;
                backZ = foe.z + Math.sin(yaw) * side * 1.5D;
            }

            this.fight.goTo(backX, backZ, fighter, distance > 4D ? input.runSpeed : input.walkSpeed * 1.3D, distance > 4D ? CrowdMode.CHARGE : CrowdMode.STEP);
        }
    }

    /** Someone is on the ground, and has to hear what they think of that. */
    private void taunt(Fighter fighter, Fighter foe)
    {
        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        this.fight.face = FightSimulation.getYaw(dx, dz);

        if (distance < 1.5D)
        {
            this.fight.wishX = -dx / distance * 0.04D;
            this.fight.wishZ = -dz / distance * 0.04D;
        }

        this.fight.wishMode = fighter.getTrait(26) < 0.6D ? CrowdMode.ARGUE : CrowdMode.READY;
    }

    /** Nobody to fight with: close to the others, and loud. */
    private void watch(Fighter fighter)
    {
        double best = Double.MAX_VALUE;
        double[] found = null;

        for (double[] pair : this.pairs)
        {
            double distance = Math.hypot(pair[0] - fighter.x, pair[1] - fighter.z);

            if (distance < best)
            {
                best = distance;
                found = pair;
            }
        }

        double toX = found == null ? this.x : found[0];
        double toZ = found == null ? this.z : found[1];
        double dx = toX - fighter.x;
        double dz = toZ - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        this.fight.face = FightSimulation.getYaw(dx, dz);

        if (distance > 3.4D) this.fight.goTo(toX - dx / distance * 2.6D, toZ - dz / distance * 2.6D, fighter, distance > 6D ? this.fight.input.runSpeed : this.fight.input.walkSpeed, distance > 6D ? CrowdMode.CHARGE : CrowdMode.STEP);
        else
        {
            long mixed = CrowdAgent.mix(fighter.index * 131L + fighter.side + (this.tick() + fighter.index * 23) / 60 * 977L);

            this.fight.wishMode = (mixed & 3L) == 0L ? CrowdMode.CHEER : (mixed & 3L) == 1L ? CrowdMode.ARGUE : CrowdMode.READY;

            if (distance < 2.1D)
            {
                this.fight.wishX = -dx / distance * 0.05D;
                this.fight.wishZ = -dz / distance * 0.05D;
            }
        }
    }

    /** Turns with the throw, the rest of which is in the animation. */
    boolean turn(Fighter fighter)
    {
        if (fighter.mode != CrowdMode.THROW) return false;

        int at = this.tick() - fighter.modeStart;

        if (at < 8) return false;

        if (at > 15 && at <= THROW_LENGTH) fighter.yaw += 150F / (THROW_LENGTH - 15);

        fighter.headYaw = fighter.yaw;

        return true;
    }

    /** The biggest group first, for the ones who come to end it. */
    static Comparator<Fighter> byDistance(double x, double z)
    {
        return Comparator.comparingDouble((Fighter fighter) -> Math.hypot(fighter.x - x, fighter.z - z)).thenComparingInt((fighter) -> fighter.side * 1000 + fighter.index);
    }
}
