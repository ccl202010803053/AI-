<template>
  <div v-loading="loading" class="dashboard-page">
    <div class="metric-grid">
      <StatCard label="总会话数" :value="data.stats.totalConversations" sub="团队沉淀的对话资产" />
      <StatCard label="今日提问数" :value="data.stats.todayQuestions" sub="今日问答活跃度" />
      <StatCard label="知识库文档数" :value="data.stats.documentCount" sub="已上传并可检索的文档" />
      <StatCard label="平均响应时间" :value="data.stats.responseTime" sub="本地模型流式回复体验" />
      <StatCard label="检索命中率" :value="data.stats.hitRate" sub="基于关键词召回的命中统计" />
      <StatCard label="用户满意度" :value="data.stats.satisfaction" sub="来自点赞点踩反馈数据" />
    </div>

    <div class="responsive-two row">
      <TrendChart :data="data.trend" />
      <DonutChart :data="data.categoryStats" />
    </div>

    <div class="responsive-three row">
      <RankingList title="热门知识文档 TOP 5" subtitle="按命中次数排序" :data="data.hotDocuments" />
      <RankingList title="高频问题 TOP 5" subtitle="近期最常见提问" :data="data.hotQuestions" />

      <div class="panel-card announce-card">
        <div class="section-title">
          <div>
            <h3>系统公告</h3>
            <p class="text-secondary">最近版本更新与体验优化</p>
          </div>
        </div>

        <div class="announce-list">
          <div v-for="item in data.announcements" :key="item.id" class="announce-item">
            <strong>{{ item.title }}</strong>
            <p>{{ item.content }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from "vue";
import { getDashboardDataApi } from "@/api/dashboard";
import StatCard from "@/components/common/StatCard.vue";
import TrendChart from "@/components/dashboard/TrendChart.vue";
import DonutChart from "@/components/dashboard/DonutChart.vue";
import RankingList from "@/components/dashboard/RankingList.vue";

const loading = ref(false);
const data = reactive({
  stats: {},
  trend: [],
  categoryStats: [],
  hotDocuments: [],
  hotQuestions: [],
  announcements: [],
});

async function fetchData() {
  loading.value = true;
  try {
    Object.assign(data, await getDashboardDataApi());
  } finally {
    loading.value = false;
  }
}

onMounted(fetchData);
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.row {
  margin-top: 18px;
}

.announce-card {
  padding: 22px;
}

.announce-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.announce-item {
  padding: 14px;
  border-radius: 18px;
  background: var(--bg-input);
}

.announce-item p {
  margin: 8px 0 0;
  color: var(--text-secondary);
  line-height: 1.7;
}
</style>
