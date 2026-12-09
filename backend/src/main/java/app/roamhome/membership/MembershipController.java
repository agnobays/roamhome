package app.roamhome.membership;

import app.roamhome.common.RoamHomeProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/memberships")
public class MembershipController {

    private final MembershipPlanRepository planRepository;
    private final RoamHomeProperties properties;
    private final ObjectMapper objectMapper;

    public MembershipController(MembershipPlanRepository planRepository,
                                RoamHomeProperties properties,
                                ObjectMapper objectMapper) {
        this.planRepository = planRepository;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public record PlanDto(
            UUID id,
            String code,
            String audience,
            String name,
            long monthlyPriceCents,
            String currency,
            String description,
            List<String> features,
            boolean indicativePricing
    ) {}

    public record PlansResponse(
            List<PlanDto> plans,
            String billingSeparationNotice,
            boolean customerWalletEnabled
    ) {}

    @GetMapping("/plans")
    public PlansResponse getPlans(@RequestParam(required = false) String audience) {
        List<PlanDto> plans = planRepository.findByActiveTrueOrderByMonthlyPriceCentsAsc()
                .stream()
                .filter(p -> audience == null || audience.isBlank() || p.getAudience().equalsIgnoreCase(audience))
                .map(p -> new PlanDto(
                        p.getId(),
                        p.getCode(),
                        p.getAudience(),
                        p.getName(),
                        p.getMonthlyPriceCents(),
                        p.getCurrency(),
                        p.getDescription(),
                        parseFeatures(p.getFeaturesJson()),
                        p.isIndicativePricing()
                ))
                .toList();

        return new PlansResponse(
                plans,
                "Membership subscriptions are billed separately from accommodation rent and booking totals. Indicative pricing remains configurable until final approval.",
                properties.compliance().customerWalletEnabled()
        );
    }

    private List<String> parseFeatures(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
