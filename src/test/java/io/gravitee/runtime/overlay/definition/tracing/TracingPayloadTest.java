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
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class TracingPayloadTest {

    private static final String CONTRACT_JSON = "{\"apiId\":\"api-id\"}";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Nested
    class Serialization {

        @Test
        void should_serialize_to_the_contract_json() throws Exception {
            // Given
            TracingPayload payload = new TracingPayload("api-id");

            // When
            String json = objectMapper.writeValueAsString(payload);

            // Then
            assertThat(json).isEqualTo(CONTRACT_JSON);
        }
    }

    @Nested
    class Deserialization {

        @Test
        void should_deserialize_the_contract_json() throws Exception {
            // When
            TracingPayload payload = objectMapper.readValue(CONTRACT_JSON, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id"));
        }

        @Test
        void should_ignore_unknown_fields() throws Exception {
            // Given
            String json = "{\"apiId\":\"api-id\",\"unknown\":\"value\"}";

            // When
            TracingPayload payload = objectMapper.readValue(json, TracingPayload.class);

            // Then
            assertThat(payload).isEqualTo(new TracingPayload("api-id"));
        }

        @ParameterizedTest
        @ValueSource(strings = { "{}", "{\"apiId\":null}", "{\"apiId\":\"\"}", "{\"apiId\":\"  \"}" })
        void should_reject_a_json_without_a_usable_api_id(String json) {
            // When / Then
            assertThatThrownBy(() -> objectMapper.readValue(json, TracingPayload.class)).isInstanceOf(ValueInstantiationException.class);
        }
    }
}
