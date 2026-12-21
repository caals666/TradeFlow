package org.tradeflow.userservice.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.tradeflow.userservice.dto.AuthResponse;
import org.tradeflow.userservice.dto.LoginRequest;
import org.tradeflow.userservice.dto.RegisterRequest;
import org.tradeflow.userservice.dto.UserResponse;
import org.tradeflow.userservice.entity.User;
import org.tradeflow.userservice.repository.UserRepository;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final KafkaTemplate<String,Object> kafkaTemplate;

    private static final String USER_REGISTERED_TOPIC ="user.registered";
    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    /*
        Register a new trader
     */

    public AuthResponse register(RegisterRequest request) {
        log.info("registering user: {}", request.getEmail());

        if(userRepository.existsByEmail(request.getEmail())){
            throw new RuntimeException("email already exists");
        }
        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setWalletBalance(request.getInitialDeposit()!=null?request.getInitialDeposit(): BigDecimal.valueOf(10000));

        User savedUser = userRepository.save(user);

        log.info("User Registered: {}", savedUser.getId());

        //Publish user.registered event
        Map<String,Object> userRegisteredEvent = new HashMap<>();
        userRegisteredEvent.put("userId",savedUser.getId());
        userRegisteredEvent.put("email",savedUser.getEmail());
        userRegisteredEvent.put("firstname",savedUser.getFirstName());
        userRegisteredEvent.put("lastname",savedUser.getLastName());
        userRegisteredEvent.put("walletBalance",savedUser.getWalletBalance());

        kafkaTemplate.send(USER_REGISTERED_TOPIC,savedUser.getId(),userRegisteredEvent);

        String token = generateAccessToken(savedUser.getId(),savedUser.getEmail());

        String refreshToken = generateRefreshToken(savedUser.getId());

        return buildAuthResponse(savedUser,token,refreshToken);
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private String generateAccessToken(String userId, String email) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpiration);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("type", "access")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    private String generateRefreshToken(String userId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + refreshExpiration);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("type", "refresh")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    public UserResponse addFunds(String userId, BigDecimal amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(()-> new RuntimeException("User not found: "+userId));

        user.setWalletBalance(user.getWalletBalance().add(amount));

        User savedUser = userRepository.save(user);

        log.info("Funds {} Added to User: {}", amount, savedUser.getId());
        return mapToResponse(user);
    }

    public UserResponse deductFunds(String userId, BigDecimal amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(()-> new RuntimeException("User not found: "+userId));

        if(user.getWalletBalance().compareTo(amount)<0){
            throw new RuntimeException("Insufficient funds to deduct");
        }
        user.setWalletBalance(user.getWalletBalance().subtract(amount));
        User savedUser = userRepository.save(user);
        log.info("Funds {} Removed from User: {}", amount, savedUser.getId());
        return mapToResponse(savedUser);
    }

    private AuthResponse buildAuthResponse(User user, String token, String refreshToken) {
        return AuthResponse.builder()
                .userid(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .walletBalance(user.getWalletBalance())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .accessToken(token)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .build();
    }
    /*
        Login
    */

    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt : {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("user not found"+request.getEmail()));

        if(!passwordEncoder.matches(request.getPassword(),user.getPassword())){
            throw new RuntimeException("password not match");
        }

        log.info("Login successfull: {}", request.getEmail());
        return null;
    }

    public UserResponse getUserById(String userId){
        User user = userRepository.findById(userId)
                .orElseThrow(()-> new RuntimeException("User not found: "+userId));

        return mapToResponse(user);
    }

    private UserResponse mapToResponse(User user){
        UserResponse userResponse = new UserResponse();
        userResponse.setId(user.getId());
        userResponse.setFirstName(user.getFirstName());
        userResponse.setLastName(user.getLastName());
        userResponse.setEmail(user.getEmail());
        userResponse.setWalletBalance(user.getWalletBalance());
        userResponse.setStatus(user.getStatus());
        userResponse.setCreatedAt(user.getCreatedAt());
        return userResponse;
    }
}