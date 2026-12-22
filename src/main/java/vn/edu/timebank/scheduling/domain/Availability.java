package vn.edu.timebank.scheduling.domain;

import java.util.UUID;

public record Availability(UUID id, UUID member, TimeRange range, boolean busy) {}
