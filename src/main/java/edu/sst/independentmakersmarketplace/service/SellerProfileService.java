package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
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
    public SellerProfilePageResponse findAll(int page, int size) {
        return toPageResponse(profiles.findAll(RequestChecks.pageable(page, size)));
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
    public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
        return toPageResponse(profiles.findDistinctByTag(RequestChecks.searchTag(tag), RequestChecks.pageable(page, size)));
    }

    private SellerProfile getProfile(Long id) {
        RequestChecks.positiveId(id, "id");
        return profiles.findById(id).orElseThrow(() -> new SellerProfileNotFoundException(id));
    }

    private void checkEmailAvailable(String email, Long currentId) {
        profiles.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (!found.getId().equals(currentId)) {
                throw new DuplicateSellerProfileEmailException(email);
            }
        });
    }

    private SellerProfileResponse save(SellerProfile profile) {
        try {
            return toResponse(profiles.saveAndFlush(profile));
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof SQLException sql && "23505".equals(sql.getSQLState())
                        && sql.getMessage().toUpperCase().contains("EMAIL")) {
                    throw new DuplicateSellerProfileEmailException(profile.getEmail());
                }
            }
            throw exception;
        }
    }

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(profile.getId(), profile.getShopName(), profile.getEmail(),
                profile.getDescription(), List.copyOf(profile.getTags()));
    }

    private SellerProfilePageResponse toPageResponse(Page<SellerProfile> result) {
        boolean empty = result.getTotalElements() == 0;
        return new SellerProfilePageResponse(result.map(this::toResponse).getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages(),
                empty || result.isFirst(), empty || result.isLast());
    }
}
