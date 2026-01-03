package org.elDom.ui;

import java.util.Scanner;

public class InputReader {
    private final Scanner sc;

    public InputReader(Scanner sc) {
        this.sc = sc;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    public String readNonEmpty(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isBlank()) return s;
            System.out.println("Enter a value: ");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt);
            try {
                int v = Integer.parseInt(s);
                if (v < min || v > max) {
                    System.out.printf("Enter a number in range between [%d..%d].%n: ", min, max);
                    continue;
                }
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Try again ");
            }
        }
    }

    public long readLong(String prompt, long min) {
        while (true) {
            String s = readLine(prompt);
            try {
                long v = Long.parseLong(s);
                if (v < min) {
                    System.out.printf("Enter a number >= %d.%n: ", min);
                    continue;
                }
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Try again ");
            }
        }
    }
}
