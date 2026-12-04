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
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Payload of the {@code runtime-overlay.tracing} runtime overlay: the temporary tracing that a runtime overlay enables
 * on an API, used by Live Sessions. It is not the API's own {@code analytics.tracing} configuration.
 *
 * <p>The payload travels as the JSON payload of a generic event of kind {@link #KIND}. The session id is the id of that
 * generic event, and the tracing window starts when the event is published and ends at the generic event expiresAt.
 *
 * <p>The payload carries the API to trace, whether the session captures the bodies, and the filters that select the
 * calls the session captures: {@code methods}, {@code paths} and {@code statuses}. Only {@code apiId} is checked here:
 * the Management API validates the filters before it publishes the payload.
 *
 * <p>An empty set puts no restriction on its criterion, so three empty sets capture every call. How the criteria combine
 * with each other, and the values of one set with each other, is decided by the gateway (FOUND-442, FOUND-447), not by
 * this contract.
 *
 * <p>A {@code null} set becomes an empty set. The sets are copied and cannot be modified, and duplicates collapse. The
 * copy keeps the iteration order of the set it is given, but a payload read from JSON does not keep the order of the
 * JSON arrays: Jackson fills a {@code HashSet} before the copy.
 *
 * <p>Unknown fields are ignored, so that fields added later do not break older readers. A payload without
 * {@code includeBodies}, {@code methods}, {@code paths} nor {@code statuses}, as written before they existed, reads as no
 * body capture and no filter.
 *
 * @param apiId the id of the API to trace, never {@code null} nor blank
 * @param includeBodies whether the session captures the request and response bodies (FOUND-440)
 * @param methods the HTTP methods to capture: names of the Management API v2 {@code HttpMethod} enum ({@code CONNECT},
 *     {@code DELETE}, {@code GET}, {@code HEAD}, {@code OPTIONS}, {@code PATCH}, {@code POST}, {@code PUT},
 *     {@code TRACE}, {@code OTHER}); what {@code OTHER} matches at the gateway is decided by FOUND-442
 * @param paths the paths to capture: a path matches a call when the call's URL contains it (FOUND-442)
 * @param statuses the response statuses to capture, as exact codes (FOUND-447)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TracingPayload(String apiId, boolean includeBodies, Set<String> methods, Set<String> paths, Set<Integer> statuses) {
    public static final String KIND = "runtime-overlay.tracing";

    public TracingPayload {
        Objects.requireNonNull(apiId, "apiId");
        if (apiId.isBlank()) {
            throw new IllegalArgumentException("apiId must not be blank");
        }
        methods = copyOf(methods);
        paths = copyOf(paths);
        statuses = copyOf(statuses);
    }

    /**
     * A payload that captures every call of the API, without the bodies.
     *
     * @param apiId the id of the API to trace, never {@code null} nor blank
     */
    public TracingPayload(String apiId) {
        this(apiId, false, null, null, null);
    }

    private static <T> Set<T> copyOf(Set<T> values) {
        return values == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(values));
    }
}
