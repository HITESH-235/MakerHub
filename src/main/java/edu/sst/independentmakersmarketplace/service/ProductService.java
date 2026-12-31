package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {
    private final ProductRepository products;
    private final SellerProfileRepository profiles;

    public ProductService(ProductRepository products, SellerProfileRepository profiles) {
        this.products = products;
        this.profiles = profiles;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        String name = RequestChecks.text(request.name(), "name", 2, 100);
        String description = RequestChecks.text(request.description(), "description", 5, 1000);
        List<String> tags = RequestChecks.tags(request.tags());
        SellerProfile owner = getOwner(request.ownerId());
        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setTags(tags);
        product.setOwner(owner);
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findAll(int page, int size) {
        return toPageResponse(products.findAll(RequestChecks.pageable(page, size)));
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(getProduct(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = getProduct(id);
        String name = RequestChecks.text(request.name(), "name", 2, 100);
        String description = RequestChecks.text(request.description(), "description", 5, 1000);
        List<String> tags = RequestChecks.tags(request.tags());
        SellerProfile owner = getOwner(request.ownerId());
        product.setName(name);
        product.setDescription(description);
        product.setTags(tags);
        product.setOwner(owner);
        return toResponse(products.save(product));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = getProduct(id);
        String name = request.hasName() ? RequestChecks.text(request.getName(), "name", 2, 100) : product.getName();
        String description = request.hasDescription() ? RequestChecks.text(request.getDescription(), "description", 5, 1000) : product.getDescription();
        List<String> tags = request.hasTags() ? RequestChecks.tags(request.getTags()) : product.getTags();
        SellerProfile owner = request.hasOwnerId() ? getOwner(request.getOwnerId()) : product.getOwner();
        product.setName(name);
        product.setDescription(description);
        product.setTags(tags);
        product.setOwner(owner);
        return toResponse(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse searchByTag(String tag, int page, int size) {
        return toPageResponse(products.findDistinctByTag(RequestChecks.searchTag(tag), RequestChecks.pageable(page, size)));
    }

    @Transactional(readOnly = true)
    public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPageResponse(products.findByOwner_Id(ownerId, RequestChecks.pageable(page, size)));
    }

    private Product getProduct(Long id) {
        RequestChecks.positiveId(id, "id");
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private SellerProfile getOwner(Long ownerId) {
        RequestChecks.positiveId(ownerId, "ownerId");
        return profiles.findById(ownerId).orElseThrow(() -> new SellerProfileNotFoundException(ownerId));
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                List.copyOf(product.getTags()), product.getOwner().getId());
    }

    private ProductPageResponse toPageResponse(Page<Product> result) {
        boolean empty = result.getTotalElements() == 0;
        return new ProductPageResponse(result.map(this::toResponse).getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages(),
                empty || result.isFirst(), empty || result.isLast());
    }
}
