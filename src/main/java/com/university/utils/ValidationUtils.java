package com.university.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Pattern;

/**
 * أدوات التحقق من صحة البيانات
 */
public class ValidationUtils {
    
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = 
        Pattern.compile("^0[5-7][0-9]{8}$");
    private static final Pattern USERNAME_PATTERN = 
        Pattern.compile("^[a-zA-Z0-9_]{3,20}$");
    private static final Pattern NAME_PATTERN = 
        Pattern.compile("^[\\p{L} .'-]{2,50}$");
    
    public static boolean isValidEmail(String email) {
        if (!isNotEmpty(email)) return false;
        return EMAIL_PATTERN.matcher(email).matches();
    }
    
    public static boolean isValidPhone(String phone) {
        if (!isNotEmpty(phone)) return false;
        return PHONE_PATTERN.matcher(phone).matches();
    }
    
    public static boolean isValidUsername(String username) {
        if (!isNotEmpty(username)) return false;
        return USERNAME_PATTERN.matcher(username).matches();
    }
    
    public static boolean isValidName(String name) {
        if (!isNotEmpty(name)) return false;
        return NAME_PATTERN.matcher(name).matches();
    }
    
    public static boolean isValidGrade(double grade) {
        return grade >= 0 && grade <= 20;
    }
    
    public static boolean isValidGrade(String gradeStr) {
        try {
            double grade = Double.parseDouble(gradeStr);
            return isValidGrade(grade);
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    public static boolean isValidCredits(int credits) {
        return credits > 0 && credits <= 10;
    }
    
    public static boolean isValidLevel(int level) {
        return level >= 1 && level <= 5;
    }
    
    public static boolean isNotEmpty(String text) {
        return text != null && !text.trim().isEmpty();
    }
    
    public static boolean isValidPassword(String password) {
        if (!isNotEmpty(password)) return false;
        return password.length() >= 6;
    }
    
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("فشل في تشفير كلمة المرور", e);
        }
    }
    
    public static String sanitizeInput(String input) {
        if (input == null) return null;
        return input.replaceAll("[<>\"';\\\\]", "").trim();
    }
}