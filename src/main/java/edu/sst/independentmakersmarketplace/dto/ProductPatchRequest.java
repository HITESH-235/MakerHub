package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public class ProductPatchRequest {
    @Size(min = 2, max = 100)
    private String name;
    @Size(min = 5, max = 1000)
    private String description;
    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;
    @Positive
    private Long ownerId;
    private boolean namePresent;
    private boolean descriptionPresent;
    private boolean tagsPresent;
    private boolean ownerIdPresent;

    public String getName() { return name; }
    public void setName(String name) { this.name = RequestNormalization.trim(name); this.namePresent = true; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = RequestNormalization.trim(description); this.descriptionPresent = true; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = RequestNormalization.trimTags(tags); this.tagsPresent = true; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; this.ownerIdPresent = true; }
    public boolean hasName() { return namePresent; }
    public boolean hasDescription() { return descriptionPresent; }
    public boolean hasTags() { return tagsPresent; }
    public boolean hasOwnerId() { return ownerIdPresent; }
}
