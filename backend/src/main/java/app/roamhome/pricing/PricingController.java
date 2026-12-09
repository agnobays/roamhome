package app.roamhome.pricing;

import app.roamhome.common.DomainException;
import app.roamhome.property.Property;
import app.roamhome.property.PropertyRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pricing")
public class PricingController {

    private final PropertyRepository propertyRepository;
    private final PricingEngineService pricingEngine;

    public PricingController(PropertyRepository propertyRepository,
                             PricingEngineService pricingEngine) {
        this.propertyRepository = propertyRepository;
        this.pricingEngine = pricingEngine;
    }

    public record QuoteRequest(
            @NotNull UUID propertyId,
            @NotNull LocalDate checkInDate,
            @NotNull LocalDate checkOutDate
    ) {}

    @PostMapping("/quote")
    public PriceBreakdown quote(@Valid @RequestBody QuoteRequest request) {
        Property property = propertyRepository.findById(request.propertyId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROPERTY_NOT_FOUND",
                        "Property not found."));
        return pricingEngine.calculate(property, request.checkInDate(), request.checkOutDate());
    }
}
