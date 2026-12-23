package com.expensetracker.web;

import com.expensetracker.dto.RegistrationRequest;
import com.expensetracker.entity.CategoryType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Full-stack tests: real Spring context, security filter chain, controllers, services,
 * JPA and Thymeleaf templates, backed by an in-memory H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationIntegrationTest {

    private static final String PASSWORD = "Secret123";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserService userService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private ExpenseRepository expenseRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private UserPrincipal alice;
    private UserPrincipal bob;

    @BeforeEach
    void setUp() {
        alice = registerUser("Alice Test");
        bob = registerUser("Bob Test");
    }

    private UserPrincipal registerUser(String name) {
        String email = name.toLowerCase().replace(' ', '.') + "." + UUID.randomUUID().toString().substring(0, 8) + "@test.dev";
        User saved = userService.register(new RegistrationRequest(name, email, PASSWORD, PASSWORD));
        return UserPrincipal.from(saved);
    }

    private Long categoryId(UserPrincipal owner, String name, CategoryType type) {
        return categoryRepository.findByUserIdAndTypeOrderByNameAsc(owner.getId(), type).stream()
                .filter(c -> c.getName().equals(name)).findFirst().orElseThrow().getId();
    }

    private String expenseJson(Long categoryId, String title, String amount) {
        return """
                {"title":"%s","amount":%s,"categoryId":%d,"expenseDate":"%s","paymentMethod":"UPI"}
                """.formatted(title, amount, categoryId, LocalDate.now().minusDays(1));
    }

    private Long createExpenseViaApi(UserPrincipal owner, String title, String amount) throws Exception {
        String body = mvc.perform(post("/api/expenses").with(user(owner)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson(categoryId(owner, "Food", CategoryType.EXPENSE), title, amount)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    @Nested
    class Authentication {

        @Test
        void registrationFormCreatesUserWithHashedPasswordAndDefaultCategories() throws Exception {
            mvc.perform(post("/register").with(csrf())
                            .param("fullName", "New Person")
                            .param("email", "New.Person@Test.dev")
                            .param("password", "Passw0rd!")
                            .param("confirmPassword", "Passw0rd!"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));

            User created = userRepository.findByEmailIgnoreCase("new.person@test.dev").orElseThrow();
            assertThat(created.getPassword()).isNotEqualTo("Passw0rd!");
            assertThat(passwordEncoder.matches("Passw0rd!", created.getPassword())).isTrue();
            assertThat(categoryRepository.findByUserIdOrderByTypeAscNameAsc(created.getId())).hasSize(14);
        }

        @Test
        void registrationFormShowsValidationErrors() throws Exception {
            mvc.perform(post("/register").with(csrf())
                            .param("fullName", "X")
                            .param("email", "bad")
                            .param("password", "short")
                            .param("confirmPassword", "other"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("auth/register"))
                    .andExpect(content().string(containsString("Enter a valid email address")))
                    .andExpect(content().string(containsString("Passwords do not match")));
        }

        @Test
        void loginSucceedsWithCorrectPasswordAndFailsOtherwise() throws Exception {
            mvc.perform(formLogin("/login").user("email", alice.getEmail()).password("password", PASSWORD))
                    .andExpect(authenticated().withUsername(alice.getEmail()))
                    .andExpect(redirectedUrl("/dashboard"));

            mvc.perform(formLogin("/login").user("email", alice.getEmail()).password("password", "wrong-password1"))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?error"));
        }

        @Test
        void loginIsCaseInsensitiveOnEmail() throws Exception {
            mvc.perform(formLogin("/login").user("email", alice.getEmail().toUpperCase()).password("password", PASSWORD))
                    .andExpect(authenticated());
        }

        @Test
        void logoutEndsTheSession() throws Exception {
            // A browser (Accept: text/html) is redirected; API clients get 204 No Content instead
            mvc.perform(post("/logout").with(user(alice)).with(csrf()).accept(MediaType.TEXT_HTML))
                    .andExpect(redirectedUrl("/login?logout"))
                    .andExpect(unauthenticated());
        }

        @Test
        void protectedPagesRedirectBrowsersToLogin() throws Exception {
            mvc.perform(get("/dashboard").accept(MediaType.TEXT_HTML))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("http://localhost/login"));
        }

        @Test
        void apiReturnsJson401WhenNotAuthenticated() throws Exception {
            mvc.perform(get("/api/expenses"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().doesNotExist("WWW-Authenticate"))
                    .andExpect(jsonPath("$.status").value(401));
        }

        @Test
        void apiAcceptsHttpBasicWithoutCsrf() throws Exception {
            mvc.perform(post("/api/expenses").with(httpBasic(alice.getEmail(), PASSWORD))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(expenseJson(categoryId(alice, "Food", CategoryType.EXPENSE), "Basic auth coffee", "150")))
                    .andExpect(status().isCreated());
        }

        @Test
        void sessionAuthenticatedApiWriteWithoutCsrfIsForbidden() throws Exception {
            mvc.perform(post("/api/expenses").with(user(alice))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(expenseJson(categoryId(alice, "Food", CategoryType.EXPENSE), "No CSRF", "10")))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    class ExpenseManagement {

        @Test
        void createUpdateAndDeleteThroughHtmlForms() throws Exception {
            Long food = categoryId(alice, "Food", CategoryType.EXPENSE);
            String yesterday = LocalDate.now().minusDays(1).toString();

            mvc.perform(post("/expenses").with(user(alice)).with(csrf())
                            .param("title", "Groceries").param("amount", "450.75").param("categoryId", food.toString())
                            .param("expenseDate", yesterday).param("paymentMethod", "UPI"))
                    .andExpect(redirectedUrl("/expenses"));

            var expense = expenseRepository.findAll().stream()
                    .filter(e -> e.getTitle().equals("Groceries")).findFirst().orElseThrow();
            assertThat(expense.getAmount()).isEqualByComparingTo("450.75");

            mvc.perform(post("/expenses/" + expense.getId()).with(user(alice)).with(csrf())
                            .param("title", "Groceries (big shop)").param("amount", "999.00").param("categoryId", food.toString())
                            .param("expenseDate", yesterday).param("paymentMethod", "DEBIT_CARD"))
                    .andExpect(redirectedUrl("/expenses"));
            assertThat(expenseRepository.findById(expense.getId()).orElseThrow().getTitle()).isEqualTo("Groceries (big shop)");

            mvc.perform(post("/expenses/" + expense.getId() + "/delete").with(user(alice)).with(csrf()))
                    .andExpect(redirectedUrl("/expenses"));
            assertThat(expenseRepository.findById(expense.getId())).isEmpty();
        }

        @Test
        void invalidFormIsRedisplayedWithErrors() throws Exception {
            mvc.perform(post("/expenses").with(user(alice)).with(csrf())
                            .param("title", "").param("amount", "-1").param("expenseDate", "2999-01-01"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("expenses/form"))
                    .andExpect(content().string(containsString("Title is required")))
                    .andExpect(content().string(containsString("Amount must be greater than zero")))
                    .andExpect(content().string(containsString("Date cannot be in the future")));
        }

        @Test
        void apiValidationErrorsAreReturnedPerField() throws Exception {
            mvc.perform(post("/api/expenses").with(user(alice)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"\",\"amount\":0,\"paymentMethod\":\"CASH\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"))
                    .andExpect(jsonPath("$.fieldErrors.amount").exists())
                    .andExpect(jsonPath("$.fieldErrors.categoryId").exists());
        }

        @Test
        void apiSearchFiltersByKeyword() throws Exception {
            createExpenseViaApi(alice, "Metro card", "500");
            createExpenseViaApi(alice, "Pizza night", "800");

            mvc.perform(get("/api/expenses").param("keyword", "pizza").with(user(alice)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.content[0].title").value("Pizza night"));
        }
    }

    @Nested
    class DataIsolation {

        @Test
        void anotherUserCannotReadUpdateOrDeleteMyExpense() throws Exception {
            Long id = createExpenseViaApi(alice, "Alice's private expense", "1234.00");
            Long bobFood = categoryId(bob, "Food", CategoryType.EXPENSE);

            mvc.perform(get("/api/expenses/" + id).with(user(bob)))
                    .andExpect(status().isNotFound());
            mvc.perform(put("/api/expenses/" + id).with(user(bob)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(expenseJson(bobFood, "hacked", "1")))
                    .andExpect(status().isNotFound());
            mvc.perform(delete("/api/expenses/" + id).with(user(bob)).with(csrf()))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/expenses/" + id + "/edit").with(user(bob)))
                    .andExpect(status().isNotFound())
                    .andExpect(view().name("error/404"));
            mvc.perform(post("/expenses/" + id + "/delete").with(user(bob)).with(csrf()))
                    .andExpect(status().isNotFound());

            var stillThere = expenseRepository.findById(id).orElseThrow();
            assertThat(stillThere.getTitle()).isEqualTo("Alice's private expense");
        }

        @Test
        void cannotFileAnExpenseUnderAnotherUsersCategory() throws Exception {
            Long aliceFood = categoryId(alice, "Food", CategoryType.EXPENSE);

            mvc.perform(post("/api/expenses").with(user(bob)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(expenseJson(aliceFood, "sneaky", "10")))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.fieldErrors.categoryId").exists());
        }

        @Test
        void listsAndDashboardOnlyIncludeOwnData() throws Exception {
            createExpenseViaApi(alice, "Alice only", "5000.00");

            String bobList = mvc.perform(get("/api/expenses").with(user(bob)))
                    .andReturn().getResponse().getContentAsString();
            assertThat(objectMapper.readTree(bobList).get("totalElements").asLong()).isZero();

            JsonNode bobSummary = objectMapper.readTree(mvc.perform(get("/api/dashboard/summary").with(user(bob)))
                    .andReturn().getResponse().getContentAsString());
            assertThat(bobSummary.get("totalExpenses").decimalValue()).isZero();

            JsonNode aliceSummary = objectMapper.readTree(mvc.perform(get("/api/dashboard/summary").with(user(alice)))
                    .andReturn().getResponse().getContentAsString());
            assertThat(aliceSummary.get("totalExpenses").decimalValue()).isEqualByComparingTo("5000.00");
        }
    }

    @Nested
    class IncomeManagement {

        @Test
        void incomeCrudViaApi() throws Exception {
            Long salary = categoryId(alice, "Salary", CategoryType.INCOME);
            String json = """
                    {"source":"December salary","amount":85000,"categoryId":%d,"incomeDate":"%s"}
                    """.formatted(salary, LocalDate.now());

            String created = mvc.perform(post("/api/incomes").with(user(alice)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.categoryName").value("Salary"))
                    .andReturn().getResponse().getContentAsString();
            long id = objectMapper.readTree(created).get("id").asLong();

            mvc.perform(put("/api/incomes/" + id).with(user(alice)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(json.replace("85000", "90000")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.amount").value(90000.00));

            mvc.perform(get("/api/incomes/" + id).with(user(bob))).andExpect(status().isNotFound());

            mvc.perform(delete("/api/incomes/" + id).with(user(alice)).with(csrf()))
                    .andExpect(status().isNoContent());
            mvc.perform(get("/api/incomes/" + id).with(user(alice))).andExpect(status().isNotFound());
        }

        @Test
        void expenseCategoryCannotBeUsedForIncome() throws Exception {
            Long food = categoryId(alice, "Food", CategoryType.EXPENSE);

            mvc.perform(post("/api/incomes").with(user(alice)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"source\":\"x\",\"amount\":10,\"categoryId\":%d,\"incomeDate\":\"%s\"}".formatted(food, LocalDate.now())))
                    .andExpect(status().isUnprocessableEntity());
        }
    }

    @Nested
    class Pages {

        /** Renders every Thymeleaf page, so template errors fail the build. */
        @ParameterizedTest
        @ValueSource(strings = {"/dashboard", "/expenses", "/expenses/new", "/income", "/income/new", "/categories",
                "/reports", "/reports?period=DAILY", "/reports?period=WEEKLY", "/reports?period=YEARLY",
                "/expenses?keyword=x&paymentMethod=UPI&from=2026-01-01&to=2026-12-31&sort=amount&dir=asc"})
        void pageRenders(String url) throws Exception {
            createExpenseViaApi(alice, "Render check", "42.00");

            mvc.perform(get(url).with(user(alice)))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
        }

        @Test
        void editPageRendersForOwnExpense() throws Exception {
            Long id = createExpenseViaApi(alice, "Editable", "10.00");

            mvc.perform(get("/expenses/" + id + "/edit").with(user(alice)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Editable")));
        }

        @Test
        void loginAndRegisterPagesArePublic() throws Exception {
            mvc.perform(get("/login")).andExpect(status().isOk());
            mvc.perform(get("/register")).andExpect(status().isOk());
        }
    }
}
