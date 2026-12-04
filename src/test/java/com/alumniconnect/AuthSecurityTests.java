package com.alumniconnect;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.Collections;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "student@test.edu", "password", AuthorityUtils.commaSeparatedStringToAuthorityList("STUDENT")
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void studentCanAccessStudentDashboard() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/student/dashboard"))
                .andExpect(MockMvcResultMatchers.status().isOk());
    }

    @Test
    void studentCannotAccessAdminDashboard() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/admin/dashboard"))
                .andExpect(MockMvcResultMatchers.status().isForbidden());
    }

    @Test
    void studentCannotAccessAlumniDashboard() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/alumni/dashboard"))
                .andExpect(MockMvcResultMatchers.status().isForbidden());
    }

    @Test
    void publicCanLoginForm() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/login"))
                .andExpect(MockMvcResultMatchers.status().isOk());
    }
}