package com.stockflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockflow.entity.Category;
import com.stockflow.entity.Product;
import com.stockflow.entity.Role;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.CustomerRepository;
import com.stockflow.repository.OrderItemRepository;
import com.stockflow.repository.OrderRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.RoleRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
		"stockflow.security.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
		"stockflow.security.jwt.expiration-seconds=900"
})
class BackendApplicationTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CustomerRepository customerRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderItemRepository orderItemRepository;

	@Autowired
	private StockMovementRepository stockMovementRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void verifyDatabaseConnection() {
		String currentDatabase = jdbcTemplate.queryForObject("SELECT current_database()", String.class);
		System.out.println("Verified PostgreSQL connection - current_database(): " + currentDatabase);
		assertEquals("stockflow_db", currentDatabase);
	}

	@Test
	void verifyJpaEntitiesRegistered() {
		int entityCount = entityManagerFactory.getMetamodel().getEntities().size();
		System.out.println("Registered JPA entities: " + entityCount);
		assertEquals(8, entityCount);
	}

	@Test
	void verifyAllEightRepositoriesDiscovered() {
		assertNotNull(roleRepository);
		assertNotNull(userRepository);
		assertNotNull(categoryRepository);
		assertNotNull(productRepository);
		assertNotNull(customerRepository);
		assertNotNull(orderRepository);
		assertNotNull(orderItemRepository);
		assertNotNull(stockMovementRepository);
	}

	@Test
	void verifyExistingAdminAndStaffRoles() {
		List<Role> roles = roleRepository.findAll();
		Set<String> roleNames = roles.stream()
				.map(Role::getRoleName)
				.collect(Collectors.toSet());
		System.out.println("Retrieved roles from PostgreSQL: " + roleNames);
		assertTrue(roleNames.contains("ADMIN"), "Expected ADMIN role in roles table");
		assertTrue(roleNames.contains("STAFF"), "Expected STAFF role in roles table");
	}

	@Test
	void verifyCategoryAndProductRepositoriesReadOperations() {
		long categoryCount = categoryRepository.count();
		List<Category> categories = categoryRepository.findAll();
		boolean nonExistentCategory = categoryRepository.existsById(-1L);

		long productCount = productRepository.count();
		List<Product> products = productRepository.findAll();
		boolean nonExistentProduct = productRepository.existsById(-1L);

		System.out.println("Category count: " + categoryCount + ", Product count: " + productCount);
		assertEquals(categoryCount, categories.size());
		assertEquals(productCount, products.size());
		assertFalse(nonExistentCategory);
		assertFalse(nonExistentProduct);
	}

	@Test
	void verifyHealthEndpointAccessible() throws Exception {
		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
		mockMvc.perform(get("/api/v1/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.service").value("StockFlow Backend"))
				.andExpect(jsonPath("$.message").value("StockFlow backend is running"));
	}

}
