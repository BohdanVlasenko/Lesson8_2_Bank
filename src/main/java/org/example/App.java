package org.example;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import shared.Account;
import shared.Client;
import shared.Currency;
import shared.CurrencyRate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

public class App {
    private static final Scanner sc = new Scanner(System.in);
    static Banking banking;

    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("Banking");
        banking = new Banking(emf);
        try {
            while (true) {
                printMainMenu();
                String s = sc.nextLine();
                switch (s) {
                    case "1":
                        manageClients();
                        break;
                    case "2":
                        manageCurrencies();
                        break;
                    case "3":
                        manageTransactions();
                        break;
                    default:
                        return;
                }
            }
        } finally {
            banking.close();
            emf.close();
            sc.close();
        }
    }

    private static void printMainMenu() {
        System.out.println("\n==== main menu ====");
        System.out.println("1. Clients");
        System.out.println("2. Currencies");
        System.out.println("3. Transactions");
        System.out.print("-> ");
    }

    //clients
    private static void manageClients() {
        while (true) {
            System.out.println("\n[Clients]");
            System.out.println("1. Add client");
            System.out.println("2. Clients list");
            System.out.println("3. Edit client");
            System.out.println("4. Client accounts");
            System.out.println("5. Add account");
            System.out.println("6. Client balance (UAH)");
            System.out.print("-> ");
            switch (sc.nextLine()) {
                case "1":
                    callWithCatch(App::addClient);
                    break;
                case "2":
                    callWithCatch(App::clientsList);
                    break;
                case "3":
                    callWithCatch(App::editClient);
                    break;
                case "4":
                    callWithCatch(App::clientAccounts);
                    break;
                case "5":
                    callWithCatch(App::addAccount);
                    break;
                case "6":
                    callWithCatch(App::getBalance);
                    break;
                default:
                    return;
            }
        }
    }

    private static void addClient() {
        System.out.print("Enter client name: ");
        String name = sc.nextLine();
        banking.createClient(name);
        System.out.println("Client added!");
    }

    private static void clientsList() {
        List<Client> clients = banking.getAllClients();
        if (clients.isEmpty()) System.out.println("No client found");
        else {
            System.out.println("\nClients list:");
            clients.forEach(c -> System.out.printf("%d. %s%n", c.getId(), c.getName()));
        }
    }

    private static void editClient() {
        System.out.print("client ID: ");
        Long id = Long.parseLong(sc.nextLine());
        Client client = banking.getClientById(id);
        System.out.print("new name (" + client.getName() + "): ");
        String newName = sc.nextLine();
        if (!newName.isEmpty()) {
            client.setName(newName);
            banking.updateClient(client);
            System.out.println("updated!");
        }
    }

    private static void clientAccounts() {
        System.out.print("client ID: ");
        Long id = Long.parseLong(sc.nextLine());
        List<Account> accounts = banking.getClientAccounts(id);
        if (accounts.isEmpty()) {
            System.out.println("Accounts not found!");
        }
        accounts.forEach(System.out::println);
    }

    private static void getBalance() {
        System.out.print("client ID: ");
        Long id = Long.parseLong(sc.nextLine());
        List<Account> accounts = banking.getClientAccounts(id);
        BigDecimal totalUah = accounts.stream()
                .filter(a -> a.getBalance() != null)
                .filter(a -> a.getBalance().compareTo(BigDecimal.ZERO) != 0)
                .map(a -> banking.convertCurrency(a.getCurrency(), Currency.UAH, a.getBalance()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.print("Balance (UAH): " + totalUah);
    }

    private static void addAccount() {
        System.out.print("client ID: ");
        Long id = Long.parseLong(sc.nextLine());
        Client client = banking.getClientById(id);
        Currency currency = inputCurrency("Enter the currency (UAH/USD/EUR): ", false);
        banking.createAccount(client, currency);
    }

    //Currencies
    private static void manageCurrencies() {
        while (true) {
            System.out.println("\n[Currencies]");
            System.out.println("1. Add currency rate");
            System.out.println("2. Currency rates list");
            System.out.print("-> ");
            switch (sc.nextLine()) {
                case "1":
                    callWithCatch(App::addCurrencyRate);
                    break;
                case "2":
                    callWithCatch(App::currencyList);
                    break;
                default:
                    return;
            }
        }
    }

    private static void addCurrencyRate() {
        Currency currency = inputCurrency("Enter the currency (USD/EUR): ", true);
        BigDecimal rate = inputPositiveDecimal("Exchange rate (" + currency + "): ");
        banking.createCurrencyRate(currency, rate);
        System.out.println("Rate successfully added!");
    }

    private static void currencyList() {
        List<CurrencyRate> currencyRate = banking.getCurrencyRates();
        if (currencyRate.isEmpty()) System.out.println("No currency rates found");
        else {
            System.out.println("\nCurrency rate list:");
            currencyRate.forEach(System.out::println);
        }
    }

    //transactions
    private static void manageTransactions() {
        while (true) {
            System.out.println("\n[Transaction]");
            System.out.println("1. Deposit");
            System.out.println("2. Transfer");
            System.out.println("3. conversion");
            System.out.print("-> ");
            switch (sc.nextLine()) {
                case "1":
                    callWithCatch(App::deposit);
                    break;
                case "2":
                    callWithCatch(App::transfer);
                    break;
                case "3":
                    callWithCatch(App::conversion);
                    break;
                default:
                    return;
            }
        }
    }

    private static void deposit() {
        System.out.print("client ID: ");
        Long clientId = Long.parseLong(sc.nextLine());
        Currency currency = inputCurrency("Enter the currency (UAH/USD/EUR): ", false);
        Account account = banking.getAccountByCurrency(clientId, currency);

        if (account == null) {
            throw new IllegalStateException("The client has no account in currency: (" + currency + ")");
        }

        BigDecimal amount = inputPositiveDecimal("Enter the amount (" + currency + "): ");
        banking.deposit(account.getId(), amount);
    }

    private static void transfer() {
        System.out.print("client from ID: ");
        Long clientFromId = Long.parseLong(sc.nextLine());
        System.out.print("client to ID: ");
        Long clientToId = Long.parseLong(sc.nextLine());

        Currency currency = inputCurrency("Enter the currency (UAH/USD/EUR): ", false);
        Account accountFrom = banking.getAccountByCurrency(clientFromId, currency);

        if (accountFrom == null) {
            throw new IllegalStateException("The client " + clientFromId + " has no account in currency: (" + currency + ")");
        }

        Account accountTo = banking.getAccountByCurrency(clientToId, currency);

        if (accountTo == null) {
            throw new IllegalStateException("The client " + clientToId + " has no account in currency: (" + currency + ")");
        }

        BigDecimal amount = inputPositiveDecimal("Enter the amount (" + currency + "): ");

        banking.transfer(accountFrom.getId(), accountTo.getId(), amount);
    }

    private static void conversion() {
        System.out.print("client ID: ");
        Long id = Long.parseLong(sc.nextLine());

        Currency from = inputCurrency("Enter the currency from (UAH/USD/EUR): ", false);
        Currency to = inputCurrency("Enter the currency to (UAH/USD/EUR): ", false);

        BigDecimal amount = inputPositiveDecimal("Enter the amount (" + from + "): ");

        banking.conversion(id, from, to, amount);
    }

    //service
    private static Currency inputCurrency(String title, boolean withoutHRN) {

        while (true) {
            System.out.print(title);
            String input = sc.nextLine().trim().toUpperCase();

            try {
                Currency currency = Currency.valueOf(input);
                if (withoutHRN && currency == Currency.UAH) {
                    throw new IllegalArgumentException("Invalid currency");
                }
                return Currency.valueOf(input);
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid currency");
            }

        }
    }

    private static BigDecimal inputPositiveDecimal(String title) {
        while (true) {
            System.out.print(title);
            String input = sc.nextLine().trim();
            try {
                BigDecimal value = new BigDecimal(input);
                if (value.compareTo(BigDecimal.ZERO) <= 0) {
                    System.out.println("Error: Value must be greater than zero");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number format. Example: 42.50");
            }
        }
    }

    private static void callWithCatch(Runnable method) {

        try {
            method.run();
        } catch (Exception e) {
            System.err.println("EROOR: " + e.getMessage());
            //e.printStackTrace();
        }
    }
}
