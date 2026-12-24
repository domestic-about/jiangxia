package org.dromara.lqg.auth.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.lqg.auth.domain.WxIdentity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Local fixture identities. This implementation is excluded from the production JAR. */
@Primary
@Profile({"dev", "test"})
@Service
public class DevWxIdentityResolver extends WxIdentityResolver {

    /**
     * mock 前缀：{@code mock:}。doc/verify/api.sh 的 {@code --as <身份>} 依赖这个约定。
     */
    private static final String MOCK_PREFIX = "mock:";

    /**
     * mock openid 前缀：{@code mock-openid-<key>}，与 doc/verify/seed/02-wx-bind-ext-profile.sql 里的
     * {@code mock-openid-staff} / {@code mock-openid-extA} 逐字对应。
     */
    private static final String MOCK_OPENID_PREFIX = "mock-openid-";

    /**
     * 小程序 mock 登录开关（ADR-0008）。缺省 false：prod 配置文件里不出现这个键；
     * 运行期合法性由 {@code MockLoginGuard} 在启动时把关（prod 打开则拒绝启动）。
     */
    @Value("${lqg.auth.mock-login:false}")
    private boolean mockLogin;

    /** Only identities supplied by the local development configuration may sign in. */
    @Value("${lqg.auth.mock-identities:}")
    private String mockIdentities;

    public DevWxIdentityResolver(WeChatMiniAppService weChatMiniAppService) {
        super(weChatMiniAppService);
    }

    @Override
    public WxIdentity resolve(String xcxCode, String phoneCode) {
        return isMock(xcxCode) ? mockIdentity(xcxCode, phoneCode) : super.resolve(xcxCode, phoneCode);
    }

    private boolean isMock(String xcxCode) {
        return mockLogin && xcxCode != null && xcxCode.startsWith(MOCK_PREFIX);
    }

    /**
     * mock 身份：openid = {@code mock-openid-} + 冒号后的 key；手机号**由服务端预置清单决定**。
     *
     * <p>调用方仍要带 {@code phoneCode}（形状校验，与面板一致），但它的**值不再被采信** ——
     * 这是 2026-09-28 修 #346 的关键一步（见 {@link #mockIdentities}）。
     */
    private WxIdentity mockIdentity(String xcxCode, String phoneCode) {
        String key = xcxCode.substring(MOCK_PREFIX.length()).trim();
        if (key.isEmpty()) {
            throw new ServiceException("mock 登录参数不合法：xcxCode 形如 mock:<key>");
        }
        if (StringUtils.isBlank(phoneCode)) {
            throw new ServiceException("mock 登录参数不合法：phoneCode 形如 mock:<手机号>");
        }
        String phone = mockPhoneFor(mockIdentities, key);
        return new WxIdentity(MOCK_OPENID_PREFIX + key, phone, null);
    }

    /**
     * 从预置清单里取该 mock key 对应的手机号（纯函数，便于单测）。
     *
     * <p>清单格式 {@code key:手机号,key:手机号}。三条口径：
     * <ul>
     *   <li>清单为空 → 拒绝（fail-closed）。**不要**退化成「不校验」，那正是要修的那个洞。</li>
     *   <li>key 不在清单里 → 拒绝，并把 key 带在报错里。</li>
     *   <li>命中 → 返回**清单里的**手机号；调用方传什么都不影响。</li>
     * </ul>
     *
     * @param rawIdentities 配置值 {@code lqg.auth.mock-identities}
     * @param key           调用方给的 mock key（{@code mock:} 之后那段）
     * @return 该身份的手机号
     */
    static String mockPhoneFor(String rawIdentities, String key) {
        if (StringUtils.isBlank(rawIdentities)) {
            throw new ServiceException(
                "mock 登录未配置允许的身份清单（lqg.auth.mock-identities）—— 为安全起见拒绝本次 mock 登录");
        }
        for (String pair : rawIdentities.split(",")) {
            int at = pair.indexOf(':');
            if (at <= 0) {
                continue;
            }
            if (pair.substring(0, at).trim().equals(key)) {
                String phone = pair.substring(at + 1).trim();
                if (StringUtils.isNotBlank(phone)) {
                    return phone;
                }
            }
        }
        throw new ServiceException("mock 身份「" + key + "」不在允许清单里（lqg.auth.mock-identities）");
    }
}
