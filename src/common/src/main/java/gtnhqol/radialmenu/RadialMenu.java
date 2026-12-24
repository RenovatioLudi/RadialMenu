package gtnhqol.radialmenu;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** The mod's id and log. The loader modules (fabric/, neoforge/, forge/) start it through {@code client.RadialClient}. */
public final class RadialMenu {

    public static final String MODID = "radialmenu";
    public static final Logger LOGGER = LogUtils.getLogger();

    private RadialMenu() {
    }
}
