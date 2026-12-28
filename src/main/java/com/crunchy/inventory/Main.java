package com.crunchy.inventory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Main {
    private static BufferedReader in;
    /** The shipped lookup structure (see DECISIONS.md). Rebuilt whenever the item list changes. */
    private static ItemLookup index = new MapLookup();

    /** Thrown internally when stdin closes (Ctrl+D / piped input ends) so we can exit cleanly. */
    private static class InputClosed extends Exception {}

    public static void main(String[] args) {
        in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        Path file = Path.of(args.length > 0 ? args[0] : "inventory.csv");
        InventoryStore store = new InventoryStore(file);
        List<Item> items;
        try {
            items = store.load();
        } catch (IOException e) {
            System.out.println("Could not read " + file + " (" + e.getClass().getSimpleName() + "). Starting with an empty inventory.");
            items = new ArrayList<>();
        }
        store.warnings().forEach(w -> System.out.println("Warning: " + w));
        rebuildIndex(items);
        System.out.println("Loaded " + items.size() + " item(s) from " + file);

        try {
            run(items, store);
        } catch (InputClosed e) {
            System.out.println("\nInput closed. Goodbye.");
        }
    }

    private static void rebuildIndex(List<Item> items) {
        ItemLookup fresh = new MapLookup();
        items.forEach(fresh::add);
        index = fresh;
    }

    private static void run(List<Item> items, InventoryStore store) throws InputClosed {
        while (true) {
            System.out.println("\n1) Add item  2) List items  3) Remove item  4) Find by name  5) Quit");
            int choice = ask("Choose: ", raw -> Validators.menuChoice(raw, 1, 5));
            switch (choice) {
                case 1 -> add(items, store);
                case 2 -> list(items);
                case 3 -> remove(items, store);
                case 4 -> find();
                case 5 -> { System.out.println("Goodbye."); return; }
            }
        }
    }

    private static void add(List<Item> items, InventoryStore store) throws InputClosed {
        String name = ask("Name: ", Validators::name);
        int qty = ask("Quantity: ", Validators::quantity);
        String price = ask("Price: ", Validators::price);
        items.add(new Item(name, qty, price));
        rebuildIndex(items);
        persist(items, store);
        System.out.println("Added.");
    }

    private static void find() throws InputClosed {
        String name = ask("Name to find: ", Validators::name);
        index.findByName(name).ifPresentOrElse(
                it -> System.out.printf("Found: %s  x%d  @ %s%n", it.name(), it.quantity(), it.price()),
                () -> System.out.println("No item named \"" + name + "\"."));
    }

    private static void list(List<Item> items) {
        if (items.isEmpty()) { System.out.println("(inventory is empty)"); return; }
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            System.out.printf("%d. %s  x%d  @ %s%n", i + 1, it.name(), it.quantity(), it.price());
        }
    }

    private static void remove(List<Item> items, InventoryStore store) throws InputClosed {
        if (items.isEmpty()) { System.out.println("Nothing to remove."); return; }
        list(items);
        int n = ask("Number to remove: ", raw -> Validators.menuChoice(raw, 1, items.size()));
        Item gone = items.remove(n - 1);
        rebuildIndex(items);
        persist(items, store);
        System.out.println("Removed " + gone.name() + ".");
    }

    private static void persist(List<Item> items, InventoryStore store) {
        try {
            store.save(items);
        } catch (IOException e) {
            System.out.println("Warning: could not save to disk (" + e.getClass().getSimpleName()
                    + "). Your change is kept in memory only; check the folder is writable.");
        }
    }

    private interface Parser<T> { T parse(String raw) throws InvalidInputException; }

    /** Prompt until the input validates. Never throws on bad input. */
    private static <T> T ask(String prompt, Parser<T> parser) throws InputClosed {
        while (true) {
            System.out.print(prompt);
            String line;
            try {
                line = in.readLine();
            } catch (IOException e) {
                throw new InputClosed();
            }
            if (line == null) throw new InputClosed();
            try {
                return parser.parse(line);
            } catch (InvalidInputException e) {
                System.out.println("Invalid input: " + e.getMessage() + " Try again.");
            }
        }
    }
}
