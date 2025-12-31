package shared;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "currency_rates")
public class CurrencyRate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;
    @Enumerated(EnumType.STRING)
    private Currency currency;
    private BigDecimal rate;
    private LocalDateTime rateDateTime;

    public CurrencyRate() {
    }

    public CurrencyRate(Currency currency, BigDecimal rate) {
        this.currency = currency;
        this.rate = rate;
        this.rateDateTime = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return "CurrencyRate{" +
                "currency: " + currency +
                ", rate = " + rate +
                ", Date = " + rateDateTime +
                '}';
    }
}
