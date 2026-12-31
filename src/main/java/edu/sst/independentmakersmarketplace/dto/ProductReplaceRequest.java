package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public record ProductReplaceRequest(String name, String description, List<String> tags, Long ownerId) { }
