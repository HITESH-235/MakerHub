package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public record SellerProfileReplaceRequest(String shopName, String email, String description, List<String> tags) { }
