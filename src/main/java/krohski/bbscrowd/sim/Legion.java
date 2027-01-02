package krohski.bbscrowd.sim;

import java.util.List;

/**
 * What isn't there in an ordinary battle: riders, wizards, and monsters as big as a house. All of
 * them are part of their side like everyone else, and only what they do comes from here.
 */
class Legion
{
    /* How a blow of a monster lands: into the ground, all around, or with the foot */
    private static final int SLAM = 0;
    private static final int SWEEP = 1;
    private static final int KICK = 2;

    static final int SMASH_CONTACT = 18;
    private static final int SMASH_LENGTH = 38;
    private static final int ROAR_LENGTH = 56;
    private static final int STRIKE_LEAD = 7;
    /** For how long a horse goes on alone */
    static final int RUNAWAY = 70;

    private final FightSimulation fight;

    Legion(FightSimulation fight)
    {
        this.fight = fight;
    }

    private FightInput.Side own(Fighter fighter)
    {
        return this.fight.input.sides[fighter.side];
    }

    private int tick()
    {
        return this.fight.tick;
    }

    /** What someone is, for as long as they live. Nothing random is asked for when there is nothing of this. */
    void enlist(Fighter fighter)
    {
        FightInput.Side own = this.own(fighter);

        fighter.boss = false;
        fighter.mounted = false;
        fighter.spared = false;
        fighter.doomed = false;
        fighter.roared = false;
        fighter.spell = Spell.NONE;
        fighter.domeUntil = 0;
        fighter.hopUntil = 0;
        fighter.gait = 0D;
        fighter.horseUntil = 0;

        if (this.fight.input.style != FightInput.BATTLE) return;

        if (fighter.index < own.bosses)
        {
            fighter.boss = true;
            fighter.weapon = Weapon.CLUB;
            fighter.pace = 1D;
            fighter.health = (int) Math.round((95D - 78D * this.fight.getPace()) * (this.fight.getLuck(fighter.side) > 2D ? 0.6D : 1D));

            return;
        }

        if (own.mages > 0D && fighter.random() < own.mages)
        {
            fighter.weapon = Weapon.STAFF;

            return;
        }

        if (own.riders > 0D && fighter.weapon != Weapon.STAFF && fighter.random() < own.riders)
        {
            fighter.mounted = true;
            fighter.heading = FightSimulation.getYaw(this.fight.getDirX(fighter.side), this.fight.getDirZ(fighter.side));

            if (own.weapon == Weapon.MIXED) fighter.weapon = fighter.random() < 0.55D ? Weapon.SPEAR : Weapon.SWORD;
        }
    }

    /** Riders on the flanks, and the big ones in front; null for everyone else. */
    double[] getPlace(Fighter fighter)
    {
        if (!fighter.boss && !fighter.mounted) return null;

        FightInput.Side own = this.own(fighter);
        int number = 0;
        int count = 0;

        for (Fighter other : this.fight.sides.get(fighter.side))
        {
            if (other.boss != fighter.boss || other.mounted != fighter.mounted) continue;
            if (other.index < fighter.index) number += 1;

            count += 1;
        }

        double dirX = this.fight.getDirX(fighter.side);
        double dirZ = this.fight.getDirZ(fighter.side);
        double across;
        double back;

        if (fighter.boss)
        {
            across = (number - (count - 1) / 2D) * 6D;
            back = -3.2D;
        }
        else if (count >= this.fight.sides.get(fighter.side).size())
        {
            /* Nobody but riders */
            int columns = Math.max(1, (int) (this.fight.input.width / 1.9D));
            int row = number / columns;

            across = (number % columns - (Math.min(columns, count - row * columns) - 1) / 2D) * 1.9D;
            back = row * 3.4D;
        }
        else
        {
            int place = number / 2;

            across = (number % 2 == 0 ? 1D : -1D) * (this.fight.input.width / 2D + 1.8D + place % 3 * 1.9D);
            back = place / 3 * 3.4D;
        }

        back += (fighter.getTrait(70) - 0.5D) * 0.7D;

        return new double[] {own.x - dirX * back - dirZ * across, own.z - dirZ * back + dirX * across};
    }

    /** @return whether that was all there is to decide */
    boolean decide(Fighter fighter)
    {
        if (fighter.mounted) return this.ride(fighter);
        if (fighter.boss) return this.smash(fighter);

        return false;
    }

    /** What goes on without anybody deciding about it. */
    void live(Fighter fighter)
    {
        fighter.prevHop = fighter.hop;
        fighter.hop = 0F;

        if (this.tick() < fighter.hopUntil && this.tick() >= fighter.hopFrom)
        {
            double at = (this.tick() + 1 - fighter.hopFrom) / (double) Math.max(1, fighter.hopUntil - fighter.hopFrom);

            /* Starts where it sat, and comes down on the ground */
            fighter.hop = (float) (fighter.hopBase * (1D - at) + fighter.hopHigh * 4D * at * (1D - at));
        }

        if (this.tick() < fighter.horseUntil)
        {
            double yaw = Math.toRadians(fighter.horseYaw);
            double speed = Math.max(0.24D, fighter.horseSpeed);
            double x = fighter.horseX - Math.sin(yaw) * speed;
            double z = fighter.horseZ + Math.cos(yaw) * speed;
            double floor = this.fight.ground.step(x, fighter.horseY, z);

            fighter.prevHorseX = fighter.horseX;
            fighter.prevHorseY = fighter.horseY;
            fighter.prevHorseZ = fighter.horseZ;
            fighter.prevHorseYaw = fighter.horseYaw;
            fighter.prevGallop = fighter.gallop;

            if (Double.isNaN(floor)) fighter.horseYaw += 19F;
            else
            {
                fighter.horseX = x;
                fighter.horseY += Math.max(-0.6D, Math.min(0.5D, floor - fighter.horseY));
                fighter.horseZ = z;
                fighter.gallop += speed / getStride(speed);
            }
        }
    }

    /** How far a horse gets with all four legs, at given speed in blocks per tick. */
    static double getStride(double speed)
    {
        return speed < 0.13D ? 1.7D : 1.7D + Math.min(2.5D, (speed - 0.13D) * 8.5D);
    }

    private static double wrap(double angle)
    {
        return FightSimulation.wrap(angle);
    }

    /* Riders */

    private boolean ride(Fighter fighter)
    {
        FightSimulation fight = this.fight;
        FightInput input = fight.input;
        FightInput.Side own = this.own(fighter);
        double top = input.runSpeed * 1.75D / 20D * fighter.pace;
        double wanted = fighter.heading;
        double speed = top;
        boolean striking = fighter.mode == CrowdMode.MOUNT_HIT && this.tick() < fighter.until;
        Fighter foe = null;

        fight.wishMode = striking ? CrowdMode.MOUNT_HIT : CrowdMode.MOUNT;

        if (own.retreat)
        {
            double dirX = fight.getDirX(fighter.side);
            double dirZ = fight.getDirZ(fighter.side);

            wanted = FightSimulation.getYaw(-dirX, -dirZ);
            fighter.leaving = (own.x - fighter.x) * dirX + (own.z - fighter.z) * dirZ > 14D;
        }
        else if (!input.fighting)
        {
            double[] place = this.getPlace(fighter);
            double distance = Math.hypot(place[0] - fighter.x, place[1] - fighter.z);

            fight.wishMode = CrowdMode.RIDE;

            if (distance > (fighter.gait > 0.03D ? 0.35D : 1.2D))
            {
                wanted = FightSimulation.getYaw(place[0] - fighter.x, place[1] - fighter.z);
                speed = Math.min(top, 0.05D + distance * 0.05D);
            }
            else
            {
                wanted = FightSimulation.getYaw(fight.getDirX(fighter.side), fight.getDirZ(fighter.side));
                speed = 0D;
            }
        }
        else
        {
            foe = this.findPrey(fighter);

            if (foe == null)
            {
                speed = 0D;
                fight.wishMode = CrowdMode.RIDE;
            }
            else
            {
                double dx = foe.x - fighter.x;
                double dz = foe.z - fighter.z;
                double distance = Math.hypot(dx, dz);
                double heading = Math.toRadians(fighter.heading);
                /* A bit to their left, so that there is room for the weapon */
                double toX = dx + Math.cos(heading) * 0.75D;
                double toZ = dz + Math.sin(heading) * 0.75D;
                double angle = wrap(FightSimulation.getYaw(toX, toZ) - fighter.heading);

                /* There's no turning on the spot: right through them, and around further away */
                if (Math.abs(angle) < 70D || distance > 10D) wanted = fighter.heading + angle;
                if (Math.abs(angle) > 40D) speed = top * 0.66D;

                if (!striking && this.tick() >= fighter.nextAttack) this.tilt(fighter, foe, distance);

                /* Whoever is on the side that loses doesn't get past everybody */
                if (fight.getLuck(fighter.side) > 1.2D && distance < 2.8D && fighter.reaction == null && !foe.boss && !foe.mounted && this.tick() >= foe.until && foe.reaction == null && foe.weapon != Weapon.BOW && foe.weapon != Weapon.STAFF) fight.strike(foe, fighter, Math.max(0.1D, distance));
            }

            this.trample(fighter);
        }

        /* Around walls, whatever it takes */
        double ahead = Math.toRadians(fighter.heading);

        if (Double.isNaN(fight.ground.step(fighter.x - Math.sin(ahead) * 1.6D, fighter.y, fighter.z + Math.cos(ahead) * 1.6D)))
        {
            wanted = fighter.heading + 90D;
            speed = top * 0.4D;
        }

        fighter.heading += Math.max(-7D, Math.min(7D, wrap(wanted - fighter.heading) * 0.3D)) * (speed > 0D || fighter.gait > 0.02D ? 1D : 0.5D);
        fighter.gait += Math.max(-0.035D, Math.min(0.016D, speed - fighter.gait));

        if (fighter.gait < 0.004D) fighter.gait = 0D;

        double heading = Math.toRadians(fighter.heading);

        /* They keep away from each other as well */
        double side = 0D;

        for (Fighter other : fight.sides.get(fighter.side))
        {
            if (other == fighter || !other.mounted || other.hiddenUntil != 0) continue;

            double dx = fighter.x - other.x;
            double dz = fighter.z - other.z;
            double distance = Math.hypot(dx, dz);

            if (distance < 2D && distance > 0.01D) side += (dx * -Math.cos(heading) + dz * -Math.sin(heading)) / distance * (2D - distance) * 0.05D;
        }

        fight.wishX = -Math.sin(heading) * fighter.gait - Math.cos(heading) * side;
        fight.wishZ = Math.cos(heading) * fighter.gait - Math.sin(heading) * side;
        fight.limit = Math.max(0.02D, fighter.gait);
        fight.face = fighter.heading;
        fighter.prevGallop = fighter.gallop;
        fighter.gallop += fighter.gait / getStride(fighter.gait);

        return true;
    }

    /** Whoever is the easiest to get to without turning around. */
    private Fighter findPrey(Fighter fighter)
    {
        List<Fighter> others = this.fight.sides.get(1 - fighter.side);
        Fighter last = fighter.foe < 0 || fighter.foe >= others.size() ? null : others.get(fighter.foe);
        boolean good = last != null && last.hiddenUntil == 0 && !last.down && !last.leaving;

        if (good && this.tick() < fighter.refoe) return last;

        double best = Double.MAX_VALUE;
        Fighter found = null;

        for (Fighter other : others)
        {
            if (other.hiddenUntil != 0 || other.down || other.leaving || other.fade < 0.5F) continue;

            double dx = other.x - fighter.x;
            double dz = other.z - fighter.z;
            double distance = Math.hypot(dx, dz);
            double angle = Math.abs(wrap(FightSimulation.getYaw(dx, dz) - fighter.heading));
            double score = distance + angle * (distance < 10D ? 0.22D : 0.06D) + (other.boss ? 6D : 0D) + other.getTrait(71) * 3D;

            if (score < best)
            {
                best = score;
                found = other;
            }
        }

        fighter.foe = found == null ? -1 : found.index;
        fighter.refoe = this.tick() + 14 + (int) (fighter.getTrait(72) * 10D);

        return found;
    }

    /** Strike in passing, early enough for the blow to land when they meet. */
    private void tilt(Fighter fighter, Fighter foe, double distance)
    {
        double heading = Math.toRadians(fighter.heading);
        double lead = fighter.gait * STRIKE_LEAD;
        double reach = fighter.weapon == Weapon.SPEAR ? 2.2D : 1.5D;
        Fighter best = null;
        double closest = Double.MAX_VALUE;

        if (fighter.gait < 0.12D || distance > 9D) return;

        for (Fighter other : this.fight.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil != 0 || other.down || other.leaving || other.reaction != null) continue;

            double dx = other.x - fighter.x;
            double dz = other.z - fighter.z;
            double along = dx * -Math.sin(heading) + dz * Math.cos(heading);
            double across = Math.abs(dx * Math.cos(heading) + dz * Math.sin(heading));

            if (across > 1.5D + (other.boss ? 1D : 0D) || along < lead * 0.7D || along > lead + reach) continue;

            double score = Math.abs(along - lead - reach * 0.5D) + across - (other == foe ? 0.5D : 0D);

            if (score < closest)
            {
                closest = score;
                best = other;
            }
        }

        if (best == null) return;

        double dx = best.x - fighter.x;
        double dz = best.z - fighter.z;
        double length = Math.max(0.01D, Math.hypot(dx, dz));
        int contact = this.tick() + STRIKE_LEAD;

        this.fight.begin(fighter, CrowdMode.MOUNT_HIT, 0, 16);
        this.fight.wishMode = CrowdMode.MOUNT_HIT;
        fighter.opponent = best.index;
        fighter.nextAttack = this.tick() + 17 + (int) fighter.random(0D, 8D);
        fighter.refoe = this.tick();

        double fatal = (0.3D + 0.5D * this.fight.getPace()) * this.fight.getLuck(best.side);
        double random = fighter.random();

        if (random < fatal) this.fling(fighter, best, contact, -Math.sin(heading), Math.cos(heading), 1.6D + fighter.gait * 2.5D, 0.45D, true);
        else if (best.until <= contact) this.fight.answer(fighter, best, random < fatal + 0.3D ? CrowdMode.DODGE : best.weapon.canBlock() ? CrowdMode.BLOCK : CrowdMode.HURT, contact, dx / length, dz / length);

        /* Those who have to lose are in for a surprise */
        double luck = this.fight.getLuck(fighter.side);

        if (luck > 1.05D && fighter.reaction == null && fighter.random() < Math.min(0.65D, (luck - 1D) * 0.3D)) this.fight.answer(best, fighter, CrowdMode.FALL, contact + 1, -dx / length, -dz / length);
    }

    /** Those who stand right in the way of a horse. */
    private void trample(Fighter fighter)
    {
        if (fighter.gait < 0.2D) return;

        double heading = Math.toRadians(fighter.heading);

        for (Fighter other : this.fight.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil != 0 || other.down || other.boss || other.mounted || other.reaction != null) continue;

            double dx = other.x - fighter.x;
            double dz = other.z - fighter.z;
            double along = dx * -Math.sin(heading) + dz * Math.cos(heading);
            double across = dx * Math.cos(heading) + dz * Math.sin(heading);

            if (along < 0D || along > 1.5D || Math.abs(across) > 0.62D) continue;

            double side = across < 0D ? -0.7D : 0.7D;
            boolean dies = fighter.random() < (0.15D + 0.5D * this.fight.getPace()) * this.fight.getLuck(other.side);

            this.fling(fighter, other, this.tick() + 1, -Math.sin(heading) + Math.cos(heading) * side, Math.cos(heading) + Math.sin(heading) * side, 1.5D + fighter.gait * 1.5D, 0.5D, dies);
        }
    }

    /** Off the horse, which goes on without its rider. */
    void dismount(Fighter fighter)
    {
        fighter.mounted = false;
        fighter.horseX = fighter.prevHorseX = fighter.x;
        fighter.horseY = fighter.prevHorseY = fighter.y;
        fighter.horseZ = fighter.prevHorseZ = fighter.z;
        fighter.horseYaw = fighter.prevHorseYaw = (float) fighter.heading;
        fighter.horseSpeed = Math.max(0.2D, fighter.gait);
        fighter.horseUntil = this.tick() + RUNAWAY;
        fighter.hopFrom = this.tick();
        fighter.hopUntil = this.tick() + 12;
        fighter.hopBase = 0.95D;
        fighter.hopHigh = Math.max(fighter.hopHigh * (fighter.hopUntil > this.tick() ? 1D : 0D), 0.25D);
    }

    /* Monsters */

    /** Through the air, and flat on the ground. Those who don't die of it get up again. */
    private void fling(Fighter by, Fighter foe, int contact, double dx, double dz, double far, double high, boolean dies)
    {
        /* Not all of them on the same heap */
        double turn = (foe.getTrait(75) - 0.5D) * 1.1D;
        double turned = dx * Math.cos(turn) - dz * Math.sin(turn);

        dz = dz * Math.cos(turn) + dx * Math.sin(turn);
        dx = turned;
        far *= 0.65D + foe.getTrait(76) * 0.75D;

        double length = Math.max(0.01D, Math.hypot(dx, dz));

        this.fight.answer(by, foe, CrowdMode.FALL, contact, dx / length, dz / length);

        if (foe.boss) return;

        foe.spared = !dies || this.fight.getLuck(foe.side) <= 0D;

        if (foe.mounted) return;

        foe.reactTake = 0;
        this.fight.push(foe, dx / length * far, dz / length * far, contact, 13);
        foe.hopFrom = contact;
        foe.hopUntil = contact + 13;
        foe.hopBase = 0D;
        foe.hopHigh = high;
    }

    private boolean smash(Fighter fighter)
    {
        FightSimulation fight = this.fight;

        if (this.own(fighter).retreat || !fight.input.fighting) return false;

        if (this.tick() < fighter.until)
        {
            fight.wishMode = fighter.mode;

            List<Fighter> others = fight.sides.get(1 - fighter.side);

            /* Once the club comes down, there's no going back */
            if (fighter.mode == CrowdMode.ATTACK && this.tick() < fighter.modeStart + 11 && fighter.opponent >= 0 && fighter.opponent < others.size())
            {
                Fighter other = others.get(fighter.opponent);

                fight.face = FightSimulation.getYaw(other.x - fighter.x, other.z - fighter.z);
            }

            if (fighter.mode == CrowdMode.ATTACK && this.tick() == fighter.modeStart + SMASH_CONTACT - 1) this.land(fighter);

            return true;
        }

        Fighter foe = fight.findFoe(fighter);

        if (foe == null) return false;

        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.01D, Math.hypot(dx, dz));

        fight.face = FightSimulation.getYaw(dx, dz);

        if (!fighter.roared)
        {
            fighter.roared = true;
            fight.begin(fighter, CrowdMode.ROAR, 0, ROAR_LENGTH);
            fight.wishMode = CrowdMode.ROAR;

            return true;
        }

        if (distance > (fighter.mode.moving ? 2.9D : 3.6D))
        {
            boolean far = distance > 9D;

            fight.goTo(foe.x, foe.z, fighter, far ? fight.input.runSpeed * 0.8D : fight.input.walkSpeed * 1.35D, far ? CrowdMode.CHARGE : CrowdMode.STEP);

            return true;
        }

        if (this.tick() < fighter.nextAttack) return true;

        int near = 0;

        for (Fighter other : fight.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil == 0 && !other.down && Math.hypot(other.x - fighter.x, other.z - fighter.z) < 4.6D) near += 1;
        }

        double random = fighter.random();
        int take = near > 3 ? random < 0.55D ? SWEEP : random < 0.9D ? SLAM : KICK : random < 0.3D ? KICK : random < 0.55D ? SWEEP : SLAM;

        fighter.opponent = foe.index;
        fight.begin(fighter, CrowdMode.ATTACK, take, SMASH_LENGTH);
        fight.wishMode = CrowdMode.ATTACK;
        fighter.nextAttack = fighter.until + 4 + (int) (fighter.random(0D, 24D) * (1.5D - fight.getPace()));

        return true;
    }

    /** Everyone who is where the club comes down, or where it goes along. */
    private void land(Fighter fighter)
    {
        double yaw = Math.toRadians(fighter.yaw);
        double frontX = -Math.sin(yaw);
        double frontZ = Math.cos(yaw);
        double x = fighter.x + frontX * 3.1D;
        double z = fighter.z + frontZ * 3.1D;
        int contact = this.tick() + 1;

        fighter.shotTick = contact;
        fighter.shotFlight = fighter.take;
        fighter.shotX = fighter.take == SLAM ? x : fighter.x + frontX * 1.6D;
        fighter.shotY = fighter.y;
        fighter.shotZ = fighter.take == SLAM ? z : fighter.z + frontZ * 1.6D;

        for (Fighter other : this.fight.sides.get(1 - fighter.side))
        {
            if (other.hiddenUntil != 0 || other.down) continue;

            double dx = other.x - fighter.x;
            double dz = other.z - fighter.z;
            double distance = Math.max(0.01D, Math.hypot(dx, dz));
            double front = (dx * frontX + dz * frontZ) / distance;
            boolean hit = switch (fighter.take)
            {
                case SLAM -> Math.hypot(other.x - x, other.z - z) < 2.5D;
                case SWEEP -> distance < 4.7D && front > 0.1D;
                default -> distance < 3.8D && front > 0.72D;
            };

            if (!hit || Math.abs(other.y - fighter.y) > 2.5D) continue;

            double fatal = (0.2D + 0.45D * this.fight.getPace()) * this.fight.getLuck(other.side);
            boolean dies = fighter.random() < fatal;
            double weight = fighter.random(0.8D, 1.25D);

            switch (fighter.take)
            {
                /* Away from where it came down */
                case SLAM -> this.fling(fighter, other, contact, other.x - x + frontX * 0.4D, other.z - z + frontZ * 0.4D, 3D * weight, 1.25D * weight, dies);
                /* Along with the club, from its right to its left */
                case SWEEP -> this.fling(fighter, other, contact + (int) ((1D - (dx * -frontZ + dz * frontX) / distance) * 1.5D), dx / distance * 0.75D + frontZ * 0.8D, dz / distance * 0.75D - frontX * 0.8D, 4.6D * weight, 1.35D * weight, dies);
                default -> this.fling(fighter, other, contact, dx, dz, 6.4D * weight, 1.8D * weight, dies);
            }
        }
    }

    /** What a blow does to those who don't fall over that easily; returns whether it was one of them. */
    boolean takes(Fighter fighter, Fighter foe, CrowdMode reaction, int contact)
    {
        if (foe.boss)
        {
            foe.hitTick = contact;
            foe.hitKind = Fighter.HIT_LANDED;
            foe.health -= fighter.weapon == Weapon.STAFF ? 4 : fighter.mounted ? 3 : fighter.boss ? 9 : 1;

            if (foe.health <= 0 && this.fight.input.outcome != FightInput.FIRST_WINS + foe.side)
            {
                foe.reaction = CrowdMode.FALL;
                foe.reactTo = fighter.index;
                foe.reactAt = contact;
                foe.reactTake = 0;
                foe.until = Math.max(foe.until, contact);
            }
            else if (foe.health % 9 == 0 && foe.mode != CrowdMode.ATTACK && foe.mode != CrowdMode.ROAR && foe.reaction == null)
            {
                foe.reaction = CrowdMode.HURT;
                foe.reactTo = fighter.index;
                foe.reactAt = contact;
                foe.reactTake = 0;
            }

            return true;
        }

        if (foe.mounted && reaction != CrowdMode.FALL)
        {
            /* High up, and gone in no time */
            foe.hitTick = contact;
            foe.hitKind = Fighter.HIT_BLOCKED;

            return true;
        }

        return false;
    }

    /* Magic */

    /** Keeps its distance, and takes its time. */
    void cast(Fighter fighter, Fighter foe, double distance)
    {
        if (distance > 14D)
        {
            this.fight.goTo(foe.x, foe.z, fighter, this.fight.input.runSpeed * 0.8D, CrowdMode.CHARGE);

            return;
        }

        if (this.tick() < fighter.nextAttack) return;

        int magic = this.own(fighter).magic;
        double random = fighter.random();
        double which = fighter.random();
        int spell = magic >= Spell.FIRE && magic <= Spell.LIGHTNING ? magic : fighter.getTrait(73) < 0.4D ? Spell.FIRE : fighter.getTrait(73) < 0.7D ? Spell.LIGHTNING : Spell.ICE;

        /* Most of them have a favourite, but not all of the time */
        if (magic == 0 && which < 0.3D) spell = 1 + (int) (which * 10D);

        boolean helps = magic == 0 || magic == Spell.HEAL;

        if (helps && random < (magic == Spell.HEAL ? 1D : 0.3D) && this.findFallen(fighter) != null) spell = Spell.HEAL;
        else if (helps && random > (magic == Spell.HEAL ? 0.2D : 0.84D) && !this.isShielded(fighter.side, fighter.x, fighter.z, this.tick() + 40)) spell = Spell.SHIELD;

        fighter.spell = spell;
        fighter.opponent = foe.index;
        this.fight.begin(fighter, CrowdMode.SHOOT, spell == Spell.FIRE ? 0 : spell == Spell.ICE ? 2 : 1, Spell.LENGTH);
        this.fight.wishMode = CrowdMode.SHOOT;
        fighter.nextAttack = fighter.until + 16 + (int) (fighter.random(0D, 44D) * (1.5D - this.fight.getPace()));
    }

    private Fighter findFallen(Fighter fighter)
    {
        Fighter found = null;
        double best = 11D;

        for (Fighter other : this.fight.sides.get(fighter.side))
        {
            if (other.hiddenUntil != 0 || !other.down || other.boss || other.spared || other.fade < 1F || this.tick() < other.downAt + 20) continue;

            double distance = Math.hypot(other.x - fighter.x, other.z - fighter.z);

            if (distance < best)
            {
                best = distance;
                found = other;
            }
        }

        return found;
    }

    /** Whether nothing gets through to this place from the outside. */
    boolean isShielded(int side, double x, double z, int when)
    {
        return this.getDome(side, x, z, when) != null;
    }

    private Fighter getDome(int side, double x, double z, int when)
    {
        for (Fighter other : this.fight.sides.get(side))
        {
            if (other.domeUntil > when && other.hiddenUntil == 0 && Math.hypot(other.domeX - x, other.domeZ - z) < Spell.DOME) return other;
        }

        return null;
    }

    /** Into the dome, when there is one around whoever it was meant for. */
    boolean isStopped(Fighter fighter, Fighter foe, int flight)
    {
        Fighter dome = this.getDome(foe.side, foe.x, foe.z, this.tick() + flight);

        if (dome == null || Math.hypot(fighter.x - dome.domeX, fighter.z - dome.domeZ) < Spell.DOME) return false;

        double dx = fighter.x - foe.x;
        double dz = fighter.z - foe.z;
        double length = Math.max(0.01D, Math.hypot(dx, dz));
        double at = 0D;

        while (at < length && Math.hypot(foe.x + dx / length * at - dome.domeX, foe.z + dz / length * at - dome.domeZ) < Spell.DOME - 0.1D) at += 0.1D;

        fighter.shotX = foe.x + dx / length * at;
        fighter.shotY = foe.y + 1.2D;
        fighter.shotZ = foe.z + dz / length * at;
        dome.domeHit = this.tick() + flight;
        dome.domeHitX = fighter.shotX;
        dome.domeHitY = fighter.shotY;
        dome.domeHitZ = fighter.shotZ;

        return true;
    }

    /** Out of the staff it comes. */
    void release(Fighter fighter)
    {
        List<Fighter> others = this.fight.sides.get(1 - fighter.side);

        if (fighter.spell == Spell.SHIELD)
        {
            fighter.domeFrom = this.tick();
            fighter.domeUntil = this.tick() + Spell.DOME_TICKS;
            fighter.domeX = fighter.x;
            fighter.domeY = fighter.y;
            fighter.domeZ = fighter.z;

            return;
        }

        if (fighter.spell == Spell.HEAL)
        {
            Fighter friend = this.findFallen(fighter);

            fighter.shotTick = this.tick();
            fighter.shotFlight = 1;
            fighter.shotHits = friend != null;

            if (friend == null) return;

            fighter.shotX = friend.x;
            fighter.shotY = friend.y;
            fighter.shotZ = friend.z;
            friend.spared = true;
            /* As if it had been there for long enough */
            friend.downAt = this.tick() - 58;

            return;
        }

        if (fighter.opponent < 0 || fighter.opponent >= others.size()) return;

        Fighter foe = others.get(fighter.opponent);

        if (foe.hiddenUntil != 0) return;

        double dx = foe.x - fighter.x;
        double dz = foe.z - fighter.z;
        double distance = Math.max(0.1D, Math.hypot(dx, dz));
        double fatal = (0.25D + 0.55D * this.fight.getPace()) * this.fight.getLuck(foe.side);
        int flight = fighter.spell == Spell.LIGHTNING ? 1 : Math.max(4, (int) Math.round(distance / (fighter.spell == Spell.FIRE ? 0.85D : 1.15D)));
        int landing = this.tick() + flight;

        this.fight.send(fighter, foe, flight, true, 0.5D);
        fighter.shotFromX = fighter.x - Math.sin(Math.toRadians(fighter.yaw)) * 1.7D;
        fighter.shotFromY = fighter.y + 1.45D;
        fighter.shotFromZ = fighter.z + Math.cos(Math.toRadians(fighter.yaw)) * 1.7D;
        fighter.chained = 0;

        if (this.isStopped(fighter, foe, flight))
        {
            fighter.shotHits = false;

            return;
        }

        switch (fighter.spell)
        {
            case Spell.FIRE ->
            {
                fighter.shotY = foe.y + 0.6D;

                for (Fighter other : others)
                {
                    if (other.hiddenUntil != 0 || other.down || other.reaction != null && other.reactAt < landing) continue;

                    double ox = other.x + other.velocityX * flight - fighter.shotX;
                    double oz = other.z + other.velocityZ * flight - fighter.shotZ;
                    double off = Math.hypot(ox, oz);

                    if (off > Spell.BLAST + (other.boss ? 1D : 0D)) continue;

                    double near = 1D - off / (Spell.BLAST + 1D);

                    if (off < 1.5D || fighter.random() < 0.6D) this.fling(fighter, other, landing, ox + dx / distance * 0.3D, oz + dz / distance * 0.3D, 1.2D + near * 2.2D, 0.35D + near * 0.9D, fighter.random() < fatal);
                    else if (other.until <= landing) this.fight.answer(fighter, other, CrowdMode.HURT, landing, ox / Math.max(0.1D, off), oz / Math.max(0.1D, off));
                }
            }
            case Spell.ICE ->
            {
                for (Fighter other : others)
                {
                    if (other.hiddenUntil != 0 || other.down || other.reaction != null) continue;

                    double off = Math.hypot(other.x - foe.x, other.z - foe.z);

                    if (other != foe && (off > 1.7D || fighter.random() < 0.4D)) continue;

                    if (other.boss || other.mounted)
                    {
                        this.fight.answer(fighter, other, other.mounted && fighter.random() < fatal ? CrowdMode.FALL : CrowdMode.HURT, landing, dx / distance, dz / distance);

                        continue;
                    }

                    this.fight.answer(fighter, other, CrowdMode.FROZEN, landing, 0D, 0D);
                    other.doomed = fighter.random() < fatal && this.fight.getLuck(other.side) > 0D;
                }
            }
            default ->
            {
                Fighter last = foe;

                this.shock(fighter, foe, landing, dx / distance, dz / distance, fatal);

                /* And on to those next to them */
                for (int i = 0; i < 2; i++)
                {
                    Fighter next = null;
                    double best = 4.5D;

                    for (Fighter other : others)
                    {
                        if (other == foe || other.hiddenUntil != 0 || other.down || other.reaction != null) continue;

                        double off = Math.hypot(other.x - last.x, other.z - last.z);

                        if (off < best)
                        {
                            best = off;
                            next = other;
                        }
                    }

                    if (next == null) break;

                    fighter.chained = i + 1;

                    if (i == 0)
                    {
                        fighter.chainX = next.x;
                        fighter.chainY = next.y + 1.1D;
                        fighter.chainZ = next.z;
                    }
                    else
                    {
                        fighter.chain2X = next.x;
                        fighter.chain2Y = next.y + 1.1D;
                        fighter.chain2Z = next.z;
                    }

                    this.shock(fighter, next, landing + 1 + i, dx / distance, dz / distance, fatal * 0.7D);
                    last = next;
                }
            }
        }
    }

    private void shock(Fighter fighter, Fighter foe, int contact, double dx, double dz, double fatal)
    {
        if (foe.down || foe.reaction != null && foe.reactAt <= contact) return;

        if (fighter.random() < Math.max(0.35D, fatal)) this.fling(fighter, foe, contact, dx, dz, 1.1D, 0.5D, fighter.random() < fatal);
        else this.fight.answer(fighter, foe, CrowdMode.HURT, contact, dx, dz);
    }
}
