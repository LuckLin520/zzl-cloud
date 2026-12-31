package com.zzl.sooboo.service;

import com.zzl.sooboo.model.dto.LoginDTO;
import com.zzl.sooboo.model.dto.RegistDTO;

public interface FencesLoginService {

    void login(LoginDTO dto);

    void regist(RegistDTO dto);
}
