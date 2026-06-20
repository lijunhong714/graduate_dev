package com.tyut;


import com.tyut.utils.TriageUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;


@Slf4j
@SpringBootTest
public class TriageUtilTest {

    @Autowired
    private TriageUtil triageUtil;

    @Data
    @AllArgsConstructor
    public static class TestCase {
        private String symptom;
        private Integer expectedLevel;
    }

    @Test
    public void testTriageAccuracy() throws Exception {
        // 加载测试数据
        List<TestCase> testCases = loadTestDataFromExcel();

        if (testCases.isEmpty()) {
            log.error("测试数据为空，请检查 Excel 文件路径");
            return;
        }

        log.info("开始执行分诊准确率测试，共 {} 条数据", testCases.size());

        int correctCount = 0;
        int totalTests = testCases.size();
        long totalTime = 0;
        List<String> errorCases = new ArrayList<>();

        for (int i = 0; i < testCases.size(); i++) {
            TestCase testCase = testCases.get(i);

            // 记录开始时间
            long startTime = System.currentTimeMillis();

            // 执行分诊
            Integer actualLevel = triageUtil.determineTriageLevel(testCase.getSymptom());

            // 记录结束时间
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            totalTime += duration;

            // 判断是否正确
            boolean isCorrect = actualLevel.equals(testCase.getExpectedLevel());
            if (isCorrect) {
                correctCount++;
                log.info("[{}/{}] 症状：{} | 期望：{}级 | 实际：{}级 | 耗时：{}ms ✓",
                        i + 1, totalTests, testCase.getSymptom(),
                        testCase.getExpectedLevel(), actualLevel, duration);
            } else {
                errorCases.add(String.format("症状：%s | 期望：%d级 | 实际：%d级 | 耗时：%dms",
                        testCase.getSymptom(), testCase.getExpectedLevel(), actualLevel, duration));
                log.warn("[{}/{}] 症状：{} | 期望：{}级 | 实际：{}级 | 耗时：{}ms ✗",
                        i + 1, totalTests, testCase.getSymptom(),
                        testCase.getExpectedLevel(), actualLevel, duration);
            }
        }

        // 统计结果
        double accuracy = (double) correctCount / totalTests * 100;
        double avgTime = (double) totalTime / totalTests;

        log.info("===========================================");
        log.info("测试完成！");
        log.info("总测试数：{}", totalTests);
        log.info("正确数：{}", correctCount);
        log.info("错误数：{}", totalTests - correctCount);
        log.info("正确率：{}%", String.format("%.2f", accuracy));
        log.info("平均处理时间：{}ms/条", String.format("%.2f", avgTime));
        log.info("总耗时：{}ms", totalTime);

        if (!errorCases.isEmpty()) {
            log.info("\n错误案例详情：");
            for (String error : errorCases) {
                log.info("  - {}", error);
            }
        }
        log.info("===========================================");

        // 断言正确率（可选，如果需要 CI/CD 可以设置阈值）
        // Assertions.assertTrue(accuracy >= 80.0, "正确率低于 80%");
    }




    private List<TestCase> loadTestDataFromExcel() throws Exception {
        List<TestCase> testCases = new ArrayList<>();

        // Excel 文件路径（相对于项目根目录）
        String filePath = "src/test/java/com/tyut/test.xlsx";
        File file = new File(filePath);

        if (!file.exists()) {
            log.error("Excel 文件不存在：{}", file.getAbsolutePath());
            return testCases;
        }

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(fis)) {

            Sheet sheet = workbook.getSheetAt(0);

            // 跳过表头（假设第一行是表头）
            int firstRowNum = sheet.getFirstRowNum() + 1;
            int lastRowNum = sheet.getLastRowNum();

            log.info("读取 Excel 文件，数据行数：{}", lastRowNum - firstRowNum + 1);

            for (int i = firstRowNum; i <= lastRowNum; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Cell symptomCell = row.getCell(0);
                Cell levelCell = row.getCell(1);

                if (symptomCell == null || levelCell == null) {
                    log.warn("第 {} 行数据不完整，跳过", i + 1);
                    continue;
                }

                String symptom = getCellValueAsString(symptomCell);
                Integer expectedLevel = getCellValueAsInteger(levelCell);

                if (symptom != null && !symptom.trim().isEmpty() && expectedLevel != null) {
                    testCases.add(new TestCase(symptom.trim(), expectedLevel));
                }
            }
        }

        return testCases;
    }



    private String getCellValueAsString(Cell cell) {
        if (cell == null) return null;

        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_STRING:
                return cell.getStringCellValue();
            case Cell.CELL_TYPE_NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == (long) numericValue) {
                        return String.valueOf((long) numericValue);
                    }
                    return String.valueOf(numericValue);
                }
            case Cell.CELL_TYPE_BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case Cell.CELL_TYPE_FORMULA:
                return cell.getCellFormula();
            default:
                return null;
        }
    }



    private Integer getCellValueAsInteger(Cell cell) {
        if (cell == null) return null;

        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_NUMERIC:
                return (int) cell.getNumericCellValue();
            case Cell.CELL_TYPE_STRING:
                try {
                    return Integer.parseInt(cell.getStringCellValue().trim());
                } catch (NumberFormatException e) {
                    return null;
                }
            default:
                return null;
        }
    }


}
