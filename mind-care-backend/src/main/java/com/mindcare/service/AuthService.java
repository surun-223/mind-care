package com.mindcare.service;

import com.mindcare.dto.LoginDTO;
import com.mindcare.dto.ProfileUpdateDTO;
import com.mindcare.dto.RegisterDTO;
import com.mindcare.vo.LoginVO;

public interface AuthService {
    LoginVO login(LoginDTO dto);

    void register(RegisterDTO dto);

    LoginVO currentUser();

    void changePassword(String oldPassword, String newPassword);

    /** 当前用户自助修改个人资料 */
    void updateProfile(ProfileUpdateDTO dto);
}
