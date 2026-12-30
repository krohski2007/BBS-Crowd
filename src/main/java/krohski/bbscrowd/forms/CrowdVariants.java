package krohski.bbscrowd.forms;

import mchorse.bbs_mod.data.types.BaseType;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.core.ValueList;

public class CrowdVariants extends ValueList<CrowdVariant>
{
    /** Counts the changes, so NPCs know when to change their clothes. */
    private int revision;

    public CrowdVariants(String id)
    {
        super(id);
    }

    public int getRevision()
    {
        return this.revision;
    }

    public CrowdVariant addVariant()
    {
        CrowdVariant variant = this.create(String.valueOf(this.list.size()));

        this.preNotify();
        this.add(variant);
        this.sync();
        this.postNotify();

        return variant;
    }

    public void removeVariant(CrowdVariant variant)
    {
        this.preNotify();
        this.list.remove(variant);
        this.sync();
        this.postNotify();
    }

    @Override
    protected CrowdVariant create(String id)
    {
        return new CrowdVariant(id);
    }

    @Override
    public void postNotify(BaseValue value, int flag)
    {
        this.revision += 1;

        super.postNotify(value, flag);
    }

    @Override
    public void fromData(BaseType data)
    {
        super.fromData(data);

        this.revision += 1;
    }
}
