package shared;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;

    private LocalDateTime dateTime;

    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;

    @ManyToOne
    private Account fromAccount;

    @ManyToOne
    private Account toAccount;

    @Enumerated(EnumType.STRING)
    private Currency fromCurrency;

    private BigDecimal amountFrom;

    @Enumerated(EnumType.STRING)
    private Currency toCurrency;

    private BigDecimal amountTo;

    public Transaction() {
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public void setFromAccount(Account fromAccount) {
        this.fromAccount = fromAccount;
    }

    public void setToAccount(Account toAccount) {
        this.toAccount = toAccount;
    }

    public void setFromCurrency(Currency fromCurrency) {
        this.fromCurrency = fromCurrency;
    }

    public void setAmountFrom(BigDecimal amountFrom) {
        this.amountFrom = amountFrom;
    }

    public void setToCurrency(Currency toCurrency) {
        this.toCurrency = toCurrency;
    }

    public void setAmountTo(BigDecimal amountTo) {
        this.amountTo = amountTo;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    @Override
    public String toString() {
        return "Transaction{" +
                "id=" + id +
                ", dateTime=" + dateTime +
                ", transactionType=" + transactionType +
                ", fromAccount=" + fromAccount +
                ", toAccount=" + toAccount +
                ", fromCurrency=" + fromCurrency +
                ", amountFrom=" + amountFrom +
                ", toCurrency=" + toCurrency +
                ", amountTo=" + amountTo +
                '}';
    }
}
