package krohski.bbscrowd.smoke;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** {@code gradlew runSmoke} tests the addon, {@code gradlew runSmoke -Pdemo} films what the readme shows. */
public class Smoke implements ClientModInitializer
{
    @Override
    public void onInitializeClient()
    {
        Script script = Boolean.getBoolean("bbscrowd.bench") ? new Bench() : Boolean.getBoolean("bbscrowd.demo") ? new Demo() : new SmokeTest();

        ClientTickEvents.END_CLIENT_TICK.register(script::tick);
    }
}
