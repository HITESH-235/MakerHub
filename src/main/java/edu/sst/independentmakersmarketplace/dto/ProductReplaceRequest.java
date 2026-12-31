package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ProductReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags,
        @NotNull @Positive Long ownerId) {
    public ProductReplaceRequest {
        name = RequestNormalization.trim(name);
        description = RequestNormalization.trim(description);
        tags = RequestNormalization.trimTags(tags);
    }
}
