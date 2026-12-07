package com.example.ridesync.userservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.example.ridesync.userservice.dto.LoginRequest;
import com.example.ridesync.userservice.dto.RegisterRequest;
import com.example.ridesync.userservice.service.UserService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class UserServiceApplicationTests {
    @Autowired
    private UserService userService;

    @Test
    void contextLoads() {
    }

    @Test
    void registrationAndLoginReturnAWorkingSession() {
        String email = "ridesync-" + System.nanoTime() + "@example.com";
        var registered = userService.register(new RegisterRequest("Asha Kumar", email, "555-0100", "example-password"));

        assertNotNull(registered.token());
        assertEquals("Asha Kumar", registered.user().name());
        assertEquals(registered.user(), userService.currentUser("Bearer " + registered.token()));

        var loggedIn = userService.login(new LoginRequest(email, "example-password"));
        assertEquals(registered.user(), loggedIn.user());
        assertNotNull(loggedIn.token());
    }
}
