package com.jwebmp.plugins.globalize.cultures;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.html.DivSimple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GlobalizeBrowserFixtureTest {

    @Test
    @DisplayName("A page with only the globalize plugin registered")
    void runtime() {
        Page<?> page = new Page<>();
        page.getBody().add(new DivSimple<>().setID("target"));
        BrowserPages.write("globalize-runtime", page);
    }
}
