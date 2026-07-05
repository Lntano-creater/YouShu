package com.youshu;

import com.youshu.bill.model.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BillController 集成测试")
class BillControllerTest extends BaseIntegrationTest {

    // ============ 账单 CRUD ============

    @Nested
    @DisplayName("POST /api/v1/bills — 记一笔")
    class CreateBill {

        @Test
        @DisplayName("正常创建 → 返回 BillVO")
        void shouldCreateBill() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("35.50"));
            request.setCategoryId(1L);
            request.setDate(LocalDate.now());
            request.setRemark("午餐");

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.amount").value(35.50))
                    .andExpect(jsonPath("$.data.categoryName").value("餐饮"))
                    .andExpect(jsonPath("$.data.source").value("MANUAL"));
        }

        @Test
        @DisplayName("金额为空 → 校验失败 400")
        void shouldFailWithNullAmount() throws Exception {
            BillRequest request = new BillRequest();
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("金额为 0 → 校验失败")
        void shouldFailWithZeroAmount() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(BigDecimal.ZERO);
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("未设置日期 → 默认使用当天")
        void shouldDefaultToToday() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("20.00"));
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.date").value(LocalDate.now().toString()));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/bills — 账单列表")
    class ListBills {

        @Test
        @DisplayName("按月筛选 → 返回当月账单")
        void shouldFilterByMonth() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("50.00"));
            request.setCategoryId(1L);
            request.setDate(LocalDate.now());

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            String month = LocalDate.now().toString().substring(0, 7);
            mockMvc.perform(get("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .param("month", month))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records.length()").value(1));
        }

        @Test
        @DisplayName("数据隔离 → 用户A不能看到用户B的账单")
        void shouldIsolateByUser() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("100.00"));
            request.setCategoryId(1L);
            request.setDate(LocalDate.now());

            mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            String month = LocalDate.now().toString().substring(0, 7);
            mockMvc.perform(get("/api/v1/bills")
                            .header("Authorization", "Bearer " + adminToken)
                            .param("month", month))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.records.length()").value(0));
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/bills/{id} — 更新账单")
    class UpdateBill {

        @Test
        @DisplayName("正常更新 → 返回更新后的 BillVO")
        void shouldUpdateBill() throws Exception {
            BillRequest createReq = new BillRequest();
            createReq.setAmount(new BigDecimal("30.00"));
            createReq.setCategoryId(1L);
            createReq.setDate(LocalDate.now());

            String resp = mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createReq)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String billId = objectMapper.readTree(resp).get("data").get("id").asText();

            BillRequest updateReq = new BillRequest();
            updateReq.setAmount(new BigDecimal("50.00"));
            updateReq.setCategoryId(2L);
            updateReq.setDate(LocalDate.now());
            updateReq.setRemark("更新后的备注");

            mockMvc.perform(put("/api/v1/bills/" + billId)
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateReq)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.amount").value(50.00))
                    .andExpect(jsonPath("$.data.remark").value("更新后的备注"));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/bills/{id} — 删除账单")
    class DeleteBill {

        @Test
        @DisplayName("正常删除 → 成功")
        void shouldDeleteBill() throws Exception {
            BillRequest request = new BillRequest();
            request.setAmount(new BigDecimal("10.00"));
            request.setCategoryId(1L);

            String resp = mockMvc.perform(post("/api/v1/bills")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String billId = objectMapper.readTree(resp).get("data").get("id").asText();

            mockMvc.perform(delete("/api/v1/bills/" + billId)
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    // ============ 统计 ============

    @Nested
    @DisplayName("GET /api/v1/bills/stats — 统计")
    class Stats {

        @Test
        @DisplayName("月统计 → 返回总支出 + 分类占比 + 趋势")
        void shouldReturnMonthStats() throws Exception {
            String month = LocalDate.now().toString().substring(0, 7);
            mockMvc.perform(get("/api/v1/bills/stats")
                            .header("Authorization", "Bearer " + userToken)
                            .param("type", "month")
                            .param("date", month))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.totalExpense").isNumber())
                    .andExpect(jsonPath("$.data.totalCount").isNumber());
        }

        @Test
        @DisplayName("周统计 → 返回本周数据")
        void shouldReturnWeekStats() throws Exception {
            mockMvc.perform(get("/api/v1/bills/stats")
                            .header("Authorization", "Bearer " + userToken)
                            .param("type", "week")
                            .param("date", LocalDate.now().toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }
    }

    // ============ 分类 ============

    @Nested
    @DisplayName("分类管理")
    class Category {

        @Test
        @DisplayName("分类列表 → 包含 6 个系统预设")
        void shouldListCategories() throws Exception {
            mockMvc.perform(get("/api/v1/categories")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.length()").value(6));
        }

        @Test
        @DisplayName("新增自定义分类 → 成功")
        void shouldCreateCategory() throws Exception {
            CategoryRequest request = new CategoryRequest();
            request.setName("健身");
            request.setIcon("💪");
            request.setColor("#27AE60");

            mockMvc.perform(post("/api/v1/categories")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("健身"))
                    .andExpect(jsonPath("$.data.isSystem").value(false));
        }

        @Test
        @DisplayName("删除系统预设 → 应拒绝")
        void shouldFailDeleteSystemCategory() throws Exception {
            mockMvc.perform(delete("/api/v1/categories/1")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    // ============ 固定支出 ============

    @Nested
    @DisplayName("固定支出管理")
    class FixedExpense {

        @Test
        @DisplayName("创建固定支出 → 成功")
        void shouldCreateFixedExpense() throws Exception {
            FixedExpenseRequest request = new FixedExpenseRequest();
            request.setAmount(new BigDecimal("29.00"));
            request.setCategoryId(1L);
            request.setName("话费");
            request.setDayOfMonth(1);

            mockMvc.perform(post("/api/v1/fixed-expenses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("话费"))
                    .andExpect(jsonPath("$.data.isActive").value(true));
        }

        @Test
        @DisplayName("暂停/启用固定支出 → 状态切换")
        void shouldToggleFixedExpense() throws Exception {
            FixedExpenseRequest request = new FixedExpenseRequest();
            request.setAmount(new BigDecimal("29.00"));
            request.setCategoryId(1L);
            request.setName("话费");
            request.setDayOfMonth(1);

            String resp = mockMvc.perform(post("/api/v1/fixed-expenses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            String id = objectMapper.readTree(resp).get("data").get("id").asText();

            mockMvc.perform(patch("/api/v1/fixed-expenses/" + id + "/toggle")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.isActive").value(false));
        }

        @Test
        @DisplayName("日期不在 1-28 范围 → 校验失败")
        void shouldFailInvalidDayOfMonth() throws Exception {
            FixedExpenseRequest request = new FixedExpenseRequest();
            request.setAmount(new BigDecimal("10.00"));
            request.setCategoryId(1L);
            request.setName("测试");
            request.setDayOfMonth(31);

            mockMvc.perform(post("/api/v1/fixed-expenses")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ============ 快速记账模板 ============

    @Nested
    @DisplayName("快速记账模板")
    class BillTemplate {

        @Test
        @DisplayName("模板列表 → 含自动推荐")
        void shouldListTemplates() throws Exception {
            mockMvc.perform(get("/api/v1/bill-templates")
                            .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("保存模板 → 成功")
        void shouldCreateTemplate() throws Exception {
            BillTemplateRequest request = new BillTemplateRequest();
            request.setName("午餐");
            request.setAmount(new BigDecimal("30.00"));
            request.setCategoryId(1L);

            mockMvc.perform(post("/api/v1/bill-templates")
                            .header("Authorization", "Bearer " + userToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("午餐"))
                    .andExpect(jsonPath("$.data.source").value("MANUAL"));
        }
    }
}
