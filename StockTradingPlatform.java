import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

class Stock {
    private String symbol;
    private String name;
    private double price;

    public Stock(String symbol, String name, double price) {
        this.symbol = symbol;
        this.name = name;
        this.price = price;
    }

    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    @Override
    public String toString() {
        return String.format("%-8s %-20s $%.2f", symbol, name, price);
    }
}

class Transaction {
    private String type; // BUY or SELL
    private String symbol;
    private int quantity;
    private double price;
    private String timestamp;

    public Transaction(String type, String symbol, int quantity, double price) {
        this.type = type;
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
        this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    @Override
    public String toString() {
        return String.format("[%s] %-4s %d x %s @ $%.2f (Total: $%.2f)",
                timestamp, type, quantity, symbol, price, quantity * price);
    }
}

class UserPortfolio {
    private String username;
    private double balance;
    private Map<String, Integer> holdings = new HashMap<>();
    private List<Transaction> history = new ArrayList<>();

    public UserPortfolio(String username, double initialBalance) {
        this.username = username;
        this.balance = initialBalance;
    }

    public double getBalance() { return balance; }
    public Map<String, Integer> getHoldings() { return holdings; }
    public List<Transaction> getHistory() { return history; }

    public boolean buyStock(Stock stock, int qty) {
        double cost = stock.getPrice() * qty;
        if (qty <= 0 || cost > balance) {
            return false;
        }
        balance -= cost;
        holdings.put(stock.getSymbol(), holdings.getOrDefault(stock.getSymbol(), 0) + qty);
        history.add(new Transaction("BUY", stock.getSymbol(), qty, stock.getPrice()));
        return true;
    }

    public boolean sellStock(Stock stock, int qty) {
        int owned = holdings.getOrDefault(stock.getSymbol(), 0);
        if (qty <= 0 || qty > owned) {
            return false;
        }
        double proceeds = stock.getPrice() * qty;
        balance += proceeds;
        if (qty == owned) {
            holdings.remove(stock.getSymbol());
        } else {
            holdings.put(stock.getSymbol(), owned - qty);
        }
        history.add(new Transaction("SELL", stock.getSymbol(), qty, stock.getPrice()));
        return true;
    }

    public double getPortfolioValue(Map<String, Stock> market) {
        double value = balance;
        for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
            Stock s = market.get(entry.getKey());
            if (s != null) {
                value += s.getPrice() * entry.getValue();
            }
        }
        return value;
    }

    public void saveToFile(String filename) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            writer.println(username);
            writer.println(balance);
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                writer.println("HOLDING," + entry.getKey() + "," + entry.getValue());
            }
            for (Transaction t : history) {
                writer.println("TX," + t.toString());
            }
            System.out.println("Portfolio saved to " + filename);
        } catch (IOException e) {
            System.out.println("Error saving portfolio: " + e.getMessage());
        }
    }
}

public class StockTradingPlatform {
    private static Map<String, Stock> market = new LinkedHashMap<>();
    private static Scanner scanner = new Scanner(System.in);
    private static Random random = new Random();

    public static void main(String[] args) {
        initializeMarket();
        UserPortfolio portfolio = new UserPortfolio("Trader", 10000.00);
        boolean running = true;

        System.out.println("=== Stock Trading Platform ===");
        while (running) {
            System.out.printf("\nCash Balance: $%.2f | Total Portfolio Value: $%.2f%n",
                    portfolio.getBalance(), portfolio.getPortfolioValue(market));
            System.out.println("1. View Market Data");
            System.out.println("2. Buy Stock");
            System.out.println("3. Sell Stock");
            System.out.println("4. View Portfolio & Holdings");
            System.out.println("5. View Transaction History");
            System.out.println("6. Simulate Market Price Update");
            System.out.println("7. Save Portfolio to File");
            System.out.println("8. Exit");
            System.out.print("Choose an option: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1 -> displayMarket();
                case 2 -> handleBuy(portfolio);
                case 3 -> handleSell(portfolio);
                case 4 -> displayPortfolio(portfolio);
                case 5 -> displayHistory(portfolio);
                case 6 -> simulatePriceChanges();
                case 7 -> portfolio.saveToFile("portfolio.txt");
                case 8 -> {
                    running = false;
                    System.out.println("Exiting Stock Trading Platform. Happy trading!");
                }
                default -> System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }

    private static void initializeMarket() {
        market.put("AAPL", new Stock("AAPL", "Apple Inc.", 185.50));
        market.put("GOOGL", new Stock("GOOGL", "Alphabet Inc.", 142.30));
        market.put("MSFT", new Stock("MSFT", "Microsoft Corp.", 378.20));
        market.put("TSLA", new Stock("TSLA", "Tesla Inc.", 248.40));
        market.put("AMZN", new Stock("AMZN", "Amazon.com Inc.", 153.80));
    }

    private static void displayMarket() {
        System.out.println("\n--- Market Data ---");
        System.out.printf("%-8s %-20s %s%n", "Symbol", "Company", "Price");
        System.out.println("---------------------------------------");
        for (Stock s : market.values()) {
            System.out.println(s);
        }
    }

    private static void handleBuy(UserPortfolio portfolio) {
        displayMarket();
        System.out.print("Enter stock symbol to BUY: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        Stock stock = market.get(symbol);
        if (stock == null) {
            System.out.println("Stock not found.");
            return;
        }
        System.out.print("Enter quantity: ");
        int qty = scanner.nextInt();
        scanner.nextLine();

        if (portfolio.buyStock(stock, qty)) {
            System.out.printf("Successfully bought %d shares of %s at $%.2f each.%n", qty, symbol, stock.getPrice());
        } else {
            System.out.println("Insufficient balance or invalid quantity.");
        }
    }

    private static void handleSell(UserPortfolio portfolio) {
        displayPortfolio(portfolio);
        System.out.print("Enter stock symbol to SELL: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        Stock stock = market.get(symbol);
        if (stock == null) {
            System.out.println("Stock not found.");
            return;
        }
        System.out.print("Enter quantity: ");
        int qty = scanner.nextInt();
        scanner.nextLine();

        if (portfolio.sellStock(stock, qty)) {
            System.out.printf("Successfully sold %d shares of %s at $%.2f each.%n", qty, symbol, stock.getPrice());
        } else {
            System.out.println("Not enough shares owned or invalid quantity.");
        }
    }

    private static void displayPortfolio(UserPortfolio portfolio) {
        System.out.println("\n--- Your Portfolio ---");
        if (portfolio.getHoldings().isEmpty()) {
            System.out.println("No stocks owned yet.");
        } else {
            for (Map.Entry<String, Integer> entry : portfolio.getHoldings().entrySet()) {
                Stock s = market.get(entry.getKey());
                double currentVal = s.getPrice() * entry.getValue();
                System.out.printf("%-8s Qty: %-5d Current Price: $%-8.2f Value: $%.2f%n",
                        entry.getKey(), entry.getValue(), s.getPrice(), currentVal);
            }
        }
        System.out.printf("Cash Balance: $%.2f | Total Value: $%.2f%n",
                portfolio.getBalance(), portfolio.getPortfolioValue(market));
    }

    private static void displayHistory(UserPortfolio portfolio) {
        System.out.println("\n--- Transaction History ---");
        if (portfolio.getHistory().isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        for (Transaction t : portfolio.getHistory()) {
            System.out.println(t);
        }
    }

    private static void simulatePriceChanges() {
        for (Stock s : market.values()) {
            double changePercent = (random.nextDouble() - 0.5) * 0.1; // -5% to +5%
            double newPrice = Math.max(1.0, s.getPrice() * (1 + changePercent));
            s.setPrice(Math.round(newPrice * 100.0) / 100.0);
        }
        System.out.println("Market prices updated!");
        displayMarket();
    }
}
