package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public class SellerProfilePatchRequest {
    private String shopName;
    private String email;
    private String description;
    private List<String> tags;
    private boolean shopNamePresent;
    private boolean emailPresent;
    private boolean descriptionPresent;
    private boolean tagsPresent;

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; this.shopNamePresent = true; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; this.emailPresent = true; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; this.descriptionPresent = true; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; this.tagsPresent = true; }
    public boolean hasShopName() { return shopNamePresent; }
    public boolean hasEmail() { return emailPresent; }
    public boolean hasDescription() { return descriptionPresent; }
    public boolean hasTags() { return tagsPresent; }
}
