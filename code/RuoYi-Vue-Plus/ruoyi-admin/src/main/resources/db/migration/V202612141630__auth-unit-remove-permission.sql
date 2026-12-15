INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_dept, create_by, create_time, remark)
VALUES (5140, '单位删除', 5120, 10, '', NULL, '', '1', '0', 'F', '0', '0',
        'lqg:auth:unit:remove', '#', 103, 1, now(), '删除已停用的来源单位')
ON CONFLICT (menu_id) DO NOTHING;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT role_id, 5140
FROM sys_role_menu
WHERE menu_id = 5124 AND role_id IN (101, 102)
ON CONFLICT (role_id, menu_id) DO NOTHING;
