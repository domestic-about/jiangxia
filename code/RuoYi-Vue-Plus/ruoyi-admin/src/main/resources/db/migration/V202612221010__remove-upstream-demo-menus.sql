-- Remove the upstream demo entries and their role grants. Preserve any
-- matching parent that is still needed by a custom menu.
CREATE TEMP TABLE release_demo_menu ON COMMIT DROP AS
WITH RECURSIVE demo_entries AS (
    SELECT entry.menu_id, entry.parent_id
    FROM sys_menu AS entry
    WHERE (entry.menu_id = 5 AND entry.parent_id = 0 AND entry.path = 'demo' AND entry.menu_name = '测试菜单')
       OR (entry.menu_id BETWEEN 1500 AND 1505 AND entry.perms LIKE 'demo:demo:%')
       OR (entry.menu_id BETWEEN 1506 AND 1511 AND entry.perms LIKE 'demo:tree:%')
), retained_entries AS (
    SELECT parent.menu_id, parent.parent_id
    FROM demo_entries AS parent
    JOIN sys_menu AS child ON child.parent_id = parent.menu_id
    WHERE NOT EXISTS (SELECT 1 FROM demo_entries WHERE menu_id = child.menu_id)

    UNION

    SELECT parent.menu_id, parent.parent_id
    FROM demo_entries AS parent
    JOIN retained_entries AS child ON child.parent_id = parent.menu_id
)
SELECT menu_id FROM demo_entries
EXCEPT
SELECT menu_id FROM retained_entries;

DELETE FROM sys_role_menu WHERE menu_id IN (SELECT menu_id FROM release_demo_menu);
DELETE FROM sys_menu WHERE menu_id IN (SELECT menu_id FROM release_demo_menu);
