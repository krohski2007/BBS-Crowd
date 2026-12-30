package krohski.bbscrowd.client;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;

public class CrowdKeys
{
    public static IKey lang(String key)
    {
        return L10n.lang("bbscrowd." + key);
    }
}
