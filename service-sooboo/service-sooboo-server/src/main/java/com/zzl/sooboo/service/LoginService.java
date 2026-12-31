package com.zzl.sooboo.service;

import com.zzl.sooboo.model.dto.LoginDTO;
import com.zzl.sooboo.model.dto.RegistDTO;
import jakarta.servlet.http.HttpServletResponse;

public interface LoginService {

    void login(LoginDTO dto);

    void regist(RegistDTO dto);
}
