package app.roamhome.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Append-only double-entry financial ledger row (ZAR minor units).
 * Every transaction posts balanced DEBIT and CREDIT rows.
 */
@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

    @Id
    private UUID id;

    @Column(name = "transaction_id", nullable = false)
    private UUID transactionId;

    @Column(name = "account_code", nullable = false, length = 60)
    private String accountCode;

    @Column(name = "entry_type", nullable = false, length = 10)
    private String entryType; // DEBIT or CREDIT

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Column(nullable = false, length = 3)
    private String currency = "ZAR";

    @Column(name = "reference_id", length = 120)
    private String referenceId;

    @Column(length = 255)
    private String memo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected LedgerEntry() {}

    public LedgerEntry(UUID id, UUID transactionId, String accountCode, String entryType,
                       long amountCents, String currency, String referenceId, String memo) {
        this.id = id;
        this.transactionId = transactionId;
        this.accountCode = accountCode;
        this.entryType = entryType;
        this.amountCents = amountCents;
        this.currency = currency;
        this.referenceId = referenceId;
        this.memo = memo;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTransactionId() { return transactionId; }
    public String getAccountCode() { return accountCode; }
    public String getEntryType() { return entryType; }
    public long getAmountCents() { return amountCents; }
    public String getCurrency() { return currency; }
    public String getReferenceId() { return referenceId; }
    public String getMemo() { return memo; }
    public Instant getCreatedAt() { return createdAt; }
}
