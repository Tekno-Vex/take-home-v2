package com.challenge.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record TerminationRequest(@NotNull Instant contractTerminationDate) {}
