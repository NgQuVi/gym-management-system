package com.gymmanagement.auth.email;

public interface EmailService {
    void sendTemporaryPassword(String email, String temporaryPassword);
}
