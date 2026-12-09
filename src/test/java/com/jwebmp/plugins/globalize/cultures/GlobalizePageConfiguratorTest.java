package com.jwebmp.plugins.globalize.cultures;

import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgScript;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgStyleSheet;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.services.IPageConfigurator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GlobalizePageConfiguratorTest {

    private static List<NgScript> scriptsInLoadOrder() {
        return Arrays.stream(GlobalizePageConfigurator.class.getAnnotationsByType(NgScript.class))
                .sorted(Comparator.comparingInt(NgScript::sortOrder))
                .toList();
    }

    @Test
    void declaresTheGlobalizeNpmPackageOnTheOneLine() {
        TsDependency dependency = GlobalizePageConfigurator.class.getAnnotation(TsDependency.class);
        assertNotNull(dependency);
        assertEquals("globalize", dependency.value());
        // an open "*" range would let a future major release in; stay on 1.x
        assertEquals("^1.7.1", dependency.version());
    }

    @Test
    void contributesTheEightRuntimeScriptsThatShipInThePackage() {
        List<String> paths = scriptsInLoadOrder().stream().map(NgScript::value).toList();

        assertEquals(List.of(
                "node_modules/globalize/dist/globalize-runtime.js",
                "node_modules/globalize/dist/globalize-runtime/currency.js",
                "node_modules/globalize/dist/globalize-runtime/date.js",
                "node_modules/globalize/dist/globalize-runtime/message.js",
                "node_modules/globalize/dist/globalize-runtime/number.js",
                "node_modules/globalize/dist/globalize-runtime/plural.js",
                "node_modules/globalize/dist/globalize-runtime/relative-time.js",
                "node_modules/globalize/dist/globalize-runtime/unit.js"), paths);
        assertEquals(0, GlobalizePageConfigurator.class.getAnnotationsByType(NgStyleSheet.class).length);
    }

    @Test
    void everyScriptPathIsRelativeToTheAngularWorkspaceRoot() {
        // angular.json "scripts" entries are used verbatim, so a path without node_modules/ would not be found by the build
        for (NgScript script : scriptsInLoadOrder()) {
            assertTrue(script.value().startsWith("node_modules/globalize/"), script.value());
        }
    }

    @Test
    void theRuntimeCoreLoadsFirstAndBeforeJQueryUi() {
        List<NgScript> scripts = scriptsInLoadOrder();
        Set<Integer> orders = new HashSet<>();
        scripts.forEach(s -> assertTrue(orders.add(s.sortOrder()), "duplicate sort order " + s.sortOrder()));

        assertEquals("node_modules/globalize/dist/globalize-runtime.js", scripts.get(0).value(),
                "the runtime modules extend the core, so it must load first");
        // jQuery is registered at sort order 1 and 2 and jQuery UI at 15 and uses Globalize when it initialises
        assertTrue(scripts.get(0).sortOrder() > 2, "Globalize must load after jQuery");
        assertTrue(scripts.get(scripts.size() - 1).sortOrder() < 15, "Globalize must load before jQuery UI");
    }

    @Test
    void isDiscoveredThroughTheServiceLoader() {
        var descriptor = GlobalizePageConfigurator.class.getModule().getDescriptor();
        assertNotNull(descriptor, "the plugin must run as a named JPMS module");
        assertEquals("com.jwebmp.plugins.globalize.cultures", descriptor.name());
        boolean provided = descriptor.provides().stream()
                .filter(p -> p.service().equals(IPageConfigurator.class.getName()))
                .anyMatch(p -> p.providers().contains(GlobalizePageConfigurator.class.getName()));
        assertTrue(provided, "module-info must provide GlobalizePageConfigurator as an IPageConfigurator");
        try (var in = GlobalizePageConfigurator.class.getResourceAsStream(
                "/META-INF/services/" + IPageConfigurator.class.getName())) {
            assertNotNull(in);
            assertEquals(GlobalizePageConfigurator.class.getName(), new String(in.readAllBytes()).trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void canBeSwitchedOffAndBackOn() {
        assertTrue(GlobalizePageConfigurator.isEnabled());
        assertTrue(new GlobalizePageConfigurator().enabled());
        try {
            GlobalizePageConfigurator.setEnabled(false);
            assertFalse(GlobalizePageConfigurator.isEnabled());
            assertFalse(new GlobalizePageConfigurator().enabled(), "a disabled configurator must report itself disabled");
        } finally {
            GlobalizePageConfigurator.setEnabled(true);
        }
        assertTrue(new GlobalizePageConfigurator().enabled());
    }
}
