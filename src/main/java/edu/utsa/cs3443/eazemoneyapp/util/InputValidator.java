package edu.utsa.cs3443.eazemoneyapp.util;

/**
 * Checks what the user typed on the Create account and Forgot password screens.
 * <p>
 * Each method returns normally when the input is valid and throws an
 * {@link IllegalArgumentException} whose message can be shown to the user when it is not.
 */
public final class InputValidator {

    /**
     * Checks a username: required, 3 to 20 characters, letters and numbers only.
     *
     * @param username the username the user typed
     * @throws IllegalArgumentException if the username breaks one of the rules
     */
    public static void checkUsername(String username) {
        if(username == null || username.isBlank())
            throw new IllegalArgumentException("Username is required.");

        if(username.length() <3 || username.length() > 20)
            throw new IllegalArgumentException("Username must be between 3 and 30 characters.");

        if(!username.matches("[A-Za-z0-9]+"))
            throw new IllegalArgumentException("Username must be in letters or numbers.");
    }

    /**
     * Checks a new password: required, at least 8 characters, no spaces,
     * at least one letter and one number, and the same as the confirmation.
     *
     * @param password          the password the user typed
     * @param confirmedPassword the password typed again in the confirm field
     * @throws IllegalArgumentException if the password breaks one of the rules or the two do not match
     */
    public static void checkPassword(String password, String confirmedPassword) {
        if(password == null || password.isBlank())
            throw new IllegalArgumentException("Password is required.");

        if(password.length() < 8)
            throw new IllegalArgumentException("Password must be at least 8 characters.");

        if(password.contains(" "))
            throw new IllegalArgumentException("Password cannot contain spaces.");

        if(!password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*"))
            throw new IllegalArgumentException("Password must contain a letter and a number.");

        if(!password.equals(confirmedPassword))
            throw new IllegalArgumentException("Passwords do not match.");
    }

    /**
     * Checks a display name: required, at most 30 characters, one word made of
     * letters, periods, apostrophes or hyphens (e.g. "John", "O'Neil", "Mary-Ann").
     *
     * @param displayName the display name the user typed
     * @throws IllegalArgumentException if the display name breaks one of the rules
     */
    public static void checkDisplayName(String displayName) {
        if(displayName == null || displayName.isBlank())
            throw new IllegalArgumentException("Name is required.");

        String name = displayName.trim();
        if(name.length() > 30)
            throw new IllegalArgumentException("Display name is too long.");

        if(!name.matches("[A-Za-z.'-]+")) {
            throw new IllegalArgumentException("Display name can only contains letters, periods, apostrophes, hyphens");
        }
    }
}
