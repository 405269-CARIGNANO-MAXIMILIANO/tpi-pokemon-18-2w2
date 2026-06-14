package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.ChangePasswordRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequestDto;

public interface AuthService {
    AuthResponseDto registerPlayer(RegisterRequestDto request);
    AuthResponseDto authenticatePlayer(LoginRequestDto request);
    void changePassword(String username, ChangePasswordRequestDto request);

    boolean checkUsername(String username);
}
