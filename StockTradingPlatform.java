import java.util.*;
import java.io.*;

class Stock implements Serializable {
    private String symbol;
    private String name;
    private double currentPrice;

    public Stock(String symbol, String name, double currentPrice) {
        this.symbol = symbol;
        this.name = name;
        this.currentPrice = currentPrice;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public void updatePrice() {
        Random rand = new Random();
        double fluctuation = (rand.nextDouble() * 0.1) - 0.05;
        currentPrice += currentPrice * fluctuation;
        if (currentPrice < 0.01)
            currentPrice = 0.01;
    }

    @Override
    public String toString() {
        return String.format("%-10s | %-20s | $%.2f", symbol, name, currentPrice);
    }
}

class PortfolioItem implements Serializable {
    private Stock stock;
    private String symbol;
    private int quantity;
    private double averagePurchasePrice;

    public PortfolioItem(Stock stock, int quantity, double averagePurchasePrice) {
        this.stock = stock;
        this.symbol = stock.getSymbol();
        this.quantity = quantity;
        this.averagePurchasePrice = averagePurchasePrice;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getAveragePurchasePrice() {
        return averagePurchasePrice;
    }

    public void addQuantity(int quantity, double price) {
        double totalCost = (this.quantity * this.averagePurchasePrice) + (quantity * price);
        this.quantity += quantity;
        this.averagePurchasePrice = totalCost / this.quantity;
    }

    public void removeQuantity(int quantity) {
        this.quantity -= quantity;
    }

    public double getCurrentValue(double currentMarketPrice) {
        return quantity * currentMarketPrice;
    }

    public double getProfitLoss(double currentMarketPrice) {
        return getCurrentValue(currentMarketPrice) - (quantity * averagePurchasePrice);
    }
}

class User implements Serializable {
    private String username;
    private double balance;
    private Map<String, PortfolioItem> portfolio;

    public User(String username, double initialBalance) {
        this.username = username;
        this.balance = initialBalance;
        this.portfolio = new HashMap<>();
    }

    public String getUsername() {
        return username;
    }

    public double getBalance() {
        return balance;
    }

    public boolean buyStock(Stock stock, int quantity) {
        double cost = stock.getCurrentPrice() * quantity;
        if (balance >= cost) {
            balance -= cost;
            if (portfolio.containsKey(stock.getSymbol())) {
                portfolio.get(stock.getSymbol()).addQuantity(quantity, stock.getCurrentPrice());
            } else {
                portfolio.put(stock.getSymbol(), new PortfolioItem(stock, quantity, stock.getCurrentPrice()));
            }
            return true;
        }
        return false;
    }

    public boolean sellStock(Stock stock, int quantity) {
        if (portfolio.containsKey(stock.getSymbol())) {
            PortfolioItem item = portfolio.get(stock.getSymbol());
            if (item.getQuantity() >= quantity) {
                double revenue = stock.getCurrentPrice() * quantity;
                balance += revenue;
                item.removeQuantity(quantity);
                if (item.getQuantity() == 0) {
                    portfolio.remove(stock.getSymbol());
                }
                return true;
            }
        }
        return false;
    }

    public void viewPortfolio(Map<String, Stock> market) {
        System.out.println("\n=========================================================");
        System.out.println("             PORTFOLIO OF: " + username.toUpperCase());
        System.out.println("=========================================================");
        System.out.printf("Available Cash Balance: $%.2f\n", balance);
        System.out.println("---------------------------------------------------------");

        if (portfolio.isEmpty()) {
            System.out.println("Your portfolio is currently empty.");
            return;
        }

        System.out.printf("%-8s | %-10s | %-12s | %-12s | %-10s\n",
                "Symbol", "Quantity", "Avg Price", "Current Val", "P/L");
        System.out.println("---------------------------------------------------------");

        double totalPortfolioValue = 0;
        double totalProfitLoss = 0;

        for (PortfolioItem item : portfolio.values()) {
            Stock currentMarketStock = market.get(item.getSymbol());
            double currentPrice = currentMarketStock.getCurrentPrice();

            double currentValue = item.getCurrentValue(currentPrice);
            double pl = item.getProfitLoss(currentPrice);

            totalPortfolioValue += currentValue;
            totalProfitLoss += pl;

            System.out.printf("%-8s | %-10d | $%-11.2f | $%-11.2f | $%-9.2f\n",
                    item.getSymbol(),
                    item.getQuantity(),
                    item.getAveragePurchasePrice(),
                    currentValue,
                    pl);
        }
        System.out.println("---------------------------------------------------------");
        System.out.printf("Total Portfolio Asset Value: $%.2f\n", totalPortfolioValue);
        System.out.printf("Total Account Value (Assets + Cash): $%.2f\n", totalPortfolioValue + balance);
        System.out.printf("Total Unrecognized Profit/Loss: $%.2f\n", totalProfitLoss);
        System.out.println("=========================================================");
    }
}

public class StockTradingPlatform {
    private static Map<String, Stock> market = new HashMap<>();
    private static User currentUser;
    private static List<String> transactionLogs = new ArrayList<>();
    private static final String DATA_FILE = "portfolio_data.ser";

    public static void main(String[] args) {
        initializeMarket();

        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome to the Virtual Stock Trading Platform (Code Alpha Internship)!");

        System.out.print("Enter your username to login or register: ");
        String username = scanner.nextLine();

        if (!loadUserData(username)) {
            System.out.println("Creating new account. Initializing with a Virtual $10,000.00 cash balance.");
            currentUser = new User(username, 10000.0);
        }

        while (true) {
            updateMarketPrices();

            System.out.println("\n--- Main Menu ---");
            System.out.println("1. View Market Data");
            System.out.println("2. Buy Stock");
            System.out.println("3. Sell Stock");
            System.out.println("4. View My Portfolio");
            System.out.println("5. View Transaction Logs");
            System.out.println("6. Save & Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    displayMarket();
                    break;
                case "2":
                    handleBuy(scanner);
                    break;
                case "3":
                    handleSell(scanner);
                    break;
                case "4":
                    currentUser.viewPortfolio(market);
                    break;
                case "5":
                    displayTransactionLogs();
                    break;
                case "6":
                    saveUserData();
                    System.out.println("Data saved. Thank you for using the Stock Trading Platform!");
                    scanner.close();
                    return;
                default:
                    System.out.println("Invalid option. Please enter a number from 1 to 6.");
            }
        }
    }

    private static void initializeMarket() {
        market.put("AAPL", new Stock("AAPL", "Apple Inc.", 150.00));
        market.put("GOOGL", new Stock("GOOGL", "Alphabet Inc.", 2800.00));
        market.put("AMZN", new Stock("AMZN", "Amazon.com", 3300.00));
        market.put("TSLA", new Stock("TSLA", "Tesla Inc.", 700.00));
        market.put("MSFT", new Stock("MSFT", "Microsoft Corp.", 290.00));
    }

    private static void updateMarketPrices() {
        for (Stock stock : market.values()) {
            stock.updatePrice();
        }
    }

    private static void displayMarket() {
        System.out.println("\n--- Current Market Data ---");
        System.out.printf("%-10s | %-20s | %s\n", "Symbol", "Company", "Current Price");
        System.out.println("--------------------------------------------------");
        for (Stock stock : market.values()) {
            System.out.println(stock);
        }
        System.out.println("--------------------------------------------------");
    }

    private static void handleBuy(Scanner scanner) {
        displayMarket();
        System.out.print("Enter the symbol of the stock you want to buy: ");
        String symbol = scanner.nextLine().toUpperCase();

        if (!market.containsKey(symbol)) {
            System.out.println("Error: Invalid stock symbol.");
            return;
        }

        Stock stock = market.get(symbol);
        System.out.printf("Current price of %s is $%.2f. Your cash balance is $%.2f.\n",
                stock.getSymbol(), stock.getCurrentPrice(), currentUser.getBalance());
        System.out.print("Enter quantity to buy: ");

        try {
            int quantity = Integer.parseInt(scanner.nextLine());
            if (quantity <= 0) {
                System.out.println("Error: Quantity must be greater than zero.");
                return;
            }

            if (currentUser.buyStock(stock, quantity)) {
                String logMessage = String.format("BOUGHT %d shares of %s at $%.2f each. Total Cost: $%.2f",
                        quantity, stock.getSymbol(), stock.getCurrentPrice(), quantity * stock.getCurrentPrice());
                transactionLogs.add(new Date().toString() + " | " + logMessage);
                System.out.println("Transaction successful! " + logMessage);
            } else {
                System.out.println("Error: Insufficient balance to complete this transaction.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid quantity entered.");
        }
    }

    private static void handleSell(Scanner scanner) {
        currentUser.viewPortfolio(market);
        System.out.print("Enter the symbol of the stock you want to sell: ");
        String symbol = scanner.nextLine().toUpperCase();

        if (!market.containsKey(symbol)) {
            System.out.println("Error: Invalid stock symbol in market.");
            return;
        }

        Stock stock = market.get(symbol);
        System.out.print("Enter quantity to sell: ");

        try {
            int quantity = Integer.parseInt(scanner.nextLine());
            if (quantity <= 0) {
                System.out.println("Error: Quantity must be greater than zero.");
                return;
            }

            if (currentUser.sellStock(stock, quantity)) {
                String logMessage = String.format("SOLD %d shares of %s at $%.2f each. Total Revenue: $%.2f",
                        quantity, stock.getSymbol(), stock.getCurrentPrice(), quantity * stock.getCurrentPrice());
                transactionLogs.add(new Date().toString() + " | " + logMessage);
                System.out.println("Transaction successful! " + logMessage);
            } else {
                System.out.println("Error: You do not own enough shares of this stock.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid quantity entered.");
        }
    }

    private static void displayTransactionLogs() {
        System.out.println("\n--- Transaction History ---");
        if (transactionLogs.isEmpty()) {
            System.out.println("No transactions to display.");
        } else {
            for (String log : transactionLogs) {
                System.out.println(log);
            }
        }
    }

    private static void saveUserData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(currentUser.getUsername() + "_" + DATA_FILE))) {
            oos.writeObject(currentUser);
            System.out.println("Account data persistently saved.");
        } catch (IOException e) {
            System.out.println("Error saving user data: " + e.getMessage());
        }
    }

    private static boolean loadUserData(String username) {
        File file = new File(username + "_" + DATA_FILE);
        if (file.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                currentUser = (User) ois.readObject();
                System.out.println("Welcome back, " + username + "! Portfolio loaded successfully.");
                return true;
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("Error loading user data, creating a new profile.");
                return false;
            }
        }
        return false;
    }
}
