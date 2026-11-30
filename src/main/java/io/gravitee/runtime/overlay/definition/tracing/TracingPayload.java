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

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Objects;

/**
 * Payload of the {@code runtime-overlay.tracing} runtime overlay: the temporary tracing that a runtime overlay enables
 * on an API, used by Live Sessions. It is not the API's own {@code analytics.tracing} configuration.
 *
 * <p>The payload travels as the JSON payload of a generic event of kind {@link #KIND}. The session id is the id of that
 * generic event, and the tracing window starts when the event is published and ends at the generic event expiresAt.
 *
 * <p>Unknown fields are ignored, so that fields added later do not break older readers.
 *
 * @param apiId the id of the API to trace, never {@code null} nor blank
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TracingPayload(String apiId) {
    public static final String KIND = "runtime-overlay.tracing";

    public TracingPayload {
        Objects.requireNonNull(apiId, "apiId");
        if (apiId.isBlank()) {
            throw new IllegalArgumentException("apiId must not be blank");
        }
    }
}
