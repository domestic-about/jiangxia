INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param,
                      is_frame, is_cache, menu_type, visible, status, perms, icon,
                      create_dept, create_by, create_time, remark)
VALUES (5129, '组别删除', 5120, 9, '', NULL, '', '1', '0', 'F', '0', '0',
        'lqg:auth:group:remove', '#', 103, 1, now(), '删除已停用的组别')
ON CONFLICT (menu_id) DO NOTHING;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT role_id, 5129
FROM sys_role_menu
WHERE menu_id = 5128 AND role_id IN (101, 102)
ON CONFLICT (role_id, menu_id) DO NOTHING;
