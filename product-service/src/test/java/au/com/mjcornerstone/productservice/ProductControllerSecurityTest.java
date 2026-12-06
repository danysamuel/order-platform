package au.com.mjcornerstone.productservice;

import au.com.mjcornerstone.productservice.entity.Product;
import au.com.mjcornerstone.productservice.repository.ProductRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "jwt.secret=" + ProductControllerSecurityTest.SECRET)
@AutoConfigureMockMvc
class ProductControllerSecurityTest {

    static final String SECRET = "YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ProductRepository repository;

    Long keyboardId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        keyboardId = repository.save(Product.builder()
                .name("Keyboard").price(new BigDecimal("109.99")).stock(5).build()).getId();
    }

    /** Builds a token exactly like user-service would, signed with the test secret. */
    private String bearer(String role) {
        String token = Jwts.builder()
                .subject("1")
                .claim("email", "test@test.com")
                .claim("role", role)
                .expiration(Date.from(Instant.now().plus(5, ChronoUnit.MINUTES)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .compact();
        return "Bearer " + token;
    }

    private static final String NEW_PRODUCT = """
            {"name":"Monitor","price":299.00,"stock":10}
            """;

    @Test
    void anyoneCanListProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createWithoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAsUser_returns403() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isForbidden());
    }

    @Test
    void createAsAdmin_returns201() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Monitor"));
    }

    @Test
    void createWithInvalidBody_returns400() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","price":-5,"stock":1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tamperedToken_returns401() throws Exception {
        String forged = bearer("ADMIN") + "x";   // signature no longer matches
        mockMvc.perform(post("/api/products")
                        .header("Authorization", forged)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reserveAsUser_returns200_andTooMuch_returns409() throws Exception {
        String body = """
                {"items":[{"productId":%d,"quantity":%d}]}
                """;

        mockMvc.perform(post("/api/products/reserve")
                        .header("Authorization", bearer("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted(keyboardId, 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].unitPrice").value(109.99));

        mockMvc.perform(post("/api/products/reserve")
                        .header("Authorization", bearer("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted(keyboardId, 999)))
                .andExpect(status().isConflict());
    }
}