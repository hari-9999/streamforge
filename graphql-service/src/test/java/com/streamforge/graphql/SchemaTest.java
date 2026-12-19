package com.streamforge.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class SchemaTest {

    @Test
    void schemaParsesAndDefinesTheExpectedTypes() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/schema/schema.graphqls")) {
            assertThat(in).isNotNull();

            TypeDefinitionRegistry registry = new SchemaParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8));

            assertThat(registry.types()).containsKeys("Query", "Title", "WatchEvent");
        }
    }
}
