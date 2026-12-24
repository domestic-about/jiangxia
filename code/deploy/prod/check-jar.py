#!/usr/bin/env python3
"""Check the packaged backend before sending it to production."""

from io import BytesIO
import sys
from zipfile import ZipFile


with ZipFile(sys.argv[1]) as app:
    paths = app.namelist()
    modules = [path for path in paths if path.startswith("BOOT-INF/lib/ruoyi-lqg-") and path.endswith(".jar")]
    if len(modules) != 1 or "BOOT-INF/classes/application-prod.yml" not in paths:
        sys.exit("生产后端包缺少业务模块或生产配置")
    with ZipFile(BytesIO(app.read(modules[0]))) as business:
        paths += business.namelist()
        resolver = business.read("org/dromara/lqg/auth/service/WxIdentityResolver.class")
    forbidden = ("application-dev.yml", "application-test.yml", "ocr-cases.json",
                 "DevWxIdentityResolver", "StubOcrProvider", "ruoyi-demo-")
    matches = [path for path in paths if any(marker in path for marker in forbidden)]
    if matches or b"mock-openid-" in resolver:
        sys.exit(f"生产后端包包含测试实现或数据：{', '.join(matches) or 'WxIdentityResolver'}")

print("生产后端包检查通过")
