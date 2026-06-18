package com.springboot.demo.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Repository chuyên xử lý việc xóa công ty với cascade delete đúng thứ tự
 * 
 * Thứ tự xóa:
 * 1. task_attachments (FK đến tasks)
 * 2. comments (FK đến tasks, epics, projects, workspaces)
 * 3. activity_logs (FK đến projects)
 * 4. tasks (FK đến projects, sprints, epics, board_columns)
 * 5. sprints (FK đến projects)
 * 6. epics (FK đến projects)
 * 7. board_columns (FK đến boards)
 * 8. boards (FK đến projects)
 * 9. project_members (FK đến projects)
 * 9.1. role_permissions (FK đến project roles)
 * 9.2. project roles (scope=project, targetId=projectId)
 * 10. projects (FK đến workspaces)
 * 11. workspace_member_role (FK đến workspace_members)
 * 12. workspace_members (FK đến workspaces)
 * 12.1. role_permissions (FK đến workspace roles)
 * 12.2. workspace roles (scope=workspace, targetId=workspaceId)
 * 13. workspaces (FK đến companies)
 * 14. company_members (FK đến companies)
 * 15. role_permissions (FK đến company roles)
 * 16. company roles (scope=company, targetId=companyId)
 * 17. company
 */
@Repository
@RequiredArgsConstructor
public class CompanyCascadeDeleteRepository {

    private final NamedParameterJdbcTemplate jdbc;

    @Transactional
    public void deleteCompanyAndAllRelatedData(String companyId) {
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("companyId", companyId);

        // 1. Xóa task_attachments
        jdbc.update("""
            DELETE FROM task_attachments
            WHERE task_id IN (
                SELECT t.id FROM tasks t
                JOIN projects p ON t.project_id = p.id
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 2. Xóa comments
        jdbc.update("""
            DELETE FROM comments
            WHERE (task_id IN (
                    SELECT t.id FROM tasks t
                    JOIN projects p ON t.project_id = p.id
                    JOIN workspaces w ON p.workspace_id = w.id
                    WHERE w.company_id = :companyId
                ))
                OR (epic_id IN (
                    SELECT e.id FROM epics e
                    JOIN projects p ON e.project_id = p.id
                    JOIN workspaces w ON p.workspace_id = w.id
                    WHERE w.company_id = :companyId
                ))
                OR (project_id IN (
                    SELECT p.id FROM projects p
                    JOIN workspaces w ON p.workspace_id = w.id
                    WHERE w.company_id = :companyId
                ))
                OR (workspace_id IN (
                    SELECT id FROM workspaces WHERE company_id = :companyId
                ))
        """, params);

        // 3. Xóa activity_logs
        jdbc.update("""
            DELETE FROM activity_logs
            WHERE project_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 4. Xóa tasks
        jdbc.update("""
            DELETE FROM tasks
            WHERE project_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 5. Xóa sprints
        jdbc.update("""
            DELETE FROM sprints
            WHERE project_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 6. Xóa epics
        jdbc.update("""
            DELETE FROM epics
            WHERE project_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 7. Xóa board_columns
        jdbc.update("""
            DELETE FROM board_columns
            WHERE board_id IN (
                SELECT b.id FROM boards b
                JOIN projects p ON b.project_id = p.id
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 8. Xóa boards
        jdbc.update("""
            DELETE FROM boards
            WHERE project_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 9. Xóa project_members
        jdbc.update("""
            DELETE FROM project_members
            WHERE project_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 9.1. Xóa role_permissions cho project roles
        jdbc.update("""
            DELETE FROM role_permissions
            WHERE role_id IN (
                SELECT r.id FROM roles r
                WHERE r.scope = 'project' 
                AND r.target_id IN (
                    SELECT p.id FROM projects p
                    JOIN workspaces w ON p.workspace_id = w.id
                    WHERE w.company_id = :companyId
                )
            )
        """, params);

        // 9.2. Xóa project roles
        jdbc.update("""
            DELETE FROM roles
            WHERE scope = 'project' 
            AND target_id IN (
                SELECT p.id FROM projects p
                JOIN workspaces w ON p.workspace_id = w.id
                WHERE w.company_id = :companyId
            )
        """, params);

        // 10. Xóa projects
        jdbc.update("""
            DELETE FROM projects
            WHERE workspace_id IN (
                SELECT id FROM workspaces WHERE company_id = :companyId
            )
        """, params);

        // 11. Xóa workspace_member_role (nếu có bảng này)
        try {
            jdbc.update("""
                DELETE FROM workspace_member_role
                WHERE workspace_member_id IN (
                    SELECT wm.id FROM workspace_members wm
                    JOIN workspaces w ON wm.workspace_id = w.id
                    WHERE w.company_id = :companyId
                )
            """, params);
        } catch (Exception e) {
            // Bỏ qua nếu bảng không tồn tại
        }

        // 12. Xóa workspace_members
        jdbc.update("""
            DELETE FROM workspace_members
            WHERE workspace_id IN (
                SELECT id FROM workspaces WHERE company_id = :companyId
            )
        """, params);

        // 12.1. Xóa role_permissions cho workspace roles
        jdbc.update("""
            DELETE FROM role_permissions
            WHERE role_id IN (
                SELECT r.id FROM roles r
                WHERE r.scope = 'workspace' 
                AND r.target_id IN (
                    SELECT id FROM workspaces WHERE company_id = :companyId
                )
            )
        """, params);

        // 12.2. Xóa workspace roles
        jdbc.update("""
            DELETE FROM roles
            WHERE scope = 'workspace' 
            AND target_id IN (
                SELECT id FROM workspaces WHERE company_id = :companyId
            )
        """, params);

        // 13. Xóa workspaces
        jdbc.update("""
            DELETE FROM workspaces
            WHERE company_id = :companyId
        """, params);

        // 14. Xóa company_members
        jdbc.update("""
            DELETE FROM company_members
            WHERE company_id = :companyId
        """, params);

        // 15. Xóa role_permissions cho roles của company
        jdbc.update("""
            DELETE FROM role_permissions
            WHERE role_id IN (
                SELECT id FROM roles 
                WHERE scope = 'company' AND target_id = :companyId
            )
        """, params);

        // 16. Xóa roles của company
        jdbc.update("""
            DELETE FROM roles
            WHERE scope = 'company' AND target_id = :companyId
        """, params);

        // 17. Xóa company
        jdbc.update("""
            DELETE FROM companies
            WHERE id = :companyId
        """, params);
    }
}
