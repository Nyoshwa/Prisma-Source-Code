package AccPrisma;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

//shared account logic used by both the console version and the GUI (Swing or JavaFX)
public class AccountService {

    private static final File ACCOUNTS_FILE = new File("RegisteredAccount.txt");

    public static class Account {
        public final String username;
        public final String password;
        public final String type;

        public Account(String username, String password, String type) {
            this.username = username;
            this.password = password;
            this.type = type;
        }
    }

    public enum RegisterResult { SUCCESS, USERNAME_TAKEN, ERROR }
    public enum LoginResult { SUCCESS, ACCOUNT_NOT_FOUND, WRONG_PASSWORD, WRONG_ROLE, ERROR }
    public enum ChangePasswordResult { SUCCESS, WRONG_CURRENT, INVALID_NEW, ACCOUNT_NOT_FOUND, ERROR }

    public RegisterResult register(String username, String password, String type) {
        try {
            ACCOUNTS_FILE.createNewFile();

            if (usernameExists(username)) {
                return RegisterResult.USERNAME_TAKEN;
            }

            try (FileWriter writer = new FileWriter(ACCOUNTS_FILE, true)) {
                writer.write(username + "," + password + "," + type + "\n");
            }

            return RegisterResult.SUCCESS;

        } catch (IOException e) {
            return RegisterResult.ERROR;
        }
    }

    public static class LoginAttempt {
        public final LoginResult result;
        public final Account account;

        public LoginAttempt(LoginResult result, Account account) {
            this.result = result;
            this.account = account;
        }
    }

    public LoginAttempt login(String username, String password, String expectedType) {
        if (!ACCOUNTS_FILE.exists()) {
            return new LoginAttempt(LoginResult.ACCOUNT_NOT_FOUND, null);
        }

        try {
            Account account = findAccount(username);

            if (account == null) {
                return new LoginAttempt(LoginResult.ACCOUNT_NOT_FOUND, null);
            }
            if (!account.password.equals(password)) {
                return new LoginAttempt(LoginResult.WRONG_PASSWORD, null);
            }
            if (!account.type.equals(expectedType)) {
                return new LoginAttempt(LoginResult.WRONG_ROLE, account);
            }

            return new LoginAttempt(LoginResult.SUCCESS, account);

        } catch (IOException e) {
            return new LoginAttempt(LoginResult.ERROR, null);
        }
    }

    //Used by the Settings > Profile screen. Returns null if there is no such account.
    public Account getAccount(String username) {
        if (username == null || !ACCOUNTS_FILE.exists()) {
            return null;
        }
        try {
            return findAccount(username);
        } catch (IOException e) {
            return null;
        }
    }

    //Changes a password after checking the current one. The accounts file is one
    //"username,password,type" line per account, so a comma in the new password would
    //break that line and is rejected. Only the matching line is rewritten.
    public ChangePasswordResult changePassword(String username, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.isEmpty()
                || newPassword.contains(",") || newPassword.contains("\n") || newPassword.contains("\r")) {
            return ChangePasswordResult.INVALID_NEW;
        }
        if (username == null || !ACCOUNTS_FILE.exists()) {
            return ChangePasswordResult.ACCOUNT_NOT_FOUND;
        }
        try {
            List<String> lines = Files.readAllLines(ACCOUNTS_FILE.toPath());
            for (int i = 0; i < lines.size(); i++) {
                String[] fields = lines.get(i).split(",");
                if (fields.length < 3 || !fields[0].equals(username)) continue;
                if (!fields[1].equals(currentPassword)) {
                    return ChangePasswordResult.WRONG_CURRENT;
                }
                lines.set(i, fields[0] + "," + newPassword + "," + fields[2]);
                Files.write(ACCOUNTS_FILE.toPath(), lines);
                return ChangePasswordResult.SUCCESS;
            }
            return ChangePasswordResult.ACCOUNT_NOT_FOUND;
        } catch (IOException e) {
            return ChangePasswordResult.ERROR;
        }
    }
    //Removes a student's login account (used when a teacher deletes the student record).
    //Only the matching "student" line is removed; every other line is kept as it was.
    public boolean deleteAccount(String username) {
        if (username == null || !ACCOUNTS_FILE.exists()) {
            return false;
        }
        try {
            List<String> kept = new java.util.ArrayList<>();
            boolean removed = false;
            for (String line : Files.readAllLines(ACCOUNTS_FILE.toPath())) {
                String[] fields = line.split(",");
                if (fields.length >= 3 && fields[0].equals(username) && fields[2].equals("student")) {
                    removed = true;
                } else {
                    kept.add(line);
                }
            }
            if (removed) {
                Files.write(ACCOUNTS_FILE.toPath(), kept);
            }
            return removed;
        } catch (IOException e) {
            return false;
        }
    }

    public java.util.List<Account> listAccountsByType(String type) {
        java.util.List<Account> result = new java.util.ArrayList<>();
        if (!ACCOUNTS_FILE.exists()) {
            return result;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(ACCOUNTS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                if (fields.length < 3) continue;
                if (fields[2].equals(type)) {
                    result.add(new Account(fields[0], fields[1], fields[2]));
                }
            }
        } catch (IOException e) {
            // return whatever was collected before the error
        }
        return result;
    }

    private boolean usernameExists(String username) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(ACCOUNTS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                if (fields.length < 3) continue;
                if (fields[0].equals(username)) return true;
            }
        }
        return false;
    }

    private Account findAccount(String username) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(ACCOUNTS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                if (fields.length < 3) continue;
                if (fields[0].equals(username)) {
                    return new Account(fields[0], fields[1], fields[2]);
                }
            }
        }
        return null;
    }
}
