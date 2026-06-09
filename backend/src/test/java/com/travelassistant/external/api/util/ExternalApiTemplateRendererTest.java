package com.travelassistant.external.api.util;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ExternalApiTemplateRendererTest {
    @Test
    void rendersPlaceholdersInsideQueryAndBodySections() {
        ExternalApiTemplateRenderer renderer = new ExternalApiTemplateRenderer();

        ExternalApiTemplateRenderer.RenderedTemplate rendered = renderer.render("{"
                        + "\"query\":{\"city\":\"{{city}}\",\"address\":\"{{spotAddress}}\",\"empty\":\"{{missing}}\"},"
                        + "\"body\":{\"origin\":\"{{origin}}\",\"destination\":\"{{destination}}\",\"fixed\":\"base\"}"
                        + "}",
                Map.of(
                        "city", "成都",
                        "spotAddress", "成都市宽窄巷子",
                        "origin", "104.060000,30.670000",
                        "destination", "104.050000,30.650000"
                ));

        assertEquals("成都", rendered.getQuery().get("city"));
        assertEquals("成都市宽窄巷子", rendered.getQuery().get("address"));
        assertEquals("", rendered.getQuery().get("empty"));
        assertEquals("104.060000,30.670000", rendered.getBody().get("origin"));
        assertEquals("104.050000,30.650000", rendered.getBody().get("destination"));
        assertEquals("base", rendered.getBody().get("fixed"));
    }

    @Test
    void blankTemplateRendersEmptyMaps() {
        ExternalApiTemplateRenderer renderer = new ExternalApiTemplateRenderer();

        ExternalApiTemplateRenderer.RenderedTemplate rendered = renderer.render("", Map.of("city", "成都"));

        assertEquals(Map.of(), rendered.getQuery());
        assertEquals(Map.of(), rendered.getBody());
    }

    @Test
    void rendersFlatObjectAsQueryParametersForSimpleAdminTemplates() {
        ExternalApiTemplateRenderer renderer = new ExternalApiTemplateRenderer();

        ExternalApiTemplateRenderer.RenderedTemplate rendered = renderer.render(
                "{\"query\":\"{{query}}\",\"city\":\"{{city}}\"}",
                Map.of("query", "成都 亲子", "city", "成都")
        );

        assertEquals("成都 亲子", rendered.getQuery().get("query"));
        assertEquals("成都", rendered.getQuery().get("city"));
        assertEquals(Map.of(), rendered.getBody());
    }

    @Test
    void preservesFlatObjectStructureForPostBodies() {
        ExternalApiTemplateRenderer renderer = new ExternalApiTemplateRenderer();

        ExternalApiTemplateRenderer.RenderedTemplate rendered = renderer.render(
                "{\"model\":\"demo\",\"messages\":[{\"role\":\"user\",\"content\":\"{{prompt}}\"}]}",
                Map.of("prompt", "成都两日游")
        );

        assertEquals("demo", rendered.getQueryForGet().get("model"));
        assertEquals(Map.of(), rendered.getQueryForPost());
        assertEquals("demo", rendered.getBodyForPost().get("model"));
        assertEquals("成都两日游", ((java.util.List<?>) rendered.getBodyForPost().get("messages"))
                .stream()
                .map(item -> (Map<?, ?>) item)
                .findFirst()
                .orElseThrow()
                .get("content"));
    }

    @Test
    void preservesJsonScalarTypesInsidePostBodies() {
        ExternalApiTemplateRenderer renderer = new ExternalApiTemplateRenderer();

        ExternalApiTemplateRenderer.RenderedTemplate rendered = renderer.render(
                "{\"body\":{\"model\":\"demo\",\"temperature\":0.7,\"max_tokens\":700,\"stream\":false,"
                        + "\"messages\":[{\"role\":\"user\",\"content\":\"{{prompt}}\"}]}}",
                Map.of("prompt", "成都两日游")
        );

        assertEquals("demo", rendered.getBodyForPost().get("model"));
        assertEquals(0.7, rendered.getBodyForPost().get("temperature"));
        assertEquals(700, rendered.getBodyForPost().get("max_tokens"));
        assertEquals(false, rendered.getBodyForPost().get("stream"));
        assertInstanceOf(Double.class, rendered.getBodyForPost().get("temperature"));
        assertInstanceOf(Integer.class, rendered.getBodyForPost().get("max_tokens"));
        assertInstanceOf(Boolean.class, rendered.getBodyForPost().get("stream"));
        assertEquals("成都两日游", ((java.util.List<?>) rendered.getBodyForPost().get("messages"))
                .stream()
                .map(item -> (Map<?, ?>) item)
                .findFirst()
                .orElseThrow()
                .get("content"));
    }

    @Test
    void preservesWholePlaceholderVariableTypesInsidePostBodies() {
        ExternalApiTemplateRenderer renderer = new ExternalApiTemplateRenderer();

        ExternalApiTemplateRenderer.RenderedTemplate rendered = renderer.render(
                "{\"body\":{\"temperature\":\"{{temperature}}\",\"max_tokens\":\"{{maxTokens}}\",\"stream\":\"{{stream}}\"}}",
                Map.of("temperature", 0.6, "maxTokens", 800, "stream", false)
        );

        assertEquals(0.6, rendered.getBodyForPost().get("temperature"));
        assertEquals(800, rendered.getBodyForPost().get("max_tokens"));
        assertEquals(false, rendered.getBodyForPost().get("stream"));
        assertInstanceOf(Double.class, rendered.getBodyForPost().get("temperature"));
        assertInstanceOf(Integer.class, rendered.getBodyForPost().get("max_tokens"));
        assertInstanceOf(Boolean.class, rendered.getBodyForPost().get("stream"));
    }
}
