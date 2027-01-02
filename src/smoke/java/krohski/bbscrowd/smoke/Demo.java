package krohski.bbscrowd.smoke;

import krohski.bbscrowd.client.CrowdDownloads;
import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.client.CrowdSkins;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.FightInput;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.api.client.editor.TrackCategory;
import mchorse.bbs_mod.camera.clips.overwrite.PathClip;
import mchorse.bbs_mod.camera.data.Position;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIScreen;
import net.minecraft.client.MinecraftClient;

import java.util.List;

/** Films a small town and takes pictures of the editor, for the readme. */
public class Demo extends Script
{
    private static final int BLAST = 200;

    private Film film;
    private CrowdAreaForm danger;
    private UIFormPalette palette;
    private boolean downloading;

    private static UIFilmPanel panel()
    {
        return BBSModClient.getDashboard().getPanel(UIFilmPanel.class);
    }

    /* The cast */

    private static void point(Form form, double x, double z)
    {
        CrowdFormSection.addPart(form, new CrowdPointForm(), (float) x, (float) z);
    }

    private static CrowdForm street(int count, float from, float to)
    {
        CrowdForm form = new CrowdForm();

        form.count.set(count);
        form.talkChance.set(0.6F);
        form.pathWidth.set(8F);
        form.spacing.set(1.1F);
        form.pathEnds.set(CrowdInput.END_FADE);
        form.company.set(0.35F);
        form.seed.set(3);
        point(form, from, 0F);
        point(form, from + (to - from) / 3F, 0.5F);
        point(form, from + (to - from) / 3F * 2F, -0.5F);
        point(form, to, 0F);

        return form;
    }

    private static CrowdForm square(int count)
    {
        CrowdForm form = new CrowdForm();

        form.count.set(count);
        form.behavior.set(CrowdInput.WANDER);
        form.talkChance.set(0.7F);
        form.seed.set(5);
        CrowdPresets.addArea(form, CrowdArea.BOUNDS, false, 17F, 0F, 13F);
        CrowdPresets.addArea(form, CrowdArea.AVOID, false, 6F, 0F, 16F);
        CrowdPresets.addArea(form, CrowdArea.GATHER, true, 9F, 0F, 16F);

        return form;
    }

    private static CrowdForm hall()
    {
        CrowdForm form = new CrowdForm();

        form.behavior.set(CrowdInput.HALL);
        form.count.set(26);
        form.pathWidth.set(5.4F);
        form.pathEnds.set(CrowdInput.END_FADE);
        form.company.set(0.6F);
        form.walkers.set(0.35F);
        form.seed.set(2);

        for (int x = -20; x <= 20; x += 8) point(form, x, Town.getHall(x) + 0.5D);

        return form;
    }

    /* The films */

    /** From one place to another. */
    private static Position look(double x, double y, double z, double toX, double toY, double toZ)
    {
        double dx = toX - x;
        double dy = toY - y;
        double dz = toZ - z;

        return new Position((float) x, (float) y, (float) z, (float) (Math.toDegrees(Math.atan2(dx, -dz)) + 360D) % 360F, (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    private static float nearest(float yaw, float last)
    {
        while (yaw - last > 180F) yaw -= 360F;
        while (yaw - last < -180F) yaw += 360F;

        return yaw;
    }

    private void start(String id, int to, Position... camera)
    {
        PathClip clip = new PathClip();

        for (Position position : camera)
        {
            /* The short way around */
            if (clip.points.size() > 0) position.angle.yaw = nearest(position.angle.yaw, clip.points.get(clip.points.size() - 1).angle.yaw);

            clip.points.add(position);
        }

        clip.duration.set(to);
        this.film = new Film();
        this.film.setId(id);
        this.film.camera.addClip(clip);
    }

    private Replay add(Form form)
    {
        return this.add(form, 0D, Town.GROUND, 0D);
    }

    private Replay add(Form form, double x, double y, double z)
    {
        Replay replay = this.film.replays.addReplay();

        replay.form.set(form);
        replay.keyframes.x.insert(0F, x);
        replay.keyframes.y.insert(0F, y);
        replay.keyframes.z.insert(0F, z);

        return replay;
    }

    @SuppressWarnings("unchecked")
    private static void key(Replay replay, BaseValue property, int tick, Object value)
    {
        replay.properties.getOrCreate(replay.form.get(), FormUtils.getPropertyPath(property)).insert(tick, value);
    }

    private void open()
    {
        UIFilmPanel panel = panel();

        BBSModClient.getDashboard().setPanel(panel);
        panel.fill(this.film);
        panel.showPanel(panel.replayEditor);
        panel.replayEditor.setReplay(this.film.replays.getList().get(0));
    }

    private void createStreet()
    {
        this.start("street", 400, new Position(-33F, -54.5F, 0F, 90F, 13F), new Position(-19F, -55.5F, 0F, 90F, 9F));

        CrowdForm street = street(100, -38F, 38F);
        CrowdForm square = square(18);

        street.mingle.set(CrowdInput.MINGLE_TALK);
        square.mingle.set(CrowdInput.MINGLE_TALK);
        this.add(street);
        this.add(square);
    }

    /** The end of a route, from close by. */
    private void createVanish()
    {
        this.start("vanish", 400, new Position(11.5F, -57.6F, 1.2F, 276F, 9F), new Position(10.8F, -57.7F, 1F, 274F, 8F));

        CrowdForm form = street(44, -24F, 6F);

        form.pathWidth.set(6F);
        form.fadeTime.set(1.5F);
        this.add(form);
    }

    private void createRush()
    {
        this.start("rush", 400, new Position(-9F, -57F, 0F, 90F, 13F), new Position(-7.5F, -57F, 0F, 90F, 13F));

        CrowdForm form = street(64, -30F, 34F);

        form.hurry.set(0.35F);
        form.contact.set(CrowdInput.BUMP);
        form.company.set(0F);
        form.talkChance.set(0.1F);
        form.bubbles.set(true);
        this.add(form);
    }

    private void createHall()
    {
        this.start("hall", 400, new Position(-20.5F, -57.2F, (float) Town.getHall(-20.5D) + 0.5F, 72F, 9F), new Position(-14F, -57.3F, (float) Town.getHall(-14D) + 0.5F, 88F, 9F));

        CrowdForm form = hall();

        form.bubbles.set(true);
        this.add(form);
    }

    private void createPanic()
    {
        CrowdForm street = street(100, -38F, 38F);
        CrowdForm square = square(16);
        CrowdAreaForm second = CrowdPresets.addArea(square, CrowdArea.DANGER, true, 4F, 1F, 0F);

        this.danger = CrowdPresets.addArea(street, CrowdArea.DANGER, true, 4F, 1F, 0F);
        this.start("panic", 340, new Position(-13F, -53F, 0F, 90F, 19F), new Position(-14.5F, -52.5F, 0F, 90F, 19F));

        Replay replay = this.add(street);
        Replay other = this.add(square);

        for (CrowdAreaForm area : new CrowdAreaForm[] {this.danger, second})
        {
            area.radius.set(14F);
            area.enabled.set(false);
            key(area == second ? other : replay, area.enabled, 0, false);
            key(area == second ? other : replay, area.enabled, BLAST, true);
        }
    }

    private void createGather()
    {
        CrowdForm form = square(46);

        this.start("gather", 400, new Position(-1.5F, -53.5F, 2F, 180F, 24F), new Position(1.5F, -54F, 3.5F, 180F, 22F));
        form.reactChance.set(0.6F);

        Replay replay = this.add(form);

        key(replay, form.gather, 0, false);
        key(replay, form.gather, 175, true);
        this.add(singer(), 0D, Town.GROUND + 1D, 15.5D);
    }

    /** Someone to look at. */
    private static CrowdForm singer()
    {
        CrowdForm singer = new CrowdForm();

        singer.count.set(1);
        singer.seed.set(8);
        singer.behavior.set(CrowdInput.STAND);
        singer.radius.set(0.5F);
        singer.reactChance.set(1F);
        CrowdPresets.addArea(singer, CrowdArea.FOCUS, true, 1F, 0F, -10F);

        return singer;
    }

    /** They stay where they are and only follow it with their eyes. */
    private void createAudience()
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm focus = CrowdPresets.addArea(form, CrowdArea.FOCUS, true, 1F, -9F, -7F);

        form.behavior.set(CrowdInput.STAND);
        form.count.set(26);
        form.radius.set(5F);
        form.reactChance.set(0.7F);
        form.bubbles.set(true);
        form.seed.set(4);
        focus.radius.set(40F);
        this.start("audience", 400, new Position(0F, -57.2F, 1F, 180F, 9F), new Position(0F, -57.2F, 1.6F, 180F, 9F));

        Replay replay = this.add(form, 0D, Town.GROUND, 9D);
        /* From the left to the right in front of them */
        BaseValue transform = ((mchorse.bbs_mod.forms.forms.BodyPart) focus.getParent()).transform;
        mchorse.bbs_mod.utils.pose.Transform there = new mchorse.bbs_mod.utils.pose.Transform();

        there.translate.set(9F, 1.6F, -7F);
        System.out.println("[smoke] focus at " + FormUtils.getPropertyPath(transform));
        focus.transform.get().translate.set(0F, 0F, 0F);

        mchorse.bbs_mod.utils.pose.Transform moved = new mchorse.bbs_mod.utils.pose.Transform();

        moved.translate.set(18F, 0F, 0F);
        key(replay, focus.transform, 200, new mchorse.bbs_mod.utils.pose.Transform());
        key(replay, focus.transform, 300, moved);
    }

    private void createQueue()
    {
        CrowdForm form = new CrowdForm();

        form.behavior.set(CrowdInput.QUEUE);
        form.count.set(13);
        form.queueTime.set(2.5F);
        form.reactChance.set(0.6F);
        form.seed.set(6);
        point(form, 1F, 6.5F);
        point(form, -4F, 9F);
        point(form, -6F, 12F);
        point(form, -9.4F, 12F);
        this.start("queue", 400, new Position(-2.5F, -56.4F, 17.8F, 322F, 16F), new Position(-3.3F, -56.4F, 17.5F, 322F, 16F));
        this.add(form);
    }

    private void createParade()
    {
        CrowdForm form = new CrowdForm();

        form.behavior.set(CrowdInput.PARADE);
        form.count.set(40);
        form.sizeVariation.set(0F);
        form.columns.set(4);
        form.spacing.set(1.2F);
        form.rowGap.set(1.6F);
        form.pathEnds.set(CrowdInput.END_FADE);
        point(form, 36F, 0F);
        point(form, 0F, 0F);
        point(form, -36F, 0F);
        this.start("parade", 460, new Position(-9F, -56.2F, 3.4F, 66F, 14F), new Position(-10F, -56F, 3.4F, 66F, 14F));
        this.add(form);
    }

    /* Fights */

    private static FightForm fight(String preset, float ax, float az, float bx, float bz)
    {
        FightForm form = CrowdPresets.createFight(preset);
        float[][] places = {{ax, az}, {bx, bz}};

        for (int i = 0; i < 2; i++) form.parts.getAllTyped().get(i).transform.get().translate.set(places[i][0], 0F, places[i][1]);

        return form;
    }

    private void createBattle()
    {
        FightForm form = fight("battle", -15F, 0F, 15F, 0F);

        form.seed.set(4);
        form.width.set(20F);
        form.sides[0].count.set(36);
        form.sides[1].count.set(36);
        this.start("battle", 500, look(-13, -54.8, 93, 0, -58.8, 111), look(11, -55.8, 95, 0, -59, 111));

        Replay replay = this.add(form, 0D, Town.GROUND, 110D);

        key(replay, form.fighting, 0, false);
        key(replay, form.fighting, 40, true);
    }

    /** From close by, to see what the blows look like. */
    private void createMelee()
    {
        FightForm form = fight("battle", -8F, 0F, 8F, 0F);

        form.seed.set(9);
        form.width.set(8F);
        form.pace.set(0.35F);
        form.sides[0].count.set(9);
        form.sides[1].count.set(9);
        form.sides[0].color.set(7);
        form.sides[1].color.set(3);
        this.start("melee", 500, look(-3.4, -57.4, 103.4, 0, -59, 110), look(3.4, -57.6, 103.6, 0, -59, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createShootout()
    {
        FightForm form = fight("shootout", -11F, 0F, 11F, 0F);

        form.seed.set(2);
        form.covers.set(8);
        this.start("shootout", 600, look(78.4, -56.6, 33.4, 91, -59.4, 41.5), look(81, -56.9, 30.6, 91, -59.4, 41.5));
        this.add(form, 90D, Town.GROUND, 40D);
    }

    /** People come running to watch. */
    private void createBrawl()
    {
        FightForm form = fight("brawl", -2.5F, 0F, 2.5F, 0F);
        CrowdForm square = square(26);

        form.seed.set(3);
        form.sides[0].count.set(2);
        form.sides[1].count.set(2);
        form.mingle.set(true);
        square.mingle.set(CrowdInput.MINGLE_TALK);
        this.start("brawl", 500, look(-6, -57.2, 4.5, 0, -59, 9.5), look(-4.6, -57.5, 4.6, 0, -59, 9.5));

        Replay replay = this.add(form, 0D, Town.GROUND, 9.5D);

        key(replay, form.fighting, 0, false);
        key(replay, form.fighting, 60, true);
        this.add(square);
    }

    private void createDuel()
    {
        FightForm form = fight("duel", -3F, 0F, 3F, 0F);

        form.seed.set(1);
        form.outcome.set(FightInput.ENDLESS);
        this.start("duel", 500, look(-2.4, -58, 105.6, 0, -59, 110), look(2.2, -58.1, 105.6, 0, -59, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createVillage()
    {
        CrowdForm form = CrowdPresets.create("village");

        form.count.set(18);
        form.seed.set(3);
        this.start("village", 400, look(-4.5, -57, 4.6, 0, -59.4, 12), look(-3, -57.1, 4.4, 0, -59.4, 12));
        this.add(form, 0D, Town.GROUND, 12D);
    }

    /* Long ago */

    private void createMarket()
    {
        CrowdForm form = CrowdPresets.create("market");

        form.count.set(26);
        form.seed.set(3);
        this.start("market", 500, look(Hamlet.X + -1.6, -56.6, Hamlet.Z - 11.5, Hamlet.X + 0.4, -59.2, Hamlet.Z), look(Hamlet.X + 2, -57.3, Hamlet.Z - 7.4, Hamlet.X + -1.4, -59.2, Hamlet.Z + 3));
        this.add(form, Hamlet.X, Town.GROUND, Hamlet.Z);
    }

    private void createStall()
    {
        CrowdForm form = CrowdPresets.create("market");

        form.count.set(26);
        form.seed.set(3);
        this.start("stall", 500, look(Hamlet.X + -0.4, -58, Hamlet.Z - 2.6, Hamlet.X + -5, -59, Hamlet.Z), look(Hamlet.X + 0.2, -58, Hamlet.Z + 1.8, Hamlet.X + -5, -59, Hamlet.Z + 0.4));
        this.add(form, Hamlet.X, Town.GROUND, Hamlet.Z);
    }

    private void createTavern()
    {
        CrowdForm form = CrowdPresets.create("tavern");

        form.seed.set(4);
        this.start("tavern", 500, look(Hamlet.TAVERN + 1.2, -57.4, Hamlet.Z - 2.6, Hamlet.TAVERN - 2.4, -59.2, Hamlet.Z + 0.8), look(Hamlet.TAVERN + 0.2, -57.3, Hamlet.Z - 1.4, Hamlet.TAVERN - 1.2, -59, Hamlet.Z + 3));

        Replay replay = this.add(form, Hamlet.TAVERN, Town.GROUND, Hamlet.Z);

        key(replay, form.toast, 0, false);
        key(replay, form.toast, 300, true);
        key(replay, form.toast, 340, false);
    }

    private void createTavernBrawl()
    {
        CrowdForm guests = CrowdPresets.create("tavern");
        FightForm form = CrowdPresets.createFight("tavern_brawl");

        guests.seed.set(4);
        guests.count.set(0);

        /* Room for it in the middle */
        for (var part : List.copyOf(guests.parts.getAllTyped()))
        {
            if (part.getForm() instanceof krohski.bbscrowd.forms.CrowdPlaceForm place && place.type.get() != 3 && part.transform.get().translate.x > 0F) guests.parts.removeBodyPart(part);
        }

        form.seed.set(8);
        form.pace.set(0.4F);
        this.start("tavern_brawl", 500, look(Hamlet.TAVERN + 5.4, -57.6, Hamlet.Z - 5.6, Hamlet.TAVERN + 1, -59.2, Hamlet.Z), look(Hamlet.TAVERN + 4.6, -57.8, Hamlet.Z - 6, Hamlet.TAVERN + 0.6, -59.2, Hamlet.Z + 0.4));
        this.add(form, Hamlet.TAVERN + 2, Town.GROUND, Hamlet.Z - 0.6);
        this.add(guests, Hamlet.TAVERN, Town.GROUND, Hamlet.Z);
    }

    private void createCountry()
    {
        TrafficForm form = CrowdPresets.createTraffic("country");
        CrowdForm people = new CrowdForm();

        form.seed.set(6);
        form.count.set(7);
        people.count.set(12);
        people.outfit.set(1);
        people.version.set(1);
        people.pathEnds.set(CrowdInput.END_FADE);
        people.pathWidth.set(1.4F);
        people.items.set(0.4F);
        people.itemStyle.set(1);
        people.seed.set(3);
        point(people, 5.4F, -30F);
        point(people, 5.4F, 30F);
        this.start("country", 500, look(Hamlet.X + 4.6, -57.6, Hamlet.Z - 8, Hamlet.X - 1, -58.9, Hamlet.Z + 3), look(Hamlet.X + 4.2, -57.9, Hamlet.Z - 2, Hamlet.X - 1, -58.9, Hamlet.Z + 9));
        this.add(form, Hamlet.X, Town.GROUND, Hamlet.Z);
        this.add(people, Hamlet.X, Town.GROUND, Hamlet.Z);
    }

    private void createFarm()
    {
        CrowdForm form = CrowdPresets.create("farm");

        form.seed.set(2);
        this.start("farm", 400, look(-7.6, -56, 101.6, 0, -59.8, 109), look(-3.4, -56.2, 100.6, 0, -59.8, 109));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    /** The two sides along X. */
    private static FightForm tale(String preset, float half)
    {
        return fight(preset, -half, 0F, half, 0F);
    }

    private void createCavalry()
    {
        FightForm form = tale("cavalry", 20F);

        form.seed.set(3);
        form.width.set(16F);
        this.start("cavalry", 170, look(-9, -57.2, 101, -14, -58.4, 110), look(7, -57.2, 99.8, 5, -58.8, 110), look(7.4, -57, 99.4, 4, -58.8, 110));

        Replay replay = this.add(form, 0D, Town.GROUND, 110D);

        key(replay, form.fighting, 0, false);
        key(replay, form.fighting, 20, true);
    }

    private void createMonsters()
    {
        FightForm form = tale("monsters", 11F);

        form.seed.set(5);
        form.width.set(13F);
        this.start("monsters", 500, look(-4.6, -57.2, 101.6, 0.6, -59, 110), look(1.6, -57.4, 102, 0.6, -59, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createBoss()
    {
        FightForm form = tale("boss", 10F);

        form.seed.set(4);
        form.width.set(12F);
        form.pace.set(0.35F);
        form.sides[1].monster.set(2);
        this.start("boss", 600, look(-7.4, -57.6, 102.6, 4, -57.2, 110), look(-3.6, -57.4, 101, 2.4, -57.6, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createGolem()
    {
        FightForm form = tale("boss", 10F);

        form.seed.set(9);
        form.width.set(12F);
        form.pace.set(0.35F);
        form.sides[1].monster.set(3);
        form.sides[0].mages.set(0.3F);
        form.sides[0].color.set(4);
        this.start("golem", 600, look(-6.4, -57.4, 101.6, 3, -57.4, 110), look(-1, -57.2, 100.6, 2, -57.8, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createMagic()
    {
        FightForm form = tale("magic", 10F);

        form.seed.set(3);
        form.width.set(11F);
        this.start("magic", 500, look(-5, -57, 99.6, 0, -58.6, 110), look(3.6, -57.2, 99.4, 0, -58.6, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createWizards()
    {
        FightForm form = tale("magic", 6.5F);

        form.seed.set(6);
        form.width.set(6F);

        for (FightForm.Side side : form.sides)
        {
            side.count.set(4);
            side.mages.set(1F);
        }

        form.sides[0].color.set(4);
        form.sides[1].color.set(0);
        this.start("wizards", 500, look(-5.6, -57.6, 103.4, 1, -58.6, 110), look(-2.6, -57.4, 102.4, 0.6, -58.7, 110));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    private void createAftermath()
    {
        FightForm form = tale("aftermath", 12F);

        form.seed.set(4);
        form.width.set(18F);
        this.start("aftermath", 400, look(-9, -57.4, 99, 0, -59.2, 110), look(-3, -58, 100.4, 1, -59, 111));
        this.add(form, 0D, Town.GROUND, 110D);
    }

    /* Traffic */

    private static TrafficForm road(String preset, float... points)
    {
        TrafficForm form = CrowdPresets.createTraffic(preset);

        for (var part : List.copyOf(form.parts.getAllTyped())) form.parts.removeBodyPart(part);
        for (int i = 0; i < points.length; i += 2) point(form, points[i], points[i + 1]);

        return form;
    }

    /** The street of the town, with people who cross it. */
    private void createTraffic()
    {
        TrafficForm form = road("road", -46F, 0F, 46F, 0F);
        CrowdForm people = new CrowdForm();

        form.count.set(9);
        form.speed.set(6F);
        form.seed.set(5);
        form.mingle.set(true);
        people.count.set(34);
        people.pathEnds.set(CrowdInput.END_FADE);
        people.pathWidth.set(2.4F);
        people.mingle.set(CrowdInput.MINGLE_DODGE);
        people.seed.set(4);
        point(people, -38F, -5F);
        point(people, 38F, -5F);

        for (float[] way : new float[][] {{-38F, 5F, 38F, 5F}, {1F, -6F, 1F, 9F}})
        {
            CrowdPointForm from = new CrowdPointForm();
            CrowdPointForm to = new CrowdPointForm();
            int route = way[0] == 1F ? 2 : 1;

            from.route.set(route);
            to.route.set(route);
            CrowdFormSection.addPart(people, from, way[0], way[1]);
            CrowdFormSection.addPart(people, to, way[2], way[3]);
        }

        this.start("traffic", 500, look(-13, -56.3, 6, 4, -59.4, -1), look(-11, -56.2, 6, 4, -59.4, -1));
        this.add(form);
        this.add(people);
    }

    private void createJam()
    {
        TrafficForm form = road("jam", -46F, 0F, 46F, 0F);

        form.seed.set(3);
        this.start("jam", 500, new Position(-14F, -55.4F, 0F, 270F, 13F), new Position(-12F, -55.2F, 0F, 270F, 13F));
        this.add(form);
    }

    private void createBikes()
    {
        TrafficForm form = road("bikes", -46F, 0F, 46F, 0F);

        form.count.set(34);
        form.seed.set(8);
        this.start("bikes", 500, look(-10, -57.4, 5.2, 4, -59.2, -1), look(-8, -57.4, 5.4, 4, -59.2, -1));
        this.add(form);
    }

    /** Two roads with a bend, and nobody hits anybody. */
    private void createCrossing()
    {
        TrafficForm form = road("road", -44F, 8F, -16F, 0F, 0F, 0F, 18F, 0F, 44F, -9F);

        for (float[] at : new float[][] {{0F, -34F}, {0F, 34F}})
        {
            CrowdPointForm point = new CrowdPointForm();

            point.route.set(1);
            CrowdFormSection.addPart(form, point, at[0], at[1]);
        }

        form.count.set(16);
        form.seed.set(2);
        this.start("crossing", 600, look(-17, -47.5, 45, 1, -60, 62), look(-13, -47.5, 43, 1, -60, 62));
        this.add(form, 0D, Town.GROUND, 62D);
    }

    /* What came with 0.4 */

    /** Someone who is played, along the given places: a tick, and where that is. */
    private Replay hero(double... way)
    {
        mchorse.bbs_mod.forms.forms.ModelForm form = new mchorse.bbs_mod.forms.forms.ModelForm();
        Replay replay = this.film.replays.addReplay();

        form.model.set("player/steve_bends");
        form.texture.set(new mchorse.bbs_mod.resources.Link("bbscrowd", "textures/fighters/" + (this.film.getId().equals("arrest") ? "thief_2" : "gunman_red_3") + ".png"));
        replay.form.set(form);
        replay.label.set("Hero");

        for (int i = 0; i < way.length; i += 3)
        {
            replay.keyframes.x.insert((float) way[i], way[i + 1]);
            replay.keyframes.y.insert((float) way[i], (double) Town.GROUND);
            replay.keyframes.z.insert((float) way[i], way[i + 2]);

            if (i + 3 >= way.length) continue;

            double dx = way[i + 4] - way[i + 1];
            double dz = way[i + 5] - way[i + 2];

            if (Math.hypot(dx, dz) < 0.1D) continue;

            double yaw = Math.toDegrees(Math.atan2(-dx, dz));

            for (var channel : List.of(replay.keyframes.bodyYaw, replay.keyframes.yaw, replay.keyframes.headYaw))
            {
                channel.insert((float) way[i], yaw);
                channel.insert((float) way[i + 3] - 1F, yaw);
            }
        }

        replay.keyframes.grounded.insert(0F, 1D);

        return replay;
    }

    /** The street and the square notice somebody. */
    private void createStar()
    {
        CrowdForm street = street(70, -38F, 38F);

        street.star.set("*");
        street.items.set(0.5F);
        this.start("star", 400, look(-13, -56.6, 1.6, -22, -58.9, 0), look(27, -56.6, 1.6, 17, -58.9, 0));
        this.add(street);
        this.hero(0, -26, 0, 400, 14, 0);
    }

    /** From the side and close by, to see what is in their hands and where those are. */
    private void createHands(String name, int style, boolean rain)
    {
        CrowdForm form = walkers(46, 2.2F, new float[] {-38F, 0F, 38F, 0F});

        form.items.set(1F);
        form.itemStyle.set(style);
        form.talkChance.set(0F);
        form.rain.set(rain);
        this.start(name, 300, look(-4, -58.4, 3.9, -4.5, -59, 0), look(0, -58.4, 3.9, -0.5, -59, 0));
        this.add(form);
    }

    private void createFans()
    {
        CrowdForm form = square(30);

        form.star.set("*");
        form.starRange.set(20F);
        form.items.set(0.75F);
        form.version.set(1);
        form.reactChance.set(0.7F);
        this.start("fans", 500, look(-3, -54, 4.4, -1, -59, 9.2), look(3, -54, 4.6, 3, -59, 10));

        Replay replay = this.add(form);

        key(replay, form.surround, 0, false);
        key(replay, form.surround, 90, true);
        this.hero(0, -14, 5, 120, -5, 8, 240, -1, 9, 330, 3, 10, 500, 3, 10);
    }

    private static CrowdForm walkers(int count, float width, float[]... ways)
    {
        CrowdForm form = new CrowdForm();

        form.count.set(count);
        form.pathEnds.set(CrowdInput.END_FADE);
        form.pathWidth.set(width);
        form.pathCurved.set(false);
        form.mingle.set(CrowdInput.MINGLE_DODGE);
        form.talkChance.set(0.15F);
        form.items.set(0.45F);

        for (int i = 0; i < ways.length; i++)
        {
            for (int j = 0; j < ways[i].length; j += 2)
            {
                CrowdPointForm point = new CrowdPointForm();

                point.route.set(i);
                CrowdFormSection.addPart(form, point, ways[i][j], ways[i][j + 1]);
            }
        }

        return form;
    }

    private void createCrossroads()
    {
        TrafficForm form = road("crossroads", -44F, 0F, 44F, 0F);

        for (float[] at : new float[][] {{0F, -30F}, {0F, 30F}})
        {
            CrowdPointForm point = new CrowdPointForm();

            point.route.set(1);
            CrowdFormSection.addPart(form, point, at[0], at[1]);
        }

        form.count.set(16);
        form.seed.set(6);
        form.mingle.set(true);
        form.greenTime.set(6F);

        CrowdForm people = walkers(34, 2.2F, new float[] {-6F, -18F, -6F, 18F}, new float[] {6F, 18F, 6F, -18F}, new float[] {-20F, 6F, 20F, 6F}, new float[] {20F, -6F, -20F, -6F});

        people.switchChance.set(0.2F);
        people.seed.set(3);
        this.start("crossroads", 700, look(-14, -51.5, 77.5, 0, -60, 62), look(-11, -51.5, 78.5, 0, -60, 62));
        this.add(form, 0D, Town.GROUND, 62D);
        this.add(people, 0D, Town.GROUND, 62D);
    }

    private void createStop()
    {
        TrafficForm form = road("bus_stop", -46F, 0F, 46F, 0F);

        CrowdPresets.addSpot(form, krohski.bbscrowd.sim.TrafficInput.STOP, 0F, 4.6F).people.set(6);
        form.count.set(7);
        form.buses.set(6);
        form.cars.set(3);
        form.seed.set(4);
        this.start("stop", 700, look(-6, -56.8, 10.5, 1, -59, 3), look(-5, -56.8, 10.5, 1, -59, 3));
        this.add(form);
    }

    private void createAccident()
    {
        TrafficForm form = road("accident", -46F, 0F, 46F, 0F);
        var spot = CrowdPresets.addSpot(form, krohski.bbscrowd.sim.TrafficInput.CRASH, -1F, 1.5F);
        CrowdForm people = walkers(26, 2F, new float[] {-34F, -5F, 34F, -5F}, new float[] {-34F, 5F, 34F, 5F});

        form.count.set(12);
        form.seed.set(3);
        form.mingle.set(true);
        this.start("accident", 600, look(10.5, -56, 5.6, 1, -59.6, 0), look(9, -56, 5.8, 0, -59.6, 0));

        Replay replay = this.add(form);

        key(replay, spot.enabled, 0, false);
        key(replay, spot.enabled, 170, true);
        this.add(people);
    }

    private void createChase()
    {
        krohski.bbscrowd.forms.ChaseForm form = CrowdPresets.createChase("chase");
        CrowdForm street = street(38, -38F, 38F);

        for (var part : List.copyOf(form.parts.getAllTyped())) form.parts.removeBodyPart(part);

        point(form, -40F, 0F);
        point(form, -14F, 1.2F);
        point(form, 12F, -1F);
        point(form, 40F, 0F);
        form.mingle.set(true);
        form.speed.set(5.6F);
        form.cops.set(5);
        form.cars.set(0);
        form.gap.set(4F);
        street.mingle.set(CrowdInput.MINGLE_TALK);
        this.start("chase", 200, look(-24.5, -57, -1.6, -32, -59, 0.4), look(32.5, -57, -1.6, 25, -59, 0.4));
        this.add(form);
        this.add(street);
    }

    private void createPursuit()
    {
        krohski.bbscrowd.forms.ChaseForm form = CrowdPresets.createChase("pursuit");
        TrafficForm traffic = road("road", -46F, 0F, 46F, 0F);

        for (var part : List.copyOf(form.parts.getAllTyped())) form.parts.removeBodyPart(part);

        point(form, -46F, 0F);
        point(form, 0F, 0F);
        point(form, 46F, 0F);
        form.mingle.set(true);
        traffic.mingle.set(true);
        traffic.count.set(7);
        traffic.speed.set(5F);
        traffic.trucks.set(0);
        traffic.vans.set(0);
        traffic.buses.set(0);
        traffic.seed.set(9);
        traffic.nightShare.set(1F);
        this.start("pursuit", 200, look(3, -56.8, 5.4, -9, -59, 0), look(5, -56.8, 5.4, -6, -59, 0));

        Replay replay = this.add(form);

        key(replay, form.running, 0, false);
        key(replay, form.running, 45, true);
        this.add(traffic);
        this.add(walkers(18, 2F, new float[] {-34F, -5F, 34F, -5F}, new float[] {-34F, 5F, 34F, 5F}));
    }

    /** Several cars at once, and somebody who has nowhere left to go. */
    private void createRoundup(String name, boolean wide)
    {
        krohski.bbscrowd.forms.ChaseForm form = CrowdPresets.createChase("pursuit");
        float z = wide ? 62F : 0F;

        for (var part : List.copyOf(form.parts.getAllTyped())) form.parts.removeBodyPart(part);

        if (wide)
        {
            for (float x : new float[] {-46F, -30F, -16F, 0F, 18F, 32F, 46F}) point(form, x, Math.round(x < -16 ? (-16 - x) / 28F * 8F : x > 18 ? -(x - 18) / 26F * 9F : 0F));
        }
        else for (float x : new float[] {-40F, -14F, 12F, 40F}) point(form, x, 0F);

        form.drives.set(wide);
        form.speed.set(wide ? 11F : 6.5F);
        form.cars.set(wide ? 5 : 4);
        form.cops.set(wide ? 0 : 3);
        form.guns.set(true);
        form.seed.set(3);

        if (wide) this.start(name, 500, look(-6, -53, 73, 7, -59, 61), look(2, -53, 74, 12, -59, 61));
        else this.start(name, 500, look(-5, -54, 3.4, 5, -59, 0), look(-1, -54, 4.4, 9, -59, 0));

        Replay replay = this.add(form, 0D, Town.GROUND, z);
        int caught = wide ? 45 : 50;

        key(replay, form.caught, 0, false);
        key(replay, form.caught, caught, true);
    }

    /** Pairs all over the place, and people who come to watch. */
    private void createSpread(String name, boolean spread)
    {
        FightForm form = fight("brawl", -3F, 0F, 3F, 0F);
        CrowdForm square = square(22);

        form.seed.set(5);
        form.sides[0].count.set(5);
        form.sides[1].count.set(5);
        form.spread.set(spread);
        form.mingle.set(true);
        square.version.set(1);
        square.items.set(0.5F);
        square.mingle.set(CrowdInput.MINGLE_TALK);
        this.start(name, 700, look(-1.5, -55.4, 2.6, -0.5, -59.4, 9), look(1.8, -55.4, 2.8, 0.5, -59.4, 9));

        Replay replay = this.add(form, 0D, Town.GROUND, 9D);

        key(replay, form.fighting, 0, false);
        key(replay, form.fighting, 60, true);
        this.add(square);
    }

    /** The police puts an end to it. */
    private void createRaid()
    {
        FightForm form = fight("brawl", -3F, 0F, 3F, 0F);

        form.seed.set(4);
        form.sides[0].count.set(5);
        form.sides[1].count.set(5);
        this.start("raid", 900, look(-6, -54, 71.5, 1, -59.4, 62), look(-2, -54, 72, 2, -59.4, 62));

        for (float x : new float[] {-46F, -30F, -16F, 0F, 18F, 32F, 46F}) point(form, x, Math.round(x < -16 ? (-16 - x) / 28F * 8F : x > 18 ? -(x - 18) / 26F * 9F : 0F));

        Replay replay = this.add(form, 0D, Town.GROUND, 62D);

        key(replay, form.police, 0, 0F);
        key(replay, form.police, 119, 0F);
        key(replay, form.police, 120, 1F);
    }

    /** Somebody nobody wants to be close to. */
    private void createFear(String name, boolean all)
    {
        CrowdForm form = square(26);
        CrowdAreaForm area = CrowdPresets.addArea(form, CrowdArea.FEAR, true, 6F, 0F, 0F);

        form.version.set(1);
        form.surrender.set(all ? 1 : 0);
        area.radius.set(5.5F);
        this.start(name, 500, look(-5, -54.2, 2.5, 0, -59, 10), look(5, -54.2, 2.5, 1, -59, 10));
        this.add(form);

        Replay hero = this.hero(0, -14, 2, 90, -8, 5, 190, -1, 9, 260, 4, 10, 500, 4, 10);

        area.follow.set(hero.getId());
    }

    /** Hardly anybody at first. Then the doors open. */
    private void createDoors()
    {
        CrowdForm form = hall();

        form.version.set(1);
        form.autoDoors.set(true);
        form.leaveChance.set(0.35F);
        form.count.set(38);
        this.start("doors", 700, look(-20.5, -57.2, Town.getHall(-20.5D) + 0.5D, -8, -58.6, Town.getHall(-8D) + 0.5D), look(-16, -57.3, Town.getHall(-16D) + 0.5D, -4, -58.6, Town.getHall(-4D) + 0.5D));

        Replay replay = this.add(form);

        key(replay, form.density, 0, 0F);
        key(replay, form.density, 50, 0.1F);
        key(replay, form.density, 170, 1F);
    }

    /** A shop somebody keeps going into. */
    private void createShops()
    {
        CrowdForm form = street(46, -38F, 38F);

        form.version.set(1);
        form.pathWidth.set(9F);
        form.autoDoors.set(true);
        form.leaveChance.set(0.5F);
        form.items.set(0.4F);
        this.start("shops", 500, look(-6, -56.5, 2.5, 1, -59, -7), look(0, -56.7, 2.5, 7, -59, -7));
        this.add(form);
    }

    /** The police goes after a replay, through a gate and around a corner. */
    private void createArrest()
    {
        krohski.bbscrowd.forms.ChaseForm form = new krohski.bbscrowd.forms.ChaseForm();

        this.start("arrest", 500, look(-9, -54.6, 3, -1, -59, 9), look(-7, -54.8, 3, 0, -59, 9.5));

        Replay replay = this.add(form);
        Replay hero = this.hero(0, -30, 0, 150, -4, 2, 210, 0, 9, 500, 0, 9);

        form.star.set(hero.getId());
        form.cops.set(6);
        form.cars.set(1);
        key(replay, form.caught, 0, false);
        key(replay, form.caught, 215, true);
    }

    private void createEvening()
    {
        CrowdForm form = street(60, -38F, 38F);
        TrafficForm traffic = road("road", -46F, 0F, 46F, 0F);

        form = walkers(60, 2.4F, new float[] {-38F, -5F, 38F, -5F}, new float[] {-38F, 5F, 38F, 5F});
        form.autoSky.set(true);
        form.windows.set(true);
        form.nightShare.set(0.6F);
        traffic.mingle.set(true);
        traffic.count.set(12);
        this.start("evening", 500, look(-15, -55, 5.6, 6, -58, -1), look(-12, -55, 5.6, 9, -58, -1));
        this.add(form);
        this.add(traffic);
    }

    private void createRain()
    {
        CrowdForm form = walkers(54, 2.4F, new float[] {-38F, -5F, 38F, -5F}, new float[] {-38F, 5F, 38F, 5F});
        TrafficForm traffic = road("road", -46F, 0F, 46F, 0F);

        form.autoSky.set(true);
        form.talkChance.set(0.2F);
        traffic.mingle.set(true);
        traffic.count.set(8);
        this.start("rain", 500, look(-9.5, -57, 5.8, 3, -58.9, 1.5), look(-7.5, -57, 5.8, 5, -58.9, 1.5));
        this.add(form);
        this.add(traffic);
    }

    /** A crossing with sidewalks, away from the town. */
    private static void prepareCorner()
    {
        command("fill -48 -61 50 48 -61 74 minecraft:polished_andesite");
        command("fill -9 -61 30 8 -61 94 minecraft:polished_andesite");
        command("fill -48 -61 59 48 -61 64 minecraft:gray_concrete");
        command("fill -3 -61 30 2 -61 94 minecraft:gray_concrete");

        for (int x = -46; x < 48; x += 4) if (Math.abs(x) > 9) command("fill " + x + " -61 61 " + (x + 1) + " -61 61 minecraft:light_gray_concrete");
    }

    private void sky(String... commands)
    {
        this.then(1, () ->
        {
            for (String command : commands) command(command);
        });
        this.then(30, () -> {});
    }

    private static void prepare()
    {
        /* Asphalt with a line in the middle */
        command("fill -48 -61 -3 48 -61 2 minecraft:gray_concrete");

        for (int x = -47; x < 48; x += 4) command("fill " + x + " -61 -1 " + (x + 1) + " -61 -1 minecraft:light_gray_concrete");
        for (int x = -48; x <= 48; x++)
        {
            int z = Math.round(x < -16 ? (-16 - x) / 28F * 8F : x > 18 ? -(x - 18) / 26F * 9F : 0F) + 62;

            command("fill " + x + " -61 " + (z - 4) + " " + x + " -61 " + (z + 3) + " minecraft:gray_concrete");
        }

        command("fill -4 -61 28 3 -61 97 minecraft:gray_concrete");

    }

    /** Somewhere to shoot at each other. */
    private static void prepareYard()
    {
        command("fill 72 -61 26 108 -61 54 minecraft:andesite");
        command("fill 72 -60 54 108 -57 54 minecraft:bricks");
        command("fill 108 -60 26 108 -58 54 minecraft:bricks");
        command("fill 83 -60 36 83 -58 38 minecraft:cracked_stone_bricks");
        command("fill 96 -60 42 96 -58 44 minecraft:cracked_stone_bricks");
        command("fill 82 -60 46 85 -60 46 minecraft:stone_bricks");
        command("fill 97 -60 33 100 -60 33 minecraft:stone_bricks");

        /* A castle to fight for */
        command("fill -44 -60 128 44 -53 131 minecraft:stone_bricks");
        command("fill -44 -52 128 44 -52 128 minecraft:stone_brick_wall");

        for (int x = -44; x <= 44; x += 2) command("fill " + x + " -52 128 " + x + " -51 128 minecraft:stone_bricks");

        for (int x : new int[] {-44, -16, 16, 44})
        {
            command("fill " + (x - 4) + " -60 125 " + (x + 4) + " -47 133 minecraft:stone_bricks");
            command("fill " + (x - 5) + " -47 124 " + (x + 5) + " -46 134 minecraft:cobblestone");

            for (int i = -5; i <= 5; i += 2) command("fill " + (x + i) + " -45 124 " + (x + i) + " -45 124 minecraft:cobblestone");

            command("fill " + (x - 1) + " -56 124 " + (x + 1) + " -51 124 minecraft:" + (x < 0 ? "red" : "blue") + "_wool");
        }

        command("fill -4 -60 128 4 -55 131 minecraft:air");
        command("fill -4 -60 129 4 -55 129 minecraft:dark_oak_planks");
        command("fill -5 -61 100 5 -61 128 minecraft:dirt_path");

        for (int i = 0; i < 60; i++) command("setblock " + ((i * 37) % 80 - 40) + " -61 " + (96 + (i * 23) % 30) + " minecraft:" + (i % 3 == 0 ? "coarse_dirt" : i % 3 == 1 ? "podzol" : "moss_block"));
    }

    /** Presses the button that people press. */
    private void export(int from, int to)
    {
        BBSSettings.editorLoop.set(true);
        panel().cameraEditor.clips.loopMin = from;
        panel().cameraEditor.clips.loopMax = to;
        panel().setCursor(from);
        panel().preview.recordVideo.callback.accept(panel().preview.recordVideo);
    }

    private static boolean isFree()
    {
        return !panel().recorder.isExporting() && !panel().recorder.isRecording();
    }

    private void film(String name, Runnable create, int from, int to)
    {
        this.then(10, () ->
        {
            create.run();
            this.open();
        });
        this.then(20, () -> panel().setCursor(from));
        this.then(40, () -> shot("check_" + name));

        /* With a shader pack a whole film would take the software renderer hours */
        if (Boolean.getBoolean("bbscrowd.stills")) return;

        this.then(1, () -> this.export(from, to));
        this.when(Demo::isFree, () -> System.out.println("[smoke] filmed " + name));
    }

    @Override
    protected void everyTick()
    {
        if (this.film == null || !this.film.getId().equals("panic") || !panel().recorder.isRecording()) return;

        int tick = panel().getCursor() - BLAST;

        if (tick < 0 || tick > 70) return;

        if (tick < 3)
        {
            command("particle minecraft:explosion_emitter 1 -59 0 1.5 0.5 1.5 0 3 force");
            command("particle minecraft:lava 1 -59 0 1 0.5 1 0 40 force");
        }

        command("particle minecraft:campfire_signal_smoke 1 -59 0 0.8 0.2 0.8 0.01 4 force");
        command("particle minecraft:flame 1 -59.6 0 0.9 0.2 0.9 0.02 25 force");
        command("particle minecraft:large_smoke 1 -59 0 0.9 0.6 0.9 0.03 12 force");
    }

    /* The editor */

    private void edit(Form form, float distance)
    {
        this.palette = UIFormPalette.open(panel(), true, form, (picked) -> {});
        this.palette.updatable();
        this.palette.editor.renderer.setRotation(20F, 35F);
        this.palette.editor.renderer.setDistance(distance);
    }

    private void close()
    {
        this.palette.exit();
        this.palette.removeFromParent();
    }

    /** Something of everything, close together. */
    private static CrowdForm sample()
    {
        CrowdForm form = new CrowdForm();

        form.count.set(26);
        form.pathWidth.set(4F);
        form.seed.set(3);
        point(form, -12F, -2F);
        point(form, -5F, 4F);
        point(form, 4F, -3F);
        point(form, 12F, 3F);
        CrowdPresets.addArea(form, CrowdArea.AVOID, true, 2.4F, -5F, 4F);
        CrowdPresets.addArea(form, CrowdArea.GATHER, true, 4F, 7F, -6F);
        CrowdPresets.addArea(form, CrowdArea.FOCUS, true, 1F, -3F, -6F).radius.set(6F);

        return form;
    }

    private void pictures(String language)
    {
        this.then(5, () -> BBSSettings.language.set(language));
        this.then(5, () ->
        {
            this.createPanic();
            this.open();
            panel().setCursor(170);
        });
        this.then(40, () -> shot("film_" + language));
        this.then(1, () -> panel().replayEditor.selectBodyPart(FormUtils.getPath(this.danger)));
        this.then(1, () -> panel().setCursor(225));
        this.then(5, () -> panel().replayEditor.tabButtons.get(TrackCategory.FORM).clickItself());
        this.then(30, () -> shot("keyframes_" + language));
        this.then(1, () -> this.edit(sample(), 23F));

        for (int i = 0; i < 3; i++)
        {
            int index = i;

            this.then(5, () -> this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(index)));
            this.then(30, () -> shot("form" + index + "_" + language));
        }

        this.then(1, () -> this.palette.editor.formsList.setIndex(5));
        this.then(1, () -> this.palette.editor.switchEditor(this.palette.editor.formsList.getCurrentFirst().getForm()));
        this.then(20, () -> shot("area_" + language));
        this.then(1, () -> this.close());

        for (String preset : List.of("rush", "audience", "hall", "queue", "parade"))
        {
            this.then(1, () -> this.edit(CrowdPresets.create(preset), 19F));
            this.then(50, () -> shot("tab_" + preset + "_" + language));
            this.then(1, () -> this.close());
        }

        this.then(1, () ->
        {
            this.palette = UIFormPalette.open(panel(), false, null, (picked) -> {});
            this.palette.updatable();
        });
        this.then(5, () -> this.palette.list.search.setText("bbscrowd"));
        this.then(1, () -> this.palette.list.forms.scroll.setScroll(100000));
        this.then(20, () -> shot("list_" + language));
        this.then(1, () -> this.palette.removeFromParent());
    }

    /** What is new in the panels. */
    private void news(String language)
    {
        this.then(5, () -> BBSSettings.language.set(language));

        FightForm brawl = CrowdPresets.createFight("brawl");
        FightForm old = CrowdPresets.createFight("brawl");
        CrowdForm hall = CrowdPresets.create("hall");
        CrowdForm before = CrowdPresets.create("street");

        this.then(1, () ->
        {
            brawl.police.set(0.5F);
            old.version.set(0);
            old.spread.set(false);
            before.version.set(0);
            CrowdFormSection.addPart(hall, new krohski.bbscrowd.forms.CrowdDoorForm(), 3F, 2F);
            CrowdPresets.addArea(hall, CrowdArea.FEAR, true, 6F, 0F, -4F);
        });

        for (Form form : List.of(brawl, old, before, hall))
        {
            String name = form == brawl ? "brawl" : form == old ? "old_brawl" : form == before ? "old_street" : "hall";

            this.then(5, () -> this.edit(form, form == brawl || form == old ? 14F : 22F));
            this.then(60, () -> shot("new_" + name + "_" + language));

            if (form == brawl)
            {
                this.then(1, () -> ((UIFormPanel) this.palette.editor.editor.panels.get(0)).options.scroll.setScroll(100000));
                this.then(20, () -> shot("new_police_" + language));
            }


            if (form == hall)
            {
                this.then(1, () -> this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(2)));
                this.then(30, () -> shot("new_places_" + language));
                this.then(1, () -> this.pick(krohski.bbscrowd.forms.CrowdDoorForm.class));
                this.then(20, () -> shot("new_door_" + language));
                this.then(1, () -> this.pick(krohski.bbscrowd.forms.CrowdAreaForm.class));
                this.then(20, () -> shot("new_fear_" + language));
            }

            this.then(1, () -> this.close());
        }
    }

    private void pick(Class<?> type)
    {
        for (int i = 0; i < this.palette.editor.formsList.getList().size(); i++)
        {
            Form form = this.palette.editor.formsList.getList().get(i).getForm();

            if (!type.isInstance(form)) continue;

            this.palette.editor.formsList.setIndex(i);
            this.palette.editor.switchEditor(form);
            this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(0));

            return;
        }
    }

    /** The police comes through a door. */
    private void createIndoors()
    {
        FightForm form = CrowdPresets.createFight("brawl");
        double z = Town.getHall(0D) + 0.5D;

        for (int i = 0; i < 2; i++) form.parts.getAllTyped().get(i).transform.get().translate.set(i * 4F - 2F, 0F, 0F);

        form.seed.set(6);
        form.width.set(3F);
        CrowdFormSection.addPart(form, new krohski.bbscrowd.forms.CrowdDoorForm(), 10F, 2F);
        this.start("indoors", 900, look(-8, -57.4, Town.getHall(-8D) + 0.5D, 0, -59, z), look(-6.5, -57.4, Town.getHall(-6.5D) + 0.5D, 1, -59, z));

        Replay replay = this.add(form, 0D, Town.GROUND, z);

        key(replay, form.police, 0, 0F);
        key(replay, form.police, 99, 0F);
        key(replay, form.police, 100, 1F);
    }

    /** People who look the way somebody else has made them. */
    private void createOwn()
    {
        CrowdForm form = walkers(16, 3F, new float[] {-20F, -1F, 20F, -1F});

        for (String model : new String[] {"player/steve", "player/alex_bends_3d"})
        {
            CrowdVariant variant = form.variants.addVariant();
            mchorse.bbs_mod.forms.forms.ModelForm look = new mchorse.bbs_mod.forms.forms.ModelForm();

            look.model.set(model);
            variant.setForm(look);
        }

        form.items.set(1F);
        this.start("own", 400, look(-3, -57.8, 3.5, 0, -59, -1), look(-1, -57.8, 3.5, 2, -59, -1));
        this.add(form);
    }

    /** The panels of traffic and fights. */
    private void features(String language)
    {
        this.then(5, () -> BBSSettings.language.set(language));

        for (String preset : List.of("road", "crossroads", "bus_stop", "battle", "shootout", "village", "fans", "chase", "pursuit"))
        {
            this.then(5, () -> this.edit(CrowdPresets.createAny(preset), preset.equals("brawl") ? 12F : 26F));
            this.then(70, () -> shot("tab_" + preset + "_" + language));
            this.then(1, () -> this.close());
        }

        this.then(1, () ->
        {
            this.palette = UIFormPalette.open(panel(), false, null, (picked) -> {});
            this.palette.updatable();
        });
        this.then(5, () -> this.palette.list.search.setText("bbscrowd"));
        this.then(1, () -> this.palette.list.forms.scroll.setScroll(100000));
        this.then(20, () -> shot("lists_" + language));
        this.then(1, () -> this.palette.removeFromParent());
    }

    @Override
    protected void plan()
    {
        this.then(60, () ->
        {
            MinecraftClient.getInstance().options.hudHidden = true;
            MinecraftClient.getInstance().options.getGamma().setValue(1D);
            command("gamerule doDaylightCycle false");
            command("gamerule sendCommandFeedback false");
            command("gamerule commandModificationBlockLimit 100000");
            command("time set 4000");
            command("weather clear");
            command("gamemode spectator @a");
            command("tp @a 0 -45 -8 0 90");
            skipTours();
            BBSSettings.videoWidth.set(1280);
            BBSSettings.videoHeight.set(720);
            BBSSettings.videoFrameRate.set(30);
            BBSSettings.videoExportFilenameFormat.set("{name}");
            BBSSettings.videoOpenFolderAfterExport.set(false);
            BBSSettings.videoPlaySoundAfterExport.set(false);
            System.out.println("[smoke] skins: " + CrowdSkins.count(CrowdVariant.SKINS_WIDE) + " wide, " + CrowdSkins.count(CrowdVariant.SKINS_SLIM) + " slim");
        });
        this.then(60, () ->
        {
            new Town(Script::command).build();
            new Hamlet(Script::command).build();
        });
        this.then(100, () -> UIScreen.open(BBSModClient.getDashboard()));
        this.then(40, () -> {});

        String only = System.getProperty("bbscrowd.scenes", "");

        this.scene(only, "vanish", this::createVanish, 220, 340);
        this.scene(only, "rush", this::createRush, 160, 290);
        this.scene(only, "hall", this::createHall, 160, 300);
        this.scene(only, "audience", this::createAudience, 180, 320);
        this.scene(only, "queue", this::createQueue, 160, 290);
        this.scene(only, "parade", this::createParade, 330, 430);
        this.scene(only, "street", this::createStreet, 220, 370);
        this.scene(only, "gather", this::createGather, 150, 320);
        this.scene(only, "panic", this::createPanic, 160, 310);

        this.then(1, Demo::prepareYard);
        this.scene(only, "battle", this::createBattle, 30, 190);
        this.scene(only, "melee", this::createMelee, 60, 220);
        this.scene(only, "duel", this::createDuel, 40, 180);
        this.scene(only, "shootout", this::createShootout, 60, 240);
        this.scene(only, "village", this::createVillage, 100, 220);
        this.scene(only, "market", this::createMarket, 120, 300);
        this.scene(only, "stall", this::createStall, 120, 300);
        this.scene(only, "tavern", this::createTavern, 100, 360);
        this.scene(only, "tavern_brawl", this::createTavernBrawl, 60, 240);
        this.scene(only, "country", this::createCountry, 100, 260);
        this.scene(only, "farm", this::createFarm, 80, 200);
        this.scene(only, "cavalry", this::createCavalry, 15, 165);
        this.scene(only, "monsters", this::createMonsters, 50, 200);
        this.scene(only, "boss", this::createBoss, 20, 260);
        this.scene(only, "golem", this::createGolem, 60, 240);
        this.scene(only, "magic", this::createMagic, 60, 240);
        this.scene(only, "wizards", this::createWizards, 20, 200);
        this.scene(only, "aftermath", this::createAftermath, 40, 160);
        this.scene(only, "brawl", this::createBrawl, 90, 240);
        this.then(1, Demo::prepare);
        this.scene(only, "crossing", this::createCrossing, 100, 260);
        this.scene(only, "traffic", this::createTraffic, 100, 260);
        this.scene(only, "jam", this::createJam, 160, 280);
        this.scene(only, "bikes", this::createBikes, 100, 220);

        this.scene(only, "star", this::createStar, 120, 280);
        this.scene(only, "fans", this::createFans, 90, 290);

        if (only.contains("hands"))
        {
            this.scene(only, "hands", () -> this.createHands("hands", 0, false), 120, 240);
            this.scene(only, "hands_old", () -> this.createHands("hands_old", 1, false), 120, 240);
            this.scene(only, "hands_rain", () -> this.createHands("hands_rain", 0, true), 120, 240);
        }

        this.scene(only, "stop", this::createStop, 100, 330);
        this.scene(only, "accident", this::createAccident, 170, 370);
        this.scene(only, "chase", this::createChase, 25, 165);
        this.scene(only, "arrest", this::createArrest, 110, 290);
        this.scene(only, "roundup", () -> this.createRoundup("roundup", true), 20, 200);
        this.scene(only, "roundup_street", () -> this.createRoundup("roundup_street", false), 25, 205);
        this.scene(only, "spread", () -> this.createSpread("spread", true), 40, 340);
        this.scene(only, "heap", () -> this.createSpread("heap", false), 60, 240);
        this.scene(only, "raid", this::createRaid, 110, 510);
        this.scene(only, "fear", () -> this.createFear("fear", false), 60, 300);
        this.scene(only, "fear_all", () -> this.createFear("fear_all", true), 60, 300);
        this.scene(only, "doors", this::createDoors, 70, 370);
        this.scene(only, "indoors", this::createIndoors, 80, 480);

        if (only.contains("own")) this.scene(only, "own", this::createOwn, 80, 180);
        this.scene(only, "shops", this::createShops, 100, 300);
        this.sky("weather rain", "time set 4000");
        this.scene(only, "rain", this::createRain, 120, 270);
        this.sky("weather clear", "time set 15500");
        this.then(1, () -> MinecraftClient.getInstance().options.getGamma().setValue(0.45D));
        this.scene(only, "evening", this::createEvening, 120, 270);
        this.scene(only, "pursuit", this::createPursuit, 25, 145);
        this.sky("time set 4000");
        this.then(1, () -> MinecraftClient.getInstance().options.getGamma().setValue(1D));
        this.then(1, Demo::prepareCorner);
        this.scene(only, "crossroads", this::createCrossroads, 100, 400);

        if (Boolean.getBoolean("bbscrowd.stills")) return;

        if (only.isEmpty() || only.contains("news"))
        {
            this.news("vi_vn");
            this.news("en_us");
        }

        if (!only.isEmpty() && !only.contains("panels")) return;

        this.features("vi_vn");

        if (!only.isEmpty() && !only.contains("panels")) return;

        this.features("en_us");

        if (!only.isEmpty()) return;

        this.pictures("en_us");
        this.pictures("vi_vn");

        /* What the skins that can be downloaded look like depends on the day, so they aren't in the films */
        this.then(1, () ->
        {
            this.downloading = true;
            CrowdDownloads.downloadPlayers(List.of("Notch", "jeb_"), (count, error) ->
            {
                System.out.println("[smoke] players: " + count + " " + error);
                CrowdDownloads.downloadRandom(12, (more, problem) ->
                {
                    System.out.println("[smoke] random: " + more + " " + problem);
                    this.downloading = false;
                });
            });
        });
        this.when(() -> !this.downloading, () -> {});
        this.then(60, () -> System.out.println("[smoke] skins: " + CrowdSkins.count(CrowdVariant.SKINS_WIDE) + " wide, " + CrowdSkins.count(CrowdVariant.SKINS_SLIM) + " slim"));
    }

    private void scene(String only, String name, Runnable create, int from, int to)
    {
        if (only.isEmpty() || List.of(only.split(",")).contains(name)) this.film(name, create, from, to);
    }
}
