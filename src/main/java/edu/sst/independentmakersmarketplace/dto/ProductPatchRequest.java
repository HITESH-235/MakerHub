package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public class ProductPatchRequest {
    private String name;
    private String description;
    private List<String> tags;
    private Long ownerId;
    private boolean namePresent;
    private boolean descriptionPresent;
    private boolean tagsPresent;
    private boolean ownerIdPresent;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; this.namePresent = true; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; this.descriptionPresent = true; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; this.tagsPresent = true; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; this.ownerIdPresent = true; }
    public boolean hasName() { return namePresent; }
    public boolean hasDescription() { return descriptionPresent; }
    public boolean hasTags() { return tagsPresent; }
    public boolean hasOwnerId() { return ownerIdPresent; }
}
