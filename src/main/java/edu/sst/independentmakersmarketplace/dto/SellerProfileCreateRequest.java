package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public record SellerProfileCreateRequest(String shopName, String email, String description, List<String> tags) { }
