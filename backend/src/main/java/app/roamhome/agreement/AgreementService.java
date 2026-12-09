package app.roamhome.agreement;

import app.roamhome.booking.Booking;
import app.roamhome.property.Property;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AgreementService {

    private final BookingAgreementRepository agreementRepo;

    public AgreementService(BookingAgreementRepository agreementRepo) {
        this.agreementRepo = agreementRepo;
    }

    @Transactional
    public BookingAgreement issueAgreement(Booking booking, Property property, String agreementType) {
        List<BookingAgreement> existing = agreementRepo.findByBookingIdOrderByVersionNumberDesc(booking.getId());
        int nextVersion = existing.isEmpty() ? 1 : existing.get(0).getVersionNumber() + 1;

        String body = """
                ROAMHOME DIGITAL ACCOMMODATION AGREEMENT (v%d — %s)
                ====================================================
                Property: %s (%s, %s)
                Address: %s
                Booking Reference: %s
                Stay Dates: %s to %s (%d consecutive calendar days; 14-day minimum satisfied)
                Max Guests: %d

                ITEMISED FINANCIAL SUMMARY (ZAR)
                - Accommodation Amount: R%.2f
                - Platform Fee: R%.2f
                - Cleaning Fee: R%.2f
                - Deposit Held by RoamHome: R%.2f
                - TOTAL ACCOMMODATION DUE: R%.2f
                (RoamHome membership subscriptions are billed separately.)

                HOUSE RULES & TERMS
                %s

                GOVERNING NOTICE
                RoamHome acts as a digital accommodation marketplace connecting verified tenants and landlords
                in South Africa. Check-in/check-out condition reports and on-platform messaging form part of
                the stay record. Disputes are handled via the RoamHome Safety Centre.
                """.formatted(
                nextVersion,
                agreementType,
                property.getTitle(), property.getSuburb(), property.getCity(),
                property.getFullAddress(),
                booking.getId(),
                booking.getCheckInDate(), booking.getCheckOutDate(), booking.getStayDays(),
                booking.getGuestsCount(),
                booking.getAccommodationAmountCents() / 100.0,
                booking.getPlatformFeeCents() / 100.0,
                booking.getCleaningFeeCents() / 100.0,
                booking.getDepositAmountCents() / 100.0,
                booking.getTotalDueCents() / 100.0,
                property.getHouseRules() != null ? property.getHouseRules() : "Standard RoamHome house rules apply."
        );

        BookingAgreement agreement = new BookingAgreement(
                UUID.randomUUID(), booking.getId(), agreementType, nextVersion, body
        );
        agreement.markLandlordAccepted();
        return agreementRepo.save(agreement);
    }
}
