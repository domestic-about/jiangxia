package org.dromara.lqg.auth.service;

import lombok.RequiredArgsConstructor;
import org.dromara.lqg.auth.domain.WxIdentity;
import org.springframework.stereotype.Service;

/** Resolves the OpenID and verified phone number using the WeChat APIs. */
@Service
@RequiredArgsConstructor
public class WxIdentityResolver {

    private final WeChatMiniAppService weChatMiniAppService;

    public WxIdentity resolve(String xcxCode, String phoneCode) {
        String phone = weChatMiniAppService.resolvePhone(phoneCode);
        WxIdentity identity = weChatMiniAppService.resolveOpenid(xcxCode);
        identity.setPhone(phone);
        return identity;
    }
}
