package com.piotrgrochowiecki.manager.remote;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum ErrorCode {

    DATA_LOADER_NOT_FOUND("data-loader-not-found", "Data loader not found"),
    DATA_LOADER_ALREADY_REGISTERED("data-loader-already-registered", "Data loader already registered"),
    RESOURCE_NOT_FOUND("resource-not-found", "Resource not found"),
    RESOURCE_ALREADY_EXISTS("resource-already-exists", "Resource already exists"),
    INVALID_REQUEST("invalid-request", "Invalid request"),
    SERVICE_UNAVAILABLE("service-unavailable", "Service temporarily unavailable"),
    INTERNAL_ERROR("internal-error", "Internal server error");

    private static final String TYPE_PREFIX = "urn:problem-type:subscriptions-manager:";

    private final String slug;
    private final String title;

    String typeUri() {
        return TYPE_PREFIX + slug;
    }

}
