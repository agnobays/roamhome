package app.roamhome.trustpassport;

import app.roamhome.booking.Booking;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates a standards-compliant PDF 1.4 statement for the RoamHome Trust Passport.
 * Strictly excludes raw identity documents, bank details, and opaque credit scores (POPIA-aligned).
 */
@Component
public class TrustPassportPdfGenerator {

    private static final DateTimeFormatter SA_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("Africa/Johannesburg"));

    public byte[] generate(TrustPassportController.TrustPassportResponse passport, List<Booking> completedStays) {
        List<String> lines = new ArrayList<>();
        lines.add("ROAMHOME SOUTH AFRICA — VERIFIED TRUST PASSPORT STATEMENT");
        lines.add("======================================================================");
        lines.add("Member Name:         " + passport.memberName());
        lines.add("Member ID:           " + passport.tenantId());
        lines.add("Identity Status:     " + (passport.identityVerified() ? "IDENTITY VERIFIED" : "PENDING VERIFICATION"));
        lines.add("Account Status:      " + passport.accountStatus());
        lines.add("Member Since:        " + SA_DATE.format(passport.memberSince()));
        lines.add("Completed Stays:     " + passport.completedBookingsCount());
        lines.add("Verified Stay Days:  " + passport.totalVerifiedStayDays() + " consecutive-rule days (>= 14d min)");
        lines.add("On-Time Payments:    " + passport.onTimePaymentsCount() + " verified RoamHome transaction(s)");
        lines.add("Landlord Reviews:    " + passport.verifiedLandlordReviews().size() + " published review(s)");
        lines.add("Dispute Summary:     Open=" + passport.disputes().openCount()
                + " | Resolved=" + passport.disputes().resolvedCount()
                + " | Withdrawn=" + passport.disputes().withdrawnCount()
                + " | Appealed=" + passport.disputes().appealedCount());
        lines.add("");
        lines.add("RENTAL BEHAVIOUR SUMMARY");
        lines.add("----------------------------------------------------------------------");
        wrapText(passport.rentalBehaviourSummary(), 78, lines);
        lines.add("");
        lines.add("VERIFIED COMPLETED STAYS HISTORY");
        lines.add("----------------------------------------------------------------------");
        if (completedStays.isEmpty()) {
            lines.add("No completed RoamHome stays recorded yet. Eligible for human review.");
        } else {
            for (int i = 0; i < Math.min(completedStays.size(), 15); i++) {
                Booking b = completedStays.get(i);
                lines.add(String.format("%d. %s to %s (%d days) | Status: %s | Ref: %s",
                        i + 1,
                        b.getCheckInDate(),
                        b.getCheckOutDate(),
                        b.getStayDays(),
                        b.getStatus().name(),
                        b.getId().toString().substring(0, 8).toUpperCase()));
            }
        }
        lines.add("");
        lines.add("FAIRNESS & POPIA PRIVACY GUARANTEE");
        lines.add("----------------------------------------------------------------------");
        wrapText(passport.fairnessNotice(), 78, lines);
        lines.add("Raw ID documents, payslips, and bank details are never included in this PDF.");

        return buildPdfDocument(lines);
    }

    private void wrapText(String text, int maxWidth, List<String> out) {
        if (text == null || text.isBlank()) return;
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String w : words) {
            if (current.length() + w.length() + 1 > maxWidth) {
                out.add(current.toString());
                current = new StringBuilder(w);
            } else {
                if (!current.isEmpty()) current.append(' ');
                current.append(w);
            }
        }
        if (!current.isEmpty()) {
            out.add(current.toString());
        }
    }

    private byte[] buildPdfDocument(List<String> lines) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n");
        stream.append("/F2 13 Tf\n");
        stream.append("48 790 Td\n");
        if (!lines.isEmpty()) {
            stream.append("(").append(escapePdf(lines.get(0))).append(") Tj\n");
        }
        stream.append("/F1 9.5 Tf\n");
        stream.append("14 TL\n");
        for (int i = 1; i < lines.size(); i++) {
            stream.append("T* (").append(escapePdf(lines.get(i))).append(") Tj\n");
        }
        stream.append("ET\n");

        byte[] contentBytes = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        List<byte[]> objects = new ArrayList<>();
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n"
                .getBytes(StandardCharsets.ISO_8859_1));
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));

        ByteArrayOutputStream obj6 = new ByteArrayOutputStream();
        writeAscii(obj6, "6 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        obj6.writeBytes(contentBytes);
        writeAscii(obj6, "endstream\nendobj\n");
        objects.add(obj6.toByteArray());

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        writeAscii(pdf, "%PDF-1.4\n");

        List<Integer> offsets = new ArrayList<>();
        for (byte[] obj : objects) {
            offsets.add(pdf.size());
            pdf.writeBytes(obj);
        }

        int xrefStart = pdf.size();
        writeAscii(pdf, "xref\n0 " + (objects.size() + 1) + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (int offset : offsets) {
            writeAscii(pdf, String.format("%010d 00000 n \n", offset));
        }
        writeAscii(pdf, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\n");
        writeAscii(pdf, "startxref\n" + xrefStart + "\n%%EOF\n");

        return pdf.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String escapePdf(String raw) {
        String safe = raw.replace("—", "-").replace("–", "-");
        StringBuilder sb = new StringBuilder(safe.length() + 16);
        for (int i = 0; i < safe.length(); i++) {
            char c = safe.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append(c);
            } else if (c >= 32 && c <= 126) {
                sb.append(c);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}
