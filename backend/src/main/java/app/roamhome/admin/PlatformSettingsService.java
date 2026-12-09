package app.roamhome.admin;

import app.roamhome.common.RoamHomeProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class PlatformSettingsService {

    public static final String KEY_PLATFORM_FEE_BPS = "PLATFORM_FEE_BPS";
    public static final String KEY_ACTIVE_PROMO_CODE = "ACTIVE_PROMO_CODE";
    public static final String KEY_PROMO_DISCOUNT_BPS = "PROMO_DISCOUNT_BPS";

    private final PlatformSettingRepository repository;
    private final RoamHomeProperties properties;

    public PlatformSettingsService(PlatformSettingRepository repository, RoamHomeProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public int getEffectivePlatformFeeBps() {
        return repository.findById(KEY_PLATFORM_FEE_BPS)
                .map(s -> {
                    try {
                        return Integer.parseInt(s.getSettingValue());
                    } catch (NumberFormatException e) {
                        return properties.pricing().defaultPlatformFeeBps();
                    }
                })
                .orElse(properties.pricing().defaultPlatformFeeBps());
    }

    public String getActivePromoCode() {
        return repository.findById(KEY_ACTIVE_PROMO_CODE)
                .map(PlatformSetting::getSettingValue)
                .orElse("");
    }

    public int getPromoDiscountBps() {
        return repository.findById(KEY_PROMO_DISCOUNT_BPS)
                .map(s -> {
                    try {
                        return Integer.parseInt(s.getSettingValue());
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .orElse(0);
    }

    @Transactional
    public Map<String, Object> updateSettings(Integer platformFeeBps, String activePromoCode,
                                              Integer promoDiscountBps, UUID actorId) {
        if (platformFeeBps != null) {
            upsert(KEY_PLATFORM_FEE_BPS, String.valueOf(platformFeeBps), actorId);
        }
        if (activePromoCode != null) {
            upsert(KEY_ACTIVE_PROMO_CODE, activePromoCode.trim().toUpperCase(), actorId);
        }
        if (promoDiscountBps != null) {
            upsert(KEY_PROMO_DISCOUNT_BPS, String.valueOf(promoDiscountBps), actorId);
        }
        return currentSettings();
    }

    public Map<String, Object> currentSettings() {
        return Map.of(
                "platformFeeBps", getEffectivePlatformFeeBps(),
                "activePromoCode", getActivePromoCode(),
                "promoDiscountBps", getPromoDiscountBps(),
                "minimumStayDays", properties.booking().minimumStayDays(),
                "customerWalletEnabled", properties.compliance().customerWalletEnabled(),
                "depositsEnabled", properties.compliance().depositsEnabled()
        );
    }

    private void upsert(String key, String value, UUID actorId) {
        PlatformSetting setting = repository.findById(key)
                .map(existing -> {
                    existing.update(value, actorId);
                    return existing;
                })
                .orElseGet(() -> new PlatformSetting(key, value, actorId));
        repository.save(setting);
    }
}
