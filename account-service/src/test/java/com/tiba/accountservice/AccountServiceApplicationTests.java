package com.tiba.accountservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AccountServiceApplicationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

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
}
