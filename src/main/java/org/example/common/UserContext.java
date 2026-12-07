package org.example.common;

public class UserContext {
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();

    public static void set(String username) { USERNAME.set(username); }
    public static String get() { return USERNAME.get(); }
    public static void remove() { USERNAME.remove(); }
}
