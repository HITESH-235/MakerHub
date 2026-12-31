package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class SellerProfilePatchRequest {
    @Size(min = 2, max = 100)
    private String shopName;
    @Email @Size(min = 3, max = 254)
    private String email;
    @Size(min = 5, max = 1000)
    private String description;
    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;
    private boolean shopNamePresent;
    private boolean emailPresent;
    private boolean descriptionPresent;
    private boolean tagsPresent;

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = RequestNormalization.trim(shopName); this.shopNamePresent = true; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = RequestNormalization.trim(email); this.emailPresent = true; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = RequestNormalization.trim(description); this.descriptionPresent = true; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = RequestNormalization.trimTags(tags); this.tagsPresent = true; }
    public boolean hasShopName() { return shopNamePresent; }
    public boolean hasEmail() { return emailPresent; }
    public boolean hasDescription() { return descriptionPresent; }
    public boolean hasTags() { return tagsPresent; }
}
