package com.zzl.sooboo.convert;

import com.zzl.sooboo.model.entity.FencesUserDO;
import com.zzl.sooboo.model.vo.FencesUserInfoVO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FencesUserConvert {
    FencesUserInfoVO toFencesUserInfoVO(FencesUserDO fencesUserDO);
}
