package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.CrowdVariants;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAct;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.ModeLog;
import krohski.bbscrowd.sim.Place;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Draws the crowd. */
public class CrowdFormRenderer extends StageRenderer<CrowdForm, CrowdInput> implements People
{
    private final List<CrowdBody> bodies = new ArrayList<>();
    private final Joints joints = new Joints();
    private final Windows windows = new Windows();
    private int revision = -1;
    private int bodySeed;
    private int skins = -1;
    private boolean inStep;
    private int items;
    private int outfit;
    private final Doorways doorways = new Doorways();
    private final Troupe residents = new Troupe();
    private final Map<Integer, ModelForm> furniture = new HashMap<>();
    private final StubEntity stub = new StubEntity();

    public CrowdFormRenderer(CrowdForm form)
    {
        super(form);
    }

    @Override
    protected Act<CrowdInput> createAct()
    {
        return new CrowdAct(0);
    }

    @Override
    protected CrowdInput createInput()
    {
        return new CrowdInput();
    }

    @Override
    protected CrowdInput readForm(CrowdForm form, Matrix4f frame, double x, double y, double z)
    {
        return CrowdInputs.read(form, frame, x, y, z);
    }

    @Override
    protected int getLiveKey()
    {
        return this.form.seed.get() * 31 + this.form.behavior.get();
    }

    @Override
    protected void findDoors(CrowdInput input, CrowdForm form, Matrix4f frame, double x, double y, double z)
    {
        List<Doorways.Marker> markers = CrowdInputs.readDoors(form, frame, x, y, z);
        boolean auto = form.autoDoors.get() && !input.paths.isEmpty();

        if (!input.modern || !form.isOnGround() || markers.isEmpty() && !auto) return;

        input.doors.addAll(this.doorways.get(this.getWorld(), this.getGround(), markers, input.paths, auto ? input.pathWidth / 2D : -1D, input.x, input.z));
    }

    @Override
    protected void resetBodies()
    {
        this.doorways.reset();
        this.residents.reset();

        for (CrowdBody body : this.bodies)
        {
            if (body != null) body.reset();
        }
    }

    @Override
    protected void clearBodies()
    {
        this.bodies.clear();
        this.residents.clear();
    }

    /* People */

    @Override
    public List<Person> getPeople(Act<?> act)
    {
        List<Person> people = new ArrayList<>();
        List<CrowdAgent> agents = ((CrowdAct) act).getAgents();

        for (int i = 0; i < agents.size(); i++) people.add(new Person(i, agents.get(i)));

        return people;
    }

    @Override
    public ModeLog getLog(Act<?> act, int id)
    {
        return ((CrowdAct) act).getLog(id);
    }

    @Override
    public CrowdBody createBody(int id, CrowdAgent agent)
    {
        return this.createBody(id, People.getGeneration(agent));
    }

    @Override
    public float getSizeVariation()
    {
        return this.form.sizeVariation.get();
    }

    @Override
    public float getAnimationSpeed()
    {
        return this.form.animationSpeed.get();
    }

    @Override
    public ValueString getTakenOut()
    {
        return this.form.takenOut;
    }

    /* Drawing */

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

    @Override
    protected void renderGuides(MatrixStack stack, CrowdInput input, double x, double y, double z)
    {
        if (input.behavior == CrowdInput.WANDER || input.behavior == CrowdInput.STAND) return;

        CrowdGuides.renderPaths(stack, input.paths, input.pathWidth, x, y, z);
    }

    @Override
    protected void renderAct(StageFrame frame, Act<?> act)
    {
        CrowdAct crowd = (CrowdAct) act;
        List<CrowdAgent> agents = crowd.getAgents();
        MatrixStack stack = frame.stack;
        float between = frame.between;
        boolean bubbles = frame.film && this.form.bubbles.get() && !frame.shadowPass && !frame.picking;
        List<Runnable> said = new ArrayList<>();
        boolean smooth = this.form.fadeStyle.get() == CrowdForm.FADE_SMOOTH;
        float variation = this.form.sizeVariation.get();
        float speed = this.form.animationSpeed.get();
        Set<String> takenOut = People.parse(this.form.takenOut.get());

        if (!frame.picking) this.updateBodies(agents.size());

        if (frame.film && frame.world != null)
        {
            Doorways.show(frame.world, crowd.simulation.getDoors(), crowd.simulation::isOpen);
            Doorways.hide(frame.world, crowd.simulation.getDoors(), crowd.simulation::isOpen);
        }

        for (int i = 0; i < agents.size(); i++)
        {
            CrowdAgent agent = agents.get(i);
            float fade = Lerps.lerp(agent.prevFade, agent.fade, between);

            /* The next one is just coming: the last one is still there until the tick is over */
            if (agent.hiddenUntil != 0 && agent.prevFade <= 0F || fade <= 0.02F) continue;
            if (!takenOut.isEmpty() && takenOut.contains(People.getKey(i, People.getGeneration(agent)))) continue;

            double x = Lerps.lerp(agent.prevX, agent.x, between);
            double y = Lerps.lerp(agent.prevY, agent.y, between);
            double z = Lerps.lerp(agent.prevZ, agent.z, between);

            frame.push(x, y, z);

            if (!frame.isVisible(2.5F))
            {
                stack.pop();

                continue;
            }

            if (frame.picking)
            {
                CrowdGuides.pickBox(stack, -0.3F, 0F, -0.3F, 0.3F, 1.8F, 0.3F);
                stack.pop();

                continue;
            }

            CrowdBody body = this.getBody(i, agent);
            float scale = body.getScale(variation);
            float yaw = Lerps.lerp(agent.prevYaw, agent.yaw, between);

            frame.drawShadow(x, y, z, 0.45F * scale, fade * fade);

            body.update(agent, crowd.getLog(i), frame.tick, speed, frame.world);
            body.place(x, y, z, yaw, Lerps.lerp(agent.prevHeadYaw, agent.headYaw, between), Lerps.lerp(agent.prevHeadPitch, agent.headPitch, between));

            body.trade(agent, frame.getTime());
            body.hold(agent.mode, frame.getTime(), agent.mode == CrowdMode.WATCH, Lerps.lerp(agent.prevCover, agent.cover, between));
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            stack.scale(scale, scale, scale);

            if (!smooth) body.fader.fade(fade);

            if (body.form instanceof ModelForm || fade > 0.5F)
            {
                this.joints.render(frame, body.form, () -> this.renderOne(frame, body.form, body.entity, frame.getLight(x, y, z), frame.context.overlay, smooth && fade < 1F ? mulAlpha(frame.context.color, fade) : frame.context.color));
            }

            stack.pop();

            String text = bubbles ? CrowdBubbles.getText(agent, frame.tick, this.form.phrases.get()) : null;

            if (text != null)
            {
                said.add(() ->
                {
                    frame.push(x, y, z);
                    CrowdBubbles.render(stack, text, 1.85F * scale, fade);
                    stack.pop();
                });
            }
        }

        this.joints.finish(frame);
        this.renderPlaces(frame, crowd, smooth, variation);

        if (this.form.windows.get() && frame.film && (this.form.night.get() || Sky.isDark(frame, this.form.autoSky.get())))
        {
            this.windows.render(frame, frame.getOriginX(), frame.getOriginY(), frame.getOriginZ());
        }

        /* After everyone, so that no one is drawn over by what's behind it */
        for (Runnable bubble : said)
        {
            bubble.run();
        }
    }

    /** Stalls and tables, with everyone who belongs to them. */
    private void renderPlaces(StageFrame frame, CrowdAct crowd, boolean smooth, float variation)
    {
        List<Place> places = crowd.residents.places;

        if (places.isEmpty()) return;

        this.residents.render(this, frame, crowd.residents.agents, crowd::getResidentLog, (index, agent) -> this.createResident(crowd.residents.getRole(index), index, People.getGeneration(agent)), variation, smooth, Set.of(), 0);

        if (frame.picking) return;

        Glow glow = new Glow(frame);

        this.stub.setWorld(frame.world);

        for (int i = 0; i < places.size(); i++)
        {
            Place place = places.get(i);

            frame.push(place.x, place.y, place.z);

            ModelForm form = place.type == Place.MUSICIAN || !frame.isVisible(4F) ? null : this.furniture.computeIfAbsent(place.type * 16 + place.goods, (key) -> createFurniture(place));

            if (form != null)
            {
                frame.stack.push();
                frame.stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) -place.getYaw(0D, -1D)));
                /* Models are turned around when they are drawn, as forms look along Z */
                this.renderOne(frame, form, this.stub, frame.getLight(place.x, place.y + 0.6D, place.z), frame.context.overlay, frame.context.color);
                frame.stack.pop();

                if (!frame.shadowPass && frame.film)
                {
                    float time = frame.getTime();

                    if (place.type == Place.CAMPFIRE)
                    {
                        frame.stack.translate(0F, 0.15F, 0F);
                        Flames.addFire(glow, time, i * 7L + 3L, 0.5F, 1F);
                    }
                }
            }

            frame.stack.pop();
        }

        glow.draw();
    }

    private static ModelForm createFurniture(Place place)
    {
        switch (place.type)
        {
            case Place.STALL ->
            {
                String[] cloths = {"red", "blue", "green", "yellow", "purple"};
                ModelForm stall = Weapons.create("props", "stall", "stall_" + cloths[Math.floorMod(place.goods * 2 + 3, cloths.length)]);

                for (int i = 1; i < CrowdPlaceForm.GOODS.length; i++)
                {
                    if (i != place.goods) stall.pose.get().getOrCreate("goods_" + CrowdPlaceForm.GOODS[i]).visible = false;
                }

                return stall;
            }
            case Place.BARREL ->
            {
                return Weapons.create("props", "barrel_table", "barrel_table");
            }
            default ->
            {
                String name = CrowdPlaceForm.TYPES[place.type];

                return Weapons.create("props", name, name);
            }
        }
    }

    /** They wear what the crowd wears, as long as that is something that can sit down. */
    private CrowdBody createResident(Place.Role role, int index, int generation)
    {
        long seed = FormFader.createSeed(this.bodySeed, index, 5000 + generation);
        CrowdVariant variant = pickVariant(this.form.variants, seed, 0);
        Form dressed = variant == null ? null : dress(variant, seed);

        if (!(dressed instanceof ModelForm))
        {
            variant = null;
            dressed = this.outfit == 1 ? Costumes.createResident(role, seed) : createPerson(seed);
        }

        CrowdBody body = new CrowdBody(variant, dressed, index, generation, seed, false);

        if (dressed instanceof ModelForm form && CrowdModels.isOwn(form.model.get()))
        {
            switch (role)
            {
                case SITTER, DRINKER -> Weapons.attach(form, Weapons.create("items", "tankard", "tankard"), "right_arm_item");
                case MUSICIAN -> Weapons.attach(form, Weapons.create("items", "lute", "lute"), "torso").transform.get().translate.set(0F, -7F / 16F, 2.2F / 16F);
                case WAITER ->
                {
                    body.tray = Weapons.create("items", "tray", "tray");
                    body.mug = Weapons.create("items", "tankard", "tankard");
                    body.mug.visible.set(false);
                    Weapons.attach(form, body.tray, "right_arm_item");
                    Weapons.attach(form, body.mug, "left_arm_item");
                }
                default ->
                {
                    if (role == Place.Role.KEEPER)
                    {
                        body.rag = Weapons.create("items", "rag", "rag");
                        body.rag.visible.set(false);
                        Weapons.attach(form, body.rag, "right_arm_item");
                    }

                    body.gift = role == Place.Role.KEEPER ? Weapons.create("items", "tankard", "tankard") : Weapons.create("items", "parcel", "parcel");
                    Weapons.attach(form, body.gift, "right_arm_item");
                }
            }
        }

        return body;
    }

    /* Looks */

    private void updateBodies(int count)
    {
        boolean inStep = this.form.behavior.get() == CrowdInput.PARADE;
        int items = Math.round(this.form.items.get() * 1000F) * 2 + this.form.itemStyle.get();

        if (this.revision != this.form.variants.getRevision() || this.bodySeed != this.form.seed.get() || this.skins != CrowdSkins.getRevision() || this.inStep != inStep || this.items != items || this.outfit != this.form.outfit.get())
        {
            this.revision = this.form.variants.getRevision();
            this.bodySeed = this.form.seed.get();
            this.skins = CrowdSkins.getRevision();
            this.inStep = inStep;
            this.items = items;
            this.outfit = this.form.outfit.get();
            this.bodies.clear();
            this.residents.clear();
        }

        while (this.bodies.size() < count)
        {
            this.bodies.add(null);
        }
    }

    /** Somebody else in the same place looks different. */
    private CrowdBody getBody(int index, CrowdAgent agent)
    {
        CrowdBody body = this.bodies.get(index);

        /* While the old one is gone for good, its number has gone up already */
        int generation = People.getGeneration(agent);

        if (body == null || body.generation != generation)
        {
            body = this.createBody(index, generation);
            this.bodies.set(index, body);
        }

        return body;
    }

    private CrowdBody createBody(int index, int generation)
    {
        long seed = FormFader.createSeed(this.bodySeed, index, generation);
        CrowdVariant variant = pickVariant(this.form.variants, seed, 0);

        CrowdBody body = new CrowdBody(variant, variant != null ? dress(variant, seed) : this.outfit == 1 ? Costumes.createFolk(seed) : createPerson(seed), index, generation, seed, this.inStep);
        double carries = random(seed, 11);
        float items = this.form.items.get();

        body.carry(!this.inStep && carries < items ? Carried.pick(this.form.itemStyle.get(), random(seed, 12)) : null, !this.inStep, random(seed, 13));

        return body;
    }

    private static double random(long seed, int index)
    {
        return (CrowdAgent.mix(seed + index * 0x9E3779B97F4A7C15L) >>> 40) / (double) (1 << 24);
    }

    /**
     * One of the looks that are set, or null when there are none.
     *
     * @param side only those for this side, counted from 1; 0 for all of them
     */
    static CrowdVariant pickVariant(CrowdVariants variants, long seed, int side)
    {
        int total = 0;

        for (CrowdVariant variant : variants.getAllTyped())
        {
            if (fits(variant, side)) total += variant.weight.get();
        }

        if (total <= 0) return null;

        int at = (int) Math.floorMod(seed, (long) total);

        for (CrowdVariant variant : variants.getAllTyped())
        {
            if (!fits(variant, side)) continue;

            at -= variant.weight.get();

            if (at < 0) return variant;
        }

        return null;
    }

    private static boolean fits(CrowdVariant variant, int side)
    {
        return variant.getForm() != null && (side == 0 || variant.side.get() == 0 || variant.side.get() == side);
    }

    /** A copy of the form for someone, in another skin when that's wanted. */
    static Form dress(CrowdVariant variant, long seed)
    {
        Form form = FormUtils.copy(variant.getForm());

        if (variant.skins.get() != CrowdVariant.SKINS_OFF && form instanceof ModelForm model)
        {
            CrowdSkins.Skin skin = CrowdSkins.pick(variant.skins.get(), seed);

            if (skin != null) model.texture.set(skin.link());
        }

        if (form instanceof ModelForm model) model.model.set(CrowdModels.toLight(model.model.get()));

        return form;
    }

    /** Someone out of the skin folder, for crowds without models of their own. */
    static ModelForm createPerson(long seed)
    {
        CrowdSkins.Skin skin = CrowdSkins.pick(CrowdVariant.SKINS_ALL, seed);
        ModelForm form = new ModelForm();

        form.model.set(CrowdModels.toLight(skin != null && skin.slim() ? CrowdModels.SLIM : CrowdModels.WIDE));

        if (skin != null) form.texture.set(skin.link());

        return form;
    }
}
