package com.youshu;

import com.youshu.course.model.dto.BatchDeleteRequest;
import com.youshu.course.model.dto.CourseRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 课程接口集成测试
 */
@DisplayName("CourseController 集成测试")
class CourseControllerTest extends BaseIntegrationTest {

    private String createTestCourse(String name) throws Exception {
        CourseRequest request = new CourseRequest();
        request.setName(name);
        request.setDayOfWeek(List.of(1, 3, 5));
        request.setPeriodStart(1);
        request.setPeriodEnd(2);
        request.setWeekStart(1);
        request.setWeekEnd(16);
        request.setWeekType("ALL");
        request.setSemester("2026-2027-1");
        request.setLocation("教学楼101");

        String response = mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("data").get("id").asText();
    }

    @Nested
    @DisplayName("POST /api/v1/courses — 新增课程")
    class CreateCourse {

        @Test
        @DisplayName("正常新增 → 返回课程 VO")
        void shouldCreateCourse() throws Exception {
            CourseRequest request = new CourseRequest();
            request.setName("高等数学");
            request.setDayOfWeek(List.of(1, 3, 5));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");
            request.setTeacher("张教授");
            request.setLocation("教学楼101");
            request.setColor("#4A90D9");

            mockMvc.perform(post("/api/v1/courses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("高等数学"))
                    .andExpect(jsonPath("$.data.teacher").value("张教授"))
                    .andExpect(jsonPath("$.data.dayOfWeek[0]").value(1))
                    .andExpect(jsonPath("$.data.dayOfWeek[1]").value(3))
                    .andExpect(jsonPath("$.data.color").value("#4A90D9"));
        }

        @Test
        @DisplayName("课程名称为空 → 校验失败")
        void shouldFailWithEmptyName() throws Exception {
            CourseRequest request = new CourseRequest();
            request.setName("");
            request.setDayOfWeek(List.of(1));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");

            mockMvc.perform(post("/api/v1/courses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("未登录 → 401")
        void shouldFailWithoutAuth() throws Exception {
            CourseRequest request = new CourseRequest();
            request.setName("test");
            request.setDayOfWeek(List.of(1));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");

            mockMvc.perform(post("/api/v1/courses")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().is(401));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/courses — 查询课程列表")
    class ListCourses {

        @Test
        @DisplayName("按学期查询 → 只返回该学期课程")
        void shouldListBySemester() throws Exception {
            createTestCourse("高数");
            createTestCourse("线代");

            mockMvc.perform(get("/api/v1/courses")
                            .header("Authorization", "Bearer " + userToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records.length()").value(2))
                    .andExpect(jsonPath("$.data.total").value(2));
        }

        @Test
        @DisplayName("用户隔离 → 只返回自己的课程")
        void shouldIsolateByUser() throws Exception {
            createTestCourse("user_course");

            mockMvc.perform(get("/api/v1/courses")
                            .header("Authorization", "Bearer " + adminToken)
                            .param("semester", "2026-2027-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.records.length()").value(0));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/courses/{id} — 课程详情")
    class GetCourse {

        @Test
        @DisplayName("正常查询 → 返回课程详情")
        void shouldGetCourse() throws Exception {
            String id = createTestCourse("测试课程");

            mockMvc.perform(get("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("测试课程"));
        }

        @Test
        @DisplayName("跨用户查询 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestCourse("user_course");

            mockMvc.perform(get("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/courses/{id} — 更新课程")
    class UpdateCourse {

        @Test
        @DisplayName("正常更新 → 返回更新后 VO")
        void shouldUpdateCourse() throws Exception {
            String id = createTestCourse("原课程名");

            CourseRequest request = new CourseRequest();
            request.setName("新课程名");
            request.setDayOfWeek(List.of(2, 4));
            request.setPeriodStart(3);
            request.setPeriodEnd(4);
            request.setWeekStart(2);
            request.setWeekEnd(18);
            request.setWeekType("ODD");
            request.setSemester("2026-2027-1");

            mockMvc.perform(put("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("新课程名"))
                    .andExpect(jsonPath("$.data.weekType").value("ODD"));
        }

        @Test
        @DisplayName("跨用户更新 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestCourse("user_course");

            CourseRequest request = new CourseRequest();
            request.setName("hacked");
            request.setDayOfWeek(List.of(1));
            request.setPeriodStart(1);
            request.setPeriodEnd(2);
            request.setWeekStart(1);
            request.setWeekEnd(16);
            request.setWeekType("ALL");
            request.setSemester("2026-2027-1");

            mockMvc.perform(put("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/courses/{id} — 删除课程")
    class DeleteCourse {

        @Test
        @DisplayName("正常删除 → 成功")
        void shouldDeleteCourse() throws Exception {
            String id = createTestCourse("待删课程");

            mockMvc.perform(delete("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 验证已删除
            mockMvc.perform(get("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(jsonPath("$.code").value(404));
        }

        @Test
        @DisplayName("跨用户删除 → 403")
        void shouldFailCrossUser() throws Exception {
            String id = createTestCourse("user_course");

            mockMvc.perform(delete("/api/v1/courses/" + id)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/courses/batch — 批量删除")
    class BatchDelete {

        @Test
        @DisplayName("正常批量删除 → 成功")
        void shouldBatchDelete() throws Exception {
            String id1 = createTestCourse("课程A");
            String id2 = createTestCourse("课程B");

            BatchDeleteRequest req = new BatchDeleteRequest();
            req.setIds(List.of(Long.parseLong(id1), Long.parseLong(id2)));

            mockMvc.perform(delete("/api/v1/courses/batch")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/courses/today — 今日课程")
    class TodayCourses {

        @Test
        @DisplayName("查询今日课程 → 返回列表")
        void shouldGetTodayCourses() throws Exception {
            mockMvc.perform(get("/api/v1/courses/today")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray());
        }
    }
}
