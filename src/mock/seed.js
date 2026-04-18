import dayjs from 'dayjs'

const categories = ['产品手册', '实施规范', '运维手册', '培训资料', '销售资料']
const fileTypes = ['PDF', 'DOCX', 'TXT', 'MD']

export function createSeedDatabase() {
  const documents = Array.from({ length: 20 }).map((_, index) => {
    const category = categories[index % categories.length]
    const type = fileTypes[index % fileTypes.length]
    const uploadTime = dayjs().subtract(index + 1, 'day').toISOString()
    const rawContent = `${category} 文档 ${index + 1}，包含流程规范、关键配置、风险提示、常见问题以及协作建议。适用于团队内部知识沉淀与问答检索展示。`
    return {
      id: `doc_${index + 1}`,
      name: `${category}-${index + 1}.${type.toLowerCase()}`,
      category,
      type,
      size: `${(1.4 + index * 0.3).toFixed(1)} MB`,
      status: 'available',
      uploadTime,
      updatedAt: uploadTime,
      chunkCount: 4,
      hitCount: 20 + index * 3,
      description: `${category}相关内容，适合用于知识问答、流程复盘和团队协作。`,
      rawContent,
      tags: [category, 'AI 检索'],
      chunks: Array.from({ length: 4 }).map((__, chunkIndex) => ({
        id: `chunk_${index + 1}_${chunkIndex + 1}`,
        title: `片段 ${chunkIndex + 1}`,
        content: `${rawContent} 第 ${chunkIndex + 1} 段重点强调 ${['审批流程', '参数配置', '上线检查', '风险处理'][chunkIndex]}。`,
        page: chunkIndex + 1
      }))
    }
  })

  const recommendedQuestions = [
    '总结知识库中关于权限申请的标准流程',
    '根据实施规范整理上线前检查清单',
    '提炼运维手册中的告警处理步骤',
    '把培训资料改写成新人上手指南',
    '对比销售资料里不同方案的适用场景',
    '根据文档生成一份周会汇报提纲',
    '输出一份面向客户的简洁版说明',
    '把关键流程整理为 checklist',
    '梳理风险点并给出应对建议',
    '基于文档内容生成继续追问建议'
  ]

  const conversations = Array.from({ length: 10 }).map((_, index) => {
    const createdAt = dayjs().subtract(index, 'day').hour(10).minute(20).toISOString()
    return {
      id: `conv_${index + 1}`,
      title: ['权限申请流程', '上线检查清单', '运维告警处理', '培训资料总结', '销售话术整理', '实施交付方案', '知识库建设建议', '产品FAQ梳理', '周报辅助生成', '客户支持流程'][index],
      createdAt,
      updatedAt: dayjs(createdAt).add(30, 'minute').toISOString(),
      pinned: index < 2,
      favorite: index === 3 || index === 5,
      linkedKnowledgeIds: documents.slice(index, index + 3).map((item) => item.id),
      model: 'qwen2.5:7b-instruct',
      temperature: 0.4,
      messages: [
        {
          id: `msg_${index}_1`,
          role: 'user',
          content: recommendedQuestions[index],
          createdAt,
          status: 'success',
          feedback: null,
          sources: [],
          tokens: 60
        },
        {
          id: `msg_${index}_2`,
          role: 'assistant',
          content: `### 回答摘要\n\n围绕“${recommendedQuestions[index]}”，建议先明确目标，再按文档流程拆解执行步骤，并同步补充风险与协作建议。`,
          createdAt: dayjs(createdAt).add(30, 'second').toISOString(),
          status: 'success',
          feedback: index % 2 === 0 ? 'like' : null,
          sources: [],
          tokens: 220
        }
      ]
    }
  })

  return {
    user: {
      id: 'user_demo',
      name: '陈晨',
      role: '前端工程师',
      account: 'demo@novadesk.ai',
      password: '123456',
      avatar: 'https://api.dicebear.com/7.x/lorelei/svg?seed=NovaDesk',
      team: 'AI Product Team',
      defaultModel: 'qwen2.5:7b-instruct',
      bio: '负责 AI 工作台、知识检索体验和前端工程化建设。',
      followSystemTheme: false
    },
    models: ['qwen2.5:7b-instruct'],
    announcements: [
      { id: 'notice_1', title: '来源展示升级', level: 'info', content: '引用来源仅在关键词命中时展示，增强结果可信度。', createdAt: dayjs().subtract(1, 'day').toISOString() },
      { id: 'notice_2', title: '本地模型接入', level: 'success', content: '聊天已接入本地 Ollama 接口。', createdAt: dayjs().subtract(2, 'day').toISOString() },
      { id: 'notice_3', title: '文档上传优化', level: 'warning', content: '新增正文录入与自动切片逻辑。', createdAt: dayjs().subtract(3, 'day').toISOString() },
      { id: 'notice_4', title: '主题样式升级', level: 'info', content: '深浅色模式统一卡片与代码块表现。', createdAt: dayjs().subtract(4, 'day').toISOString() },
      { id: 'notice_5', title: '工作台版本更新', level: 'primary', content: '支持会话导出、来源详情和命中关键词展示。', createdAt: dayjs().subtract(6, 'day').toISOString() }
    ],
    promptTemplates: [
      '请根据知识库内容输出为 checklist',
      '请总结风险点、依赖项和下一步建议',
      '请改写成适合发送给团队的简洁说明'
    ],
    recommendedQuestions,
    conversations,
    documents
  }
}
