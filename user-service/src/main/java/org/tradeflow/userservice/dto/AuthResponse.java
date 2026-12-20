package org.tradeflow.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.tradeflow.userservice.entity.UserStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AuthResponse {
    private String userid;

    private String email;

    private String firstName;

    private String lastName;

    private BigDecimal walletBalance;

    private UserStatus status;

    private LocalDateTime createdAt;

    private String accessToken;
    private String refreshToken;

    @Builder.Default
    private String tokenType="Bearer";

}
