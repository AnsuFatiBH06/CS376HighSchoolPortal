package com.highschoolportal.utils;

import java.util.Scanner;

import at.favre.lib.crypto.bcrypt.BCrypt;

public class HashedPasswordGenerator {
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
