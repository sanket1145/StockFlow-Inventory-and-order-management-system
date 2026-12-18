package com.stockflow.security;

import com.stockflow.entity.User;
import com.stockflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockflowUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public StockflowUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        String identity = usernameOrEmail == null ? "" : usernameOrEmail.trim();
        User user = userRepository
                .findByUsernameIgnoreCaseOrEmailIgnoreCase(identity, identity)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username/email or password"));
        return StockflowUserPrincipal.from(user);
    }
}
