package org.example;

import exceptions.AccountNotFoundException;
import exceptions.BankingOperationException;
import exceptions.InsufficientFundsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import shared.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

public class Banking {
    protected EntityManager em;

    public Banking(EntityManagerFactory emf) {
        this.em = emf.createEntityManager();
    }

    public void close() {
        if (em != null && em.isOpen()) {
            em.close();
        }
    }

    protected <T> T performTransaction(Callable<T> action) {
        EntityTransaction transaction = em.getTransaction();
        transaction.begin();

        try {
            T result = action.call();
            transaction.commit();
            return result;
        } catch (Exception ex) {
            if (transaction.isActive())
                transaction.rollback();
            throw new RuntimeException(ex);
        }
    }

    //clients
    public void createClient(String name) {

        performTransaction(() -> {
            Client client = new Client(name);
            em.persist(client);
            return client;
        });
    }

    public List<Client> getAllClients() {

        return performTransaction(() ->
                em.createQuery("SELECT c FROM Client c", Client.class)
                        .getResultList()
        );
    }

    public Client getClientById(Long id) {

        return em.find(Client.class, id);
    }

    public void updateClient(Client client) {

        performTransaction(() -> {
            em.merge(client);
            return null;
        });
    }

    //accounts
    public void createAccount(Client client, Currency currency) {

        performTransaction(() -> {

            boolean accountExists = em.createQuery(
                            "SELECT COUNT(a) FROM Account a WHERE a.client.id = :clientId AND a.currency = :currency",
                            Long.class)
                    .setParameter("clientId", client.getId())
                    .setParameter("currency", currency)
                    .getSingleResult() > 0;

            if (accountExists) {
                throw new BankingOperationException("An account in this currency already exists.");
            }

            Account account = new Account(client, currency);
            em.persist(account);
            return account;

        });
    }

    public List<Account> getClientAccounts(Long clientId) {

        return em.createQuery("SELECT a FROM Account a WHERE a.client.id = :clientId",
                        Account.class)
                .setParameter("clientId", clientId)
                .getResultList();
    }

    public Account getAccountByCurrency(Long clientId, Currency currency) {

        List<Account> accounts = em.createQuery(
                        "SELECT a FROM Account a WHERE a.client.id = :clientId AND a.currency = :currency",
                        Account.class)
                .setParameter("clientId", clientId)
                .setParameter("currency", currency)
                .getResultList();

        return accounts.isEmpty() ? null : accounts.get(0);
    }

    //currency_rates
    public void createCurrencyRate(Currency currency, BigDecimal rate) {

        performTransaction(() -> {
            CurrencyRate currencyRate = new CurrencyRate(currency, rate);
            em.persist(currencyRate);
            return currencyRate;
        });

    }

    public List<CurrencyRate> getCurrencyRates() {

        return em.createQuery(
                        "SELECT cr FROM CurrencyRate cr " +
                                "WHERE cr.rateDateTime = (SELECT MAX(cr2.rateDateTime) " +
                                "FROM CurrencyRate cr2 " +
                                "WHERE cr2.currency = cr.currency) ", CurrencyRate.class)
                .getResultList();

    }

    public BigDecimal getOneCurrencyRate(Currency currency) {

        List<BigDecimal> rates = em.createQuery(
                        "SELECT cr.rate FROM CurrencyRate cr " +
                                "WHERE cr.currency = :currency " +
                                "ORDER BY cr.rateDateTime DESC",
                        BigDecimal.class)
                .setParameter("currency", currency)
                .setMaxResults(1)
                .getResultList();

        return rates.isEmpty() ? BigDecimal.ZERO : rates.get(0);
    }

    //transactions
    private void logTransaction(Account from, Account to,
                                BigDecimal amountFrom, BigDecimal amountTo,
                                TransactionType type) {

        Transaction tx = new Transaction();

        tx.setDateTime(LocalDateTime.now());
        tx.setFromAccount(from);
        tx.setToAccount(to);
        if (from != null) {
            tx.setFromCurrency(from.getCurrency());
        }
        tx.setAmountFrom(amountFrom);
        tx.setToCurrency(to.getCurrency());
        tx.setAmountTo(amountTo);
        tx.setTransactionType(type);

        em.persist(tx);
        System.out.println(tx);
    }

    public void deposit(Long accountId, BigDecimal amountTo) {

        performTransaction(() -> {
            Account account = getAccount(accountId);
            account.setBalance(account.getBalance().add(amountTo));
            logTransaction(null, account, BigDecimal.valueOf(0), amountTo, TransactionType.DEPOSIT);
            return null;
        });

    }

    public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {

        performTransaction(() -> {
            Account fromAccount = getAccount(fromAccountId);
            Account toAccount = getAccount(toAccountId);
            BigDecimal balance = getBalance(fromAccount, amount);
            fromAccount.setBalance(balance.subtract(amount));
            toAccount.setBalance(toAccount.getBalance().add(amount));
            logTransaction(fromAccount, toAccount, amount, amount, TransactionType.TRANSFER);
            return null;
        });

    }

    public void conversion(Long clientId, Currency currencyFrom, Currency currencyTo, BigDecimal amount) {

        performTransaction(() -> {
            Account accountFrom = getAccountByCurrency(clientId, currencyFrom);

            if (accountFrom == null)
                throw new AccountNotFoundException("Account by  currency: " + currencyFrom + " not found");

            Account accountTo = getAccountByCurrency(clientId, currencyTo);

            if (accountTo == null)
                throw new AccountNotFoundException("Account by  currency: " + currencyTo + " not found");

            BigDecimal balance = getBalance(accountFrom, amount);
            accountFrom.setBalance(balance.subtract(amount));
            BigDecimal amountTo = convertCurrency(currencyFrom, currencyTo, amount);

            accountTo.setBalance(accountTo.getBalance().add(amountTo));

            logTransaction(accountFrom, accountTo, amount, amountTo, TransactionType.CONVERSION);

            return null;
        });

    }

    //service
    private Account getAccount(Long accountId) {

        Account account = em.find(Account.class, accountId);

        if (account == null) throw new AccountNotFoundException("Account id " + accountId + " not found");
        return account;
    }

    private BigDecimal getBalance(Account account, BigDecimal amount) {

        BigDecimal balance = account.getBalance();

        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds Account id " + account.getId() +
                    " balance = " + balance);
        }

        return balance;
    }

    public BigDecimal convertCurrency(Currency currencyFrom, Currency currencyTo, BigDecimal amount) {

        BigDecimal result = amount;
        if (currencyFrom.equals(currencyTo)) return result;

        if (currencyFrom.equals(Currency.UAH)) result = convertFromUah(amount, currencyTo);
        else if (currencyTo.equals(Currency.UAH)) result = convertToUah(amount, currencyFrom);
        else {
            result = convertToUah(amount, currencyFrom);
            result = convertFromUah(result, currencyTo);
        }

        return result.setScale(2, RoundingMode.HALF_EVEN);
    }

    private BigDecimal convertToUah(BigDecimal amount, Currency currencyFrom) {

        BigDecimal rate = getOneCurrencyRate(currencyFrom);
        return amount.multiply(rate);

    }

    BigDecimal convertFromUah(BigDecimal amount, Currency currencyTo) {

        BigDecimal rate = getOneCurrencyRate(currencyTo);

        if (rate.compareTo(BigDecimal.ZERO) == 0) {
            throw new ArithmeticException("Currency exchange rate " + currencyTo + " = 0");
        }

        return amount.divide(rate, 10, RoundingMode.HALF_EVEN);
    }
}
