package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.Place;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.resources.Link;

/** What people wore long ago, and those who aren't people at all. */
public class Costumes
{
    private static final String[] CAPS = {"cap_green", "cap_blue", "cap_red"};

    private static int roll(long seed, int index, int size)
    {
        return (int) Math.floorMod(CrowdAgent.mix(seed + index * 0x9E3779B97F4A7C15L) >>> 20, (long) size);
    }

    static ModelForm create(String skin, String... hat)
    {
        ModelForm form = new ModelForm();

        form.model.set(CrowdModels.toLight(CrowdModels.WIDE));
        form.texture.set(new Link(BBSCrowd.MOD_ID, "textures/costumes/" + skin + ".png"));

        /* The model, and its texture */
        if (hat.length > 0) Weapons.attach(form, Weapons.create("hats", hat[0], hat[hat.length - 1]), "head");

        return form;
    }

    /** Someone in the street. */
    public static ModelForm createFolk(long seed)
    {
        int who = roll(seed, 1, 100);

        if (who < 42)
        {
            int number = 1 + roll(seed, 2, 6);
            int hat = roll(seed, 3, 10);

            /* The fifth has a hood already */
            return number == 5 || hat > 5 ? create("peasant_" + number) : hat < 4 ? create("peasant_" + number, "straw_hat") : create("peasant_" + number, "cap", CAPS[roll(seed, 4, 3)]);
        }

        if (who < 74) return create("woman_" + (1 + roll(seed, 2, 4)));
        if (who < 82) return createMerchant(seed);
        if (who < 88)
        {
            int number = 1 + roll(seed, 2, 3);

            return number == 2 ? create("noble_2") : create("noble_" + number, "cap", CAPS[number == 1 ? 1 : 0]);
        }

        if (who < 93) return create("guard_" + (1 + roll(seed, 2, 2)));
        if (who < 96) return create("monk");
        if (who < 98) return createWizard(roll(seed, 2, FightForm.COLORS.length), seed);

        return create("bard", "cap", "cap_green");
    }

    public static ModelForm createMerchant(long seed)
    {
        int number = 1 + roll(seed, 5, 3);

        return roll(seed, 6, 3) == 0 ? create("merchant_" + number) : create("merchant_" + number, "cap", CAPS[roll(seed, 7, 3)]);
    }

    public static ModelForm createWizard(int color, long seed)
    {
        String name = FightForm.COLORS[Math.floorMod(color, FightForm.COLORS.length)];

        return create("wizard_" + name + "_" + (1 + roll(seed, 8, 3)), "wizard_hat", "wizard_hat_" + name);
    }

    /** @param kind one of the outfits of a fight */
    public static ModelForm createMonster(int kind, long seed)
    {
        int number = roll(seed, 10, kind == FightForm.OUTFIT_GOBLIN ? 4 : 3) + 1;

        return switch (kind)
        {
            case FightForm.OUTFIT_GOBLIN -> create("goblin_" + number, "goblin_ears", "goblin_ears_" + number);
            case FightForm.OUTFIT_ORC -> roll(seed, 11, 3) == 0 ? create("orc_" + number, "horns") : create("orc_" + number);
            default -> create("skeleton_" + number);
        };
    }

    /** Whoever belongs to a stall or a table. */
    public static ModelForm createResident(Place.Role role, long seed)
    {
        return switch (role)
        {
            case SELLER -> roll(seed, 9, 5) < 2 ? create("woman_" + (1 + roll(seed, 2, 4))) : roll(seed, 9, 5) == 2 ? create("peasant_" + (1 + roll(seed, 2, 4)), "straw_hat") : createMerchant(seed);
            case KEEPER -> roll(seed, 9, 2) == 0 ? create("woman_1") : create("peasant_2");
            case WAITER -> roll(seed, 9, 3) == 0 ? create("peasant_2") : create(roll(seed, 9, 3) == 1 ? "woman_1" : "woman_3");
            case MUSICIAN -> create("bard", "cap", "cap_green");
            default -> createFolk(seed);
        };
    }
}
