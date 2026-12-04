/*
 * Copyright © 2015 The Gravitee team (http://gravitee.io)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.gravitee.runtime.overlay.definition.tracing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TracingPayloadTest {

    private static final String CONTRACT_JSON = """
        {
          "apiId": "api-id",
          "includeBodies": true,
          "methods": ["GET"],
          "paths": ["/pets"],
          "statuses": [500]
        }
        """;
    private static final String CONTRACT_JSON_WITHOUT_FILTER = """
        {
          "apiId": "api-id",
          "includeBodies": false,
          "methods": [],
          "paths": [],
          "statuses": []
        }
        """;
    private static final String ALPHA_1_JSON = """
        { "apiId": "api-id" }
        """;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Nested
    class Construction {

        @Test
        void should_capture_every_call_without_the_bodies_when_only_the_api_id_is_given() {
            // When
            TracingPayload payload = new TracingPayload("api-id");

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id", false, Set.of(), Set.of(), Set.of()));
        }

        @Test
        void should_replace_null_sets_with_empty_sets() {
            // When
            TracingPayload payload = new TracingPayload("api-id", true, null, null, null);

            // Then
            assertThat(payload.methods()).isEmpty();
            assertThat(payload.paths()).isEmpty();
            assertThat(payload.statuses()).isEmpty();
            assertThatThrownBy(() -> payload.methods().add("GET")).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> payload.paths().add("/pets")).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> payload.statuses().add(500)).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void should_copy_the_sets() {
            // Given
            Set<String> methods = new LinkedHashSet<>(List.of("GET"));
            Set<String> paths = new LinkedHashSet<>(List.of("/pets"));
            Set<Integer> statuses = new LinkedHashSet<>(List.of(500));
            TracingPayload payload = new TracingPayload("api-id", true, methods, paths, statuses);

            // When
            methods.add("POST");
            paths.add("/stores");
            statuses.add(404);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id", true, Set.of("GET"), Set.of("/pets"), Set.of(500)));
        }

        @Test
        void should_not_let_the_sets_be_modified() {
            // Given
            TracingPayload payload = new TracingPayload("api-id", true, Set.of("GET"), Set.of("/pets"), Set.of(500));

            // When / Then
            assertThatThrownBy(() -> payload.methods().add("POST")).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> payload.paths().add("/stores")).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> payload.statuses().add(404)).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void should_keep_the_order_of_the_sets() {
            // When
            TracingPayload payload = new TracingPayload(
                "api-id",
                false,
                new LinkedHashSet<>(List.of("POST", "GET", "DELETE")),
                new LinkedHashSet<>(List.of("/stores", "/pets")),
                new LinkedHashSet<>(List.of(500, 404))
            );

            // Then
            assertThat(payload.methods()).containsExactly("POST", "GET", "DELETE");
            assertThat(payload.paths()).containsExactly("/stores", "/pets");
            assertThat(payload.statuses()).containsExactly(500, 404);
        }

        @ParameterizedTest
        @ValueSource(strings = { "", "  " })
        void should_reject_a_blank_api_id(String apiId) {
            // When / Then
            assertThatThrownBy(() -> new TracingPayload(apiId, false, Set.of(), Set.of(), Set.of())).isInstanceOf(
                IllegalArgumentException.class
            );
        }

        @Test
        void should_reject_a_null_api_id() {
            // When / Then
            assertThatThrownBy(() -> new TracingPayload(null, false, Set.of(), Set.of(), Set.of())).isInstanceOf(
                NullPointerException.class
            );
        }
    }

    @Nested
    class Serialization {

        @Test
        void should_serialize_to_the_contract_json() throws Exception {
            // Given
            TracingPayload payload = new TracingPayload("api-id", true, Set.of("GET"), Set.of("/pets"), Set.of(500));

            // When
            String json = objectMapper.writeValueAsString(payload);

            // Then
            assertThat(objectMapper.readTree(json)).isEqualTo(objectMapper.readTree(CONTRACT_JSON));
        }

        @Test
        void should_serialize_a_payload_without_filter_to_the_contract_json_with_empty_sets() throws Exception {
            // Given
            TracingPayload payload = new TracingPayload("api-id");

            // When
            String json = objectMapper.writeValueAsString(payload);

            // Then
            assertThat(objectMapper.readTree(json)).isEqualTo(objectMapper.readTree(CONTRACT_JSON_WITHOUT_FILTER));
        }

        @Test
        void should_serialize_the_sets_in_their_order() throws Exception {
            // Given
            TracingPayload payload = new TracingPayload(
                "api-id",
                false,
                new LinkedHashSet<>(List.of("POST", "GET")),
                new LinkedHashSet<>(List.of("/stores", "/pets")),
                new LinkedHashSet<>(List.of(500, 404))
            );

            // When
            String json = objectMapper.writeValueAsString(payload);

            // Then
            assertThat(objectMapper.readTree(json)).isEqualTo(
                objectMapper.readTree(
                    """
                    {
                      "apiId": "api-id",
                      "includeBodies": false,
                      "methods": ["POST", "GET"],
                      "paths": ["/stores", "/pets"],
                      "statuses": [500, 404]
                    }
                    """
                )
            );
        }
    }

    @Nested
    class Deserialization {

        @Test
        void should_deserialize_the_contract_json() throws Exception {
            // When
            TracingPayload payload = objectMapper.readValue(CONTRACT_JSON, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id", true, Set.of("GET"), Set.of("/pets"), Set.of(500)));
        }

        @Test
        void should_deserialize_the_contract_json_without_filter() throws Exception {
            // When
            TracingPayload payload = objectMapper.readValue(CONTRACT_JSON_WITHOUT_FILTER, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id"));
        }

        @Test
        void should_deserialize_the_alpha_1_json_without_bodies_nor_filter() throws Exception {
            // When
            TracingPayload payload = objectMapper.readValue(ALPHA_1_JSON, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id", false, Set.of(), Set.of(), Set.of()));
        }

        @Test
        void should_deserialize_null_or_missing_sets_as_empty_sets() throws Exception {
            // Given
            String json = """
                {
                  "apiId": "api-id",
                  "includeBodies": true,
                  "methods": null,
                  "paths": ["/pets"]
                }
                """;

            // When
            TracingPayload payload = objectMapper.readValue(json, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id", true, Set.of(), Set.of("/pets"), Set.of()));
        }

        @Test
        void should_ignore_unknown_fields() throws Exception {
            // Given
            String json = """
                {
                  "apiId": "api-id",
                  "methods": ["GET"],
                  "unknown": "value",
                  "headers": ["x-trace"]
                }
                """;

            // When
            TracingPayload payload = objectMapper.readValue(json, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id", false, Set.of("GET"), Set.of(), Set.of()));
        }

        @ParameterizedTest
        @ValueSource(
            strings = {
                """
                {}
                """,
                """
                { "apiId": null }
                """,
                """
                { "apiId": "" }
                """,
                """
                { "apiId": "  " }
                """,
            }
        )
        void should_reject_a_json_without_a_usable_api_id(String json) {
            // When / Then
            assertThatThrownBy(() -> objectMapper.readValue(json, TracingPayload.class)).isInstanceOf(ValueInstantiationException.class);
        }
    }
}
