package com.tyut.utils;

import com.tyut.constant.DiseaseLevelConstant;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 智能分诊工具类
 * 结合AI模型+关键词匹配，确保分诊准确性
 *
 * @author Lingma
 */
@Slf4j
@Component
public class TriageUtil {

    @Autowired
    private ChatLanguageModel chatLanguageModel;

    /**
     * 根据症状描述确定分诊等级（优化版）
     * 结合AI模型+关键词匹配，确保分级准确
     *
     * @param symptom 症状描述
     * @return 分诊等级 (1-4)
     */
    public Integer determineTriageLevel(String symptom) {
        if (symptom == null || symptom.trim().isEmpty()) {
            return DiseaseLevelConstant.LEVEL_4_MINOR;
        }
    
        // 清理症状描述中的换行符和控制字符，防止 HTTP 请求头注入
        String cleanSymptom = symptom.replaceAll("[\\n\\r\\t]", " ").trim();
            
        // 先通过关键词快速匹配（优先级最高）
        int keywordLevel = getLevelByKeyword(cleanSymptom);
    
        // 如果关键词匹配到的是 1 级，直接返回（确保危急症状不被误判）
        if (keywordLevel == DiseaseLevelConstant.LEVEL_1_CRITICAL) {
            log.info("关键词匹配分级：{} -> {}级", cleanSymptom, keywordLevel);
            return keywordLevel;
        }
    
        try {
            // 使用 AI 进行智能判断（扩大 AI 判断范围）
            String prompt = "你是一位经验丰富的急诊科分诊专家。请严格按照以下标准对患者症状进行分级。\n\n" +
                    "【分级标准详解】\n" +
                    "1 级（危急重症，需立即抢救）：\n" +
                    "- 生命体征不稳定：心脏骤停、呼吸停止、大出血不止、血压极低或测不出\n" +
                    "- 意识障碍：昏迷、意识丧失、神志恍惚、谵妄状态\n" +
                    "- 循环衰竭：休克表现（面色苍白、四肢湿冷、脉搏细速）\n" +
                    "- 大血管损伤：大动脉破裂、喷射状出血、颈动脉/股动脉损伤\n" +
                    "- 严重神经系统症状：癫痫持续状态、脑卒中伴意识障碍\n" +
                    "- 多发性严重创伤：严重车祸、高处坠落伴多处损伤\n\n" +
    
                    "2 级（急重症，需尽快处理）：\n" +
                    "- 任何骨折：包括四肢骨折、肋骨骨折、脊柱骨折、骨盆骨折\n" +
                    "- 关节脱位：肩关节、髋关节等脱臼\n" +
                    "- 高热：体温≥39℃或伴有惊厥、抽搐\n" +
                    "- 剧烈疼痛：疼痛评分≥7 分，患者难以忍受\n" +
                    "- 严重外伤：深度切割伤、穿透伤、大面积软组织损伤\n" +
                    "- 急性中毒：药物过量、农药中毒、化学品中毒（强酸强碱）\n" +
                    "- 动物咬伤：毒蛇、狂犬等有毒动物咬伤\n" +
                    "- 眼外伤：化学试剂入眼、眼球外伤、视力突然下降\n" +
                    "- 急性腹痛：怀疑急腹症（阑尾炎、胰腺炎、肠梗阻、宫外孕等）\n" +
                    "- 产科急症：孕妇阴道出血、羊水早破、剧烈阵痛\n" +
                    "- 呼吸困难：哮喘发作、喉头水肿、气道异物\n" +
                    "- 严重过敏：全身荨麻疹、面部肿胀、呼吸受限\n" +
                    "- 精神异常：自杀倾向、暴力倾向、严重精神错乱\n\n" +
    
                    "3 级（普通急诊，可等候）：\n" +
                    "- 轻中度腹痛：可忍受的腹痛、胃肠不适、轻度腹泻\n" +
                    "- 发热：体温 37.5-38.9℃，精神状态尚可\n" +
                    "- 上呼吸道感染：咳嗽、咽喉痛、鼻塞流涕（无高热）\n" +
                    "- 轻微外伤：表浅擦伤、小面积挫伤、轻度扭伤\n" +
                    "- 头痛头晕：紧张性头痛、偏头痛（可忍受）\n" +
                    "- 泌尿系症状：尿频尿急尿痛（无高热腰痛）\n" +
                    "- 皮肤问题：皮疹、瘙痒、蚊虫叮咬（无呼吸困难）\n" +
                    "- 腰扭伤：急性腰扭伤但可行走\n\n" +
    
                    "4 级（非紧急，门诊处理）：\n" +
                    "- 普通感冒：流清鼻涕、打喷嚏、轻微咳嗽（无发热）\n" +
                    "- 轻微擦伤：表皮破损、无出血或仅有少量渗血\n" +
                    "- 慢性疾病：高血压、糖尿病常规复查取药\n" +
                    "- 健康咨询：体检报告解读、疫苗接种咨询\n" +
                    "- 轻微不适：疲劳、失眠、一般性身体不适\n" +
                    "- 无法识别的症状：无意义词汇、乱码、非医学描述\n\n" +
    
                    "【关键鉴别点】\n" +
                    "★ 出血评估：\n" +
                    "  - 喷射状/涌出状→1 级\n" +
                    "  - 持续滴血→2 级\n" +
                    "  - 渗血/已止血→3-4 级\n\n" +
                    "★ 意识状态：\n" +
                    "  - 昏迷/呼之不应→1 级\n" +
                    "  - 神志恍惚/反应迟钝→1-2 级\n" +
                    "  - 清醒但对答如流→3-4 级\n\n" +
                    "★ 疼痛程度：\n" +
                    "  - 无法忍受/呻吟/大汗→2 级\n" +
                    "  - 可忍受/不影响对话→3 级\n" +
                    "  - 轻微/休息可缓解→4 级\n\n" +
                    "★ 骨折判断：\n" +
                    "  - 开放性骨折（骨头外露）→2 级\n" +
                    "  - 闭合性骨折伴畸形→2 级\n" +
                    "  - 单纯疼痛无畸形→3 级\n\n" +
                    "★ 体温分级：\n" +
                    "  - ≥40℃→2 级\n" +
                    "  - 39-39.9℃→2 级\n" +
                    "  - 38-38.9℃→3 级\n" +
                    "  - <38℃→4 级\n\n" +
    
                    "【特殊人群提示】\n" +
                    "- 儿童：症状进展快，适当从严\n" +
                    "- 老年人：基础疾病多，警惕不典型表现\n" +
                    "- 孕妇：涉及母婴安全，优先处理\n" +
                    "- 慢性病患者：警惕并发症\n\n" +
    
                    "【标准示例】\n" +
                    "患者：胸痛剧烈伴大汗，疼痛放射至左臂\n" +
                    "分级：1\n" +
                    "患者：大动脉切割伤，出血呈喷射状\n" +
                    "分级：1\n" +
                    "患者：车祸后多处疼痛，右腿畸形\n" +
                    "分级：2\n" +
                    "患者：发热 39.5℃伴寒战\n" +
                    "分级：2\n" +
                    "患者：误服强酸，食管烧灼感\n" +
                    "分级：2\n" +
                    "患者：被毒蛇咬伤，局部肿胀\n" +
                    "分级：2\n" +
                    "患者：孕妇，阴道出血，阵痛\n" +
                    "分级：2\n" +
                    "患者：腹痛可忍受，轻度腹泻\n" +
                    "分级：3\n" +
                    "患者：轻微头痛，休息后缓解\n" +
                    "分级：3\n" +
                    "患者：连续咳嗽，体温 39.5 度\n" +
                    "分级：2\n" +
                    "患者：急性腰扭伤，无法行走\n" +
                    "分级：2\n" +
                    "患者：流清鼻涕，轻微咳嗽\n" +
                    "分级：4\n" +
                    "患者：手指轻微擦伤\n" +
                    "分级：4\n" +
                    "患者：定期复查高血压\n" +
                    "分级：4\n" +
                    "患者：皮肤瘙痒，有丘疹\n" +
                    "分级：3\n" +
                    "患者：XXXX\n" +
                    "分级：4\n" +
                    "患者：呜哩哇啦\n" +
                    "分级：4\n\n" +
    
                    "【当前患者】\n" +
                    "症状：" + cleanSymptom + "\n" +
                    "请严格按照上述标准判断，只输出数字 1、2、3 或 4：";
    
            String response = chatLanguageModel.generate(prompt).trim();
            log.info("AI 模型原始响应：{}", response);
    
            // 更严格的数字提取和验证
            String cleanResponse = response.replaceAll("[^1-4\\n\\r\\s]", "").trim();
            log.debug("清理后响应：{}", cleanResponse);
    
            // 提取第一行中的数字
            String[] lines = cleanResponse.split("[\\n\\r]+");
            for (String line : lines) {
                String digit = line.replaceAll("[^1-4]", "");
                if (!digit.isEmpty()) {
                    int aiLevel = Character.getNumericValue(digit.charAt(0));
                    log.info("提取到 AI 分级：{}", aiLevel);
                    // 默认采用 AI 判断（即使比关键词分级低）
                    return aiLevel;
                }
            }
    
            // AI 无有效输出时，使用关键词分级
            log.info("AI 无有效输出，使用关键词分级：{}", keywordLevel);
            return keywordLevel;
        } catch (Exception e) {
            log.error("AI 分级失败，使用关键词分级", e);
            return keywordLevel;
        }
    }

    /**
     * 关键词匹配备用方案（优化版）
     * 逻辑：从致命性症状向轻微症状逐级过滤
     */
    private int getLevelByKeyword(String symptom) {
        if (symptom == null) return DiseaseLevelConstant.LEVEL_4_MINOR;
        String s = symptom.toLowerCase();
    
        // --- 1 级：危急 (立即抢救) ---
        // 大出血、生命体征不稳定、意识障碍
        if (containsAny(s, "呼吸停止", "心跳停止", "心脏骤停", "大出血", "喷射状出血", 
                "昏迷", "意识丧失", "神志恍惚", "休克", "血压下降", "脉搏微弱",
                "窒息", "严重呼吸困难", "濒死")) {
            return DiseaseLevelConstant.LEVEL_1_CRITICAL;
        }
            
        // 严重创伤：大动脉损伤、多处骨折伴内出血
        if (containsAny(s, "大动脉", "主动脉", "颈动脉", "股动脉") && 
            containsAny(s, "切割", "破裂", "出血", "损伤")) {
            return DiseaseLevelConstant.LEVEL_1_CRITICAL;
        }
    
        // --- 2 级：紧急 (需尽快处理) ---
        // 骨折、高热、剧痛、严重外伤
        if (containsAny(s, "骨折", "骨裂", "脱臼", "畸形", "车祸", "高处坠落")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        if (containsAny(s, "高热", "39 度", "40 度", "39.5", "39.8", "39.9", "惊厥", "抽搐")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        if (containsAny(s, "剧痛", "剧烈疼痛", "难以忍受", "疼痛评分", "腹部压痛", "腹肌紧张")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        if (containsAny(s, "严重外伤", "深度切割伤", "穿透伤", "大面积", "刀伤", "枪伤", 
                "烧伤", "烫伤", "化学烧伤", "腐蚀")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        // 呼吸困难相关
        if (containsAny(s, "呼吸困难", "喉头水肿", "气道梗阻", "喘鸣", "气促")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        // 中毒、过敏
        if (containsAny(s, "中毒", "误服", "误食", "药物过量", "农药", "强酸", "强碱", 
                "化学物质", "毒蛇咬伤", "过敏性休克", "过敏反应")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        // 急性炎症/急症
        if (containsAny(s, "急性腹膜炎", "急性阑尾炎", "急性胰腺炎", "肠梗阻", "消化道穿孔", 
                "宫外孕", "卵巢囊肿蒂扭转", "睾丸扭转")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        // 眼外伤
        if (containsAny(s, "眼睛", "眼部", "眼球", "视力", "视物模糊") && 
            containsAny(s, "化学", "异物", "外伤", "撞击", "喷溅")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
            
        // 产科急症
        if (containsAny(s, "产妇", "孕妇", "分娩", "羊水", "阴道出血", "阵痛")) {
            return DiseaseLevelConstant.LEVEL_2_SEVERE;
        }
    
        // --- 3 级：普通急诊 ---
        if (containsAny(s, "腹痛", "呕吐", "腹泻", "拉肚子", "头晕", "头痛",
                "低烧", "38 度", "咳嗽", "扭伤", "割伤", "伤口",
                "尿频", "尿急", "皮疹", "瘙痒", "腰扭伤", "腰痛")) {
            return DiseaseLevelConstant.LEVEL_3_MODERATE;
        }
    
        // --- 4 级：非紧急 ---
        if (containsAny(s, "感冒", "流鼻涕", "打喷嚏", "擦伤", "复诊",
                "咨询", "体检", "配药", "轻微", "慢性")) {
            return DiseaseLevelConstant.LEVEL_4_MINOR;
        }
    
        return DiseaseLevelConstant.LEVEL_4_MINOR;
    }

    /**
     * 判断AI结果是否合理
     * @param symptom 症状描述
     * @param aiLevel AI判断的等级
     * @return 是否不合理
     */
    private boolean isAiResultUnreasonable(String symptom, int aiLevel) {
        String s = symptom.toLowerCase();

        // 如果AI给出2级，但症状明显轻微，则不合理
        if (aiLevel == DiseaseLevelConstant.LEVEL_2_SEVERE) {
            // 明显应该是 3 级或 4 级的症状却被判为 2 级
            if (containsAny(s, "流清鼻涕", "轻微擦伤", "表皮伤", "复诊", "体检", "咨询")) {
                return true;
            }
            // 腹痛但描述为"轻微"、"有点"等，且无其他严重症状
            if (s.contains("腹痛") && containsAny(s, "轻微", "有点", "不太严重") &&
                !containsAny(s, "压痛", "反跳痛", "肌紧张", "板状腹")) {
                return true;
            }
        }

        // 如果 AI 给出 1 级，但没有危急症状
        if (aiLevel == DiseaseLevelConstant.LEVEL_1_CRITICAL) {
            if (!containsAny(s, "昏迷", "呼吸停止", "大出血", "休克", "心脏骤停", 
                    "严重胸痛", "大动脉", "喷射状", "神志恍惚")) {
                return true;
            }
        }
        
        // 如果 AI 给出 3 级，但有明显 2 级症状
        if (aiLevel == DiseaseLevelConstant.LEVEL_3_MODERATE) {
            // 有骨折、高热等应判 2 级
            if (containsAny(s, "骨折", "骨裂", "39 度", "40 度", "剧痛", "中毒", 
                    "呼吸困难", "蛇咬伤")) {
                return true;
            }
        }

        return false;
    }

    /**
     * 辅助方法：判断字符串是否包含数组中的任意关键词
     */
    private boolean containsAny(String target, String... keywords) {
        if (target == null || keywords == null) return false;
        String lowerTarget = target.toLowerCase();
        for (String key : keywords) {
            if (key != null && lowerTarget.contains(key.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取分诊等级描述
     */
    public String getLevelDescription(Integer level) {
        switch (level) {
            case 1:
                return "一级 - 危急重症（需立即抢救）";
            case 2:
                return "二级 - 急重症（需尽快处理）";
            case 3:
                return "三级 - 普通急诊（可等候）";
            case 4:
                return "四级 - 非紧急（可门诊或自愈）";
            default:
                return "未知等级";
        }
    }
}