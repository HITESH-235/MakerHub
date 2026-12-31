package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public record ProductCreateRequest(String name, String description, List<String> tags, Long ownerId) { }
