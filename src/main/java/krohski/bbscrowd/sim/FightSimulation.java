package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Lets two sides fight, one tick at a time. Just like a crowd, the next state depends on nothing but
 * the previous one and the input.
 *
 * <p>A blow is agreed on by both when it starts: the one who gets it begins to block, duck or fall
 * at the very tick it lands. Who may fall is up to {@link FightInput#outcome}, so the side that is
 * supposed to win does, however many there are.</p>
 */
public final class FightSimulation implements Act<FightInput>
{
    public static final int MAX_FIGHTERS = 150;

    /* What someone behind cover is up to */
    private static final int LOOKING = 0;
    private static final int RUNNING = 1;
    private static final int HIDING = 2;
    private static final int STEPPING_OUT = 3;
    private static final int AIMING = 4;
    private static final int FIRING = 5;
    private static final int STEPPING_IN = 6;

    private static final int BLOCK_LEAD = 4;
    private static final int DODGE_LEAD = 5;

    /** How many go for someone at once */
    private static final int HUNTERS = 3;

    private static final double BODY = 0.3D;
    private static final int FOREVER = Integer.MAX_VALUE / 2;

    public List<List<Fighter>> sides = new ArrayList<>(List.of(new ArrayList<>(), new ArrayList<>()));
    public final FightCovers covers = new FightCovers();

    private final List<List<ModeLog>> logs = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

    FightInput input;
    Ground ground;
    int tick;

    /** From the first side to the second one */
    double dirX = 1D, dirZ;
    double distance = 1D;

    final int[] standing = new int[2];
    private int[][] attackers = new int[2][0];
    private int[][] places = new int[2][0];

    /* The wish of the one who is being moved */
    double wishX, wishZ, limit, face;
    CrowdMode wishMode;

    private final Wayfinder wayfinder = new Wayfinder();
    private final double[] corner = new double[2];

    /* Everyone who stands, in cells of the size they keep their distance in */
    final List<Fighter> all = new ArrayList<>();
    private int[] heads = new int[0];
    private int[] nexts = new int[0];

    /* Act */

    private final Brawl brawl = new Brawl(this);
    private final Legion legion = new Legion(this);
    final Raid raid = new Raid(this, this.brawl);

    private boolean isBrawl()
    {
        return this.input.style == FightInput.BRAWL && this.input.moves;
    }

    @Override
    public void tell(FightInput input)
    {
        this.input = input;
    }

    @Override
    public void introduce(Surroundings out)
    {
        for (List<Fighter> side : this.sides)
        {
            for (Fighter fighter : side)
            {
                if (fighter.hiddenUntil == 0) out.obstacles.add(new Obstacle(fighter.x, fighter.y, fighter.z, 1D, 0D, 0.4D, 0.4D, 0D, false));
            }
        }

        for (Fighter officer : this.raid.officers)
        {
            if (officer.hiddenUntil == 0) out.obstacles.add(new Obstacle(officer.x, officer.y, officer.z, 1D, 0D, 0.4D, 0.4D, 0D, false));
        }

        for (TrafficCar car : this.raid.cars)
        {
            double yaw = Math.toRadians(car.yaw);

            if (car.fade > 0.3F) out.obstacles.add(new Obstacle(car.x, car.y, car.z, -Math.sin(yaw), Math.cos(yaw), Raid.LENGTH / 2D, Raid.WIDTH / 2D, car.speed, true, true));
        }

        if (this.input != null && this.input.fighting && this.input.against != 0)
        {
            for (Star star : this.input.stars) out.areas.add(star.toFocus(14D));
        }

        if (this.input == null || !this.input.fighting || this.standing[0] == 0 || this.standing[1] == 0) return;

        FightInput.Side a = this.input.sides[0];
        FightInput.Side b = this.input.sides[1];
        double x = (a.x + b.x) / 2D;
        double y = (a.y + b.y) / 2D;
        double z = (a.z + b.z) / 2D;
        double distance = Math.hypot(a.x - b.x, a.z - b.z);

        /* A brawl is something to watch, anything with weapons is something to run from */
        if (this.input.style == FightInput.BRAWL)
        {
            out.areas.add(new CrowdArea(CrowdArea.FOCUS, x, y + 1.4D, z, 1D, 1D, 1D, 0D, 14D, true));

            /* Give them some room */
            if (this.input.moves) out.areas.add(new CrowdArea(CrowdArea.AVOID, x, y, z, this.brawl.getRadius() + 1.2D, 1D, 1D, 0D, 0D, true));
        }
        else out.areas.add(new CrowdArea(CrowdArea.DANGER, x, y, z, 1D, 1D, 1D, 0D, distance / 2D + this.input.width / 2D + 7D, true));
    }

    /** Both sides, and the police as the third one. */
    public List<Fighter> getSide(int side)
    {
        return side == 2 ? this.raid.officers : this.sides.get(side);
    }

    public FightInput getInput()
    {
        return this.input;
    }

    public List<TrafficCar> getCars()
    {
        return this.raid.cars;
    }

    public List<Door> getDoors()
    {
        return this.input == null ? List.of() : this.input.doors;
    }

    /** Whether the police is coming through this door. */
    public boolean isOpen(int door)
    {
        return this.input != null && door < this.input.doors.size() && this.raid.isComingThrough(this.input.doors.get(door));
    }

    public ModeLog getLog(int side, int index)
    {
        return this.logs.get(side).get(index);
    }

    @Override
    public void log(int tick)
    {
        for (int i = 0; i < 3; i++)
        {
            List<Fighter> side = i == 2 ? this.raid.officers : this.sides.get(i);
            List<ModeLog> logs = this.logs.get(i);

            while (logs.size() < side.size()) logs.add(new ModeLog());

            for (int j = 0; j < side.size(); j++)
            {
                Fighter fighter = side.get(j);

                logs.get(j).put(tick, fighter.mode, fighter.stride, fighter.mode.once || fighter.mode == CrowdMode.SURRENDER ? fighter.take : -1);
            }
        }
    }

    @Override
    public void clear()
    {
        for (int i = 0; i < 2; i++)
        {
            this.sides.get(i).clear();
            this.logs.get(i).clear();
        }

        this.logs.get(2).clear();
        this.raid.start();

        this.covers.clear();
    }

    @Override
    public Object save()
    {
        return new State(CrowdAct.copy(this.sides.get(0)), CrowdAct.copy(this.sides.get(1)), this.brawl.save(), this.raid.save());
    }

    private record State(List<Fighter> a, List<Fighter> b, Brawl.State brawl, Raid.State raid)
    {}

    @Override
    public void restore(Object state)
    {
        State saved = (State) state;

        this.sides.set(0, CrowdAct.copy(saved.a()));
        this.sides.set(1, CrowdAct.copy(saved.b()));
        this.brawl.restore(saved.brawl());
        this.raid.restore(saved.raid());
    }

    @Override
    public void start(FightInput input, Ground ground)
    {
        this.sides.get(0).clear();
        this.sides.get(1).clear();
        this.input = input;
        this.ground = ground;
        this.tick = -input.warmup;
        this.brawl.start();
        this.raid.start();
        this.prepare();

        /* What happened before the film started */
        for (int i = 1 - input.warmup; i <= 0; i++)
        {
            this.step(i, input, ground);
        }
    }

    @Override
    public void step(int tick, FightInput input, Ground ground)
    {
        this.input = input;
        this.ground = ground;
        this.tick = tick;

        for (List<Fighter> side : this.sides)
        {
            for (Fighter fighter : side)
            {
                fighter.prevX = fighter.x;
                fighter.prevY = fighter.y;
                fighter.prevZ = fighter.z;
                fighter.prevYaw = fighter.yaw;
                fighter.prevHeadYaw = fighter.headYaw;
                fighter.prevHeadPitch = fighter.headPitch;
                fighter.prevFade = fighter.fade;
            }
        }

        this.prepare();

        for (List<Fighter> side : this.sides)
        {
            for (Fighter fighter : side) this.comeAndGo(fighter);
        }

        this.count();
        this.pickHunters();

        if (this.isBrawl())
        {
            this.brawl.prepare();
            this.raid.prepare();
        }

        for (List<Fighter> side : this.sides)
        {
            for (Fighter fighter : side)
            {
                this.legion.live(fighter);

                if (fighter.hiddenUntil != 0) continue;

                this.wishX = this.wishZ = 0D;
                this.limit = this.input.walkSpeed / 20D;
                this.face = Double.NaN;
                this.wishMode = CrowdMode.READY;

                this.decide(fighter);

                if (!fighter.down) this.keepDistance(fighter);

                this.move(fighter);
                this.updateMode(fighter);
                this.look(fighter);
            }
        }

        if (this.isBrawl()) this.raid.step();
    }

    /* Setting up */

    private void prepare()
    {
        FightInput.Side a = this.input.sides[0];
        FightInput.Side b = this.input.sides[1];

        this.distance = Math.max(0.5D, Math.hypot(b.x - a.x, b.z - a.z));
        this.dirX = (b.x - a.x) / this.distance;
        this.dirZ = (b.z - a.z) / this.distance;

        if (Math.hypot(this.dirX, this.dirZ) < 0.1D)
        {
            this.dirX = 1D;
            this.dirZ = 0D;
        }

        this.covers.update(this.input, this.ground, this.dirX, this.dirZ, this.distance);

        for (int i = 0; i < 2; i++)
        {
            List<Fighter> side = this.sides.get(i);
            int count = Math.max(0, Math.min(MAX_FIGHTERS, this.input.sides[i].count));

            while (side.size() > count) side.remove(side.size() - 1);

            int before = side.size();

            while (side.size() < count)
            {
                Fighter fighter = new Fighter();

                fighter.index = side.size();
                fighter.side = i;
                fighter.crowd = i;
                fighter.random = CrowdAgent.mix(this.input.seed * 0x9E3779B97F4A7C15L + (fighter.index + i * 1000L) * 0xD1B54A32D192ED03L + 29L);
                this.roll(fighter);
                side.add(fighter);
            }

            this.arrange(i);

            for (int j = before; j < count; j++) this.place(side.get(j), false);
        }
    }

    private void roll(Fighter fighter)
    {
        fighter.pace = fighter.random(0.85D, 1.15D);
        fighter.weapon = this.pickWeapon(fighter);
        fighter.nextAttack = this.tick + (int) fighter.random(0D, 16D);
        fighter.foe = -1;
        fighter.opponent = -1;
        fighter.reaction = null;
        fighter.until = this.tick;
        fighter.down = false;
        fighter.falls = 0;
        fighter.phase = LOOKING;
        fighter.covered = false;
        fighter.shotTick = -1000;
        fighter.shotsLeft = 0;
        fighter.pushUntil = 0;
        fighter.bond = Brawl.FREE;
        fighter.mate = fighter.mateSide = -1;
        fighter.leads = fighter.helper = fighter.gaveUp = fighter.escaped = false;
        fighter.idle = 0;
        fighter.fear = Fear.NONE;
        fighter.arrest = fighter.law = 0;
        fighter.officer = -1;
        fighter.velocityX = fighter.velocityZ = 0D;
        fighter.born = this.tick;
        fighter.tossed = fighter.tossAt = 0;
        this.legion.enlist(fighter);
    }

    private Weapon pickWeapon(Fighter fighter)
    {
        int choice = this.input.sides[fighter.side].weapon;
        double random = fighter.random();

        if (choice > 0 && choice <= Weapon.values().length) return Weapon.values()[choice - 1];

        return switch (this.input.style)
        {
            case FightInput.BRAWL -> Weapon.FISTS;
            case FightInput.SHOOTOUT -> random < 0.45D ? Weapon.PISTOL : Weapon.RIFLE;
            default -> random < 0.42D ? Weapon.SWORD : random < 0.64D ? Weapon.SPEAR : random < 0.76D ? Weapon.AXE : random < 0.86D ? Weapon.HAMMER : Weapon.BOW;
        };
    }

    /** Give everyone a place in the formation: archers in the back, the others in front of them. */
    private void arrange(int side)
    {
        List<Fighter> fighters = this.sides.get(side);

        if (this.places[side].length != fighters.size()) this.places[side] = new int[fighters.size()];

        int place = 0;

        for (int pass = 0; pass < 3; pass++)
        {
            for (Fighter fighter : fighters)
            {
                /* Those with a place of their own don't leave a gap */
                int own = fighter.mounted || fighter.boss ? 2 : fighter.weapon == Weapon.BOW || fighter.weapon == Weapon.STAFF ? 1 : 0;

                if (own == pass) this.places[side][fighter.index] = place++;
            }
        }
    }

    double getDirX(int side)
    {
        return side == 0 ? this.dirX : -this.dirX;
    }

    double getDirZ(int side)
    {
        return side == 0 ? this.dirZ : -this.dirZ;
    }

    double[] getPlace(Fighter fighter)
    {
        double[] special = this.legion.getPlace(fighter);

        if (special != null) return special;

        FightInput.Side own = this.input.sides[fighter.side];
        List<Fighter> side = this.sides.get(fighter.side);
        double spacing = this.input.style == FightInput.BATTLE ? 1.15D : 1.5D;
        int columns = Math.max(1, Math.min(side.size(), (int) Math.round(this.input.width / spacing)));
        int place = this.places[fighter.side][fighter.index];
        int row = place / columns;
        int inRow = Math.min(columns, side.size() - row * columns);
        long mixed = CrowdAgent.mix(fighter.index * 77L + this.input.seed);
        double loose = this.input.style == FightInput.BATTLE ? 0.25D : 0.7D;
        double across = (place % columns - (inRow - 1) / 2D) * spacing + ((mixed >>> 40 & 255L) / 255D - 0.5D) * loose;
        double back = row * 1.3D + ((mixed >>> 48 & 255L) / 255D - 0.5D) * loose;
        double dirX = this.getDirX(fighter.side);
        double dirZ = this.getDirZ(fighter.side);

        return new double[] {own.x - dirX * back - dirZ * across, own.z - dirZ * back + dirX * across};
    }

    /** @param late whether it comes from behind the others, instead of having been there */
    private void place(Fighter fighter, boolean late)
    {
        FightInput.Side own = this.input.sides[fighter.side];
        double[] place = this.getPlace(fighter);
        double dirX = this.getDirX(fighter.side);
        double dirZ = this.getDirZ(fighter.side);

        if (late)
        {
            double back = fighter.random(3D, 7D);

            place[0] -= dirX * back;
            place[1] -= dirZ * back;
        }
        else if (this.input.style == FightInput.SHOOTOUT && this.input.fighting && this.findCover(fighter))
        {
            /* Already where it wants to be */
            place[0] = fighter.coverX;
            place[1] = fighter.coverZ;
            fighter.phase = HIDING;
            fighter.until = this.tick + (int) fighter.random(4D, 50D);
        }

        double y = this.ground.find(place[0], own.y, place[1]);

        if (Double.isNaN(y))
        {
            place[0] = own.x + fighter.random(-1D, 1D);
            place[1] = own.z + fighter.random(-1D, 1D);
            y = this.ground.find(place[0], own.y, place[1]);
        }

        fighter.x = fighter.prevX = place[0];
        fighter.y = fighter.prevY = Double.isNaN(y) ? own.y : y;
        fighter.z = fighter.prevZ = place[1];
        fighter.yaw = fighter.prevYaw = fighter.headYaw = fighter.prevHeadYaw = (float) getYaw(dirX, dirZ);
        fighter.headPitch = fighter.prevHeadPitch = 0F;
        fighter.mode = fighter.mounted ? CrowdMode.RIDE : fighter.phase == HIDING ? CrowdMode.CROUCH : late ? CrowdMode.CHARGE : CrowdMode.READY;
        fighter.stride = (float) (this.input.runSpeed / 20D);
        fighter.modeStart = this.tick;
        fighter.modeTicks = 0;
    }

    /* Coming and going */

    private void comeAndGo(Fighter fighter)
    {
        FightInput.Side own = this.input.sides[fighter.side];

        if (fighter.hiddenUntil != 0)
        {
            fighter.fade = fighter.prevFade = 0F;

            /* Gone for good */
            if (fighter.escaped) return;

            if (fighter.retreated)
            {
                if (own.retreat) return;

                fighter.hiddenUntil = this.tick;
                fighter.retreated = false;
            }

            if (this.tick < fighter.hiddenUntil) return;

            fighter.hiddenUntil = 0;
            this.roll(fighter);
            this.arrange(fighter.side);
            this.place(fighter, true);

            return;
        }

        float step = 1F / Math.max(1, this.input.fadeTicks);

        if (fighter.down && fighter.falls >= this.getLastFall(fighter) && this.getBodyTicks() > 0 && this.tick > fighter.downAt + 30 + this.getBodyTicks())
        {
            fighter.fade = Math.max(0F, fighter.fade - step);

            if (fighter.fade <= 0F)
            {
                fighter.generation += 1;
                fighter.hiddenUntil = this.input.outcome == FightInput.ENDLESS ? this.tick + 2 + (int) fighter.random(0D, 40D) : FOREVER;
            }
        }
        else if (fighter.leaving)
        {
            fighter.fade = Math.max(0F, fighter.fade - step);

            if (fighter.fade <= 0F)
            {
                fighter.leaving = false;
                fighter.retreated = true;
                fighter.generation += 1;
                fighter.hiddenUntil = FOREVER;
            }
            else if (!own.retreat && !fighter.escaped)
            {
                fighter.leaving = false;
            }
        }
        else if (fighter.fade < 1F)
        {
            fighter.fade = Math.min(1F, fighter.fade + step);
        }
    }

    /** Someone has to make room for those who come after. */
    private int getBodyTicks()
    {
        return this.input.bodyTicks <= 0 && this.input.outcome == FightInput.ENDLESS ? 400 : this.input.bodyTicks;
    }

    /** How many times someone has to be knocked down to stay there. */
    int getLastFall(Fighter fighter)
    {
        if (fighter.spared) return FOREVER;
        if (this.input.style != FightInput.BRAWL) return 1;

        boolean wins = this.input.outcome == FightInput.ENDLESS || this.input.outcome == FightInput.FIRST_WINS + fighter.side;

        return wins ? FOREVER : 2;
    }

    private void count()
    {
        int size = 0;

        for (int i = 0; i < 2; i++)
        {
            List<Fighter> side = this.sides.get(i);

            this.standing[i] = 0;

            for (Fighter fighter : side)
            {
                if (this.isStanding(fighter)) this.standing[i] += 1;
            }

            if (this.attackers[i].length != side.size()) this.attackers[i] = new int[side.size()];
            else Arrays.fill(this.attackers[i], 0);

            size += side.size();
        }

        size += this.raid.officers.size();
        this.all.clear();

        if (this.nexts.length < size)
        {
            this.nexts = new int[size + 32];
            this.heads = new int[Integer.highestOneBit(size + 32) * 4];
        }

        Arrays.fill(this.heads, -1);

        for (List<Fighter> side : this.sides)
        {
            for (Fighter fighter : side)
            {
                if (fighter.hiddenUntil != 0 || fighter.down) continue;

                int cell = this.hash(cell(fighter.x), cell(fighter.z));

                this.nexts[this.all.size()] = this.heads[cell];
                this.heads[cell] = this.all.size();
                this.all.add(fighter);

                Fighter foe = this.getFoe(fighter);

                if (foe != null && Math.hypot(foe.x - fighter.x, foe.z - fighter.z) < 6D) this.attackers[foe.side][foe.index] += 1;
            }
        }

        for (Fighter officer : this.raid.officers)
        {
            if (officer.hiddenUntil != 0) continue;

            int cell = this.hash(cell(officer.x), cell(officer.z));

            this.nexts[this.all.size()] = this.heads[cell];
            this.heads[cell] = this.all.size();
            this.all.add(officer);
        }
    }

    private static int cell(double at)
    {
        return (int) Math.floor(at / 1.5D);
    }

    private int hash(int x, int z)
    {
        return (x * 73856093 ^ z * 19349663) & this.heads.length - 1;
    }

    boolean isStanding(Fighter fighter)
    {
        /* Those who are about to get up again still count */
        if (fighter.gaveUp || fighter.escaped || fighter.arrest != 0 || fighter.law == Raid.OBEYS || fighter.law == Raid.RUNS) return false;

        return fighter.hiddenUntil == 0 && !fighter.leaving && (!fighter.down || fighter.falls < this.getLastFall(fighter)) || fighter.hiddenUntil != 0 && fighter.hiddenUntil < FOREVER;
    }

    private Fighter getFoe(Fighter fighter)
    {
        if (fighter.side > 1) return null;

        List<Fighter> others = this.sides.get(1 - fighter.side);

        if (fighter.foe < 0 || fighter.foe >= others.size()) return null;

        Fighter foe = others.get(fighter.foe);

        return foe.hiddenUntil != 0 || foe.down || foe.leaving || foe.fade < 0.5F ? null : foe;
    }

    /* Who falls */

    /** Whether one more of this side may fall now, from 0 to 1. */
    double getLuck(int side)
    {
        int outcome = this.input.outcome;

        if (outcome == FightInput.ENDLESS || outcome == FightInput.OPEN) return 1D;

        int winner = outcome == FightInput.FIRST_WINS ? 0 : 1;

        if (side != winner)
        {
            /* The fewer there are on the winning side, the more each of them has to do */
            return Math.max(1D, Math.min(this.input.style == FightInput.BRAWL ? 1.6D : 4D, this.standing[side] / (double) Math.max(1, this.standing[winner])));
        }

        /* Those who win can lose people as long as they're ahead, and there is always someone left to cheer */
        if (this.input.style == FightInput.BRAWL) return 0.6D;

        int count = this.sides.get(side).size();
        int keep = Math.max(1, (int) Math.ceil(count * 0.3D));
        double spare = (this.standing[side] - keep) / (double) Math.max(1, count - keep);
        double others = this.standing[1 - side] / (double) Math.max(1, this.sides.get(1 - side).size());

        if (spare <= 0D) return 0D;

        return spare >= others ? 1D : Math.pow(spare / Math.max(0.01D, others), 2D);
    }

    double getPace()
    {
        return Math.max(0D, Math.min(1D, this.input.pace));
    }

    /* Deciding */

    private void decide(Fighter fighter)
    {
        if (fighter.reaction != null && this.tick >= fighter.reactAt && fighter.bond != Brawl.HOLDING)
        {
            this.react(fighter);
        }

        if (fighter.down)
        {
            if (fighter.law == 0 && this.isBrawl()) this.raid.decide(fighter);

            this.lie(fighter);

            return;
        }

        if (this.isBrawl() && this.raid.decide(fighter)) return;
        if (fighter.law == 0 && !fighter.boss && !fighter.mounted && this.isAfraid(fighter)) return;

        if (this.isBrawl())
        {
            this.brawl.decide(fighter);

            return;
        }

        if (this.legion.decide(fighter)) return;

        if (this.tick < fighter.until && fighter.phase == LOOKING)
        {
            this.act(fighter);

            return;
        }

        FightInput.Side own = this.input.sides[fighter.side];
        Star star = this.input.against == fighter.side + 1 ? this.getStar(fighter) : null;

        if (own.retreat)
        {
            this.retreat(fighter);
        }
        else if (!this.input.fighting)
        {
            this.wait(fighter);
        }
        else if (star != null && this.input.style != FightInput.SHOOTOUT && (fighter.hunts || this.standing[1 - fighter.side] == 0))
        {
            this.goAfter(fighter, star);
        }
        else if (this.standing[1 - fighter.side] == 0 || this.input.sides[1 - fighter.side].retreat && this.areTheyGone(fighter))
        {
            this.celebrate(fighter);
        }
        else if (this.input.style == FightInput.SHOOTOUT)
        {
            this.shootOut(fighter);
        }
        else
        {
            this.fight(fighter);
        }
    }

    /* Afraid */

    /** Whether it has seen something that matters more than the fight. */
    private boolean isAfraid(Fighter fighter)
    {
        if (fighter.gaveUp) return false;

        CrowdArea area = Fear.find(this.input.areas, fighter.x, fighter.y, fighter.z);

        if (area == null && fighter.fear == Fear.NONE) return false;

        Fear.update(fighter, this.tick, area, this.input.surrender);

        if (fighter.fear < Fear.STARTLED) return false;

        if (fighter.fearSince == this.tick && fighter.fear == Fear.STARTLED)
        {
            /* Whatever it was up to, that's over */
            this.brawl.letGo(fighter);
            fighter.reaction = null;
            fighter.phase = LOOKING;
            fighter.covered = false;
            fighter.foe = -1;
            this.begin(fighter, CrowdMode.STARTLE, 0, Fear.STARTLE);
        }

        this.cower(fighter);

        return true;
    }

    /** What someone does who is afraid or has given up, see {@link Fear}. */
    void cower(Fighter fighter)
    {
        double dx = fighter.x - fighter.fearX;
        double dz = fighter.z - fighter.fearZ;
        double distance = Math.max(0.05D, Math.hypot(dx, dz));

        this.face = getYaw(-dx, -dz);

        switch (fighter.fear)
        {
            case Fear.STARTLED -> this.wishMode = CrowdMode.STARTLE;
            case Fear.HANDS_UP, Fear.KNEEL, Fear.SIT ->
            {
                this.wishMode = CrowdMode.SURRENDER;
                fighter.take = Fear.getTake(fighter);
            }
            case Fear.BACK_OFF ->
            {
                if (this.tick < fighter.fearSince + 34 + (int) (fighter.getTrait(36) * 30D))
                {
                    /* Backwards, without looking where */
                    this.wishMode = CrowdMode.BACK_OFF;
                    this.limit = 0.06D;
                    this.wishX = dx / distance * this.limit;
                    this.wishZ = dz / distance * this.limit;
                }
                else this.wishMode = CrowdMode.SCARED;
            }
            case Fear.FLEE ->
            {
                this.goTo(fighter.x + dx / distance * 6D, fighter.z + dz / distance * 6D, fighter, this.input.runSpeed * 1.1D, fighter.getTrait(37) < 0.5D ? CrowdMode.PANIC : CrowdMode.RUN);
                this.face = Double.NaN;

                if (distance > 13D + fighter.getTrait(38) * 5D)
                {
                    fighter.leaving = true;
                    fighter.escaped = true;
                }
            }
            default ->
            {
                /* Nothing to see here */
                double turn = fighter.getTrait(39) < 0.5D ? 0.6D : -0.6D;
                double awayX = dx / distance * Math.cos(turn) - dz / distance * Math.sin(turn);
                double awayZ = dz / distance * Math.cos(turn) + dx / distance * Math.sin(turn);

                this.goTo(fighter.x + awayX * 4D, fighter.z + awayZ * 4D, fighter, this.input.walkSpeed * 0.75D, CrowdMode.WALK);
                this.face = Double.NaN;
            }
        }
    }

    Star getStar(Fighter fighter)
    {
        Star found = null;
        double best = Double.MAX_VALUE;

        for (Star star : this.input.stars)
        {
            double distance = Math.hypot(star.x() - fighter.x, star.z() - fighter.z);

            if (distance < best)
            {
                best = distance;
                found = star;
            }
        }

        return found;
    }

    /** A few at a time go for the one it's all about; those who are at it already keep going. */
    private void pickHunters()
    {
        for (List<Fighter> side : this.sides)
        {
            int left = this.input.stars.isEmpty() || side.isEmpty() || this.input.against != side.get(0).side + 1 ? 0 : HUNTERS * this.input.stars.size();
            List<Fighter> able = new ArrayList<>();

            for (Fighter fighter : side)
            {
                if (left > 0 && fighter.hiddenUntil == 0 && !fighter.down && !fighter.leaving && fighter.weapon != Weapon.BOW && fighter.weapon != Weapon.STAFF && !fighter.mounted && !fighter.boss) able.add(fighter);
                else fighter.hunts = false;
            }

            if (able.isEmpty()) continue;

            able.sort(Comparator.comparingDouble((Fighter fighter) ->
            {
                Star star = this.getStar(fighter);

                return Math.hypot(star.x() - fighter.x, star.z() - fighter.z) - (fighter.hunts ? 2.5D : 0D);
            }).thenComparingInt((fighter) -> fighter.index));

            for (int i = 0; i < able.size(); i++) able.get(i).hunts = i < left;
        }
    }

    /** What the star does about it is up to its keyframes, so nobody here waits for an answer. */
    void goAfter(Fighter fighter, Star star)
    {
        double dx = star.x() - fighter.x;
        double dz = star.z() - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));
        /* The others stand around them, and wait for their turn */
        double reach = fighter.hunts ? Math.min(fighter.weapon.reach, 1.7D) : 2.9D + fighter.getTrait(4) * 1.6D;

        fighter.phase = LOOKING;
        fighter.covered = false;
        this.face = getYaw(dx, dz);

        if (distance > reach + (fighter.mode.moving ? 0.1D : 0.45D))
        {
            boolean far = distance > reach + 2D || star.speed() > 0.12D;

            this.goTo(star.x() - dx / distance * reach * 0.9D, star.z() - dz / distance * reach * 0.9D, fighter, far ? Math.max(this.input.runSpeed, star.speed() * 21D) : this.input.walkSpeed, far ? CrowdMode.CHARGE : CrowdMode.STEP);

            return;
        }

        if (distance < reach - 0.4D)
        {
            this.wishX = -dx / distance * 0.06D;
            this.wishZ = -dz / distance * 0.06D;
        }

        if (fighter.hunts && this.tick >= fighter.nextAttack && distance < fighter.weapon.reach + 0.6D && fighter.weapon != Weapon.PISTOL && fighter.weapon != Weapon.RIFLE)
        {
            fighter.opponent = -1;
            this.begin(fighter, CrowdMode.ATTACK, (int) (fighter.random() * fighter.weapon.takes), fighter.weapon.length);
            this.wishMode = CrowdMode.ATTACK;
            fighter.nextAttack = fighter.until + 6 + (int) (fighter.random(6D, 44D) * (1.6D - this.getPace()));
        }
        else
        {
            double way = (CrowdAgent.mix(fighter.index * 31L + this.tick / 40) & 1L) == 0L ? 1D : -1D;
            double drift = Math.floorMod(this.tick + fighter.index * 7, 40) < 16 ? 0.025D : 0D;

            this.wishX += -dz / distance * way * drift;
            this.wishZ += dx / distance * way * drift;
        }
    }

    void retreat(Fighter fighter)
    {
        FightInput.Side own = this.input.sides[fighter.side];
        double dirX = this.getDirX(fighter.side);
        double dirZ = this.getDirZ(fighter.side);
        double behind = (own.x - fighter.x) * dirX + (own.z - fighter.z) * dirZ;

        fighter.phase = LOOKING;
        fighter.covered = false;
        fighter.foe = -1;
        fighter.leaving = behind > 9D + (fighter.index % 5);

        this.goTo(fighter.x - dirX * 5D, fighter.z - dirZ * 5D, fighter, this.input.runSpeed, CrowdMode.CHARGE);
    }

    boolean areTheyGone(Fighter fighter)
    {
        for (Fighter other : this.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil == 0 && !other.down && Math.hypot(other.x - fighter.x, other.z - fighter.z) < 7D) return false;
        }

        return true;
    }

    /** In formation, until it starts. */
    private void wait(Fighter fighter)
    {
        double[] place = this.getPlace(fighter);
        double distance = Math.hypot(place[0] - fighter.x, place[1] - fighter.z);

        fighter.phase = LOOKING;
        fighter.covered = false;
        this.face = getYaw(this.getDirX(fighter.side), this.getDirZ(fighter.side));

        if (distance > (fighter.mode.moving ? 0.25D : 0.9D))
        {
            this.goTo(place[0], place[1], fighter, distance > 4D ? this.input.runSpeed : this.input.walkSpeed, distance > 4D ? CrowdMode.CHARGE : CrowdMode.STEP);
        }
    }

    void celebrate(Fighter fighter)
    {
        fighter.phase = LOOKING;
        fighter.covered = false;

        /* Not everyone at once */
        long mixed = CrowdAgent.mix(fighter.index * 131L + fighter.side + this.tick / 90 * 977L);

        this.wishMode = this.tick % 90 > (mixed >>> 40) % 50L && (mixed & 3L) != 0L ? CrowdMode.CHEER : CrowdMode.READY;
    }

    void goTo(double x, double z, Fighter fighter, double speed, CrowdMode mode)
    {
        if (Math.hypot(x - fighter.x, z - fighter.z) > 1.5D)
        {
            this.wayfinder.steer(fighter, this.tick, x, z, this.ground, null, this.corner);
            x = this.corner[0];
            z = this.corner[1];
        }

        double dx = x - fighter.x;
        double dz = z - fighter.z;
        double distance = Math.hypot(dx, dz);

        this.limit = speed / 20D * fighter.pace;
        this.wishMode = mode;

        if (distance < 1.0E-4D) return;

        double wish = Math.min(this.limit, distance * 0.5D);

        this.wishX = dx / distance * wish;
        this.wishZ = dz / distance * wish;
    }

    /* Hand to hand */

    Fighter findFoe(Fighter fighter)
    {
        Fighter foe = this.getFoe(fighter);

        if (foe != null && this.tick < fighter.refoe) return foe;

        double best = Double.MAX_VALUE;
        Fighter found = null;

        for (Fighter other : this.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil != 0 || other.down || other.leaving || other.fade < 0.5F) continue;

            double distance = Math.hypot(other.x - fighter.x, other.z - fighter.z) + Math.abs(other.y - fighter.y) * 2D;
            int crowd = this.attackers[other.side][other.index] - (other == foe ? 1 : 0);
            /* Rather someone who has nobody to fight with yet */
            double score = distance + crowd * (crowd > 1 ? 3D : 1.2D) - (other == foe ? 1.5D : 0D) - (other.foe == fighter.index ? 1.2D : 0D) + (other.mounted ? 5D : other.boss ? -2D * Math.min(1, crowd) : 0D);

            if (score < best)
            {
                best = score;
                found = other;
            }
        }

        fighter.foe = found == null ? -1 : found.index;
        fighter.refoe = this.tick + 8 + (int) fighter.random(0D, 10D);

        return found;
    }

    private void fight(Fighter fighter)
    {
        Fighter foe = this.findFoe(fighter);

        if (foe == null)
        {
            /* They're on their way: towards where they come from, but not all the way */
            double dirX = this.getDirX(fighter.side);
            double dirZ = this.getDirZ(fighter.side);
            FightInput.Side own = this.input.sides[fighter.side];
            double ahead = (fighter.x - own.x) * dirX + (fighter.z - own.z) * dirZ;

            this.face = getYaw(dirX, dirZ);

            if (ahead < this.distance * 0.55D && this.input.style == FightInput.BATTLE) this.goTo(fighter.x + dirX * 3D, fighter.z + dirZ * 3D, fighter, this.input.walkSpeed, CrowdMode.STEP);

            return;
        }

        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        this.face = getYaw(dx, dz);

        if (fighter.weapon == Weapon.BOW && distance > 3.5D)
        {
            this.aimBow(fighter, foe, distance);

            return;
        }

        if (fighter.weapon == Weapon.STAFF && distance > 3D)
        {
            this.legion.cast(fighter, foe, distance);

            return;
        }

        /* There's more of them to hit */
        double reach = fighter.weapon.reach + (foe.boss ? 0.9D : foe.mounted ? 0.5D : 0D);

        if (distance > reach + (fighter.mode.moving ? 0.1D : 0.4D))
        {
            boolean far = distance > (this.input.style == FightInput.BRAWL ? 3D : 4D);

            if (foe.boss && distance < 9D)
            {
                /* All around it, and not on one heap */
                double angle = Math.atan2(-dz, -dx) + (fighter.getTrait(74) - 0.5D) * 3.6D * Math.min(1D, (9D - distance) / 3D);

                this.goTo(foe.x + Math.cos(angle) * reach * 0.9D, foe.z + Math.sin(angle) * reach * 0.9D, fighter, this.input.runSpeed * 0.9D, CrowdMode.CHARGE);

                return;
            }

            this.goTo(foe.x - dx / distance * reach * 0.9D, foe.z - dz / distance * reach * 0.9D, fighter, far ? this.input.runSpeed : this.input.walkSpeed, far ? CrowdMode.CHARGE : CrowdMode.STEP);

            return;
        }

        if (distance < reach - 0.45D)
        {
            /* Too close for a swing */
            this.wishX = -dx / distance * 0.05D;
            this.wishZ = -dz / distance * 0.05D;
        }

        if (this.tick >= fighter.nextAttack && (foe.boss || foe.mounted || this.tick >= foe.until + this.getBreak(foe)) && foe.reaction == null)
        {
            this.strike(fighter, foe, distance);
        }
        else
        {
            /* Around each other, waiting for an opening */
            double way = (CrowdAgent.mix(fighter.index * 31L + this.tick / 40) & 1L) == 0L ? 1D : -1D;
            double drift = Math.floorMod(this.tick + fighter.index * 7, 40) < 16 ? 0.025D : 0D;

            this.wishX += -dz / distance * way * drift;
            this.wishZ += dx / distance * way * drift;
        }
    }

    /** Those who have to win against many need a moment to hit back in between. */
    private int getBreak(Fighter foe)
    {
        return this.getLuck(1 - foe.side) > 1.5D ? 22 : 0;
    }

    private void strike(Fighter fighter, Fighter foe, double distance)
    {
        Weapon weapon = fighter.weapon;
        double pace = this.getPace();
        double dx = (foe.x - fighter.x) / distance;
        double dz = (foe.z - fighter.z) / distance;
        int contact = this.tick + weapon.contact;

        this.begin(fighter, CrowdMode.ATTACK, (int) (fighter.random() * weapon.takes), weapon.length);
        fighter.nextAttack = fighter.until + 2 + (int) (fighter.random(3D, 30D) * (1.7D - pace * 1.3D));
        fighter.opponent = foe.index;

        /* Close the last bit of the distance with the blow */
        double lunge = Math.max(-0.1D, Math.min(0.5D, distance - weapon.reach * 0.92D));

        this.push(fighter, dx * lunge, dz * lunge, this.tick + 1, weapon.contact - 1);

        if (this.getFoe(foe) == null || this.tick >= foe.refoe - 6 && fighter.random() < 0.5D)
        {
            foe.foe = fighter.index;
            foe.refoe = this.tick + 30;
        }

        /* In a brawl it takes a while until someone goes down */
        double fatal = (0.05D + 0.4D * pace) * (this.input.style == FightInput.BRAWL ? 0.55D : 1D) * this.getLuck(foe.side);

        /* Horses don't like spears */
        if (foe.mounted && weapon == Weapon.SPEAR) fatal *= 1.7D;

        double random = fighter.random();
        CrowdMode reaction;

        if (random < fatal) reaction = CrowdMode.FALL;
        else
        {
            random = fighter.random();

            double block = foe.weapon.canBlock() ? 0.5D : 0.15D;

            reaction = random < block ? CrowdMode.BLOCK : random < block + 0.25D ? CrowdMode.DODGE : CrowdMode.HURT;
        }

        this.answer(fighter, foe, reaction, contact, dx, dz);

        if (reaction == CrowdMode.FALL && this.getLuck(foe.side) > 2.5D)
        {
            this.sweep(fighter, foe, contact);
        }

        if (reaction == CrowdMode.BLOCK && fighter.random() < 0.55D)
        {
            /* Hits right back */
            foe.nextAttack = foe.until + 1;
            foe.foe = fighter.index;
        }
    }

    /** A few against many: the same blow takes down those next to the first one. */
    private void sweep(Fighter fighter, Fighter foe, int contact)
    {
        int more = 2;

        for (Fighter other : this.sides.get(foe.side))
        {
            if (more == 0) break;
            if (other == foe || other.hiddenUntil != 0 || other.down || other.reaction != null || this.tick < other.until) continue;

            double dx = other.x - fighter.x;
            double dz = other.z - fighter.z;
            double distance = Math.max(0.1D, Math.hypot(dx, dz));

            if (distance > fighter.weapon.reach + 0.5D || Math.hypot(other.x - foe.x, other.z - foe.z) > 1.7D) continue;

            this.answer(fighter, other, CrowdMode.FALL, contact, dx / distance, dz / distance);
            more -= 1;
        }
    }

    /** Decide on what the other one does when the blow, the arrow or the bullet arrives. */
    void answer(Fighter fighter, Fighter foe, CrowdMode reaction, int contact, double dx, double dz)
    {
        if (this.legion.takes(fighter, foe, reaction, contact)) return;

        int lead = reaction == CrowdMode.BLOCK ? BLOCK_LEAD : reaction == CrowdMode.DODGE ? DODGE_LEAD : 0;

        foe.reaction = reaction;
        foe.reactTo = fighter.index;
        foe.reactAt = Math.max(this.tick + 1, contact - lead);
        foe.reactTake = reaction == CrowdMode.FALL ? (int) (foe.random() * 3D) : reaction == CrowdMode.DODGE ? (int) (foe.random() * 2D) : 0;
        foe.until = Math.max(foe.until, foe.reactAt + getLength(reaction));
        foe.hitTick = contact;
        foe.hitKind = reaction == CrowdMode.BLOCK ? Fighter.HIT_BLOCKED : reaction == CrowdMode.DODGE ? Fighter.NO_HIT : Fighter.HIT_LANDED;

        double far = switch (reaction)
        {
            case BLOCK -> 0.18D;
            case DODGE -> 0.75D;
            case FALL -> foe.reactTake == 1 ? 0.25D : 0.7D;
            default -> 0.4D;
        };

        this.push(foe, dx * far, dz * far, reaction == CrowdMode.DODGE ? contact - 4 : contact, 6);
    }

    private static int getLength(CrowdMode mode)
    {
        return switch (mode)
        {
            case BLOCK, DODGE -> 14;
            case STUMBLE -> 24;
            case HURT -> 12;
            case FALL, RISE -> 24;
            case FROZEN -> Spell.FROZEN;
            default -> 10;
        };
    }

    /** @param x how far in total */
    void push(Fighter fighter, double x, double z, int from, int ticks)
    {
        ticks = Math.max(1, ticks);
        fighter.pushX = x / ticks;
        fighter.pushZ = z / ticks;
        fighter.pushFrom = from;
        fighter.pushUntil = from + ticks;
    }

    void begin(Fighter fighter, CrowdMode mode, int take, int length)
    {
        fighter.mode = mode;
        fighter.take = take;
        fighter.modeStart = this.tick;
        fighter.modeTicks = 0;
        fighter.until = this.tick + length;
    }

    void react(Fighter fighter)
    {
        CrowdMode reaction = fighter.reaction;

        fighter.reaction = null;
        fighter.opponent = fighter.reactTo;
        fighter.phase = LOOKING;
        fighter.covered = false;

        this.begin(fighter, reaction, fighter.reactTake, fighter.boss ? reaction == CrowdMode.FALL ? 50 : 20 : getLength(reaction));

        if (reaction == CrowdMode.FROZEN) fighter.frozenAt = fighter.hitTick;

        if (reaction == CrowdMode.FROZEN && fighter.doomed)
        {
            fighter.doomed = false;
            fighter.reaction = CrowdMode.FALL;
            fighter.reactAt = fighter.until;
            fighter.reactTake = 1;
        }

        if (reaction == CrowdMode.FALL)
        {
            if (fighter.mounted) this.legion.dismount(fighter);

            fighter.down = true;
            fighter.downAt = this.tick;
            fighter.falls += 1;
            fighter.foe = -1;
        }
    }

    /** Busy with a blow, given or taken. */
    void act(Fighter fighter)
    {
        List<Fighter> others = fighter.side > 1 ? List.of() : this.sides.get(1 - fighter.side);

        this.wishMode = fighter.mode;

        if (fighter.opponent >= 0 && fighter.opponent < others.size())
        {
            Fighter other = others.get(fighter.opponent);

            if (other.hiddenUntil == 0) this.face = getYaw(other.x - fighter.x, other.z - fighter.z);
        }

        if (fighter.mode == CrowdMode.TOSS && this.tick == fighter.modeStart + 8) this.brawl.letFly(fighter);

        if (fighter.weapon == Weapon.STAFF)
        {
            if (fighter.mode == CrowdMode.SHOOT && this.tick == fighter.modeStart + Spell.RELEASE) this.legion.release(fighter);
        }
        else if (fighter.mode == CrowdMode.SHOOT && this.tick == fighter.modeStart + 18) this.loose(fighter);
    }

    void lie(Fighter fighter)
    {
        this.wishMode = CrowdMode.FALL;

        if (fighter.falls < this.getLastFall(fighter) && this.tick >= fighter.downAt + 34 + (fighter.index * 13 + fighter.falls * 29) % 40)
        {
            if (fighter.spared)
            {
                fighter.spared = false;
                fighter.falls = Math.max(0, fighter.falls - 1);
            }

            fighter.down = false;
            fighter.nextAttack = this.tick + 30 + (int) fighter.random(0D, 20D);
            this.begin(fighter, CrowdMode.RISE, fighter.take, getLength(CrowdMode.RISE));
            this.wishMode = CrowdMode.RISE;
        }
    }

    /* Bows */

    private void aimBow(Fighter fighter, Fighter foe, double distance)
    {
        if (distance > 17D)
        {
            this.goTo(foe.x, foe.z, fighter, this.input.runSpeed * 0.8D, CrowdMode.CHARGE);

            return;
        }

        if (this.tick < fighter.nextAttack) return;

        fighter.opponent = foe.index;
        this.begin(fighter, CrowdMode.SHOOT, 0, 26);
        fighter.nextAttack = fighter.until + 4 + (int) (fighter.random(0D, 24D) * (1.5D - this.getPace()));
        this.wishMode = CrowdMode.SHOOT;
    }

    /** Let go of the arrow. */
    private void loose(Fighter fighter)
    {
        List<Fighter> others = this.sides.get(1 - fighter.side);

        if (fighter.opponent < 0 || fighter.opponent >= others.size()) return;

        Fighter foe = others.get(fighter.opponent);
        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.1D, Math.hypot(dx, dz));
        int flight = Math.max(3, (int) Math.round(distance / 1.7D));
        int landing = this.tick + flight;
        boolean free = foe.hiddenUntil == 0 && !foe.down && foe.reaction == null && foe.until < landing;
        double random = fighter.random();
        double fatal = (0.06D + 0.3D * this.getPace()) * this.getLuck(foe.side);
        CrowdMode reaction = !free ? null : random < fatal ? CrowdMode.FALL : random < fatal + 0.2D ? CrowdMode.HURT : random < fatal + 0.4D && foe.weapon == Weapon.SWORD ? CrowdMode.BLOCK : null;

        if (this.legion.isStopped(fighter, foe, flight))
        {
            double stopX = fighter.shotX, stopY = fighter.shotY, stopZ = fighter.shotZ;

            this.send(fighter, foe, flight, true, 1.3D);
            fighter.shotX = stopX;
            fighter.shotY = stopY;
            fighter.shotZ = stopZ;

            return;
        }

        this.send(fighter, foe, flight, reaction != null, 1.3D);

        if (reaction != null)
        {
            this.answer(fighter, foe, reaction, landing, dx / distance, dz / distance);
        }
    }

    /** @param wide how far a miss is off */
    void send(Fighter fighter, Fighter foe, int flight, boolean hits, double wide)
    {
        double yaw = Math.toRadians(fighter.yaw);

        fighter.shotTick = this.tick;
        fighter.shotFlight = flight;
        fighter.shotHits = hits;
        fighter.shotFromX = fighter.x - Math.sin(yaw) * 0.9D;
        fighter.shotFromY = fighter.y + 1.38D;
        fighter.shotFromZ = fighter.z + Math.cos(yaw) * 0.9D;
        fighter.shotX = foe.x + foe.velocityX * flight;
        fighter.shotY = foe.y + 1.15D;
        fighter.shotZ = foe.z + foe.velocityZ * flight;

        if (!hits)
        {
            double angle = fighter.random(0D, Math.PI * 2D);
            double off = fighter.random(0.6D, 1D) * wide;

            fighter.shotX += Math.cos(angle) * off;
            fighter.shotZ += Math.sin(angle) * off;
            fighter.shotY = foe.y + 0.05D;
        }
    }

    /* Guns */

    /** Run for something to hide behind that nobody else has. */
    private boolean findCover(Fighter fighter)
    {
        FightCovers.Spot best = null;
        double score = Double.MAX_VALUE;
        boolean placed = fighter.covered || fighter.phase != LOOKING;
        double[] place = this.getPlace(fighter);
        double x = placed ? fighter.x : place[0];
        double z = placed ? fighter.z : place[1];

        for (FightCovers.Spot spot : this.covers.spots.get(fighter.side))
        {
            boolean taken = Math.hypot(spot.x() - fighter.coverX, spot.z() - fighter.coverZ) < 0.1D && fighter.covered;

            for (Fighter other : this.sides.get(fighter.side))
            {
                if (other != fighter && other.covered && !other.down && other.hiddenUntil == 0 && Math.hypot(other.coverX - spot.x(), other.coverZ - spot.z()) < 1D)
                {
                    taken = true;

                    break;
                }
            }

            if (taken) continue;

            double distance = Math.hypot(spot.x() - x, spot.z() - z);
            double value = (distance < 0.5D ? 4D : distance) + fighter.random(0D, 5D);

            if (value < score)
            {
                score = value;
                best = spot;
            }
        }

        if (best == null) return false;

        fighter.covered = true;
        fighter.low = best.low();
        fighter.coverX = best.x();
        fighter.coverZ = best.z();
        fighter.peekX = best.peekX();
        fighter.peekZ = best.peekZ();

        return true;
    }

    /** Out in the open: somewhere on this half of the field. */
    private void pickOpen(Fighter fighter)
    {
        FightInput.Side own = this.input.sides[fighter.side];
        double dirX = this.getDirX(fighter.side);
        double dirZ = this.getDirZ(fighter.side);
        double across = fighter.random(-0.5D, 0.5D) * this.input.width;
        double ahead = fighter.random(-2D, Math.min(4D, this.distance * 0.25D));

        fighter.covered = false;
        fighter.low = true;
        fighter.coverX = fighter.peekX = own.x + dirX * ahead - dirZ * across;
        fighter.coverZ = fighter.peekZ = own.z + dirZ * ahead + dirX * across;
    }

    private void shootOut(Fighter fighter)
    {
        double pace = this.getPace();
        Fighter foe = this.getFoe(fighter);
        double dirX = this.getDirX(fighter.side);
        double dirZ = this.getDirZ(fighter.side);

        this.face = foe == null ? getYaw(dirX, dirZ) : getYaw(foe.x - fighter.x, foe.z - fighter.z);

        switch (fighter.phase)
        {
            case LOOKING ->
            {
                if (!this.findCover(fighter)) this.pickOpen(fighter);

                fighter.phase = RUNNING;
                fighter.until = this.tick + 160;
                this.goTo(fighter.coverX, fighter.coverZ, fighter, this.input.runSpeed, CrowdMode.CHARGE);
            }
            case RUNNING ->
            {
                double distance = Math.hypot(fighter.coverX - fighter.x, fighter.coverZ - fighter.z);

                this.goTo(fighter.coverX, fighter.coverZ, fighter, distance < 1.2D ? this.input.runSpeed * 0.6D : this.input.runSpeed, CrowdMode.CHARGE);

                if (distance < 0.2D || this.tick >= fighter.until || fighter.stuck > 12)
                {
                    this.hide(fighter);
                }
            }
            case HIDING ->
            {
                this.wishMode = CrowdMode.CROUCH;
                this.stay(fighter, fighter.coverX, fighter.coverZ);

                if (this.tick >= fighter.until)
                {
                    this.pickTarget(fighter);
                    fighter.phase = fighter.low ? AIMING : STEPPING_OUT;
                    fighter.until = this.tick + (fighter.low ? 9 + (int) fighter.random(0D, 8D) : 16);
                }
            }
            case STEPPING_OUT ->
            {
                this.goTo(fighter.peekX, fighter.peekZ, fighter, this.input.walkSpeed * 1.3D, CrowdMode.STEP);

                if (Math.hypot(fighter.peekX - fighter.x, fighter.peekZ - fighter.z) < 0.15D || this.tick >= fighter.until)
                {
                    fighter.phase = AIMING;
                    fighter.until = this.tick + 6 + (int) fighter.random(0D, 6D);
                }
            }
            case AIMING ->
            {
                this.wishMode = CrowdMode.AIM;
                this.stay(fighter, fighter.peekX, fighter.peekZ);

                if (this.tick >= fighter.until)
                {
                    fighter.phase = FIRING;
                    fighter.shotsLeft = fighter.weapon == Weapon.RIFLE ? 3 + (int) fighter.random(0D, 5D) : 1 + (int) fighter.random(0D, 3D);
                    fighter.nextShot = this.tick;
                    fighter.until = this.tick + 80;
                }
            }
            case FIRING ->
            {
                this.wishMode = fighter.weapon == Weapon.RIFLE ? CrowdMode.FIRE : this.tick < fighter.nextShot - 4 ? CrowdMode.AIM : CrowdMode.FIRE;
                this.stay(fighter, fighter.peekX, fighter.peekZ);

                if (this.tick >= fighter.nextShot)
                {
                    if (fighter.shotsLeft <= 0 || this.tick >= fighter.until)
                    {
                        fighter.phase = STEPPING_IN;
                        fighter.until = this.tick + 18;
                    }
                    else
                    {
                        this.fire(fighter);
                    }
                }
            }
            default ->
            {
                boolean there = Math.hypot(fighter.coverX - fighter.x, fighter.coverZ - fighter.z) < 0.2D;

                if (!there) this.goTo(fighter.coverX, fighter.coverZ, fighter, this.input.walkSpeed * 1.5D, CrowdMode.STEP);
                else this.wishMode = CrowdMode.CROUCH;

                if (there || this.tick >= fighter.until)
                {
                    fighter.cycles += 1;

                    if (fighter.random() < 0.16D + 0.14D * pace)
                    {
                        /* Time for another place */
                        if (!this.findCover(fighter)) this.pickOpen(fighter);

                        fighter.phase = RUNNING;
                        fighter.until = this.tick + 160;
                    }
                    else
                    {
                        this.hide(fighter);
                    }
                }
            }
        }
    }

    private void hide(Fighter fighter)
    {
        fighter.phase = HIDING;
        fighter.until = this.tick + (int) (fighter.random(14D, 60D) * (1.5D - this.getPace()));
        fighter.stuck = 0;
        this.wishMode = CrowdMode.CROUCH;
    }

    private void stay(Fighter fighter, double x, double z)
    {
        this.wishX = (x - fighter.x) * 0.2D;
        this.wishZ = (z - fighter.z) * 0.2D;
        this.limit = 0.06D;
    }

    /** Those who can be seen are the better target. */
    private void pickTarget(Fighter fighter)
    {
        double best = Double.MAX_VALUE;

        fighter.foe = -1;

        for (Fighter other : this.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil != 0 || other.down || other.leaving) continue;

            double score = Math.hypot(other.x - fighter.x, other.z - fighter.z) * 0.3D + fighter.random(0D, 10D) + (this.isExposed(other) ? 0D : 5D);

            if (score < best)
            {
                best = score;
                fighter.foe = other.index;
            }
        }
    }

    private boolean isExposed(Fighter fighter)
    {
        return fighter.phase != HIDING || !fighter.covered;
    }

    private void fire(Fighter fighter)
    {
        Fighter foe = this.getFoe(fighter);

        fighter.shotsLeft -= 1;
        fighter.nextShot = this.tick + (fighter.weapon == Weapon.RIFLE ? 3 : 9 + (int) fighter.random(0D, 5D));

        if (foe == null)
        {
            this.pickTarget(fighter);
            foe = this.getFoe(fighter);

            if (foe == null)
            {
                fighter.shotsLeft = 0;

                return;
            }
        }

        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.1D, Math.hypot(dx, dz));
        double chance = (fighter.weapon == Weapon.RIFLE ? 0.02D + 0.1D * this.getPace() : 0.05D + 0.2D * this.getPace()) * this.getLuck(foe.side);
        boolean hits = this.isExposed(foe) && foe.reaction == null && (foe.until <= this.tick || foe.phase != LOOKING) && fighter.random() < chance;

        this.send(fighter, foe, 1, hits, 1D);

        if (!hits && !this.isExposed(foe))
        {
            /* Into what it hides behind */
            fighter.shotX = foe.x - dx / distance * 0.9D + fighter.random(-0.5D, 0.5D);
            fighter.shotY = foe.y + fighter.random(0.3D, foe.low ? 0.95D : 1.7D);
            fighter.shotZ = foe.z - dz / distance * 0.9D + fighter.random(-0.5D, 0.5D);
        }

        if (hits)
        {
            this.answer(fighter, foe, CrowdMode.FALL, this.tick + 1, dx / distance, dz / distance);
        }
    }

    /* Moving */

    void keepDistance(Fighter fighter)
    {
        boolean moving = this.wishMode.moving;
        boolean busy = this.tick < fighter.until && fighter.phase == LOOKING || fighter.bond != Brawl.FREE;

        if (busy || fighter.mounted) return;

        double wish = Math.hypot(this.wishX, this.wishZ);
        double pushX = 0D;
        double pushZ = 0D;
        int cx = cell(fighter.x);
        int cz = cell(fighter.z);

        for (int x = cx - 1; x <= cx + 1; x++)
        {
            for (int z = cz - 1; z <= cz + 1; z++)
            {
                for (int j = this.heads[this.hash(x, z)]; j != -1; j = this.nexts[j])
                {
                    Fighter other = this.all.get(j);

                    if (other == fighter || cell(other.x) != x && cell(other.prevX) != x || Math.abs(other.y - fighter.y) > 1.5D) continue;

                    double dx = fighter.x - other.x;
                    double dz = fighter.z - other.z;
                    double distance = Math.hypot(dx, dz);
                    double personal = (other.side == fighter.side ? 0.95D : 0.8D) + (other.boss || fighter.boss ? 0.9D : other.mounted ? 0.35D : 0D);

                    if (distance >= personal) continue;

                    if (distance < 1.0E-4D)
                    {
                        dx = fighter.index < other.index ? 1D : -1D;
                        dz = 0.4D;
                        distance = 1D;
                    }

                    double strength = (1D - distance / personal) * 0.14D;

                    pushX += dx / distance * strength;
                    pushZ += dz / distance * strength;

                    if (moving && wish > 0.01D)
                    {
                        /* Around the one in front */
                        double front = -(dx * this.wishX + dz * this.wishZ) / distance / wish;

                        if (front > 0.3D)
                        {
                            double side = dx * -this.wishZ + dz * this.wishX;
                            double sign = Math.abs(side) < 0.05D * wish ? (fighter.index & 1) * 2D - 1D : Math.signum(side);

                            pushX += -this.wishZ / wish * sign * strength * front;
                            pushZ += this.wishX / wish * sign * strength * front;
                        }
                    }
                }
            }
        }

        for (Star star : this.input.stars)
        {
            /* Nobody walks through the star */
            double dx = fighter.x - star.x();
            double dz = fighter.z - star.z();
            double distance = Math.hypot(dx, dz);

            if (distance > 0.9D || distance < 1.0E-4D || Math.abs(fighter.y - star.y()) > 1.8D) continue;

            pushX += dx / distance * (0.9D - distance) * 0.3D;
            pushZ += dz / distance * (0.9D - distance) * 0.3D;
        }

        this.wishX += pushX;
        this.wishZ += pushZ;

        double max = moving ? this.limit : 0.06D;
        double speed = Math.hypot(this.wishX, this.wishZ);

        if (speed > max)
        {
            this.wishX *= max / speed;
            this.wishZ *= max / speed;
        }
    }

    void move(Fighter fighter)
    {
        double grip = this.wishMode.moving ? 0.35D : 0.5D;

        fighter.velocityX += (this.wishX - fighter.velocityX) * grip;
        fighter.velocityZ += (this.wishZ - fighter.velocityZ) * grip;

        double x = fighter.x + fighter.velocityX;
        double z = fighter.z + fighter.velocityZ;

        if (this.tick >= fighter.pushFrom && this.tick < fighter.pushUntil)
        {
            x += fighter.pushX;
            z += fighter.pushZ;
        }

        for (FightCovers.Prop prop : this.covers.props)
        {
            double dx = x - prop.x();
            double dz = z - prop.z();
            double distance = Math.hypot(dx, dz);
            double radius = prop.getRadius() + BODY - 0.05D;

            if (distance >= radius || distance < 1.0E-4D || Math.abs(fighter.y - prop.y()) > 1.6D) continue;

            /* Along its side, whichever way is shorter */
            double side = dx * -this.wishZ + dz * this.wishX;
            double slip = this.wishMode.moving ? 0.6D * Math.hypot(this.wishX, this.wishZ) : 0D;
            double sign = side < 0D ? -1D : 1D;
            double wish = Math.max(1.0E-4D, Math.hypot(this.wishX, this.wishZ));

            x = prop.x() + dx / distance * radius - this.wishZ / wish * sign * slip;
            z = prop.z() + dz / distance * radius + this.wishX / wish * sign * slip;
        }

        double floor = this.ground.step(x, fighter.y, z);

        if (Double.isNaN(floor))
        {
            double floorX = this.ground.step(x, fighter.y, fighter.z);
            double floorZ = this.ground.step(fighter.x, fighter.y, z);

            if (!Double.isNaN(floorX) && (Double.isNaN(floorZ) || Math.abs(x - fighter.x) >= Math.abs(z - fighter.z)))
            {
                z = fighter.z;
                floor = floorX;
            }
            else if (!Double.isNaN(floorZ))
            {
                x = fighter.x;
                floor = floorZ;
            }
            else
            {
                x = fighter.x;
                z = fighter.z;
                floor = fighter.y;
            }
        }

        double moved = Math.hypot(x - fighter.x, z - fighter.z);

        fighter.velocityX = x - fighter.x;
        fighter.velocityZ = z - fighter.z;

        if (this.tick >= fighter.pushFrom && this.tick < fighter.pushUntil)
        {
            fighter.velocityX -= fighter.pushX;
            fighter.velocityZ -= fighter.pushZ;
        }

        fighter.x = x;
        fighter.y += Math.max(-0.6D, Math.min(0.5D, floor - fighter.y));
        fighter.z = z;
        fighter.stuck = this.wishMode.moving && moved < this.limit * 0.3D ? fighter.stuck + 1 : 0;
    }

    void updateMode(Fighter fighter)
    {
        CrowdMode mode = this.wishMode;

        fighter.modeTicks += 1;

        if (fighter.mode.once && this.tick < fighter.until && fighter.phase == LOOKING || fighter.down) return;

        /* No running on the spot when there's no getting through */
        if (mode.moving && fighter.stuck > 5) mode = CrowdMode.READY;

        if (mode != fighter.mode && (fighter.mode.once || fighter.modeTicks >= 5 || fighter.mode == CrowdMode.READY && mode != CrowdMode.STEP || !mode.moving && !fighter.mode.moving || this.tick <= 1))
        {
            fighter.mode = mode;
            fighter.modeTicks = 0;
            fighter.modeStart = this.tick;
        }

        if (fighter.mode.moving && this.limit > 0D) fighter.stride = Math.round(this.limit * 200D) / 200F;
    }

    void look(Fighter fighter)
    {
        if (fighter.down || this.brawl.turn(fighter)) return;

        double speed = Math.hypot(fighter.velocityX, fighter.velocityZ);
        double target = fighter.yaw;

        if (fighter.mode == CrowdMode.CHARGE && speed > 0.02D) target = getYaw(fighter.velocityX, fighter.velocityZ);
        else if (!Double.isNaN(this.face)) target = this.face;
        else if (fighter.mode.moving && speed > 0.01D) target = getYaw(fighter.velocityX, fighter.velocityZ);

        double turn = wrap(target - fighter.yaw);

        double most = fighter.boss ? 8D : 30D;

        fighter.yaw += (float) Math.max(-most, Math.min(most, turn * 0.45D));

        double head = Double.isNaN(this.face) ? fighter.yaw : this.face;

        fighter.headYaw += (float) (wrap(head - fighter.headYaw) * 0.4D);
        fighter.headYaw = fighter.yaw + (float) Math.max(-60D, Math.min(60D, wrap(fighter.headYaw - fighter.yaw)));

        Fighter foe = this.getFoe(fighter);
        double pitch = foe == null ? 0D : -Math.toDegrees(Math.atan2(foe.y - fighter.y, Math.max(1D, Math.hypot(foe.x - fighter.x, foe.z - fighter.z))));

        fighter.headPitch += (float) ((Math.max(-40D, Math.min(40D, pitch)) - fighter.headPitch) * 0.25D);
    }

    static double getYaw(double dx, double dz)
    {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    static double wrap(double angle)
    {
        angle = (angle + 180D) % 360D;

        return angle < 0D ? angle + 180D : angle - 180D;
    }
}
