package com.zurrtum.create.client.flywheel.impl;

import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.impl.util.version.StringVersion;
import org.jetbrains.annotations.UnknownNullability;

public final class Flywheel {
    public static final String MOD_ID = "flywheel";
    @UnknownNullability
    private static final Version version = new StringVersion("1.0.6+create");

    public void onInitializeClient() {
        FlwImpl.init();
    }

    public static Version version() {
        return version;
    }
}
