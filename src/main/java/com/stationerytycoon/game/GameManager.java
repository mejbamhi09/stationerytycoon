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
 */
public class GameManager {

    /** Visual event record used by ShopLivePanel to animate customers. */
    public static class LiveEvent {
        public final String customerName;
        public final String customerType;
        public final boolean loyal;
        public final String itemName;
        public final boolean bought;
        public final double amount;
        public final String failLabel;

        public LiveEvent(String customerName, String customerType, boolean loyal,
                         String itemName, boolean bought, double amount, String failLabel) {
            this.customerName = customerName;
            this.customerType = customerType;
            this.loyal = loyal;
            this.itemName = itemName;
            this.bought = bought;
            this.amount = amount;
            this.failLabel = failLabel;
        }
    }

    /** Extra stationery items available to shop & unlock from the Wholesale Godown. */
    public static class GodownProduct {
        public final int itemId;
        public final String name;
        public final String category;
        public final boolean damageable;
        public final double unitCost;
        public final double marketPrice;
        public final double maxPrice;
        public final int initialBundleQty;

        public GodownProduct(int itemId, String name, String category, boolean damageable,
                             double unitCost, double marketPrice, double maxPrice, int initialBundleQty) {
            this.itemId = itemId;
            this.name = name;
            this.category = category;
            this.damageable = damageable;
            this.unitCost = unitCost;
            this.marketPrice = marketPrice;
            this.maxPrice = maxPrice;
            this.initialBundleQty = initialBundleQty;
        }

        public double getBundleTotalCost() {
            return Math.round(unitCost * initialBundleQty);
        }
    }

    /** Morning pop-up mini decision / special deal. */
    public static class MorningDeal {
        public enum Kind { FLASH_BUY, BULK_ORDER, FAIR_SPONSOR, CLEARANCE_LOT }

        public final Kind kind;
        public final String title;
        public final String description;
        public final int itemId;
        public final int quantity;
        public final double moneyAmount;
        public final double repChange;
        public boolean resolved = false;

        public MorningDeal(Kind kind, String title, String description,
                           int itemId, int quantity, double moneyAmount, double repChange) {
            this.kind = kind;
            this.title = title;
            this.description = description;
            this.itemId = itemId;
            this.quantity = quantity;
            this.moneyAmount = moneyAmount;
            this.repChange = repChange;
        }
    }

    private String playerName;
    private String businessName;
    private Difficulty difficulty;

    private int currentDay;
    private int totalDays;
    private double goal;

    private double money;
    private double reputation;
    private double totalRevenue;
    private double totalProfit;
    private double marketingToday;

    private final ShopInventory inventory = new ShopInventory();
    private final ArrayList<Staff> staffList = new ArrayList<>();
    private final ArrayList<Supplier> suppliers = new ArrayList<>();
    private final ArrayList<GodownProduct> godownCatalog = new ArrayList<>();
    private final ArrayList<Customer> todaysCustomers = new ArrayList<>();
    private final ArrayList<LiveEvent> todaysLiveEvents = new ArrayList<>();
    private final ArrayList<DayReport> history = new ArrayList<>();
    private final ArrayList<String> reviews = new ArrayList<>();
    private final ArrayList<ShopUpgrade> upgrades = new ArrayList<>();

    private Loan loan;
    private MarketingCampaign campaign;
    private LoyaltyProgram loyalty = new LoyaltyProgram();
    private MorningDeal currentDeal;
    private int lastDealDay = 0;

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
        createGodownCatalog();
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
        createGodownCatalog();
        for (ShopUpgrade.Type type : ShopUpgrade.Type.values()) {
            upgrades.add(new ShopUpgrade(type));
        }
    }

    public void setRandom(Random random) { this.random = random; }

    private void createSuppliers() {
        suppliers.add(new Supplier(1, "ABC Stationery", 0.0, 1));
        suppliers.add(new Supplier(2, "Dhaka Paper House", 0.05, 20));
        suppliers.add(new Supplier(3, "Modern Wholesale", 0.10, 60));
    }

    private void createGodownCatalog() {
        godownCatalog.clear();
        godownCatalog.add(new GodownProduct(7, "Geometry Box", "School", false, 65, 95, 110, 15));
        godownCatalog.add(new GodownProduct(8, "Sticky Notes Pack", "Office", true, 25, 40, 48, 25));
        godownCatalog.add(new GodownProduct(9, "Heavy Duty Stapler", "Office", false, 110, 165, 190, 12));
        godownCatalog.add(new GodownProduct(10, "A4 Artist Sketchbook", "Art", true, 85, 130, 150, 15));
        godownCatalog.add(new GodownProduct(11, "Watercolor Paint Set", "Art", true, 120, 180, 210, 12));
        godownCatalog.add(new GodownProduct(12, "Luxury Fountain Pen", "Premium", false, 160, 240, 280, 10));
        godownCatalog.add(new GodownProduct(13, "Scientific Calculator", "Electronics", false, 480, 680, 760, 6));
        godownCatalog.add(new GodownProduct(14, "Student School Backpack", "Bags", true, 550, 820, 920, 5));
    }

    public ArrayList<GodownProduct> getGodownCatalog() {
        return godownCatalog;
    }

    /** Buys the initial wholesale bundle from the Godown and adds the new item to the player's shop! */
    public String addProductFromGodown(int itemId) throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (inventory.hasItem(itemId)) {
            throw new InvalidOrderException("This item is already in your shop! Restock it from Stock & Prices.");
        }
        GodownProduct target = null;
        for (GodownProduct gp : godownCatalog) {
            if (gp.itemId == itemId) {
                target = gp;
                break;
            }
        }
        if (target == null) {
            throw new InvalidOrderException("Godown product not found.");
        }

        double totalCost = target.getBundleTotalCost();
        spend(totalCost);

        Item newItem;
        if (target.damageable) {
            newItem = new DamageableItem(target.itemId, target.name, target.unitCost,
                    target.marketPrice, target.marketPrice, target.maxPrice, target.initialBundleQty);
        } else {
            newItem = new PackagedItem(target.itemId, target.name, target.unitCost,
                    target.marketPrice, target.marketPrice, target.maxPrice, target.initialBundleQty);
        }
        inventory.addItem(newItem);
        changeReputation(0.5);

        return "Added " + target.name + " (" + target.initialBundleQty + " units) to your shop for Tk "
                + Math.round(totalCost) + "! You can now restock it anytime from Stock & Prices.";
    }

    // =====================================================================
    //  MORNING MINI-DECISION ENGINE
    // =====================================================================

    public MorningDeal getOrCreateMorningDeal() {
        if (gameOver || currentDay <= 1) {
            return null;
        }
        if (lastDealDay == currentDay) {
            return currentDeal;
        }
        lastDealDay = currentDay;
        currentDeal = null;

        if (random.nextDouble() > 0.75) {
            return null;
        }

        ArrayList<Item> items = inventory.getItems();
        if (items.isEmpty()) return null;

        Item randomItem = items.get(random.nextInt(items.size()));
        int roll = random.nextInt(4);

        if (roll == 0) {
            int qty = 30;
            double unitCost = Math.max(2.0, randomItem.getBuyingCost() * 0.60);
            double totalCost = Math.round(unitCost * qty);
            currentDeal = new MorningDeal(
                    MorningDeal.Kind.FLASH_BUY,
                    "Wholesale Flash Sale!",
                    "A delivery van has surplus " + randomItem.getItemName() + "!\n"
                            + "Buy " + qty + " units right now for Tk " + (int) totalCost
                            + " (40% OFF normal wholesale cost).",
                    randomItem.getItemId(), qty, totalCost, 0
            );
        } else if (roll == 1) {
            Item bestStocked = randomItem;
            for (Item it : items) {
                if (it.getStock() > bestStocked.getStock()) bestStocked = it;
            }
            int qty = Math.max(8, Math.min(25, Math.max(10, bestStocked.getStock() - 2)));
            double payout = Math.round(bestStocked.getMarketPrice() * qty * 1.25);
            currentDeal = new MorningDeal(
                    MorningDeal.Kind.BULK_ORDER,
                    "Urgent School Bulk Order!",
                    "A local school needs " + qty + " x " + bestStocked.getItemName() + " before class!\n"
                            + "Deliver from your stock to earn Tk " + (int) payout
                            + " (+25% bonus) & +3 Reputation.",
                    bestStocked.getItemId(), qty, payout, 3.0
            );
        } else if (roll == 2) {
            double fee = 450;
            currentDeal = new MorningDeal(
                    MorningDeal.Kind.FAIR_SPONSOR,
                    "Sponsor Student Art Fair?",
                    "Organizers of the neighborhood Student Fair want " + businessName + " as a sponsor.\n"
                            + "Pay Tk " + (int) fee + " to boost your shop Reputation by +6!",
                    -1, 0, fee, 6.0
            );
        } else {
            double lotCost = 0;
            for (Item it : items) {
                lotCost += it.getBuyingCost() * 6 * 0.55;
            }
            lotCost = Math.max(200, Math.round(lotCost));
            currentDeal = new MorningDeal(
                    MorningDeal.Kind.CLEARANCE_LOT,
                    "Clearance Mystery Lot!",
                    "A retiring shopkeeper is selling his remaining stock cheap!\n"
                            + "Get +6 units of EVERY item in your shop for just Tk " + (int) lotCost + ".",
                    -1, 6, lotCost, 1.0
            );
        }
        return currentDeal;
    }

    public String acceptMorningDeal() throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (currentDeal == null || currentDeal.resolved) {
            throw new InvalidOrderException("No active morning offer available.");
        }
        MorningDeal d = currentDeal;

        if (d.kind == MorningDeal.Kind.FLASH_BUY) {
            Item item = inventory.searchItem(d.itemId);
            if (item == null) throw new InvalidOrderException("Item not found.");
            spend(d.moneyAmount);
            item.receiveStock(d.quantity, d.moneyAmount / d.quantity);
            d.resolved = true;
            return "Deal accepted! Added " + d.quantity + " x " + item.getItemName() + " to your shelves.";

        } else if (d.kind == MorningDeal.Kind.BULK_ORDER) {
            Item item = inventory.searchItem(d.itemId);
            if (item == null || item.getStock() < d.quantity) {
                throw new InvalidOrderException("Not enough stock! You need " + d.quantity
                        + " units of " + (item != null ? item.getItemName() : "item")
                        + " (you have " + (item != null ? item.getStock() : 0) + "). Buy stock first!");
            }
            item.sellStock(d.quantity);
            earn(d.moneyAmount);
            totalRevenue += d.moneyAmount;
            changeReputation(d.repChange);
            d.resolved = true;
            return "Bulk order delivered! Earned Tk " + Math.round(d.moneyAmount) + " and +3 Reputation!";

        } else if (d.kind == MorningDeal.Kind.FAIR_SPONSOR) {
            spend(d.moneyAmount);
            marketingToday += d.moneyAmount;
            changeReputation(d.repChange);
            d.resolved = true;
            return "Sponsored the fair! Your shop reputation jumped by +6!";

        } else {
            spend(d.moneyAmount);
            ArrayList<Item> items = inventory.getItems();
            double perItemCost = (d.moneyAmount / Math.max(1, items.size())) / d.quantity;
            for (Item it : items) {
                it.receiveStock(d.quantity, perItemCost);
            }
            changeReputation(d.repChange);
            d.resolved = true;
            return "Clearance lot bought! Added +" + d.quantity + " units to every item on your shelves.";
        }
    }

    public void declineMorningDeal() {
        if (currentDeal != null) {
            currentDeal.resolved = true;
        }
    }

    // =====================================================================
    //  MONEY AND REPUTATION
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

    public void applyLiveEventAdjustment(double moneyDelta, double repDelta) {
        if (moneyDelta >= 0) {
            money += moneyDelta;
        } else {
            money = Math.max(0, money + moneyDelta);
        }
        changeReputation(repDelta);
    }

    public boolean hasManager() {
        for (Staff s : staffList) {
            if (s instanceof Manager) return true;
        }
        return false;
    }

    private void requireRunning() throws InvalidOrderException {
        if (gameOver) {
            throw new InvalidOrderException("The game is over.");
        }
    }

    // =====================================================================
    //  SHOP MANAGEMENT ACTIONS
    // =====================================================================

    public void setPrice(int itemId, double price) throws InvalidPriceException, InvalidOrderException {
        requireRunning();
        Item item = inventory.searchItem(itemId);
        if (item == null) {
            throw new InvalidOrderException("Item not found.");
        }
        item.setSellingPrice(price);
    }

    public double buyStock(int supplierId, int itemId)
            throws InsufficientMoneyException, InvalidOrderException {
        return buyStock(supplierId, itemId, GameConfig.DEFAULT_ORDER);
    }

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

    public void fireStaff(int index) throws InsufficientMoneyException, InvalidOrderException {
        requireRunning();
        if (index < 0 || index >= staffList.size()) {
            throw new InvalidOrderException("Select a staff member first.");
        }
        Staff staff = staffList.get(index);
        spend(staff.getDailySalary());
        staffList.remove(index);
    }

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
    //  THE BUSINESS DAY (CLASSIC & LIVE MODES)
    // =====================================================================

    public DayReport runDay() throws InvalidOrderException {
        requireRunning();
        todaysLiveEvents.clear();

        DailyEvent event = DailyEvent.random(random);
        DayReport report = new DayReport(currentDay, event.getName() + " - " + event.getDescription());

        double traffic = 1 + staffTraffic() + upgradeTraffic()
                + (campaign != null ? campaign.getTrafficBoost() : 0);
        double reputationFactor = 0.6 + reputation / 100.0 * 0.8;
        double noise = 0.9 + 0.2 * random.nextDouble();
        int normalCount = (int) Math.round(GameConfig.BASE_CUSTOMERS * reputationFactor
                * traffic * event.getTrafficMultiplier() * noise);
        generateCustomers(normalCount);
        report.setCustomers(todaysCustomers.size());

        int capacity = GameConfig.BASE_CAPACITY + staffCapacity() + upgradeCapacity();

        int happySales = 0;
        int position = 0;
        for (Customer customer : todaysCustomers) {
            position++;
            Item item = customer.chooseItem(inventory.getItems(), random);
            if (position > capacity) {
                lose(report, LostReason.BUSY, customer);
                todaysLiveEvents.add(new LiveEvent(customer.getName(), customer.getCustomerType(),
                        customer.isLoyal(), item.getItemName(), false, 0, "Too Busy!"));
                continue;
            }
            int wanted = customer.chooseQuantity(random);
            double price = item.getSellingPrice() * (customer.isLoyal() ? 1 - LoyaltyProgram.DISCOUNT : 1);
            double ratio = price / item.getMarketPrice();
            double tolerance = customer.getPriceTolerance();

            if (item.getStock() == 0) {
                lose(report, LostReason.STOCK, customer);
                todaysLiveEvents.add(new LiveEvent(customer.getName(), customer.getCustomerType(),
                        customer.isLoyal(), item.getItemName(), false, 0, "Out of Stock!"));
                continue;
            }
            if (ratio > tolerance) {
                lose(report, LostReason.PRICE, customer);
                todaysLiveEvents.add(new LiveEvent(customer.getName(), customer.getCustomerType(),
                        customer.isLoyal(), item.getItemName(), false, 0, "Too Expensive!"));
                continue;
            }
            if (ratio > 1) {
                double chance = 1 - (ratio - 1) / (tolerance - 1) * 0.6;
                if (random.nextDouble() > chance) {
                    lose(report, LostReason.PRICE, customer);
                    todaysLiveEvents.add(new LiveEvent(customer.getName(), customer.getCustomerType(),
                            customer.isLoyal(), item.getItemName(), false, 0, "Too Expensive!"));
                    continue;
                }
            }
            if (ratio < 0.9) {
                wanted++;
            }
            int quantity = Math.min(wanted, item.getStock());
            int affordable = (int) Math.floor(customer.getBudget() / price);
            if (affordable < 1) {
                lose(report, LostReason.BUDGET, customer);
                todaysLiveEvents.add(new LiveEvent(customer.getName(), customer.getCustomerType(),
                        customer.isLoyal(), item.getItemName(), false, 0, "Low Budget!"));
                continue;
            }
            quantity = Math.min(quantity, affordable);

            double bill = price * quantity;
            double goodsCost = item.getBuyingCost() * quantity;
            if (item.sellStock(quantity) && customer.spend(bill)) {
                earn(bill);
                report.recordSale(quantity, bill, goodsCost);
                todaysLiveEvents.add(new LiveEvent(customer.getName(), customer.getCustomerType(),
                        customer.isLoyal(), item.getItemName(), true, bill, ""));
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

        ArrayList<Payable> bills = new ArrayList<>();
        bills.add(new FixedCost("Shop rent", GameConfig.RENT));
        bills.add(new FixedCost("Electricity", GameConfig.ELECTRICITY));
        bills.addAll(staffList);
        if (loan != null) {
            bills.add(loan);
        }
        for (Payable bill : bills) {
            double amount = bill.getDailyAmount();
            money -= amount;
            report.addCost(bill.getPayLabel(), amount);
        }

        double protection = Math.min(0.9, staffProtection() + upgradeProtection());
        double riskFactor = event.getDamageMultiplier() * (1 - protection);
        for (Item item : inventory.getItems()) {
            double unitCost = item.getBuyingCost();
            int lostUnits = item.applyDailyRisk(riskFactor, random);
            if (lostUnits > 0) {
                report.recordSpoiled(lostUnits, lostUnits * unitCost);
            }
        }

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

    public boolean processLiveSale(Item item, int quantity, double bill) {
        if (gameOver || item == null || quantity <= 0) return false;
        if (item.sellStock(quantity)) {
            earn(bill);
            totalRevenue += bill;
            double ratio = item.getSellingPrice() / item.getMarketPrice();
            if (ratio <= 1.1) {
                changeReputation(0.20);
                loyalty.addMembers(1);
                if (random.nextInt(4) == 0) {
                    String name = GameConfig.CUSTOMER_NAMES.get(random.nextInt(GameConfig.CUSTOMER_NAMES.size()));
                    reviews.add("Day " + currentDay + " - " + name + ": 5 stars. "
                            + GameConfig.GOOD_REVIEWS.get(random.nextInt(GameConfig.GOOD_REVIEWS.size())));
                }
            } else {
                changeReputation(0.05);
            }
            return true;
        }
        return false;
    }

    public DayReport closeLiveDay(DailyEvent event, int served, int itemsSold, int lost, double salesRevenue, String closeTimeText) {
        if (event == null) event = DailyEvent.random(random);
        DayReport report = new DayReport(currentDay, event.getName() + " (Closed at " + closeTimeText + ")");
        report.setCustomers(served + lost);

        double estimatedGoodsCost = salesRevenue * 0.62;
        if (served > 0) {
            double avgBill = salesRevenue / served;
            double avgCost = estimatedGoodsCost / served;
            int baseQty = Math.max(1, itemsSold / served);
            int extraQty = Math.max(0, itemsSold - (baseQty * served));
            for (int i = 0; i < served; i++) {
                int q = baseQty + (i < extraQty ? 1 : 0);
                report.recordSale(q, avgBill, avgCost);
            }
        }
        for (int i = 0; i < lost; i++) {
            report.recordLost(LostReason.STOCK);
        }

        ArrayList<Payable> bills = new ArrayList<>();
        bills.add(new FixedCost("Shop rent", GameConfig.RENT));
        bills.add(new FixedCost("Electricity", GameConfig.ELECTRICITY));
        bills.addAll(staffList);
        if (loan != null) bills.add(loan);

        for (Payable bill : bills) {
            double amount = bill.getDailyAmount();
            money -= amount;
            report.addCost(bill.getPayLabel(), amount);
        }

        double protection = Math.min(0.9, staffProtection() + upgradeProtection());
        double riskFactor = event.getDamageMultiplier() * (1 - protection);
        for (Item item : inventory.getItems()) {
            double unitCost = item.getBuyingCost();
            int lostUnits = item.applyDailyRisk(riskFactor, random);
            if (lostUnits > 0) {
                report.recordSpoiled(lostUnits, lostUnits * unitCost);
            }
        }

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
            if (campaign.isFinished()) campaign = null;
        }

        report.finish(money, reputation);
        report.setTip(buildTip(report));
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
            return;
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

    public String getShopRank() {
        double nw = getNetWorth();
        if (nw >= 25000) return "Stationery Empire";
        if (nw >= 12000) return "City Book & Art House";
        if (nw >= 5000)  return "Neighborhood Store";
        return "Corner Stationery Stall";
    }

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
    public ArrayList<LiveEvent> getTodaysLiveEvents() { return todaysLiveEvents; }
    public Loan getLoan() { return loan; }
    public MarketingCampaign getCampaign() { return campaign; }
    public LoyaltyProgram getLoyalty() { return loyalty; }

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