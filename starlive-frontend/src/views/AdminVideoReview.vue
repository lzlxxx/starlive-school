<template>
  <div class="review-page">
    <div class="review-header">
      <div>
        <h1>Video Review</h1>
        <p>Only approved videos should enter public traffic.</p>
      </div>
      <div class="reviewer-box">
        <span>Reviewer ID</span>
        <el-input v-model="reviewerIdInput" placeholder="Enter reviewer ID" style="width: 180px" />
        <el-button type="primary" @click="reloadList">Load</el-button>
      </div>
    </div>

    <el-card shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="currentStatus" @change="handleStatusChange">
          <el-radio-button label="pending">Pending</el-radio-button>
          <el-radio-button label="approved">Approved</el-radio-button>
          <el-radio-button label="rejected">Rejected</el-radio-button>
        </el-radio-group>
      </div>

      <el-table :data="videos" border v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="Video ID" width="90" />
        <el-table-column prop="title" label="Title" min-width="180" />
        <el-table-column prop="uploaderId" label="Uploader" width="100" />
        <el-table-column label="Cover" width="120">
          <template #default="{ row }">
            <el-image
              v-if="row.thumbnailPath"
              :src="row.thumbnailPath"
              fit="cover"
              style="width: 80px; height: 48px; border-radius: 8px"
            />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="Status" width="110" />
        <el-table-column prop="submitTime" label="Submit Time" width="180" />
        <el-table-column prop="reviewTime" label="Review Time" width="180" />
        <el-table-column prop="reviewReason" label="Review Note" min-width="180" show-overflow-tooltip />
        <el-table-column label="Actions" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">View</el-button>
            <el-button
              v-if="row.status === 'pending'"
              link
              type="success"
              @click="approve(row.id)"
            >
              Approve
            </el-button>
            <el-button
              v-if="row.status === 'pending'"
              link
              type="danger"
              @click="openReject(row)"
            >
              Reject
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :current-page="pageNum"
          :page-size="pageSize"
          :total="total"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <el-dialog v-model="detailVisible" title="Review Detail" width="860px">
      <template v-if="detailData">
        <div class="detail-grid">
          <div class="detail-preview">
            <el-image
              v-if="detailData.video?.thumbnailPath"
              :src="detailData.video.thumbnailPath"
              fit="cover"
              style="width: 100%; height: 220px; border-radius: 12px"
            />
            <video
              v-if="detailData.video?.filePath"
              :src="detailData.video.filePath"
              controls
              style="width: 100%; margin-top: 16px; border-radius: 12px"
            />
          </div>
          <div class="detail-meta">
            <el-descriptions :column="1" border>
              <el-descriptions-item label="Video ID">{{ detailData.video?.id }}</el-descriptions-item>
              <el-descriptions-item label="Title">{{ detailData.video?.title || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Uploader">{{ detailData.video?.uploaderId || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Category">{{ detailData.video?.category || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Tags">{{ detailData.video?.tags || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Status">{{ detailData.video?.status || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Submit Time">{{ detailData.video?.submitTime || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Review Time">{{ detailData.video?.reviewTime || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Review Note">{{ detailData.video?.reviewReason || '-' }}</el-descriptions-item>
              <el-descriptions-item label="Description">{{ detailData.video?.description || '-' }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </div>

        <el-divider>Review Logs</el-divider>
        <el-timeline>
          <el-timeline-item
            v-for="log in detailData.logs || []"
            :key="log.id"
            :timestamp="log.createdTime"
          >
            {{ log.action }} | reviewer: {{ log.reviewerId ?? '-' }} | note: {{ log.reason || '-' }}
          </el-timeline-item>
        </el-timeline>
      </template>
    </el-dialog>

    <el-dialog v-model="rejectVisible" title="Reject Video" width="520px">
      <el-form label-position="top">
        <el-form-item label="Video Title">
          <el-input :model-value="rejectTarget?.title || ''" disabled />
        </el-form-item>
        <el-form-item label="Reject Reason">
          <el-input
            v-model="rejectReason"
            type="textarea"
            :rows="4"
            maxlength="255"
            show-word-limit
            placeholder="Enter reject reason"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">Cancel</el-button>
        <el-button type="danger" @click="reject">Confirm</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  approveReviewVideo,
  getReviewVideoDetail,
  getReviewVideoList,
  rejectReviewVideo
} from '../api/video'

const loading = ref(false)
const detailVisible = ref(false)
const rejectVisible = ref(false)
const currentStatus = ref('pending')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const videos = ref([])
const detailData = ref(null)
const rejectTarget = ref(null)
const rejectReason = ref('')
const reviewerIdInput = ref(resolveReviewerId())

function resolveReviewerId() {
  const directKeys = ['reviewerId', 'userId']
  for (const key of directKeys) {
    const value = localStorage.getItem(key) || sessionStorage.getItem(key)
    if (value && !Number.isNaN(Number(value))) {
      return String(value)
    }
  }

  const objectKeys = ['userInfo', 'user', 'loginUser', 'profile']
  for (const key of objectKeys) {
    const raw = localStorage.getItem(key) || sessionStorage.getItem(key)
    if (!raw) continue
    try {
      const parsed = JSON.parse(raw)
      const candidate = parsed?.userId ?? parsed?.id ?? parsed?.data?.userId ?? parsed?.data?.id
      if (candidate && !Number.isNaN(Number(candidate))) {
        return String(candidate)
      }
    } catch (error) {
      // ignore invalid json
    }
  }

  return ''
}

function getReviewerId() {
  const value = Number(reviewerIdInput.value)
  if (!value) {
    ElMessage.warning('Please enter reviewer ID first')
    return null
  }
  return value
}

async function loadList() {
  const reviewerId = getReviewerId()
  if (!reviewerId) return

  loading.value = true
  try {
    const res = await getReviewVideoList(reviewerId, currentStatus.value, pageNum.value, pageSize.value)
    const data = res?.result ?? {}
    videos.value = data.list || []
    total.value = data.total || 0
  } catch (error) {
    ElMessage.error(error?.message || 'Failed to load review list')
  } finally {
    loading.value = false
  }
}

function reloadList() {
  pageNum.value = 1
  loadList()
}

function handleStatusChange() {
  pageNum.value = 1
  loadList()
}

function handlePageChange(page) {
  pageNum.value = page
  loadList()
}

async function openDetail(videoId) {
  const reviewerId = getReviewerId()
  if (!reviewerId) return

  try {
    const res = await getReviewVideoDetail(videoId, reviewerId)
    detailData.value = res?.result ?? null
    detailVisible.value = true
  } catch (error) {
    ElMessage.error(error?.message || 'Failed to load review detail')
  }
}

async function approve(videoId) {
  const reviewerId = getReviewerId()
  if (!reviewerId) return

  try {
    await ElMessageBox.confirm('Approve this video?', 'Approve', { type: 'warning' })
    await approveReviewVideo(videoId, reviewerId)
    ElMessage.success('Approved successfully')
    loadList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || 'Approve failed')
    }
  }
}

function openReject(row) {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function reject() {
  const reviewerId = getReviewerId()
  if (!reviewerId) return
  if (!rejectReason.value.trim()) {
    ElMessage.warning('Please enter reject reason')
    return
  }

  try {
    await rejectReviewVideo(rejectTarget.value.id, reviewerId, rejectReason.value.trim())
    ElMessage.success('Rejected successfully')
    rejectVisible.value = false
    loadList()
  } catch (error) {
    ElMessage.error(error?.message || 'Reject failed')
  }
}

onMounted(loadList)
</script>

<style scoped>
.review-page {
  padding: 24px;
  background: linear-gradient(180deg, #f6f8fb 0%, #eef2f8 100%);
  min-height: 100vh;
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.review-header h1 {
  margin: 0;
  font-size: 28px;
  color: #1f2937;
}

.review-header p {
  margin: 8px 0 0;
  color: #6b7280;
}

.reviewer-box {
  display: flex;
  align-items: center;
  gap: 12px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 20px;
}

.detail-preview,
.detail-meta {
  min-width: 0;
}

@media (max-width: 960px) {
  .review-header {
    flex-direction: column;
    align-items: stretch;
  }

  .reviewer-box {
    justify-content: flex-start;
    flex-wrap: wrap;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
