package com.expensetracker.config;

import com.expensetracker.dto.RegistrationRequest;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.Income;
import com.expensetracker.entity.PaymentMethod;
import com.expensetracker.entity.User;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * DEVELOPMENT ONLY. Creates a demo account with about six months of realistic sample
 * transactions, so the dashboard and reports have something to show on a fresh database.
 * <p>
 * Runs only with the "dev" profile and app.demo.enabled=true, and does nothing if the
 * demo account already exists. Data is generated with a fixed random seed, so every run
 * produces the same pattern relative to today's date.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "app.demo", name = "enabled", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final int MONTHS = 6;

    private final AppProperties properties;
    private final UserService userService;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final Clock clock;

    private final Random random = new Random(42);

    public DemoDataInitializer(AppProperties properties, UserService userService, UserRepository userRepository,
                               CategoryRepository categoryRepository, ExpenseRepository expenseRepository,
                               IncomeRepository incomeRepository, Clock clock) {
        this.properties = properties;
        this.userService = userService;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = properties.demo().email();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Demo account already exists, skipping demo data");
            return;
        }
        String password = properties.demo().password();
        User user = userService.register(new RegistrationRequest("Aarav Sharma", email, password, password));

        Map<String, Category> expenseCats = byName(categoryRepository.findByUserIdAndTypeOrderByNameAsc(user.getId(), CategoryType.EXPENSE));
        Map<String, Category> incomeCats = byName(categoryRepository.findByUserIdAndTypeOrderByNameAsc(user.getId(), CategoryType.INCOME));

        LocalDate today = LocalDate.now(clock);
        List<Expense> expenses = new ArrayList<>();
        List<Income> incomes = new ArrayList<>();

        for (int offset = MONTHS - 1; offset >= 0; offset--) {
            YearMonth month = YearMonth.from(today).minusMonths(offset);
            generateIncome(user, month, today, incomeCats, incomes);
            generateExpenses(user, month, today, expenseCats, expenses);
        }
        incomeRepository.saveAll(incomes);
        expenseRepository.saveAll(expenses);
        log.info("Demo data created: login with {} ({} expenses, {} income records)", email, expenses.size(), incomes.size());
    }

    private void generateIncome(User user, YearMonth month, LocalDate today, Map<String, Category> cats, List<Income> out) {
        income(user, cats.get("Salary"), "Monthly salary - Nimbus Technologies", 85_000, month.atDay(1), today, out);
        int gigs = 1 + random.nextInt(2);
        for (int i = 0; i < gigs; i++) {
            income(user, cats.get("Freelancing"), pick("Landing page project", "API integration gig",
                    "Logo design client", "Website maintenance"), between(6_000, 22_000), randomDay(month), today, out);
        }
        if (random.nextInt(3) == 0) {
            income(user, cats.get("Investments"), pick("Mutual fund dividend", "Fixed deposit interest", "Stock dividend"),
                    between(1_200, 6_500), randomDay(month), today, out);
        }
        if (random.nextInt(4) == 0) {
            income(user, cats.get("Business"), "Weekend stall sales", between(3_000, 9_000), randomDay(month), today, out);
        }
    }

    private void generateExpenses(User user, YearMonth month, LocalDate today, Map<String, Category> cats, List<Expense> out) {
        expense(user, cats.get("Rent"), "Apartment rent", 18_000, month.atDay(3), PaymentMethod.BANK_TRANSFER, today, out);
        expense(user, cats.get("Bills"), "Electricity bill", between(1_400, 3_100), month.atDay(8), PaymentMethod.UPI, today, out);
        expense(user, cats.get("Bills"), "Broadband - 100 Mbps", 999, month.atDay(10), PaymentMethod.CREDIT_CARD, today, out);
        expense(user, cats.get("Bills"), "Mobile recharge", 599, month.atDay(12), PaymentMethod.UPI, today, out);

        repeat(14 + random.nextInt(8), () -> expense(user, cats.get("Food"),
                pick("Groceries - BigBasket", "Lunch with team", "Swiggy dinner", "Coffee", "Zomato order",
                        "Vegetables & fruits", "Weekend brunch"),
                between(120, 1_400), randomDay(month), pickMethod(PaymentMethod.UPI, PaymentMethod.CASH, PaymentMethod.DEBIT_CARD), today, out));
        repeat(8 + random.nextInt(6), () -> expense(user, cats.get("Transportation"),
                pick("Metro card top-up", "Uber ride", "Petrol", "Auto rickshaw", "Rapido bike taxi"),
                between(60, 1_800), randomDay(month), pickMethod(PaymentMethod.UPI, PaymentMethod.CASH, PaymentMethod.WALLET), today, out));
        repeat(2 + random.nextInt(3), () -> expense(user, cats.get("Shopping"),
                pick("Amazon order", "New sneakers", "Clothes - Myntra", "Home essentials", "Headphones"),
                between(600, 6_500), randomDay(month), pickMethod(PaymentMethod.CREDIT_CARD, PaymentMethod.UPI), today, out));
        repeat(2 + random.nextInt(3), () -> expense(user, cats.get("Entertainment"),
                pick("Movie tickets", "Netflix subscription", "Spotify Premium", "Concert pass", "Bowling night"),
                between(149, 2_200), randomDay(month), pickMethod(PaymentMethod.CREDIT_CARD, PaymentMethod.UPI), today, out));
        if (random.nextBoolean()) {
            expense(user, cats.get("Healthcare"), pick("Pharmacy", "Doctor consultation", "Dental check-up", "Gym membership"),
                    between(300, 3_500), randomDay(month), PaymentMethod.DEBIT_CARD, today, out);
        }
        if (random.nextInt(3) == 0) {
            expense(user, cats.get("Education"), pick("Udemy course - Spring Boot", "Technical books", "AWS certification prep"),
                    between(499, 4_000), randomDay(month), PaymentMethod.CREDIT_CARD, today, out);
        }
        if (random.nextInt(3) == 0) {
            expense(user, cats.get("Other"), pick("Gift for friend", "Donation", "Haircut"),
                    between(200, 2_000), randomDay(month), PaymentMethod.CASH, today, out);
        }
    }

    private void income(User user, Category category, String source, double amount, LocalDate date, LocalDate today,
                        List<Income> out) {
        if (date.isAfter(today)) {
            return;
        }
        Income income = new Income();
        income.setUser(user);
        income.setCategory(category);
        income.setSource(source);
        income.setAmount(money(amount));
        income.setIncomeDate(date);
        out.add(income);
    }

    private void expense(User user, Category category, String title, double amount, LocalDate date,
                         PaymentMethod method, LocalDate today, List<Expense> out) {
        if (date.isAfter(today)) {
            return;
        }
        Expense expense = new Expense();
        expense.setUser(user);
        expense.setCategory(category);
        expense.setTitle(title);
        expense.setAmount(money(amount));
        expense.setExpenseDate(date);
        expense.setPaymentMethod(method);
        out.add(expense);
    }

    private static Map<String, Category> byName(List<Category> categories) {
        return categories.stream().collect(Collectors.toMap(Category::getName, Function.identity()));
    }

    private static BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private double between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    private LocalDate randomDay(YearMonth month) {
        return month.atDay(1 + random.nextInt(month.lengthOfMonth()));
    }

    private String pick(String... options) {
        return options[random.nextInt(options.length)];
    }

    private PaymentMethod pickMethod(PaymentMethod... options) {
        return options[random.nextInt(options.length)];
    }

    private static void repeat(int times, Runnable action) {
        for (int i = 0; i < times; i++) {
            action.run();
        }
    }
}
