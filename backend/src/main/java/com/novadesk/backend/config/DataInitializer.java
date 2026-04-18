package com.novadesk.backend.config;

import com.novadesk.backend.entity.*;
import com.novadesk.backend.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final MessageSourceRepository messageSourceRepository;
    private final AnnouncementRepository announcementRepository;
    private final PromptTemplateRepository promptTemplateRepository;
    private final RecommendedQuestionRepository recommendedQuestionRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, ConversationRepository conversationRepository,
                           MessageRepository messageRepository, DocumentRepository documentRepository,
                           DocumentChunkRepository documentChunkRepository, MessageSourceRepository messageSourceRepository,
                           AnnouncementRepository announcementRepository,
                           PromptTemplateRepository promptTemplateRepository,
                           RecommendedQuestionRepository recommendedQuestionRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.messageSourceRepository = messageSourceRepository;
        this.announcementRepository = announcementRepository;
        this.promptTemplateRepository = promptTemplateRepository;
        this.recommendedQuestionRepository = recommendedQuestionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User user = new User();
        user.setAccount("demo@novadesk.ai");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setName("陈晨");
        user.setRole("前端工程师");
        user.setAvatar("https://api.dicebear.com/7.x/lorelei/svg?seed=NovaDesk");
        user.setTeam("AI Product Team");
        user.setBio("负责 AI 工作台、知识库检索体验和前端工程化落地。");
        user.setDefaultModel("qwen2.5:7b-instruct");
        user.setTheme("light");
        user = userRepository.save(user);

        Document handbook = saveDocument(user.getId(), "产品实施手册.md", "产品手册", "MD",
            "覆盖账号开通、权限配置、上线检查和常见问题。",
            """
                产品实施需要先完成项目初始化、成员权限开通和环境配置。
                上线前请确认菜单权限、知识库分类、模型配置与公告内容已完成检查。
                如果用户反馈回答不准确，需要先检查文档是否已解析完成，再确认命中关键词是否充分。
                """);
        Document ops = saveDocument(user.getId(), "告警处理流程.txt", "运维手册", "TXT",
            "说明告警分级、排查步骤与升级路径。",
            """
                高优先级告警需要先确认影响范围，再回查最近发布记录和模型变更记录。
                排查时优先检查接口超时、知识库文档状态和模型服务可用性。
                如需升级处理，请同步记录告警时间、现象、影响用户和恢复动作。
                """);

        Conversation conversation = new Conversation();
        conversation.setUserId(user.getId());
        conversation.setTitle("上线检查清单");
        conversation.setModel("qwen2.5:7b-instruct");
        conversation.setPinned(true);
        conversation.setFavorite(true);
        conversation.setLastMessageAt(LocalDateTime.now().minusHours(2));
        conversation = conversationRepository.save(conversation);

        Message userMessage = new Message();
        userMessage.setConversationId(conversation.getId());
        userMessage.setRole("user");
        userMessage.setContent("请整理一份知识库 AI 平台上线前检查清单");
        userMessage.setStatus("success");
        userMessage.setTokenCount(42);
        userMessage = messageRepository.save(userMessage);

        Message assistantMessage = new Message();
        assistantMessage.setConversationId(conversation.getId());
        assistantMessage.setRole("assistant");
        assistantMessage.setContent("""
            ### 上线前检查清单

            1. 确认账号、角色和菜单权限已配置完成
            2. 检查知识库文档状态是否全部为 available
            3. 校验默认模型、推荐问题和公告内容是否已同步
            4. 联调聊天问答、来源侧栏和 Dashboard 统计
            """);
        assistantMessage.setStatus("success");
        assistantMessage.setTokenCount(180);
        assistantMessage.setFeedback("like");
        assistantMessage = messageRepository.save(assistantMessage);

        MessageSource source = new MessageSource();
        source.setMessageId(assistantMessage.getId());
        source.setDocumentId(handbook.getId());
        source.setChunkId(documentChunkRepository.findByDocumentIdOrderByChunkIndexAsc(handbook.getId()).get(0).getId());
        source.setScore(0.92);
        source.setSnippet("上线前请确认菜单权限、知识库分类、模型配置与公告内容已完成检查。");
        source.setMatchedKeywords("上线,检查,模型配置");
        source.setCreatedAt(LocalDateTime.now());
        messageSourceRepository.save(source);

        announcementRepository.saveAll(List.of(
            announcement("来源展示升级", "回答来源已改为后端检索结果，支持真实来源追踪。", "info"),
            announcement("轻量 RAG 上线", "文档上传后会解析、切片并参与关键词检索。", "success"),
            announcement("支持 SSE 对话", "聊天改为通过后端代理模型并流式返回。", "warning")
        ));

        promptTemplateRepository.saveAll(List.of(
            promptTemplate("生成检查清单", "请基于知识库内容整理 checklist", "通用"),
            promptTemplate("总结风险项", "请总结关键风险、依赖项和下一步建议", "分析"),
            promptTemplate("改写为周报", "请改写为适合团队周报的简洁版本", "汇报")
        ));

        recommendedQuestionRepository.saveAll(List.of(
            question("请总结知识库中关于权限申请的流程", 1),
            question("根据实施手册整理上线前检查清单", 2),
            question("提炼运维手册中的告警处理步骤", 3),
            question("把知识文档改写成适合新人的上手指南", 4)
        ));
    }

    private Document saveDocument(Long userId, String name, String category, String type, String description, String rawContent) {
        Document document = new Document();
        document.setUserId(userId);
        document.setName(name);
        document.setCategory(category);
        document.setType(type);
        document.setSize("12.0 KB");
        document.setStatus("available");
        document.setDescription(description);
        document.setRawContent(rawContent);
        document.setChunkCount(0);
        document.setHitCount(12);
        document = documentRepository.save(document);
        List<String> parts = List.of(rawContent.split("。|\\n"));
        int index = 1;
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            DocumentChunk chunk = new DocumentChunk();
            chunk.setDocumentId(document.getId());
            chunk.setChunkIndex(index);
            chunk.setContent(part.trim());
            chunk.setKeywordSummary(part.trim());
            chunk.setPageNo(index);
            chunk.setCreatedAt(LocalDateTime.now());
            documentChunkRepository.save(chunk);
            index++;
        }
        document.setChunkCount(index - 1);
        return documentRepository.save(document);
    }

    private Announcement announcement(String title, String content, String level) {
        Announcement item = new Announcement();
        item.setTitle(title);
        item.setContent(content);
        item.setLevel(level);
        item.setCreatedAt(LocalDateTime.now());
        return item;
    }

    private PromptTemplate promptTemplate(String title, String content, String category) {
        PromptTemplate item = new PromptTemplate();
        item.setTitle(title);
        item.setContent(content);
        item.setCategory(category);
        item.setCreatedAt(LocalDateTime.now());
        return item;
    }

    private RecommendedQuestion question(String content, int order) {
        RecommendedQuestion item = new RecommendedQuestion();
        item.setContent(content);
        item.setSortOrder(order);
        item.setCreatedAt(LocalDateTime.now());
        return item;
    }
}
