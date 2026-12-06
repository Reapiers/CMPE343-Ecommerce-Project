import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Entry point and interactive terminal controller for the CMPE 343
 * Java + MySQL Terminal-Based E-Commerce Application.
 * <p>
 * Configures console output encoding for Turkish character support, plays
 * animated startup and shutdown ASCII banners via {@link ConsoleUI}, verifies
 * database connectivity, seeds mandatory default accounts, and orchestrates
 * authentication and polymorphic role-based menus across all four modules:
 * {@link AuthService}, {@link SellerService}, {@link CartAndOrderService},
 * and {@link AdminService}.
 * </p>
 *
 * @author Emir Gündoğdu
 * @author Efe Deniz Işıkören
 * @author İsmet Hancıoğlu
 * @author Berkay Kutlu
 */
public class Main {

    /** Minimum required password length during registration and password updates. */
    private static final int REGISTRATION_MIN_PASSWORD_LENGTH = 6;

    /**
     * Message to show at the top of the next screen. Screens are cleared between menus,
     * so a short notice (e.g., logout) is kept here and printed after the screen is cleared.
     */
    private static String pendingNotice = null;

    /** How many times the current password can be entered wrong before a password change is refused. */
    private static final int MAX_CURRENT_PASSWORD_ATTEMPTS = 3;

    /** Input that cancels the Login or Register form and returns to the main menu. */
    private static final String CANCEL_FORM_INPUT = "0";

    /** Secret main menu option (the course code) that opens the team credits screen. */
    private static final int CREDITS_CODE = 343;

    /**
     * Private constructor to prevent instantiation of the application entry-point class.
     *
     * <p>Author: Emir Gündoğdu</p>
     */
    private Main() {
        // Application entry point
    }

    /**
     * Application entry point.
     * Configures console output streams for Turkish character support, plays the startup
     * animation, tests database connectivity, seeds mandatory default users, runs the
     * main authentication loop, and plays the shutdown animation before exiting.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param args Command-line arguments (not used).
     */
    public static void main(String[] args) {
        configureConsoleEncoding();

        ConsoleUI.playStartupAnimation();

        
        if (!Database.testConnection()) {
            System.out.println();
            System.out.println(ConsoleUI.RED + ConsoleUI.BOLD
                    + "================================================================" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.RED + ConsoleUI.BOLD
                    + "  [STARTUP ABORTED] Cannot connect to MySQL database." + ConsoleUI.RESET);
            System.out.println(ConsoleUI.YELLOW
                    + "  Troubleshooting checklist:" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE
                    + "  1. Ensure the MySQL server is running on localhost:3306." + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE
                    + "  2. Verify user 'myuser' with password '1234' exists and has privileges." + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE
                    + "  3. Run schema.sql to create 'ecommerce_db' and all tables." + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE
                    + "  4. Include mysql-connector-j .jar in the Java classpath." + ConsoleUI.RESET);
            System.out.println(ConsoleUI.RED + ConsoleUI.BOLD
                    + "================================================================" + ConsoleUI.RESET);
            return;
        }
        

        AuthService authService = new AuthService();
        authService.seedDefaultUsers();
        SellerService sellerService = new SellerService();
        CartAndOrderService cartAndOrderService = new CartAndOrderService();
        AdminService adminService = new AdminService();

        Scanner scanner = InputHelper.createUtf8Scanner();
        try {
            runAuthMenu(authService, sellerService, cartAndOrderService, adminService, scanner);
        } catch (Exception e) {
            ConsoleUI.printError("An unexpected application error occurred: " + e.getMessage());
        } finally {
            scanner.close();
        }

        ConsoleUI.playShutdownAnimation();
    }

    /**
     * Configures {@link System#out} and {@link System#err} to match the active OS terminal
     * encoding when running inside an interactive console (e.g., Windows CP857, CP1254,
     * or UTF-8), falling back to UTF-8 when output is redirected inside an IDE.
     * Ensures Turkish characters (such as {@code "Göktuğ Ateş"}) display properly
     * without requiring manual {@code chcp 65001} setup.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören</p>
     */
    private static void configureConsoleEncoding() {
        Charset outputCharset = StandardCharsets.UTF_8;
        if (System.console() != null) {
            String consoleEncoding = System.getProperty("stdout.encoding");
            if (consoleEncoding == null || consoleEncoding.trim().isEmpty()) {
                consoleEncoding = System.getProperty("sun.stdout.encoding");
            }
            if (consoleEncoding != null && !consoleEncoding.trim().isEmpty()) {
                try {
                    outputCharset = Charset.forName(consoleEncoding.trim());
                } catch (Exception ignored) {
                    outputCharset = StandardCharsets.UTF_8;
                }
            }
        }
        System.setOut(new PrintStream(System.out, true, outputCharset));
        System.setErr(new PrintStream(System.err, true, outputCharset));

        // In a real terminal started by run.bat, move the whole application to the middle of the window.
        ConsoleUI.enableCenteredLayout(outputCharset);
    }

    /**
     * Runs the main authentication menu loop (Login, Register, Exit) until the user exits.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören</p>
     *
     * @param authService         The {@link AuthService} handling login and registration.
     * @param sellerService       The {@link SellerService} handling catalog and seller operations.
     * @param cartAndOrderService The {@link CartAndOrderService} handling cart, checkout, coupons, and ratings.
     * @param adminService        The {@link AdminService} handling administrative oversight and actions.
     * @param scanner             The shared UTF-8 {@link Scanner}.
     */
    private static void runAuthMenu(AuthService authService, SellerService sellerService,
                                    CartAndOrderService cartAndOrderService, AdminService adminService,
                                    Scanner scanner) {
        boolean running = true;
        boolean firstScreen = true;
        while (running) {
            try {
                // The first main menu stays under the startup logo; later visits start on a clean screen.
                if (!firstScreen) {
                    ConsoleUI.clearScreen();
                    ConsoleUI.printLogo();
                }
                firstScreen = false;
                showPendingNotice();

                ConsoleUI.printSectionHeader("            " + ConsoleUI.BRAND_NAME + "  |  MAIN MENU");
                ConsoleUI.printMenuOption("1", "Login", ConsoleUI.WHITE);
                ConsoleUI.printMenuOption("2", "Register (Customer or Seller Account)", ConsoleUI.WHITE);
                ConsoleUI.printMenuOption("3", "Exit Application", ConsoleUI.RED);
                ConsoleUI.printDivider();

                int choice = readMenuChoice(scanner, 1, 3, CREDITS_CODE);
                // Like opening a new web page: the chosen screen starts on a clean screen.
                ConsoleUI.clearScreen();
                switch (choice) {
                    case 1:
                        handleLogin(authService, sellerService, cartAndOrderService, adminService, scanner);
                        break;
                    case 2:
                        handleRegister(authService, scanner);
                        break;
                    case 3:
                        running = false;
                        break;
                    case CREDITS_CODE:
                        ConsoleUI.playCredits();
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    default:
                        ConsoleUI.printWarning("Invalid option. Please choose 1-3.");
                        break;
                }
            } catch (EndOfInputException e) {
                System.out.println();
                System.out.println(ConsoleUI.YELLOW
                        + "Terminal input ended. Closing the application." + ConsoleUI.RESET);
                return;
            } catch (RuntimeException e) {
                pendingNotice = ConsoleUI.RED + "[ERROR] An unexpected error occurred: "
                        + e.getMessage() + ". Returning to the main menu." + ConsoleUI.RESET;
            }
        }
    }

    /**
     * Reads a menu option and exits the current forms when terminal input ends.
     *
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @param minimum Smallest valid option.
     * @param maximum Largest valid option.
     * @return The chosen option.
     */
    private static int readMenuChoice(Scanner scanner, int minimum, int maximum) {
        return readMenuChoice(scanner, minimum, maximum, Integer.MIN_VALUE);
    }

    /**
     * Reads a menu option like {@link #readMenuChoice(Scanner, int, int)}, but also accepts
     * one hidden code that is not shown in the menu (used for the credits screen).
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param scanner    The shared UTF-8 {@link Scanner}.
     * @param minimum    Smallest visible option.
     * @param maximum    Largest visible option.
     * @param secretCode Hidden option that is also accepted.
     * @return The chosen option.
     */
    private static int readMenuChoice(Scanner scanner, int minimum, int maximum, int secretCode) {
        while (true) {
            System.out.print(ConsoleUI.CYAN + "  Select an option (" + minimum + "-" + maximum + "): "
                    + ConsoleUI.RESET);
            if (!scanner.hasNextLine()) {
                throw new EndOfInputException();
            }

            try {
                int choice = Integer.parseInt(scanner.nextLine().trim());
                if ((choice >= minimum && choice <= maximum) || choice == secretCode) {
                    return choice;
                }
            } catch (NumberFormatException ignored) {
                // Show the same range for invalid text and numeric options.
            }
            ConsoleUI.printWarning("Invalid option. Please choose " + minimum + "-" + maximum + ".");
        }
    }

    /**
     * Signals that the user typed {@link #CANCEL_FORM_INPUT} to leave the Login or Register form.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private static final class FormCancelledException extends RuntimeException {
        /** Serialization identifier. */
        private static final long serialVersionUID = 1L;

        /**
         * Creates a new form-cancellation exception.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         */
        private FormCancelledException() {
            super();
        }
    }

    /**
     * Reads a required text field and cancels the form if the user types {@link #CANCEL_FORM_INPUT}.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @param prompt  The prompt displayed before reading input.
     * @return The entered non-empty value.
     * @throws FormCancelledException If the user chose to cancel the form.
     */
    private static String readTextOrCancel(Scanner scanner, String prompt) {
        String value = requireInput(InputHelper.readNonEmptyString(scanner, prompt));
        if (CANCEL_FORM_INPUT.equals(value)) {
            throw new FormCancelledException();
        }
        return value;
    }

    /**
     * Reads a password with the given minimum length and cancels the form if the user
     * types {@link #CANCEL_FORM_INPUT}.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param scanner   The shared UTF-8 {@link Scanner}.
     * @param prompt    The prompt displayed before reading input.
     * @param minLength Minimum required password length.
     * @return The entered password.
     * @throws FormCancelledException If the user chose to cancel the form.
     */
    private static String readPasswordOrCancel(Scanner scanner, String prompt, int minLength) {
        while (true) {
            String password = requireInput(InputHelper.readPassword(scanner, prompt, 1));
            if (CANCEL_FORM_INPUT.equals(password.trim())) {
                throw new FormCancelledException();
            }
            if (password.length() >= minLength) {
                return password;
            }
            ConsoleUI.printError("Password must be at least " + minLength + " character(s) long.");
        }
    }

    /**
     * Asks the user to type the password again until it matches, so a typo in the confirmation
     * only repeats this one question instead of the whole form. Cancels the form if the user
     * types {@link #CANCEL_FORM_INPUT}.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param scanner  The shared UTF-8 {@link Scanner}.
     * @param prompt   The prompt displayed before reading the confirmation.
     * @param password The password that the confirmation must match.
     * @throws FormCancelledException If the user chose to cancel the form.
     */
    private static void readPasswordConfirmationOrCancel(Scanner scanner, String prompt, String password) {
        while (true) {
            String confirmation = readPasswordOrCancel(scanner, prompt, 1);
            if (password.equals(confirmation)) {
                return;
            }
            ConsoleUI.printError("Passwords do not match. Please re-enter the confirmation "
                    + "(or type " + CANCEL_FORM_INPUT + " to cancel).");
        }
    }

    /**
     * Reads a valid email address and cancels the form if the user types {@link #CANCEL_FORM_INPUT}.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @param prompt  The prompt displayed before reading input.
     * @return The entered, valid email address.
     * @throws FormCancelledException If the user chose to cancel the form.
     */
    private static String readEmailOrCancel(Scanner scanner, String prompt) {
        while (true) {
            String email = readTextOrCancel(scanner, prompt);
            if (AuthService.isValidEmail(email)) {
                return email;
            }
            ConsoleUI.printError("Invalid email format! Please enter a valid email (e.g., name@example.com).");
        }
    }

    /**
     * Reads a registration username and re-prompts right away if it is not 3-50 characters
     * long or contains characters other than letters, digits, '.', '_' or '-'. Cancels the
     * form if the user types {@link #CANCEL_FORM_INPUT}.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @param prompt  The prompt displayed before reading input.
     * @return The entered, valid username.
     * @throws FormCancelledException If the user chose to cancel the form.
     */
    private static String readUsernameOrCancel(Scanner scanner, String prompt) {
        while (true) {
            String username = readTextOrCancel(scanner, prompt);
            if (AuthService.isValidUsername(username)) {
                return username;
            }
            if (username.length() < 3) {
                ConsoleUI.printError("Username is too short! It must be at least 3 characters long.");
            } else if (username.length() > 50) {
                ConsoleUI.printError("Username is too long! It can be at most 50 characters long.");
            } else {
                ConsoleUI.printError("Username can only contain letters, digits, '.', '_' or '-' (no spaces).");
            }
        }
    }

    /**
     * Reads a first name or surname and re-prompts right away if it contains digits or
     * symbols. Only letters (Turkish letters included) are accepted, optionally separated
     * by a single space, hyphen or apostrophe. Cancels the form if the user types
     * {@link #CANCEL_FORM_INPUT}.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param scanner    The shared UTF-8 {@link Scanner}.
     * @param prompt     The prompt displayed before reading input.
     * @param fieldLabel The field name used in the error message (e.g. "First name").
     * @param isSurname  {@code true} if this is a surname, which may not contain spaces.
     * @return The entered, valid name.
     * @throws FormCancelledException If the user chose to cancel the form.
     */
    private static String readPersonNameOrCancel(Scanner scanner, String prompt, String fieldLabel,
                                                 boolean isSurname) {
        while (true) {
            String personName = readTextOrCancel(scanner, prompt);
            boolean valid = isSurname
                    ? AuthService.isValidSurname(personName)
                    : AuthService.isValidPersonName(personName);
            if (valid) {
                return personName;
            }
            if (personName.length() > 100) {
                ConsoleUI.printError(fieldLabel + " is too long! It can be at most 100 characters long.");
            } else if (isSurname && personName.contains(" ")) {
                ConsoleUI.printError(fieldLabel + " cannot contain spaces.");
            } else {
                ConsoleUI.printError(fieldLabel + " can only contain letters (no digits or symbols).");
            }
        }
    }

    /**
     * Tells the user how to leave the Login or Register form.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private static void printCancelHint() {
        System.out.println(ConsoleUI.YELLOW + "Type " + CANCEL_FORM_INPUT
                + " at any field to cancel and return to the main menu." + ConsoleUI.RESET);
    }

    /**
     * Confirms that the Login or Register form was cancelled (shown on the next, cleared screen).
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private static void printFormCancelled() {
        pendingNotice = ConsoleUI.YELLOW + "[CANCELLED] Returning to the main menu." + ConsoleUI.RESET;
    }

    /**
     * Prints and forgets the {@link #pendingNotice}, if there is one.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private static void showPendingNotice() {
        if (pendingNotice != null) {
            System.out.println(pendingNotice);
            pendingNotice = null;
        }
    }

    /**
     * Rejects the empty value returned by required input helpers at end of input.
     *
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param value Input value to check.
     * @return The non-empty input value.
     */
    private static String requireInput(String value) {
        if (value.isEmpty()) {
            throw new EndOfInputException();
        }
        return value;
    }

    /**
     * Prompts the user for login credentials, authenticates via {@link AuthService},
     * and launches the polymorphic user session on success or allows retrying on failure.
     * Typing {@link #CANCEL_FORM_INPUT} at any field returns to the main menu.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, İsmet Hancıoğlu</p>
     *
     * @param authService         The {@link AuthService} instance.
     * @param sellerService       The {@link SellerService} instance.
     * @param cartAndOrderService The {@link CartAndOrderService} instance.
     * @param adminService        The {@link AdminService} instance.
     * @param scanner             The shared UTF-8 {@link Scanner}.
     */
    private static void handleLogin(AuthService authService, SellerService sellerService,
                                    CartAndOrderService cartAndOrderService, AdminService adminService,
                                    Scanner scanner) {
        while (true) {
            System.out.println();
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD + "--- User Login ---" + ConsoleUI.RESET);
            printCancelHint();
            String username;
            String password;
            try {
                username = readTextOrCancel(scanner, "Username: ");
                password = readPasswordOrCancel(scanner, "Password: ", 1);
            } catch (FormCancelledException e) {
                printFormCancelled();
                return;
            }

            User authenticatedUser = authService.login(username, password);
            if (authenticatedUser != null) {
                // Clear the login form so the username and password are no longer on the screen.
                ConsoleUI.clearScreen();
                ConsoleUI.printSuccess("Login successful! Welcome, " + authenticatedUser.getFullName() + ".");
                runUserSession(authenticatedUser, authService, sellerService,
                        cartAndOrderService, adminService, scanner);
                return;
            }

            if (!InputHelper.readYesNo(scanner, "Would you like to retry logging in? (Y/N): ")) {
                return;
            }
        }
    }

    /**
     * Guides the user through registering a new account with format hints and allows
     * retrying if registration fails. The user first chooses whether the account is a
     * Customer account or a Seller account; a Seller account is created with a
     * {@code PENDING} seller application so an administrator can approve it.
     * Typing {@link #CANCEL_FORM_INPUT} at any field returns to the main menu.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, İsmet Hancıoğlu</p>
     *
     * @param authService The {@link AuthService} instance.
     * @param scanner     The shared UTF-8 {@link Scanner}.
     */
    private static void handleRegister(AuthService authService, Scanner scanner) {
        System.out.println();
        System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                + "--- Choose Account Type ---" + ConsoleUI.RESET);
        ConsoleUI.printMenuOption("1", "Customer (shop and place orders)", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("2", "Seller (list and sell products, requires admin approval)", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("0", "Back to Main Menu", ConsoleUI.RED);
        int accountType = readMenuChoice(scanner, 0, 2);
        if (accountType == 0) {
            return;
        }
        boolean registerAsSeller = (accountType == 2);

        while (true) {
            System.out.println();
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + (registerAsSeller ? "--- Register New Seller Account ---" : "--- Register New Customer Account ---")
                    + ConsoleUI.RESET);
            System.out.println(ConsoleUI.YELLOW
                    + "Format hints: Username 3-50 chars (letters/digits/._-), Password min 6 chars, Email name@example.com"
                    + ConsoleUI.RESET);
            printCancelHint();

            String username;
            String password;
            String name;
            String surname;
            String email;
            try {
                username = readUsernameOrCancel(scanner, "Username: ");
                password = readPasswordOrCancel(scanner,
                        "Password (min " + REGISTRATION_MIN_PASSWORD_LENGTH + " chars): ",
                        REGISTRATION_MIN_PASSWORD_LENGTH);
                readPasswordConfirmationOrCancel(scanner, "Confirm Password: ", password);

                name = readPersonNameOrCancel(scanner, "First Name: ", "First name", false);
                surname = readPersonNameOrCancel(scanner, "Surname: ", "Surname", true);
                email = readEmailOrCancel(scanner, "Email: ");
            } catch (FormCancelledException e) {
                printFormCancelled();
                return;
            }

            if (authService.register(username, password, name, surname, email, registerAsSeller)) {
                InputHelper.pressEnterToContinue(scanner);
                return;
            }

            if (!InputHelper.readYesNo(scanner, "Would you like to try registering again? (Y/N): ")) {
                return;
            }
        }
    }

    /**
     * Runs the polymorphic menu session loop for the authenticated {@link User}.
     * Sellers and Admins first choose between their Customer menu and role-specific menu;
     * standard Customers go directly to their Customer menu.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
     *
     * @param currentUser         The logged-in {@link User} ({@link Customer}, {@link Seller}, or {@link Admin}).
     * @param authService         The {@link AuthService} instance.
     * @param sellerService       The {@link SellerService} instance.
     * @param cartAndOrderService The {@link CartAndOrderService} instance.
     * @param adminService        The {@link AdminService} instance.
     * @param scanner             The shared UTF-8 {@link Scanner}.
     */
    private static void runUserSession(User currentUser, AuthService authService,
                                       SellerService sellerService,
                                       CartAndOrderService cartAndOrderService,
                                       AdminService adminService,
                                       Scanner scanner) {
        boolean hasRolePortal = (currentUser instanceof Seller) || (currentUser instanceof Admin);
        int maxOption = hasRolePortal ? 2 : 8;

        boolean loggedIn = true;
        boolean firstScreen = true;
        while (loggedIn) {
            try {
                // The first menu stays under the "Login successful" message; later menus start clean.
                if (!firstScreen) {
                    ConsoleUI.clearScreen();
                }
                firstScreen = false;
                showPendingNotice();
                currentUser.showMenu();
                int choice = readMenuChoice(scanner, 0, maxOption);

                // Each chosen option opens on a clean screen, like a new web page.
                ConsoleUI.clearScreen();

                if (choice == 0) {
                    loggedIn = false;
                    continue;
                }

                if (hasRolePortal) {
                    if (choice == 1) {
                        runCustomerSubmenu((Customer) currentUser, authService,
                                sellerService, cartAndOrderService, scanner);
                    } else if (choice == 2 && currentUser instanceof Seller) {
                        runSellerSubmenu((Seller) currentUser, sellerService, scanner);
                    } else if (choice == 2 && currentUser instanceof Admin) {
                        runAdminSubmenu((Admin) currentUser, adminService, scanner);
                    }
                } else if (choice == 8 && currentUser instanceof Customer) {
                    System.out.println();
                    System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                            + "--- Apply to Become a Seller ---" + ConsoleUI.RESET);
                    if (InputHelper.readYesNo(scanner, "Do you want to submit a Seller application? (Y/N): ")) {
                        authService.applyForSeller((Customer) currentUser);
                    } else {
                        ConsoleUI.printWarning("Seller application cancelled.");
                    }
                    InputHelper.pressEnterToContinue(scanner);
                } else {
                    handleCustomerOption(currentUser, choice, authService,
                            sellerService, cartAndOrderService, scanner);
                }
            } catch (EndOfInputException e) {
                throw e;
            } catch (RuntimeException e) {
                pendingNotice = ConsoleUI.RED + "[ERROR] An unexpected error occurred: "
                        + e.getMessage() + ". Returning to your menu." + ConsoleUI.RESET;
            }
        }
    }

    /**
     * Runs the dedicated Customer operations submenu (1-7) for a {@link Seller} or {@link Admin}.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param customer            The logged-in {@link Customer} portal user.
     * @param authService         The {@link AuthService} instance.
     * @param sellerService       The {@link SellerService} instance.
     * @param cartAndOrderService The {@link CartAndOrderService} instance.
     * @param scanner             The shared UTF-8 {@link Scanner}.
     */
    private static void runCustomerSubmenu(Customer customer, AuthService authService,
                                           SellerService sellerService,
                                           CartAndOrderService cartAndOrderService,
                                           Scanner scanner) {
        boolean inSubmenu = true;
        while (inSubmenu) {
            try {
                ConsoleUI.clearScreen();
                showPendingNotice();
                customer.showCustomerSubmenu();
                int choice = readMenuChoice(scanner, 0, 7);
                ConsoleUI.clearScreen();

                if (choice == 0) {
                    inSubmenu = false;
                    continue;
                }
                handleCustomerOption(customer, choice, authService,
                        sellerService, cartAndOrderService, scanner);
            } catch (EndOfInputException e) {
                throw e;
            } catch (RuntimeException e) {
                pendingNotice = ConsoleUI.RED + "[ERROR] An unexpected error occurred: "
                        + e.getMessage() + ". Returning to Customer menu." + ConsoleUI.RESET;
            }
        }
    }

    /**
     * Runs the dedicated Seller operations submenu (1-4).
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param seller        The logged-in {@link Seller}.
     * @param sellerService The {@link SellerService} instance.
     * @param scanner       The shared UTF-8 {@link Scanner}.
     */
    private static void runSellerSubmenu(Seller seller, SellerService sellerService, Scanner scanner) {
        boolean inSubmenu = true;
        while (inSubmenu) {
            try {
                ConsoleUI.clearScreen();
                showPendingNotice();
                seller.showSellerSubmenu();
                int choice = readMenuChoice(scanner, 0, 4);
                ConsoleUI.clearScreen();

                switch (choice) {
                    case 0:
                        inSubmenu = false;
                        break;
                    case 1:
                        sellerService.addProduct(seller, scanner);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 2:
                        sellerService.manageOwnProductsMenu(seller, scanner);
                        break;
                    case 3:
                        sellerService.viewSalesHistory(seller);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 4:
                        sellerService.viewSellerStatistics(seller);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    default:
                        ConsoleUI.printWarning("Invalid Seller option.");
                        break;
                }
            } catch (EndOfInputException e) {
                throw e;
            } catch (RuntimeException e) {
                pendingNotice = ConsoleUI.RED + "[ERROR] An unexpected error occurred: "
                        + e.getMessage() + ". Returning to Seller menu." + ConsoleUI.RESET;
            }
        }
    }

    /**
     * Runs the dedicated Admin operations submenu (1-5).
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param admin        The logged-in {@link Admin}.
     * @param adminService The {@link AdminService} instance.
     * @param scanner      The shared UTF-8 {@link Scanner}.
     */
    private static void runAdminSubmenu(Admin admin, AdminService adminService, Scanner scanner) {
        boolean inSubmenu = true;
        while (inSubmenu) {
            try {
                ConsoleUI.clearScreen();
                showPendingNotice();
                admin.showAdminSubmenu();
                int choice = readMenuChoice(scanner, 0, 5);
                ConsoleUI.clearScreen();

                switch (choice) {
                    case 0:
                        inSubmenu = false;
                        break;
                    case 1:
                        adminService.reviewSellerApplications(admin, scanner);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 2:
                        adminService.viewAllUsers(scanner);
                        break;
                    case 3:
                        adminService.viewAllProductsReadOnly(scanner);
                        break;
                    case 4:
                        adminService.viewSystemStatistics();
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 5:
                        adminService.undoLastAdminAction(admin, scanner);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    default:
                        ConsoleUI.printWarning("Invalid Admin option.");
                        break;
                }
            } catch (EndOfInputException e) {
                throw e;
            } catch (RuntimeException e) {
                pendingNotice = ConsoleUI.RED + "[ERROR] An unexpected error occurred: "
                        + e.getMessage() + ". Returning to Admin menu." + ConsoleUI.RESET;
            }
        }
    }

    /**
     * Executes a shared Customer operation (1-7) for any authenticated {@link User}.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param currentUser         The logged-in {@link User}.
     * @param choice              Menu option between 1 and 7.
     * @param authService         The {@link AuthService} instance.
     * @param sellerService       The {@link SellerService} instance.
     * @param cartAndOrderService The {@link CartAndOrderService} instance.
     * @param scanner             The shared UTF-8 {@link Scanner}.
     */
    private static void handleCustomerOption(User currentUser, int choice,
                                             AuthService authService,
                                             SellerService sellerService,
                                             CartAndOrderService cartAndOrderService,
                                             Scanner scanner) {
        switch (choice) {
            case 1:
                sellerService.browseSearchSortMenu(scanner, currentUser, cartAndOrderService);
                break;
            case 2:
                cartAndOrderService.manageCartMenu(currentUser, scanner);
                break;
            case 3:
                cartAndOrderService.checkout(currentUser, scanner);
                InputHelper.pressEnterToContinue(scanner);
                break;
            case 4:
                cartAndOrderService.winCouponMenu(currentUser, scanner);
                InputHelper.pressEnterToContinue(scanner);
                break;
            case 5:
                cartAndOrderService.ratePurchasedProduct(currentUser, scanner);
                InputHelper.pressEnterToContinue(scanner);
                break;
            case 6:
                cartAndOrderService.viewPurchaseHistory(currentUser);
                InputHelper.pressEnterToContinue(scanner);
                break;
            case 7:
                handleAccountSettingsMenu(currentUser, authService, scanner);
                break;
            default:
                ConsoleUI.printWarning("Invalid menu option.");
                break;
        }
    }

    /**
     * Asks for the user's current password before it can be changed, so that nobody else can
     * change the password of an account that was left logged in. The user has
     * {@link #MAX_CURRENT_PASSWORD_ATTEMPTS} tries and can type {@link #CANCEL_FORM_INPUT} to cancel.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param currentUser The logged-in {@link User}.
     * @param authService The {@link AuthService} instance.
     * @param scanner     The shared UTF-8 {@link Scanner}.
     * @return {@code true} if the correct current password was entered; {@code false} otherwise.
     * @throws FormCancelledException If the user chose to cancel.
     */
    private static boolean confirmCurrentPassword(User currentUser, AuthService authService, Scanner scanner) {
        for (int attempt = 1; attempt <= MAX_CURRENT_PASSWORD_ATTEMPTS; attempt++) {
            String currentPassword = readPasswordOrCancel(scanner, "Current Password: ", 1);
            if (authService.isCurrentPassword(currentUser, currentPassword)) {
                return true;
            }
            int attemptsLeft = MAX_CURRENT_PASSWORD_ATTEMPTS - attempt;
            if (attemptsLeft > 0) {
                ConsoleUI.printError("Current password is incorrect. " + attemptsLeft + " attempt(s) left.");
            }
        }
        ConsoleUI.printError("Current password is incorrect. Password was not updated.");
        return false;
    }

    /**
     * Reads the new value for one account field and saves it. The user can type
     * {@link #CANCEL_FORM_INPUT} at any prompt to leave without changing anything.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param choice      Menu choice: 1 = first name, 2 = surname, 3 = email, 4 = password.
     * @param currentUser The logged-in {@link User}.
     * @param authService The {@link AuthService} instance.
     * @param scanner     The shared UTF-8 {@link Scanner}.
     */
    private static void updateAccountField(int choice, User currentUser, AuthService authService,
                                           Scanner scanner) {
        System.out.println(ConsoleUI.YELLOW + "Type " + CANCEL_FORM_INPUT
                + " to cancel and keep your current value." + ConsoleUI.RESET);
        try {
            switch (choice) {
                case 1:
                    String newName = readPersonNameOrCancel(scanner, "New First Name: ", "First name", false);
                    authService.updateAccountSettings(currentUser, "name", newName);
                    break;
                case 2:
                    String newSurname = readPersonNameOrCancel(scanner, "New Surname: ", "Surname", true);
                    authService.updateAccountSettings(currentUser, "surname", newSurname);
                    break;
                case 3:
                    String newEmail = readEmailOrCancel(scanner, "New Email (e.g., name@example.com): ");
                    authService.updateAccountSettings(currentUser, "email", newEmail);
                    break;
                case 4:
                    if (!confirmCurrentPassword(currentUser, authService, scanner)) {
                        break;
                    }
                    String newPassword = readPasswordOrCancel(scanner,
                            "New Password (min " + REGISTRATION_MIN_PASSWORD_LENGTH + " chars): ",
                            REGISTRATION_MIN_PASSWORD_LENGTH);
                    readPasswordConfirmationOrCancel(scanner, "Confirm New Password: ", newPassword);
                    authService.updateAccountSettings(currentUser, "password", newPassword);
                    break;
                default:
                    ConsoleUI.printWarning("Invalid option.");
                    break;
            }
        } catch (FormCancelledException e) {
            System.out.println(ConsoleUI.YELLOW + "[CANCELLED] No changes were made." + ConsoleUI.RESET);
        }
    }

    /**
     * Runs the interactive Account Settings submenu allowing the user to view profile details,
     * update first name, surname, email, or password, or undo the last personal account change.
     * Typing {@link #CANCEL_FORM_INPUT} while entering a new value cancels that update.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, İsmet Hancıoğlu</p>
     *
     * @param currentUser The logged-in {@link User}.
     * @param authService The {@link AuthService} instance.
     * @param scanner     The shared UTF-8 {@link Scanner}.
     */
    private static void handleAccountSettingsMenu(User currentUser, AuthService authService, Scanner scanner) {
        boolean inSubmenu = true;
        while (inSubmenu) {
            ConsoleUI.clearScreen();
            currentUser.displayHeader();
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD + "  --- Account Settings ---" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Username      : " + currentUser.getUsername() + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  First Name    : " + currentUser.getName() + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Surname       : " + currentUser.getSurname() + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Email         : " + currentUser.getEmail() + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Role          : " + currentUser.getRoleDisplayName() + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Seller Status : " + currentUser.getSellerStatus() + ConsoleUI.RESET);
            ConsoleUI.printDivider();
            ConsoleUI.printMenuOption("1", "Update First Name", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("2", "Update Surname", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("3", "Update Email", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("4", "Update Password", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("5", "Undo Last Personal Account Change", ConsoleUI.YELLOW);
            ConsoleUI.printMenuOption("0", "Back to Previous Menu", ConsoleUI.RED);
            ConsoleUI.printDivider();

            int choice = readMenuChoice(scanner, 0, 5);
            ConsoleUI.clearScreen();
            switch (choice) {
                case 0:
                    inSubmenu = false;
                    break;
                case 1:
                case 2:
                case 3:
                case 4:
                    updateAccountField(choice, currentUser, authService, scanner);
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 5:
                    authService.undoLastAccountChange(currentUser, scanner);
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                default:
                    ConsoleUI.printWarning("Invalid option.");
                    break;
            }
        }
    }
}
