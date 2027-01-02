package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.TrafficSimulation;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.List;

/** The traffic of a road as one form. The road is made of {@link CrowdPointForm}s, like the routes of a crowd. */
public class TrafficForm extends Form implements StageForm
{
    /* Animatable */
    public final ValueInt count = new ValueInt("traffic_count", 10, 0, TrafficSimulation.MAX_CARS);
    public final ValueFloat speed = new ValueFloat("traffic_speed", 8F, 0F, 60F);
    public final ValueBoolean stop = new ValueBoolean("traffic_stop", false);

    public final ValueBoolean rain = new ValueBoolean("traffic_rain", false);
    public final ValueBoolean night = new ValueBoolean("traffic_night", false);

    /* Settings */
    public final ValueString star = new ValueString("star", "");
    /** Off in films from before there was weather */
    public final ValueBoolean autoSky = new ValueBoolean("auto_sky", false);
    public final ValueFloat nightShare = new ValueFloat("night_share", 0.5F, 0F, 1F);
    public final ValueBoolean lights = new ValueBoolean("road_lights", false);
    /** In seconds */
    public final ValueFloat greenTime = new ValueFloat("green_time", 8F, 2F, 120F);
    public final ValueString preset = new ValueString("preset", "");
    public final ValueInt seed = new ValueInt("seed", 0);
    public final ValueBoolean mingle = new ValueBoolean("traffic_mingle", false);
    /** Vehicles besides the ones that come with the addon */
    public final CrowdVariants variants = new CrowdVariants("variants");

    /* How common the vehicles of the addon are */
    public final ValueInt cars = new ValueInt("mix_car", 6, 0, 20);
    public final ValueInt taxis = new ValueInt("mix_taxi", 1, 0, 20);
    public final ValueInt vans = new ValueInt("mix_van", 2, 0, 20);
    public final ValueInt trucks = new ValueInt("mix_truck", 1, 0, 20);
    public final ValueInt buses = new ValueInt("mix_bus", 1, 0, 20);
    public final ValueInt bikes = new ValueInt("mix_bike", 3, 0, 20);
    public final ValueInt police = new ValueInt("mix_police", 0, 0, 20);
    public final ValueInt horses = new ValueInt("mix_horse", 0, 0, 20);
    public final ValueInt carts = new ValueInt("mix_cart", 0, 0, 20);
    public final ValueInt carriages = new ValueInt("mix_carriage", 0, 0, 20);

    public final ValueInt lanes = new ValueInt("lanes", 1, 1, 4);
    public final ValueFloat laneWidth = new ValueFloat("lane_width", 3F, 1F, 20F);
    public final ValueBoolean oneWay = new ValueBoolean("one_way", false);
    public final ValueBoolean keepLeft = new ValueBoolean("keep_left", false);
    public final ValueBoolean loop = new ValueBoolean("road_loop", false);
    public final ValueBoolean curved = new ValueBoolean("path_curved", true);
    public final ValueFloat gap = new ValueFloat("car_gap", 1.4F, 0.2F, 30F);
    public final ValueFloat speedVariation = new ValueFloat("speed_variation", 0.2F, 0F, 0.9F);

    public final ValueInt fadeStyle = new ValueInt("fade_style", CrowdForm.FADE_NOISE, 0, 2);
    public final ValueFloat fadeTime = new ValueFloat("fade_time", 1F, 0.05F, 30F);
    public final ValueBoolean ground = new ValueBoolean("ground", true);
    public final ValueBoolean shadows = new ValueBoolean("shadows", true);
    public final ValueFloat renderDistance = new ValueFloat("render_distance", 160F, 1F, 1000F);

    public TrafficForm()
    {
        this.add(this.count);
        this.add(this.speed);
        this.add(this.stop);
        this.add(this.rain);
        this.add(this.night);

        for (BaseValue value : List.of(
            this.preset, this.seed, this.mingle, this.variants, this.star, this.autoSky, this.nightShare, this.lights, this.greenTime,
            this.cars, this.taxis, this.vans, this.trucks, this.buses, this.bikes, this.police, this.horses, this.carts, this.carriages,
            this.lanes, this.laneWidth, this.oneWay, this.keepLeft, this.loop, this.curved, this.gap, this.speedVariation,
            this.fadeStyle, this.fadeTime, this.ground, this.shadows, this.renderDistance
        ))
        {
            value.invisible();
            this.add(value);
        }
    }

    @Override
    public boolean isMingling()
    {
        return this.mingle.get();
    }

    @Override
    public boolean isOnGround()
    {
        return this.ground.get();
    }

    @Override
    public ValueString getStar()
    {
        return this.star;
    }

    @Override
    public boolean isUnderSky()
    {
        return this.autoSky.get();
    }

    @Override
    public Icon getIcon()
    {
        return Icons.EXCHANGE;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return Names.getPreset(this.preset.get(), "Traffic");
    }
}
