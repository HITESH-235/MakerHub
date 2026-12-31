package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SellerProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String shopName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags) {
    public SellerProfileReplaceRequest {
        shopName = RequestNormalization.trim(shopName);
        email = RequestNormalization.trim(email);
        description = RequestNormalization.trim(description);
        tags = RequestNormalization.trimTags(tags);
    }
}
