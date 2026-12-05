package com.jobboard.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.jobboard.dto.LoginRequest;
import com.jobboard.entity.User;
import com.jobboard.model.Role;
import com.jobboard.repository.CompanyRepository;
import com.jobboard.repository.UserRepository;
import com.jobboard.security.JwtUtil;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTimingTest {
    @Test
    void verifiesOnePasswordHashForBothMissingAndExistingAccounts() {
        UserRepository users = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(anyString())).thenReturn("dummy-hash");
        when(users.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        when(users.findByEmail("existing@example.com")).thenReturn(Optional.of(
                new User("existing@example.com", "stored-hash", "Existing", Role.APPLICANT)));
        AuthService service = new AuthService(users, mock(CompanyRepository.class), encoder, mock(JwtUtil.class));

        assertThrows(ResponseStatusException.class, () -> service.login(new LoginRequest("missing@example.com", "wrong-password")));
        assertThrows(ResponseStatusException.class, () -> service.login(new LoginRequest("existing@example.com", "wrong-password")));
        verify(encoder).matches("wrong-password", "dummy-hash");
        verify(encoder).matches("wrong-password", "stored-hash");
    }
}
