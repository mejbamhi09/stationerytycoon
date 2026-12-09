package com.stationerytycoon.game;

import com.stationerytycoon.model.Cashier;

/** Console test: the game logic works BEFORE we build any screen. */
public class ConsoleTest {

    public static void main(String[] args) throws Exception {
        GameManager game = new GameManager("Test", "My Shop", Difficulty.NORMAL);
        game.hireStaff(new Cashier("Rahim"));
        int notebookId = game.getInventory().searchItem("Notebook").getItemId();
        game.buyStock(2, notebookId, 30);      // supplier 2, Notebook, 30 units

        for (int i = 0; i < 3; i++) {
            System.out.println(game.runDay());
        }
        System.out.println("Money now: Tk " + game.getMoney());
    }
}