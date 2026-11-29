package com.jwebmp.plugins.globalize.cultures.implementations;

import com.guicedee.client.services.config.IGuiceScanModuleExclusions;
import com.guicedee.client.services.config.IGuiceScanJarExclusions;
import java.util.LinkedHashSet;
import java.util.Set;

/** SPI services and direct resource access do not require scanning this library. */
public class GlobalizeModuleExclusions
        implements IGuiceScanModuleExclusions<GlobalizeModuleExclusions>,
                IGuiceScanJarExclusions<GlobalizeModuleExclusions> {
    @Override
    public Set<String> excludeModules() {
        return Set.of("com.jwebmp.plugins.globalize.cultures");
    }

    @Override
    public Set<String> excludeJars() {
        Set<String> jars = new LinkedHashSet<>();
        jars.add("globalize.jar");
        for (int digit = 0; digit <= 9; digit++) jars.add("globalize-" + digit + "*.jar");
        return jars;
    }
}
