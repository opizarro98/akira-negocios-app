package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.auth.AuthResponse;
import ec.akira.akira_negocios.model.dto.auth.ChangePasswordRequest;
import ec.akira.akira_negocios.model.dto.auth.LoginRequest;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    void changePassword(String username, ChangePasswordRequest request);
}
