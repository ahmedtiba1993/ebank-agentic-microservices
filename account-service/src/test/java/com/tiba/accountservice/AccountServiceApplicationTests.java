package com.tiba.accountservice;

import com.tiba.accountservice.mcp.AccountMcpTools;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AccountServiceApplicationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private AccountMcpTools accountMcpTools;

    @Autowired
    private List<McpServerFeatures.SyncToolSpecification> toolSpecs;

    @Test
    void contextLoads() {
    }

    @Test
    void creditAndDebitEndpointsShouldRejectNonPositiveAmountViaControllerValidation() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        mockMvc.perform(post("/accounts/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "any-id",
                                  "amount": -10.0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages", hasItem("AMOUNT_MUST_BE_POSITIVE")));

        mockMvc.perform(post("/accounts/debit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "any-id",
                                  "amount": 0.0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages", hasItem("AMOUNT_MUST_BE_POSITIVE")));
    }

    @Test
    void openApiDocsAndSwaggerUiShouldBeAccessible() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/accounts']").exists())
                .andExpect(jsonPath("$.paths['/accounts/{id}']").exists())
                .andExpect(jsonPath("$.paths['/accounts/customer/{customerId}']").exists())
                .andExpect(jsonPath("$.paths['/accounts/credit']").exists())
                .andExpect(jsonPath("$.paths['/accounts/debit']").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void mcpServerShouldRegisterAllAccountToolsFromComponentBean() {
        List<String> toolNames = toolSpecs.stream()
                .map(spec -> spec.tool().name())
                .toList();

        assertThat(toolNames).containsExactlyInAnyOrder(
                "saveNewAccount",
                "getAccountById",
                "getAccountsByCustomerId",
                "creditAccount",
                "debitAccount"
        );
    }

    @Test
    void mcpToolsShouldEnforceValidationConstraintsOnInvalidArguments() {
        assertThatThrownBy(() -> accountMcpTools.saveNewAccount(-10.0, null, "   ", null))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(ex -> {
                    ConstraintViolationException cve = (ConstraintViolationException) ex;
                    assertThat(cve.getConstraintViolations())
                            .extracting(ConstraintViolation::getMessage)
                            .containsExactlyInAnyOrder(
                                    "INITIAL_BALANCE_MUST_BE_ZERO_OR_POSITIVE",
                                    "ACCOUNT_TYPE_IS_REQUIRED",
                                    "CURRENCY_IS_REQUIRED",
                                    "CUSTOMER_ID_IS_REQUIRED"
                            );
                });

        assertThatThrownBy(() -> accountMcpTools.creditAccount("   ", 0.0))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(ex -> {
                    ConstraintViolationException cve = (ConstraintViolationException) ex;
                    assertThat(cve.getConstraintViolations())
                            .extracting(ConstraintViolation::getMessage)
                            .containsExactlyInAnyOrder(
                                    "ACCOUNT_ID_IS_REQUIRED",
                                    "AMOUNT_MUST_BE_POSITIVE"
                            );
                });

        McpServerFeatures.SyncToolSpecification saveSpec = toolSpecs.stream()
                .filter(spec -> spec.tool().name().equals("saveNewAccount"))
                .findFirst()
                .orElseThrow();

        McpSchema.CallToolResult errorResult = saveSpec.callHandler().apply(
                null,
                new McpSchema.CallToolRequest(
                        "saveNewAccount",
                        Map.of(
                                "balance", -5.0,
                                "type", "CURRENT_ACCOUNT",
                                "currency", "",
                                "customerId", 1
                        )
                )
        );

        assertThat(errorResult.isError()).isTrue();
    }
}
