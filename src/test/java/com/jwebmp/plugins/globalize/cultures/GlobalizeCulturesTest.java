package com.jwebmp.plugins.globalize.cultures;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GlobalizeCulturesTest {

    @Test
    void underscoresBecomeTheDashesOfALanguageTag() {
        assertEquals("en-US", GlobalizeCultures.en_US.toString());
        assertEquals("zh-Hans", GlobalizeCultures.zh_Hans.toString());
        assertEquals("sr-Cyrl-BA", GlobalizeCultures.sr_Cyrl_BA.toString());
        assertEquals("en-029", GlobalizeCultures.en_029.toString());
    }

    @Test
    void cultureWithoutARegionKeepsItsBareName() {
        assertEquals("fr", GlobalizeCultures.fr.toString());
        assertEquals("all", GlobalizeCultures.all.toString(), "the all bundle has no region part");
    }

    @Test
    void everyCultureIsAUniqueBcp47LikeTag() {
        Set<String> seen = new HashSet<>();
        for (GlobalizeCultures culture : GlobalizeCultures.values()) {
            String tag = culture.toString();
            assertFalse(tag.contains("_"), "underscore left in " + tag);
            assertTrue(tag.matches("[a-z]{2,3}(-[A-Za-z]{4})?(-([A-Z]{2}|[0-9]{3}|[A-Z]{3}))?"), "not a language tag: " + tag);
            assertTrue(seen.add(tag), "duplicate tag " + tag);
        }
        assertTrue(seen.size() > 350, "the culture catalogue looks truncated: " + seen.size());
    }
}
