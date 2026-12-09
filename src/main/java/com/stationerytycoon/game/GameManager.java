package com.stationerytycoon.game;

import com.stationerytycoon.exceptions.InsufficientMoneyException;
import com.stationerytycoon.exceptions.InvalidOrderException;
import com.stationerytycoon.exceptions.InvalidPriceException;
import com.stationerytycoon.exceptions.LoanException;
import com.stationerytycoon.model.*;

import java.util.ArrayList;
import java.util.Random;

/**
 * All game rules live here (and in the model classes), never in button code.
 * Flow: morning decisions -> runDay() (open + night) -> DayReport -> next morning.
 */
public class GameManager {

    private String playerName;
    private String businessName;
    private Difficulty difficulty;

    private int currentDay;
    private int totalDays;
    private double goal;

    private double money;
    private double reputation;      // 0 to 100
    private double totalRevenue;
    private double totalProfit;
    private double marketingToday;  // marketing money spent this morning

    private final ShopInventory inventory = new ShopInventory();
    private final ArrayList<Staff> staffList = new ArrayList<>();
    private final ArrayList<Supplier> suppliers = new ArrayList<>();
    private final ArrayList<Customer> todaysCustomers = new ArrayList<>();
    private final ArrayList<DayReport> history = new ArrayList<>();
    private final ArrayList<String> reviews = new ArrayList<>();
    private final ArrayList<ShopUpgrade> upgrades = new ArrayList<>();

    private Loan loan;                 // null when there is no loan
    private MarketingCampaign campaign; // null when no campaign runs
    private LoyaltyProgram loyalty = new LoyaltyProgram();

    private boolean gameOver;
    private boolean won;
    private String endReason = "";

    private Random random = new Random();

    /** Constructor 1: start a NEW game. */
    public GameManager(String playerName, String businessName, Difficulty difficulty) {
        this.playerName = playerName;
        this.businessName = businessName;
        this.difficulty = difficulty;
        this.currentDay = 1;
        this.totalDays = GameConfig.TOTAL_DAYS;
        this.goal = difficulty.getGoal();
        this.money = difficulty.getStartMoney();
        this.reputation = 50;
        inventory.loadStartingItems();
        createSuppliers();
        for (ShopUpgrade.Type type : ShopUpgrade.Type.values()) {
            upgrades.add(new ShopUpgrade(type));
        }
    }

    /** Constructor 2: an empty game that the FileManager fills while LOADING a save file. */
    public GameManager() {
        this.playerName = "";
        this.businessName = "";
        this.difficulty = Difficulty.NORMAL;
        this.currentDay = 1;
        this.totalDays = GameConfig.TOTAL_DAYS;
        createSuppliers();
        for (ShopUpgrade.Type type : ShopUpgrade.Type.values()) {
            upgrades.add(new ShopUpgrade(type));
        }
    }

    public void setRandom(Random random) { this.random = random; }   // used by the balance test

    private void createSuppliers() {
        suppliers.add(new Supplier(1, "ABC Stationery", 0.0, 1));
        suppliers.add(new Supplier(2, "Dhaka Paper House", 0.05, 20));
        suppliers.add(new Supplier(3, "Modern Wholesale", 0.10, 60));
    }

    // =====================================================================
    //  MONEY AND REPUTATION (encapsulated: changed only through checked methods)
    // =====================================================================

    private void spend(double amount) throws InsufficientMoneyException {
        if (amount > money + 0.0001) {
            throw new InsufficientMoneyException("Not enough money! You need Tk "
                    + Math.round(amount) + " but have Tk " + Math.round(money) + ".");
        }
        money -= amount;
    }

    private void earn(double amount) {
        if (amount > 0) {
            money += amount;
        }
    }

    private void changeReputation(double change) {
        reputation = Math.max(0, Math.min(100, reputation + change));
    }

    private void requireRunning() throws InvalidOrderException {
        if (gameOver) {
            throw new InvalidOrderException("The game is over.");
        }
    }

    // =====================================================================
    //  MORNING DECISIONS
    // =====================================================================

    public void setPrice(int itemId, double price) throws InvalidPriceException, InvalidOrderException {
        requireRunning();
        Item item = inventory.searchItem(itemId);
        if (item == null) {
            throw new InvalidOrderException("Item not found.");
        }
        item.setSellingPrice(price);
    }

    /** Overloaded method 1: buy the default amount (10 units). */
    public double buyStock(int supplierId, int itemId)
            throws InsufficientMoneyException, InvalidOrderException {
        return buyStock(supplierId, itemId, GameConfig.DEFAULT_ORDER);
    }

    /** Overloaded method 2: buy a chosen amount. Returns the money paid. */
    public double buyStock(int supplierId, int itemId, int quantity)
            throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        Supplier supplier = findSupplier(supplierId);
        Item item = inventory.searchItem(itemId);
        if (supplier == null || item == null) {
            throw new InvalidOrderException("Supplier or item not found.");
        }
        if (quantity <= 0) {
            throw new InvalidOrderException("Quantity must be at least 1.");
        }
        if (quantity > 500) {
            throw new InvalidOrderException("You cannot order more than 500 units at once.");
        }
        if (quantity < supplier.getMinOrder()) {
            throw new InvalidOrderException(supplier.getSupplierName() + " needs a minimum order of "
                    + supplier.getMinOrder() + " units.");
        }
        double unit = supplier.unitPrice(item);
        double total = unit * quantity;
        spend(total);
        item.receiveStock(quantity, unit);
        return total;
    }

    public void hireStaff(Staff staff) throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (staffList.size() >= GameConfig.MAX_STAFF) {
            throw new InvalidOrderException("Your shop is too small for more than "
                    + GameConfig.MAX_STAFF + " staff.");
        }
        for (Staff s : staffList) {
            if (s.getName().equalsIgnoreCase(staff.getName())) {
                throw new InvalidOrderException("A staff member named " + staff.getName() + " already works here.");
            }
        }
        spend(staff.getHireCost());
        staffList.add(staff);
    }

    /** Firing costs one day of salary (severance). */
    public void fireStaff(int index) throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (index < 0 || index >= staffList.size()) {
            throw new InvalidOrderException("Select a staff member first.");
        }
        Staff staff = staffList.get(index);
        spend(staff.getDailySalary());
        staffList.remove(index);
    }

    // ---- Feature 2: bank loan ----
    public void takeLoan(double amount) throws LoanException, InvalidOrderException {
        requireRunning();
        if (loan != null && !loan.isRepaid()) {
            throw new LoanException("Repay your old loan (Tk " + Math.round(loan.getRemaining())
                    + ") before taking a new one.");
        }
        loan = new Loan(amount);
        earn(amount);
    }

    public void repayLoan(double amount) throws LoanException, InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (loan == null || loan.isRepaid()) {
            throw new LoanException("You have no loan.");
        }
        if (amount > loan.getRemaining()) {
            amount = loan.getRemaining();
        }
        if (amount > money) {
            throw new InsufficientMoneyException("Not enough money to repay Tk " + Math.round(amount) + ".");
        }
        loan.repay(amount);
        money -= amount;
        if (loan.isRepaid()) {
            loan = null;
        }
    }

    // ---- Feature 4: upgrades ----
    public void buyUpgrade(int index) throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (index < 0 || index >= upgrades.size()) {
            throw new InvalidOrderException("Select an upgrade first.");
        }
        ShopUpgrade up = upgrades.get(index);
        if (up.isMaxed()) {
            throw new InvalidOrderException(up.getTitle() + " is already at the maximum level.");
        }
        spend(up.getNextCost());
        up.levelUp();
    }

    // ---- Marketing ----
    public void startCampaign(int kind) throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (!MarketingCampaign.isValidKind(kind)) {
            throw new InvalidOrderException("Unknown marketing campaign.");
        }
        if (campaign != null && !campaign.isFinished()) {
            throw new InvalidOrderException("A campaign is already running: " + campaign);
        }
        double cost = MarketingCampaign.getCost(kind);
        spend(cost);
        marketingToday += cost;
        campaign = new MarketingCampaign(kind);
    }

    // ---- Own feature: loyalty club ----
    public void launchLoyaltyProgram() throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (loyalty.isActive()) {
            throw new InvalidOrderException("The Stationery Club is already running.");
        }
        spend(LoyaltyProgram.LAUNCH_COST);
        marketingToday += LoyaltyProgram.LAUNCH_COST;
        loyalty.launch();
    }

    // =====================================================================
    //  THE BUSINESS DAY  (open the shop, serve customers, night costs)
    // =====================================================================

    public DayReport runDay() throws InvalidOrderException {
        requireRunning();

        DailyEvent event = DailyEvent.random(random);
        DayReport report = new DayReport(currentDay, event.getName() + " - " + event.getDescription());

        // ---- who comes today ----
        double traffic = 1 + staffTraffic() + upgradeTraffic()
                + (campaign != null ? campaign.getTrafficBoost() : 0);
        double reputationFactor = 0.6 + reputation / 100.0 * 0.8;       // 0.6 .. 1.4
        double noise = 0.9 + 0.2 * random.nextDouble();
        int normalCount = (int) Math.round(GameConfig.BASE_CUSTOMERS * reputationFactor
                * traffic * event.getTrafficMultiplier() * noise);
        generateCustomers(normalCount);
        report.setCustomers(todaysCustomers.size());

        int capacity = GameConfig.BASE_CAPACITY + staffCapacity() + upgradeCapacity();

        // ---- the shop is open: polymorphism, each customer type decides in its own way ----
        int happySales = 0;
        int position = 0;
        for (Customer customer : todaysCustomers) {
            position++;
            if (position > capacity) {
                lose(report, LostReason.BUSY, customer);
                continue;
            }
            Item item = customer.chooseItem(inventory.getItems(), random);
            int wanted = customer.chooseQuantity(random);
            double price = item.getSellingPrice() * (customer.isLoyal() ? 1 - LoyaltyProgram.DISCOUNT : 1);
            double ratio = price / item.getMarketPrice();
            double tolerance = customer.getPriceTolerance();

            if (item.getStock() == 0) {
                lose(report, LostReason.STOCK, customer);
                continue;
            }
            if (ratio > tolerance) {
                lose(report, LostReason.PRICE, customer);
                continue;
            }
            // between market price and the tolerance limit the chance to buy falls from 100% to 40%
            if (ratio > 1) {
                double chance = 1 - (ratio - 1) / (tolerance - 1) * 0.6;
                if (random.nextDouble() > chance) {
                    lose(report, LostReason.PRICE, customer);
                    continue;
                }
            }
            if (ratio < 0.9) {
                wanted++;     // a cheap price tempts the customer to take one more
            }
            int quantity = Math.min(wanted, item.getStock());
            int affordable = (int) Math.floor(customer.getBudget() / price);
            if (affordable < 1) {
                lose(report, LostReason.BUDGET, customer);
                continue;
            }
            quantity = Math.min(quantity, affordable);

            double bill = price * quantity;
            double goodsCost = item.getBuyingCost() * quantity;
            if (item.sellStock(quantity) && customer.spend(bill)) {
                earn(bill);
                report.recordSale(quantity, bill, goodsCost);
                if (ratio <= 1.1) {
                    changeReputation(0.20);
                    happySales++;
                    addReview(true, customer, item, null);
                } else {
                    changeReputation(0.05);
                }
            }
        }
        loyalty.addMembers(happySales);

        // ---- night: pay every Payable (rent, electricity, salaries, loan interest) ----
        ArrayList<Payable> bills = new ArrayList<>();
        bills.add(new FixedCost("Shop rent", GameConfig.RENT));
        bills.add(new FixedCost("Electricity", GameConfig.ELECTRICITY));
        bills.addAll(staffList);
        if (loan != null) {
            bills.add(loan);
        }
        for (Payable bill : bills) {
            double amount = bill.getDailyAmount();
            money -= amount;                       // may go below 0 -> bankrupt
            report.addCost(bill.getPayLabel(), amount);
        }

        // ---- night: risk, damaged stock (polymorphism on Item) ----
        double protection = Math.min(0.9, staffProtection() + upgradeProtection());
        double riskFactor = event.getDamageMultiplier() * (1 - protection);
        for (Item item : inventory.getItems()) {
            double unitCost = item.getBuyingCost();
            int lostUnits = item.applyDailyRisk(riskFactor, random);
            if (lostUnits > 0) {
                report.recordSpoiled(lostUnits, lostUnits * unitCost);
            }
        }

        // ---- night: event effects ----
        double extra = event.getExtraCost(reputation);
        if (extra > 0) {
            money -= extra;
            report.addCost(event.getName(), extra);
        }
        changeReputation(event.getReputationChange(reputation));

        report.setMarketing(marketingToday);
        marketingToday = 0;
        if (campaign != null) {
            campaign.endOfDay();
            if (campaign.isFinished()) {
                campaign = null;
            }
        }

        report.finish(money, reputation);
        report.setTip(buildTip(report));
        totalRevenue += report.getRevenue();
        totalProfit += report.getProfit();
        history.add(report);

        currentDay++;
        checkGameEnd();
        return report;
    }

    private void generateCustomers(int normalCount) {
        todaysCustomers.clear();
        for (int i = 0; i < normalCount; i++) {
            todaysCustomers.add(newCustomer(false));
        }
        int members = loyalty.dailyVisitors(random);
        for (int i = 0; i < members; i++) {
            todaysCustomers.add(newCustomer(true));
        }
    }

    private Customer newCustomer(boolean loyal) {
        String name = GameConfig.CUSTOMER_NAMES.get(random.nextInt(GameConfig.CUSTOMER_NAMES.size()));
        int roll = random.nextInt(100);
        Customer customer;
        if (roll < 40) {
            customer = new StudentCustomer(name, random);
        } else if (roll < 70) {
            customer = new OfficeCustomer(name, random);
        } else {
            customer = new ArtCustomer(name, random);
        }
        customer.setLoyal(loyal);
        return customer;
    }

    private void lose(DayReport report, LostReason reason, Customer customer) {
        report.recordLost(reason);
        switch (reason) {
            case STOCK:  changeReputation(-0.30); break;
            case BUSY:   changeReputation(-0.25); break;
            case PRICE:  changeReputation(-0.10); break;
            default:     changeReputation(-0.05); break;
        }
        if (random.nextInt(4) == 0) {
            addReview(false, customer, null, reason);
        }
    }

    private void addReview(boolean good, Customer customer, Item item, LostReason reason) {
        if (good && random.nextInt(3) != 0) {
            return; // only some happy customers write a review
        }
        String text;
        if (good) {
            text = GameConfig.GOOD_REVIEWS.get(random.nextInt(GameConfig.GOOD_REVIEWS.size()));
        } else {
            switch (reason) {
                case PRICE:  text = GameConfig.BAD_REVIEWS.get(0); break;
                case STOCK:  text = GameConfig.BAD_REVIEWS.get(1); break;
                case BUSY:   text = GameConfig.BAD_REVIEWS.get(2); break;
                default:     text = GameConfig.BAD_REVIEWS.get(3); break;
            }
        }
        reviews.add("Day " + currentDay + " - " + customer.getName() + " (" + customer.getCustomerType()
                + "): " + (good ? "5 stars. " : "1 star. ") + text);
        while (reviews.size() > 30) {
            reviews.remove(0);
        }
    }

    private String buildTip(DayReport r) {
        if (r.getLost(LostReason.STOCK) > 2) {
            return "Many customers found empty shelves. Buy more stock in the morning.";
        }
        if (r.getLost(LostReason.BUSY) > 2) {
            return "The shop was too busy. Hire a Cashier or buy the Fast Counter upgrade.";
        }
        if (r.getLost(LostReason.PRICE) > r.getServed() / 2 + 2) {
            return "Your prices are too high for many customers. Try a price closer to the market price.";
        }
        if (r.getProfit() < 0) {
            return "You lost money today. Check your costs: salaries, rent and damaged stock.";
        }
        if (r.getSpoiledUnits() > 6) {
            return "Many items were damaged. A Manager or a Storage Cabinet reduces this.";
        }
        return "Good day! Keep stock high and prices fair to grow your reputation.";
    }

    private void checkGameEnd() {
        if (money < 0) {
            finishGame(false, "BANKRUPT - your money went below 0.");
        } else if (getNetWorth() >= goal) {
            finishGame(true, "You reached the money goal!");
        } else if (currentDay > totalDays) {
            finishGame(false, "Time is up - you did not reach the goal in " + totalDays + " days.");
        }
    }

    private void finishGame(boolean win, String reason) {
        gameOver = true;
        won = win;
        endReason = reason;
    }

    // =====================================================================
    //  STAFF / UPGRADE EFFECT TOTALS  (polymorphic calls over Staff list)
    // =====================================================================

    private double staffTraffic() {
        double total = 0;
        for (Staff s : staffList) total += s.getTrafficBonus();
        return total;
    }

    private int staffCapacity() {
        int total = 0;
        for (Staff s : staffList) total += s.getServiceCapacity();
        return total;
    }

    private double staffProtection() {
        double total = 0;
        for (Staff s : staffList) total += s.getRiskProtection();
        return total;
    }

    private double upgradeTraffic() {
        double total = 0;
        for (ShopUpgrade u : upgrades) total += u.getTrafficBonus();
        return total;
    }

    private int upgradeCapacity() {
        int total = 0;
        for (ShopUpgrade u : upgrades) total += u.getCapacityBonus();
        return total;
    }

    private double upgradeProtection() {
        double total = 0;
        for (ShopUpgrade u : upgrades) total += u.getDamageProtection();
        return total;
    }

    // =====================================================================
    //  SCORE
    // =====================================================================

    public double getNetWorth() {
        return money - (loan != null ? loan.getRemaining() : 0);
    }

    public int calculateScore() {
        double score = Math.max(0, getNetWorth()) / 10 + reputation * 10;
        if (won) {
            score += (totalDays - currentDay + 1) * 150 + 2000;
        }
        return (int) Math.round(score);
    }

    private Supplier findSupplier(int id) {
        for (Supplier s : suppliers) {
            if (s.getSupplierId() == id) return s;
        }
        return null;
    }

    // =====================================================================
    //  GETTERS  (and setters used only by FileManager when loading)
    // =====================================================================

    public String getPlayerName() { return playerName; }
    public String getBusinessName() { return businessName; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getCurrentDay() { return currentDay; }
    public int getTotalDays() { return totalDays; }
    public double getGoal() { return goal; }
    public double getMoney() { return money; }
    public double getReputation() { return reputation; }
    public double getTotalRevenue() { return totalRevenue; }
    public double getTotalProfit() { return totalProfit; }
    public boolean isGameOver() { return gameOver; }
    public boolean isWon() { return won; }
    public String getEndReason() { return endReason; }
    public ShopInventory getInventory() { return inventory; }
    public ArrayList<Staff> getStaffList() { return staffList; }
    public ArrayList<Supplier> getSuppliers() { return suppliers; }
    public ArrayList<DayReport> getHistory() { return history; }
    public ArrayList<String> getReviews() { return reviews; }
    public ArrayList<ShopUpgrade> getUpgrades() { return upgrades; }
    public Loan getLoan() { return loan; }
    public MarketingCampaign getCampaign() { return campaign; }
    public LoyaltyProgram getLoyalty() { return loyalty; }

    /** Used by FileManager. Rebuilds the main numbers from a save file. */
    public void restore(String player, String business, Difficulty diff, int day, int days,
                        double goal, double money, double reputation,
                        double revenue, double profit) {
        this.playerName = player;
        this.businessName = business;
        this.difficulty = diff;
        this.currentDay = Math.max(1, day);
        this.totalDays = Math.max(1, days);
        this.goal = goal;
        this.money = money;
        this.reputation = Math.max(0, Math.min(100, reputation));
        this.totalRevenue = revenue;
        this.totalProfit = profit;
    }

    public double getMarketingToday() { return marketingToday; }
    public void restoreMarketingToday(double amount) { this.marketingToday = Math.max(0, amount); }

    public void restoreLoan(Loan loan) { this.loan = loan; }
    public void restoreCampaign(MarketingCampaign campaign) { this.campaign = campaign; }
    public void restoreLoyalty(LoyaltyProgram loyalty) { this.loyalty = loyalty; }

    public void restoreUpgrade(ShopUpgrade.Type type, int level) {
        for (int i = 0; i < upgrades.size(); i++) {
            if (upgrades.get(i).getType() == type) {
                upgrades.set(i, new ShopUpgrade(type, level));
            }
        }
    }

    @Override
    public String toString() {
        return businessName + " (Day " + currentDay + "/" + totalDays + ", Tk " + Math.round(money) + ")";
    }
}