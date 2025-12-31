package shared;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    @GeneratedValue
    private Long id;
    @ManyToOne
    @JoinColumn(name = "client_id")
    private Client client;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    private BigDecimal balance;

    public Account() {
    }

    public Account(Client client, Currency currency) {
        this.currency = currency;
        this.client = client;
        this.balance = BigDecimal.ZERO;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public Currency getCurrency() {
        return currency;
    }

    public Long getId() {
        return id;
    }

    @Override
    public String toString() {
        return "Account{" +
                "balance=" + balance +
                ", currency=" + currency +
                ", id=" + id +
                '}';
    }
}
