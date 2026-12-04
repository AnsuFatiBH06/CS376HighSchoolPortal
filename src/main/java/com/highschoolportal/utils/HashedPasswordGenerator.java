package com.highschoolportal.utils;

import java.util.Scanner;

import at.favre.lib.crypto.bcrypt.BCrypt;

/**
 * Console utility that generates and verifies a BCrypt hash for an entered password.
 */
public class HashedPasswordGenerator {
    /**
     * Reads a password from the console, prints its BCrypt hash, and verifies the result.
     *
     * @param args command-line arguments; unused
     */
    public static void main(String[] args) {
        Scanner cons = new Scanner(System.in);

        System.out.print("Enter a password: ");
        String plainEnglishPassword = cons.nextLine();

        cons.close();

        String hashedPassword = BCrypt.withDefaults().hashToString(12, plainEnglishPassword.toCharArray());
    
        System.out.println("==============================================================");
        System.out.println("Plain English Password: " + plainEnglishPassword);
        System.out.println("Hashed Password: " + hashedPassword);
        System.out.println("==============================================================");

        boolean matches = false;

        try {
            matches = BCrypt.verifyer().verify(plainEnglishPassword.toCharArray(), hashedPassword).verified;
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        System.out.println("Do passwords match?: " + matches);
    }
}
