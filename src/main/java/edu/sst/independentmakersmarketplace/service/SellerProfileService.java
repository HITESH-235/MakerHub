package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SellerProfileService {
    private final SellerProfileRepository profiles;

    public SellerProfileService(SellerProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String shopName = RequestChecks.text(request.shopName(), "shopName", 2, 100);
        String email = RequestChecks.email(request.email());
        String description = RequestChecks.text(request.description(), "description", 5, 1000);
        List<String> tags = RequestChecks.tags(request.tags());
        checkEmailAvailable(email, null);
        SellerProfile profile = new SellerProfile();
        profile.setShopName(shopName);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setTags(tags);
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile profile = getProfile(id);
        String shopName = RequestChecks.text(request.shopName(), "shopName", 2, 100);
        String email = RequestChecks.email(request.email());
        String description = RequestChecks.text(request.description(), "description", 5, 1000);
        List<String> tags = RequestChecks.tags(request.tags());
        checkEmailAvailable(email, id);
        profile.setShopName(shopName);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setTags(tags);
        return save(profile);
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = getProfile(id);
        String shopName = request.hasShopName() ? RequestChecks.text(request.getShopName(), "shopName", 2, 100) : profile.getShopName();
        String email = request.hasEmail() ? RequestChecks.email(request.getEmail()) : profile.getEmail();
        String description = request.hasDescription() ? RequestChecks.text(request.getDescription(), "description", 5, 1000) : profile.getDescription();
        List<String> tags = request.hasTags() ? RequestChecks.tags(request.getTags()) : profile.getTags();
        checkEmailAvailable(email, id);
        profile.setShopName(shopName);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setTags(tags);
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(RequestChecks.searchTag(tag)).stream().map(this::toResponse).toList();
    }

    private SellerProfile getProfile(Long id) {
        RequestChecks.positiveId(id, "id");
        return profiles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile not found"));
    }

    private void checkEmailAvailable(String email, Long currentId) {
        profiles.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (!found.getId().equals(currentId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already in use");
            }
        });
    }

    private SellerProfileResponse save(SellerProfile profile) {
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already in use", exception);
        }
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getEmail(),
                profile.getDescription(), List.copyOf(profile.getTags()));
    }
}
