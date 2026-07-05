package com.youshu;

import com.youshu.plan.model.dto.PlanRequest;
import com.youshu.plan.model.dto.PlanStatusRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 计划接口集成测试
 */
@DisplayName("PlanController 集成测试")
class PlanControllerTest extends BaseIntegrationTest {

    private String createTestPlan(String title) throws Exception {
        PlanRequest request = new PlanRequest();
        request.setTitle(title);
        request.setDeadline(LocalDateTime.now().plusDays(7));
        request.setImportance("NORMAL");

        String response = mockMvc.perform(post("/api/v1/plans")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("data").get("id").asText();
    }

    @Nested
    @DisplayName("POST /api/v1/plans — 创建计划")
    class CreatePlan {

        @Test
        @DisplayName("正常创建 → 返回 PlanVO")
        void shouldCreatePlan() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("复习期末考试");
            request.setDescription("覆盖第1-8章");
            request.setDeadline(LocalDateTime.now().plusDays(14));
            request.setImportance("URGENT");
            request.setEstimatedHours(10.0f);

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.title").value("复习期末考试"))
                    .andExpect(jsonPath("$.data.importance").value("URGENT"))
                    .andExpect(jsonPath("$.data.isOverdue").value(false));
        }

        @Test
        @DisplayName("创建时带子任务 → 返回 PlanVO 含子任务列表")
        void shouldCreateWithSubtasks() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("完成大作业");
            request.setDeadline(LocalDateTime.now().plusDays(7));
            request.setImportance("IMPORTANT");

            PlanRequest.SubTaskTitle st1 = new PlanRequest.SubTaskTitle();
            st1.setTitle("需求分析");
            PlanRequest.SubTaskTitle st2 = new PlanRequest.SubTaskTitle();
            st2.setTitle("编码实现");
            request.setSubtasks(List.of(st1, st2));

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.subtasks.length()").value(2))
                    .andExpect(jsonPath("$.data.subtasks[0].title").value("需求分析"));
        }

        @Test
        @DisplayName("标题为空 → 校验失败")
        void shouldFailWithEmptyTitle() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("");
            request.setDeadline(LocalDateTime.now().plusDays(1));
            request.setImportance("NORMAL");

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("未登录 → 401")
        void shouldFailWithoutAuth() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("test");
            request.setDeadline(LocalDateTime.now().plusDays(1));
            request.setImportance("NORMAL");

            mockMvc.perform(post("/api/v1/plans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().is(401));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/plans — 看板列表")
    class ListPlans {

        @Test
        @DisplayName("查询看板 → 返回所有未归档计划")
        void shouldListAllActivePlans() throws Exception {
            createTestPlan("任务A");
            createTestPlan("任务B");

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("用户隔离 → 只返回自己的计划")
        void shouldIsolateByUser() throws Exception {
            createTestPlan("user_plan");

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("超期任务 → isOverdue 为 true")
        void shouldMarkOverdue() throws Exception {
            PlanRequest request = new PlanRequest();
            request.setTitle("已过期的任务");
            request.setDeadline(LocalDateTime.now().minusDays(1));
            request.setImportance("URGENT");

            mockMvc.perform(post("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].isOverdue").value(true));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/plans/{id} — 更新计划")
    class UpdatePlan {

        @Test
        @DisplayName("正常更新 → 返回更新后 VO")
        void shouldUpdatePlan() throws Exception {
            String id = createTestPlan("旧标题");

            PlanRequest request = new PlanRequest();
            request.setTitle("新标题");
            request.setDeadline(LocalDateTime.now().plusDays(30));
            request.setImportance("URGENT");

            mockMvc.perform(put("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.title").value("新标题"))
                    .andExpect(jsonPath("$.data.importance").value("URGENT"));
        }

        @Test
        @DisplayName("跨用户更新 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestPlan("user_plan");

            PlanRequest request = new PlanRequest();
            request.setTitle("hacked");
            request.setDeadline(LocalDateTime.now().plusDays(1));
            request.setImportance("NORMAL");

            mockMvc.perform(put("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/plans/{id} — 删除计划")
    class DeletePlan {

        @Test
        @DisplayName("正常删除 → 成功")
        void shouldDeletePlan() throws Exception {
            String id = createTestPlan("待删任务");

            mockMvc.perform(delete("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.code").value(404));
        }

        @Test
        @DisplayName("跨用户删除 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestPlan("user_plan");

            mockMvc.perform(delete("/api/v1/plans/" + id)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    @Nested
    @DisplayName("PATCH /api/v1/plans/{id}/status — 状态流转")
    class UpdateStatus {

        @Test
        @DisplayName("TODO → IN_PROGRESS → 成功")
        void shouldFlowToInProgress() throws Exception {
            String id = createTestPlan("状态测试");

            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("IN_PROGRESS");

            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
        }

        @Test
        @DisplayName("→ DONE → completedAt 非空")
        void shouldSetCompletedAtWhenDone() throws Exception {
            String id = createTestPlan("完成测试");

            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("DONE");

            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("DONE"))
                    .andExpect(jsonPath("$.data.completedAt").exists());
        }
    }

    @Nested
    @DisplayName("归档与取消归档")
    class Archive {

        @Test
        @DisplayName("归档 DONE 计划 → 从看板消失")
        void shouldArchiveDonePlan() throws Exception {
            String id = createTestPlan("归档测试");

            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("DONE");
            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)));

            mockMvc.perform(patch("/api/v1/plans/" + id + "/archive")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/api/v1/plans")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.data.length()").value(0));

            mockMvc.perform(get("/api/v1/plans/archived")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.data.records.length()").value(1));
        }

        @Test
        @DisplayName("非 DONE 状态归档 → 失败")
        void shouldFailArchiveNonDone() throws Exception {
            String id = createTestPlan("未完成归档");

            mockMvc.perform(patch("/api/v1/plans/" + id + "/archive")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("取消归档 → 恢复 TODO 状态")
        void shouldUnarchive() throws Exception {
            String id = createTestPlan("取消归档测试");

            PlanStatusRequest req = new PlanStatusRequest();
            req.setStatus("DONE");
            mockMvc.perform(patch("/api/v1/plans/" + id + "/status")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)));
            mockMvc.perform(patch("/api/v1/plans/" + id + "/archive")
                    .header("Authorization", "Bearer " + userToken));

            mockMvc.perform(patch("/api/v1/plans/" + id + "/unarchive")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("TODO"))
                    .andExpect(jsonPath("$.data.completedAt").doesNotExist());
        }
    }

    @Nested
    @DisplayName("子任务操作")
    class SubTaskOps {

        @Test
        @DisplayName("添加子任务 → 返回 SubTaskVO")
        void shouldAddSubTask() throws Exception {
            String planId = createTestPlan("子任务测试");

            mockMvc.perform(post("/api/v1/plans/" + planId + "/subtasks")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"第1步\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.title").value("第1步"))
                    .andExpect(jsonPath("$.data.isCompleted").value(false));
        }

        @Test
        @DisplayName("勾选子任务 → isCompleted 变为 true")
        void shouldToggleSubTask() throws Exception {
            String planId = createTestPlan("勾选测试");

            String response = mockMvc.perform(post("/api/v1/plans/" + planId + "/subtasks")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"测试步骤\"}"))
                    .andReturn().getResponse().getContentAsString();
            String subtaskId = objectMapper.readTree(response).get("data").get("id").asText();

            mockMvc.perform(patch("/api/v1/subtasks/" + subtaskId + "/toggle")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isCompleted").value(true));

            mockMvc.perform(patch("/api/v1/subtasks/" + subtaskId + "/toggle")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isCompleted").value(false));
        }
    }
}
