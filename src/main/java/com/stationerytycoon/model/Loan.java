package com.stationerytycoon.model;

import com.stationerytycoon.exceptions.LoanException;

/** Feature 2 - Bank Loan. Daily interest is paid every night until the loan is repaid. */
public class Loan implements Payable, Saveable {

    public static final double DAILY_RATE = 0.01;   // 1% of the remaining loan every day
    public static final double MIN_AMOUNT = 1000;
    public static final double MAX_AMOUNT = 8000;

    private double remaining;

    /** A NEW loan: the amount must follow the bank rules (1000 to 8000). */
    public Loan(double amount) throws LoanException {
        if (Double.isNaN(amount) || amount < MIN_AMOUNT || amount > MAX_AMOUNT) {
            throw new LoanException("Loan must be between Tk " + (int) MIN_AMOUNT
                    + " and Tk " + (int) MAX_AMOUNT + ".");
        }
        this.remaining = amount;
    }

    private Loan() {
    }

    /**
     * A loan loaded from a save file. The 1000 minimum does NOT apply here, because a loan
     * that was partly repaid can legally be smaller than 1000.
     */
    public static Loan fromSave(double remaining) throws LoanException {
        if (Double.isNaN(remaining) || remaining <= 0 || remaining > MAX_AMOUNT) {
            throw new LoanException("Saved loan amount is not valid.");
        }
        Loan loan = new Loan();
        loan.remaining = remaining;
        return loan;
    }

    public double getRemaining() { return remaining; }

    public boolean isRepaid() { return remaining <= 0.0001; }

    /** Pays back part of the loan. */
    public void repay(double amount) throws LoanException {
        if (Double.isNaN(amount) || amount <= 0) {
            throw new LoanException("Repay amount must be more than 0.");
        }
        if (amount > remaining + 0.0001) {
            throw new LoanException("You only owe Tk " + Math.round(remaining) + ".");
        }
        remaining = Math.max(0, remaining - amount);
    }

    @Override
    public String getPayLabel() {
        return "Loan interest (1%)";
    }

    @Override
    public double getDailyAmount() {
        return remaining * DAILY_RATE;
    }

    @Override
    public String toSaveLine() {
        return "LOAN|" + remaining;
    }

    @Override
    public String toString() {
        return "Loan left: Tk " + Math.round(remaining) + " (interest Tk " + Math.round(getDailyAmount()) + "/day)";
    }
}