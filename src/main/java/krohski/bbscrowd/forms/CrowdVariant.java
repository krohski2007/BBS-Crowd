package krohski.bbscrowd.forms;

import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.data.types.BaseType;
import mchorse.bbs_mod.data.types.MapType;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.values.ValueActionsConfig;
import mchorse.bbs_mod.settings.values.core.ValueGroup;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;

/** One of the looks NPCs are picked from: any BBS form, and what its animations mean to a crowd. */
public class CrowdVariant extends ValueGroup
{
    /** How often it is picked, compared to the others */
    public final ValueInt weight = new ValueInt("weight", 1, 0, 100);
    public static final int SKINS_OFF = 0;
    public static final int SKINS_ALL = 1;
    public static final int SKINS_WIDE = 2;
    public static final int SKINS_SLIM = 3;

    /** Whether everyone gets another skin out of the folder */
    public final ValueInt skins = new ValueInt("skins", SKINS_OFF, 0, 3);
    public final ValueFloat scale = new ValueFloat("scale", 1F, 0.01F, 100F);
    /** The model's animation for every {@link krohski.bbscrowd.sim.CrowdMode} */
    public final ValueActionsConfig actions = new ValueActionsConfig("actions", new ActionsConfig());

    /** For fights: 0 for both sides, or the number of the one it's for */
    public final ValueInt side = new ValueInt("side", 0, 0, 2);
    /** For traffic: how much of the road it takes, in blocks */
    public final ValueFloat length = new ValueFloat("length", 4.2F, 0.2F, 40F);
    public final ValueFloat width = new ValueFloat("width", 1.9F, 0.2F, 10F);

    private Form form;

    public CrowdVariant(String id)
    {
        super(id);

        this.add(this.weight);
        this.add(this.skins);
        this.add(this.scale);
        this.add(this.actions);
        this.add(this.side);
        this.add(this.length);
        this.add(this.width);
    }

    public Form getForm()
    {
        return this.form;
    }

    /** The form is a template: NPCs wear copies of it, so it doesn't take part in the value tree. */
    public void setForm(Form form)
    {
        this.preNotify();
        this.form = form;
        this.postNotify();
    }

    @Override
    public BaseType toData()
    {
        BaseType data = super.toData();

        if (this.form != null)
        {
            data.asMap().put("form", FormUtils.toData(this.form));
        }

        return data;
    }

    @Override
    public void fromData(BaseType data)
    {
        super.fromData(data);

        this.form = null;

        if (data.isMap())
        {
            MapType map = data.asMap();

            if (map.has("form"))
            {
                this.form = FormUtils.fromData(map.getMap("form"));
            }
        }
    }
}
