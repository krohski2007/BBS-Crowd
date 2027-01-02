package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.FightCovers;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.FightSimulation;
import krohski.bbscrowd.sim.Fighter;
import krohski.bbscrowd.sim.Ground;
import krohski.bbscrowd.sim.ModeLog;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Draws a fight: both sides, what they shoot with, and what they hide behind. */
public class FightFormRenderer extends StageRenderer<FightForm, FightInput> implements People
{
    /** What the numbers of the second side start with */
    private static final int SIDE = 1000;

    private static final int[] COLORS = {0xe0493d, 0x4c86e8, 0x57b56b, 0xf2c14b, 0x9a6bd6, 0x5c5f68, 0xf2f0ea, 0x2fc4b2};
    private static final int HURT = OverlayTexture.packUv(OverlayTexture.getU(0F), OverlayTexture.getV(true));

    /** Both sides, and the police */
    private final List<List<CrowdBody>> bodies = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private final List<VehicleBody> cars = new ArrayList<>();
    private final Doorways doorways = new Doorways();
    private final ModelForm[] props = {createProp("crate"), createProp("crates"), createProp("barrel"), createProp("sandbags")};
    private final ModelForm arrow = Weapons.create("weapons", "arrow", "arrow");
    private final ModelForm[] thrown = {Weapons.create("items", "bottle", "bottle_green"), Weapons.create("items", "tankard", "tankard"), Weapons.create("props", "stool", "stool")};
    private final Map<Integer, Steed> steeds = new HashMap<>();
    private final Ruins ruins = new Ruins();
    private final StubEntity stub = new StubEntity();
    private final Joints joints = new Joints();
    private int key;

    public FightFormRenderer(FightForm form)
    {
        super(form);
    }

    private static ModelForm createProp(String name)
    {
        return Weapons.create("props", name, name);
    }

    public static int getColor(int color)
    {
        return COLORS[Math.floorMod(color, COLORS.length)];
    }

    @Override
    protected Act<FightInput> createAct()
    {
        return new FightSimulation();
    }

    @Override
    protected FightInput createInput()
    {
        return new FightInput();
    }

    @Override
    protected FightInput readForm(FightForm form, Matrix4f frame, double x, double y, double z)
    {
        return CrowdInputs.read(form, frame, x, y, z);
    }

    @Override
    protected int getLiveKey()
    {
        int key = this.form.seed.get();

        for (FightForm.Side side : this.form.sides) key = key * 31 + Math.round(side.riders.get() * 100F) + Math.round(side.mages.get() * 100F) * 101 + side.bosses.get() * 7 + side.magic.get() * 3;
        for (int value : new int[] {this.form.things.get() ? 1 : 0, this.form.style.get(), this.form.outcome.get(), this.form.sides[0].weapon.get(), this.form.sides[1].weapon.get(), this.form.covers.get(), Math.round(this.form.warmup.get() * 20F)})
        {
            key = key * 31 + value;
        }

        return key;
    }

    @Override
    protected void findDoors(FightInput input, FightForm form, Matrix4f frame, double x, double y, double z)
    {
        List<Doorways.Marker> markers = CrowdInputs.readDoors(form, frame, x, y, z);

        if (markers.isEmpty() || !form.isOnGround()) return;

        input.doors.addAll(this.doorways.get(this.getWorld(), this.getGround(), markers, List.of(), -1D, (input.sides[0].x + input.sides[1].x) / 2D, (input.sides[0].z + input.sides[1].z) / 2D));
    }

    @Override
    protected void resetBodies()
    {
        this.doorways.reset();

        for (List<CrowdBody> side : this.bodies)
        {
            for (CrowdBody body : side)
            {
                if (body != null) body.reset();
            }
        }
    }

    @Override
    protected void clearBodies()
    {
        for (List<CrowdBody> side : this.bodies) side.clear();

        this.steeds.clear();
    }

    @Override
    protected void renderInUI(UIContext context, int x1, int y1, int x2, int y2)
    {
        CrowdPresets.renderPicture(this.form, CrowdPresets.getPicture(this.form), context, x1, y1, x2, y2);
    }

    @Override
    protected StageFrame createFrame(FormRenderingContext context, boolean film, int tick, float between, double x, double y, double z)
    {
        return new StageFrame(context, film, tick, between, x, y, z, this.isRelative(), this.form.shadows.get(), this.form.renderDistance.get(), this.form.lighting.get());
    }

    /* People */

    @Override
    public List<Person> getPeople(Act<?> act)
    {
        List<Person> people = new ArrayList<>();

        for (int s = 0; s < 3; s++)
        {
            List<Fighter> side = ((FightSimulation) act).getSide(s);

            for (int i = 0; i < side.size(); i++) people.add(new Person(s * SIDE + i, side.get(i)));
        }

        return people;
    }

    @Override
    public ModeLog getLog(Act<?> act, int id)
    {
        return ((FightSimulation) act).getLog(id / SIDE, id % SIDE);
    }

    @Override
    public CrowdBody createBody(int id, CrowdAgent agent)
    {
        return this.createBody(id / SIDE, id % SIDE, People.getGeneration(agent), ((Fighter) agent).weapon);
    }

    @Override
    public float getSizeVariation()
    {
        return this.form.sizeVariation.get();
    }

    @Override
    public float getAnimationSpeed()
    {
        return 1F;
    }

    @Override
    public ValueString getTakenOut()
    {
        return this.form.takenOut;
    }

    /** Both sides with how wide they stand, and an arrow from one to the other. */
    @Override
    protected void renderGuides(MatrixStack stack, FightInput input, double x, double y, double z)
    {
        FightInput.Side a = input.sides[0];
        FightInput.Side b = input.sides[1];
        double distance = Math.hypot(b.x - a.x, b.z - a.z);

        if (distance < 0.1D) return;

        double dirX = (b.x - a.x) / distance;
        double dirZ = (b.z - a.z) / distance;
        BufferBuilder builder = CrowdGuides.begin();

        for (int i = 0; i < 2; i++)
        {
            FightInput.Side side = input.sides[i];
            double way = i == 0 ? 1D : -1D;
            double sx = side.x - x;
            double sy = side.y - y + 0.05D;
            double sz = side.z - z;
            double half = input.width / 2D;
            double reach = Math.max(0.5D, distance / 2D - 1D);
            double tipX = sx + dirX * way * reach;
            double tipZ = sz + dirZ * way * reach;
            double middleY = sy + (input.sides[1 - i].y - side.y) * reach / distance;
            int color = getColor(this.form.sides[i].color.get());

            CrowdGuides.line(builder, stack, sx - dirZ * half, sy, sz + dirX * half, sx + dirZ * half, sy, sz - dirX * half, 0.16F, color, 0.95F);
            CrowdGuides.line(builder, stack, sx, sy, sz, tipX, middleY, tipZ, 0.1F, color, 0.7F);

            for (int s = -1; s <= 1; s += 2)
            {
                CrowdGuides.line(builder, stack, tipX, middleY, tipZ, tipX - dirX * way * 0.7D - dirZ * s * 0.5D, middleY, tipZ - dirZ * way * 0.7D + dirX * s * 0.5D, 0.1F, color, 0.7F);
            }
        }

        CrowdGuides.end(builder);
    }

    @Override
    protected void renderAct(StageFrame frame, Act<?> act)
    {
        FightSimulation fight = (FightSimulation) act;
        FightEffects effects = new FightEffects(frame);
        Glow light = new Glow(frame);
        Magic magic = new Magic(frame, light);
        MatrixStack stack = frame.stack;
        float between = frame.between;
        boolean smooth = this.form.fadeStyle.get() == CrowdForm.FADE_SMOOTH;
        float variation = this.form.sizeVariation.get();
        Set<String> takenOut = People.parse(this.form.takenOut.get());

        if (!frame.picking)
        {
            this.updateBodies(fight);
            this.renderCovers(frame, fight);

            if (this.form.ruins.get() > 0F) this.ruins.render(this, frame, this.form, fight.getInput(), this.form.isOnGround() && frame.film ? this.getGround() : Ground.FLAT, this.form.ruins.get(), light);
        }

        if (!fight.getCars().isEmpty())
        {
            Glow glow = new Glow(frame);
            boolean dark = Sky.isDark(frame, true);

            while (this.cars.size() < fight.getCars().size()) this.cars.add(VehicleBody.create(Vehicle.POLICE, 0, FormFader.createSeed(this.form.seed.get(), this.cars.size(), 7)));
            for (int i = 0; i < fight.getCars().size(); i++) Patrol.render(this, frame, fight.getCars().get(i), this.cars.get(i), glow, smooth, dark, true);

            if (!frame.picking) glow.draw();
        }

        if (frame.film && frame.world != null) Doorways.show(frame.world, fight.getDoors(), fight::isOpen);

        for (int s = 0; s < 3; s++)
        {
            List<Fighter> side = fight.getSide(s);

            for (int i = 0; i < side.size(); i++)
            {
                Fighter fighter = side.get(i);
                float fade = Lerps.lerp(fighter.prevFade, fighter.fade, between);

                if (fighter.weapon == Weapon.BOW && !frame.picking) this.renderArrow(frame, effects, fighter);
                if (!frame.picking && fighter.tossed > 0) this.renderTossed(frame, magic, fighter);
                if (!frame.picking && frame.tick < fighter.horseUntil) this.renderRunaway(frame, fighter, s, smooth);
                if (fighter.hiddenUntil != 0 && fighter.prevFade <= 0F || fade <= 0.02F) continue;
                if (!takenOut.isEmpty() && takenOut.contains(People.getKey(s * SIDE + i, People.getGeneration(fighter)))) continue;

                double x = Lerps.lerp(fighter.prevX, fighter.x, between);
                double floor = Lerps.lerp(fighter.prevY, fighter.y, between);
                double y = floor + Lerps.lerp(fighter.prevHop, fighter.hop, between);
                double z = Lerps.lerp(fighter.prevZ, fighter.z, between);

                frame.push(x, y, z);

                boolean visible = frame.isVisible(fighter.boss ? 6F : fighter.mounted ? 4F : 3F);

                if (frame.picking)
                {
                    if (visible) {
                        float wide = fighter.boss ? 1.3F : 0.35F;

                        CrowdGuides.pickBox(stack, -wide, 0F, -wide, wide, fighter.boss ? 4.6F : fighter.mounted ? 3F : 1.8F, wide);
                    }

                    stack.pop();

                    continue;
                }

                CrowdBody body = this.getBody(s, i, fighter);
                float scale = body.getScale(variation);
                float yaw = Lerps.lerp(fighter.prevYaw, fighter.yaw, between);

                if (this.form.effects.get() && !frame.shadowPass)
                {
                    /* What they shoot may be on screen when they aren't */
                    effects.addShot(fighter, x, y, z, yaw, scale);

                    if (visible && !fighter.boss) effects.addHit(fighter, x, y, z, yaw);

                    magic.add(fighter, x, floor, z, yaw);
                }

                if (!visible)
                {
                    stack.pop();

                    continue;
                }

                if (fighter.mounted)
                {
                    stack.pop();
                    y = floor + this.renderHorse(frame, fighter, this.getSteed(s, i, fighter), x, floor, z, yaw, Lerps.lerp(fighter.prevGallop, fighter.gallop, between), fighter.gait, fade, smooth);

                    if (!frame.shadowPass && this.form.effects.get()) magic.addHooves(x, floor, z, yaw, fighter.gallop, fighter.gait, fighter.index * 7L + s);

                    frame.push(x, y, z);
                }
                else if (y > floor + 0.01D)
                {
                    stack.pop();
                    frame.push(x, floor, z);
                    frame.drawShadow(x, floor, z, 0.5F * scale, fade * fade * 0.7F);
                    stack.pop();
                    frame.push(x, y, z);
                }
                else frame.drawShadow(x, y, z, (fighter.down ? 0.7F : 0.45F) * scale, fade * fade);

                double height = y;

                body.update(fighter, fight.getLog(s, i), frame.tick, 1F, frame.world);
                body.place(x, y, z, yaw, Lerps.lerp(fighter.prevHeadYaw, fighter.headYaw, between), Lerps.lerp(fighter.prevHeadPitch, fighter.headPitch, between));

                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));

                float time = frame.getTime() - fighter.modeStart;

                if ((fighter.mode == CrowdMode.FALL || fighter.mode == CrowdMode.THROWN || fighter.mode == CrowdMode.RISE) && !body.hasAnimation(CrowdMode.FALL)) this.lay(stack, fighter, time);

                stack.scale(scale, scale, scale);

                if (body.getHeld() != null && fighter.weapon == Weapon.BOW) FightEffects.updateBow(body.getHeld(), time, fighter.mode == CrowdMode.SHOOT);
                if (!smooth) body.fader.fade(fade);

                if (body.form instanceof ModelForm || fade > 0.5F)
                {
                    float struck = frame.getTime() - fighter.hitTick;
                    boolean hurt = this.form.effects.get() && fighter.hitKind == Fighter.HIT_LANDED && struck >= 0F && struck < 4F;

                    this.joints.render(frame, body.form, () -> this.renderOne(frame, body.form, body.entity, frame.getLight(x, height, z), hurt ? HURT : frame.context.overlay, smooth && fade < 1F ? mulAlpha(frame.context.color, fade) : frame.context.color));
                }

                stack.pop();
            }
        }

        this.joints.finish(frame);
        effects.draw();
        magic.draw();
    }

    /** @return how high up the rider is */
    private double renderHorse(StageFrame frame, Fighter fighter, Steed steed, double x, double y, double z, float yaw, double around, double speed, float fade, boolean smooth)
    {
        float up = steed.update(around, speed, frame.getTime(), fighter.index * 13L + fighter.side * 5L);
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));

        for (int i = -1; i <= 1; i++)
        {
            frame.push(x - sin * i * 0.6D, y, z + cos * i * 0.6D);
            frame.drawShadow(x - sin * i * 0.6D, y, z + cos * i * 0.6D, 0.55F, fade * fade * 0.7F);
            frame.stack.pop();
        }

        frame.push(x, y, z);
        frame.stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));

        if (!smooth) steed.fader.fade(fade);

        this.renderOne(frame, steed.form, steed.entity, frame.getLight(x, y + 0.5D, z), frame.context.overlay, smooth && fade < 1F ? mulAlpha(frame.context.color, fade) : frame.context.color);
        frame.stack.pop();

        return Steed.SEAT + up;
    }

    /** Its rider is somewhere on the ground. */
    private void renderRunaway(StageFrame frame, Fighter fighter, int side, boolean smooth)
    {
        float between = frame.between;
        float left = fighter.horseUntil - frame.getTime();
        float fade = Math.min(1F, left / 24F);

        if (fade <= 0.02F || fighter.hiddenUntil != 0) return;

        double x = Lerps.lerp(fighter.prevHorseX, fighter.horseX, between);
        double y = Lerps.lerp(fighter.prevHorseY, fighter.horseY, between);
        double z = Lerps.lerp(fighter.prevHorseZ, fighter.horseZ, between);

        frame.push(x, y, z);

        boolean visible = frame.isVisible(4F);

        frame.stack.pop();

        if (visible) this.renderHorse(frame, fighter, this.getSteed(side, fighter.index, fighter), x, y, z, Lerps.lerp(fighter.prevHorseYaw, fighter.horseYaw, between), Lerps.lerp(fighter.prevGallop, fighter.gallop, between), fighter.horseSpeed, fade, smooth);
    }

    private Steed getSteed(int side, int index, Fighter fighter)
    {
        return this.steeds.computeIfAbsent(side * SIDE + index, (key) -> this.form.getOutfit(side) == FightForm.OUTFIT_KNIGHT ? Steed.createWar(this.form.sides[side].color.get(), false) : this.form.getOutfit(side) == FightForm.OUTFIT_SKELETON ? Steed.createWar(0, true) : Steed.createRiding(fighter.index * 7919L + side * 31L + 5L));
    }

    /** A bottle, a mug or a stool, until it hits something. */
    private void renderTossed(StageFrame frame, Magic magic, Fighter fighter)
    {
        float since = frame.getTime() - fighter.shotTick;

        if (since < 0F) return;

        if (since > fighter.shotFlight)
        {
            if (!frame.shadowPass) magic.addPieces(fighter);

            return;
        }

        float at = since / fighter.shotFlight;
        double dx = fighter.shotX - fighter.shotFromX;
        double dy = fighter.shotY - fighter.shotFromY;
        double dz = fighter.shotZ - fighter.shotFromZ;
        ModelForm form = this.thrown[fighter.tossed - 1];

        frame.push(fighter.shotFromX + dx * at, fighter.shotFromY + dy * at + Math.hypot(dx, dz) * 0.3D * at * (1D - at), fighter.shotFromZ + dz * at);
        frame.stack.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(dx, dz)));
        frame.stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(since * 47F));

        if (fighter.tossed == 3) frame.stack.translate(0F, -0.3F, 0F);

        this.stub.setWorld(frame.world);
        this.renderOne(frame, form, this.stub, frame.getLight(fighter.shotFromX, fighter.shotFromY, fighter.shotFromZ), OverlayTexture.DEFAULT_UV, frame.context.color);
        frame.stack.pop();
    }

    /** For those without an animation for it: over they go, all in one piece. */
    private void lay(MatrixStack stack, Fighter fighter, float time)
    {
        float progress = Math.max(0F, Math.min(1F, time / 12F));
        float angle = fighter.mode != CrowdMode.RISE ? progress * progress : 1F - progress;

        stack.translate(0F, 0.12F * angle, 0F);
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90F * angle * (fighter.take == 1 ? 1F : -1F)));
    }

    private void renderArrow(StageFrame frame, FightEffects effects, Fighter fighter)
    {
        if (!this.form.weapons.get() || !effects.pushArrow(fighter)) return;

        if (frame.isVisible(1F))
        {
            this.stub.setWorld(frame.world);
            this.renderOne(frame, this.arrow, this.stub, frame.getLight(fighter.shotX, fighter.shotY + 0.5D, fighter.shotZ), OverlayTexture.DEFAULT_UV, frame.context.color);
        }

        frame.stack.pop();
    }

    private void renderCovers(StageFrame frame, FightSimulation fight)
    {
        this.stub.setWorld(frame.world);

        for (FightCovers.Prop prop : fight.covers.props)
        {
            frame.push(prop.x(), prop.y(), prop.z());

            if (frame.isVisible(2.5F))
            {
                frame.drawShadow(prop.x(), prop.y(), prop.z(), 0.8F, 0.8F);
                frame.stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-prop.yaw()));
                this.renderOne(frame, this.props[prop.kind()], this.stub, frame.getLight(prop.x(), prop.y() + 0.6D, prop.z()), frame.context.overlay, frame.context.color);
            }

            frame.stack.pop();
        }
    }

    /* Looks */

    private void updateBodies(FightSimulation fight)
    {
        int key = this.form.variants.getRevision() * 31 + this.form.seed.get();

        key = key * 31 + CrowdSkins.getRevision();
        key = key * 31 + (this.form.weapons.get() ? 1 : 0);

        for (int i = 0; i < 2; i++)
        {
            key = ((key * 31 + this.form.getOutfit(i)) * 31 + this.form.sides[i].color.get()) * 31 + this.form.sides[i].monster.get();
        }

        if (this.key != key)
        {
            this.key = key;
            this.clearBodies();
        }

        for (int i = 0; i < 3; i++)
        {
            while (this.bodies.get(i).size() < fight.getSide(i).size()) this.bodies.get(i).add(null);
        }
    }

    private CrowdBody getBody(int side, int index, Fighter fighter)
    {
        CrowdBody body = this.bodies.get(side).get(index);
        int generation = People.getGeneration(fighter);

        if (body == null || body.generation != generation || body.weapon != fighter.weapon && fighter.hiddenUntil == 0)
        {
            body = this.createBody(side, index, generation, fighter.weapon);
            this.bodies.get(side).set(index, body);
        }

        return body;
    }

    private CrowdBody createBody(int side, int index, int generation, Weapon weapon)
    {
        if (side == 2)
        {
            ModelForm officer = new ModelForm();

            officer.model.set(CrowdModels.toLight(CrowdModels.WIDE));
            officer.texture.set(new Link(BBSCrowd.MOD_ID, "textures/fighters/police_" + (1 + Math.floorMod(index + this.form.seed.get(), 3)) + ".png"));

            CrowdBody body = new CrowdBody(null, officer, index, generation, FormFader.createSeed(this.form.seed.get(), index, 1000), false, weapon);

            body.color = weapon == Weapon.PISTOL ? 0 : -1;

            return body;
        }

        long seed = FormFader.createSeed(this.form.seed.get() * 2 + side, index, generation);

        if (weapon == Weapon.CLUB)
        {
            String[] monster = FightForm.MONSTERS[this.form.sides[side].monster.get()];
            CrowdBody boss = new CrowdBody(null, Weapons.create("monsters", monster[0], monster[1]), index, generation, seed, false, weapon);

            boss.stature = monster[0].equals("golem") ? 2.8F : 2.5F;
            boss.color = monster[0].equals("golem") || !this.form.weapons.get() ? -1 : 0;

            return boss;
        }

        CrowdVariant variant = CrowdFormRenderer.pickVariant(this.form.variants, seed, side + 1);
        Form form = variant == null ? this.createPerson(side, seed, weapon) : CrowdFormRenderer.dress(variant, seed);
        CrowdBody body = new CrowdBody(variant, form, index, generation, seed, false, weapon);

        body.color = this.form.weapons.get() ? this.form.sides[side].color.get() : -1;

        if (variant == null && this.form.getOutfit(side) == FightForm.OUTFIT_GOBLIN) body.stature = 0.8F;
        if (variant == null && this.form.getOutfit(side) == FightForm.OUTFIT_ORC) body.stature = 1.13F;

        return body;
    }

    private Form createPerson(int side, long seed, Weapon weapon)
    {
        int outfit = this.form.getOutfit(side);

        if (outfit >= FightForm.OUTFIT_GOBLIN) return Costumes.createMonster(outfit, seed);
        if (outfit == FightForm.OUTFIT_WIZARD || weapon == Weapon.STAFF && outfit == FightForm.OUTFIT_KNIGHT) return Costumes.createWizard(this.form.sides[side].color.get(), seed);
        if (outfit == FightForm.OUTFIT_FOLK) return Costumes.createFolk(seed);
        if (outfit == FightForm.OUTFIT_PEOPLE) return CrowdFormRenderer.createPerson(seed);

        ModelForm form = new ModelForm();
        String color = FightForm.COLORS[this.form.sides[side].color.get()];

        form.model.set(CrowdModels.toLight(CrowdModels.WIDE));
        form.texture.set(new Link(BBSCrowd.MOD_ID, "textures/fighters/" + (outfit == FightForm.OUTFIT_KNIGHT ? "knight_" : "gunman_") + color + "_" + (1 + Math.floorMod(seed >> 9, 3L)) + ".png"));

        return form;
    }
}
