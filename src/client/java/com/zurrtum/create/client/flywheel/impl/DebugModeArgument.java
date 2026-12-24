package com.zurrtum.create.client.flywheel.impl;

import net.minecraft.commands.arguments.SerializableArgument;
import com.zurrtum.create.client.flywheel.backend.engine.uniform.DebugMode;
import net.minecraft.commands.arguments.StringRepresentableArgument;

public class DebugModeArgument extends StringRepresentableArgument<DebugMode> {
    public static final DebugModeArgument INSTANCE = new DebugModeArgument();
    public static final SerializableArgument.Type<DebugModeArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

    public DebugModeArgument() {
        super(DebugMode.CODEC, DebugMode::values);
    }

    @Override
    public SerializableArgument.Type<DebugModeArgument> type() {
        return TYPE;
    }
}
