import com.jwebmp.core.services.IPageConfigurator;
import com.jwebmp.plugins.globalize.cultures.GlobalizePageConfigurator;

module com.jwebmp.plugins.globalize.cultures {
    exports com.jwebmp.plugins.globalize.cultures;

    requires transitive com.jwebmp.core.base.angular.client;
    requires com.jwebmp.client;
    requires com.guicedee.jsonrepresentation;

    provides IPageConfigurator with
            GlobalizePageConfigurator;

    opens com.jwebmp.plugins.globalize.cultures to
            tools.jackson.databind,
            com.jwebmp.core,
            com.google.guice,
            com.jwebmp.core.angular;
    opens com.jwebmp.plugins.globalize.cultures.implementations to
            com.google.guice;

    provides com.guicedee.client.services.config.IGuiceScanModuleExclusions with
            com.jwebmp.plugins.globalize.cultures.implementations.GlobalizeModuleExclusions;
    provides com.guicedee.client.services.config.IGuiceScanJarExclusions with
            com.jwebmp.plugins.globalize.cultures.implementations.GlobalizeModuleExclusions;
}
