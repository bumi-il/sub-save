<script lang="ts">
import { defineComponent } from 'vue';
import { api, messageOf } from '@/api';
import { money, percent, type DocumentItem } from '@/format';

type Stats = { averageAiCostUsd:number; extractionSuccessRate:number; manualReviewRate:number; valueToProcessingCostRatio:number|null };
type Deal = { _id:string; providerName:string; planName:string; recurringPriceAgorot:number; currency:string; active:boolean; verificationStatus:string; validUntil?:string; category:string; billingFrequency:string; newCustomersOnly:boolean; dataAllowanceGb?:number };
type AiRun = { _id:string; purpose:string; model:string; status:string; estimatedCostUsd?:number; latencyMs?:number; confidence?:number; createdAt:string };
const blank = () => ({ category:'mobile', providerName:'', planName:'', currency:'ILS', recurringPrice:39.9, billingFrequency:'monthly', newCustomersOnly:false, dataAllowanceGb:100, verificationStatus:'unverified', active:false });

export default defineComponent({
  name: 'Admin',
  data: () => ({ stats:null as Stats|null, deals:[] as Deal[], aiRuns:[] as AiRun[], failed:[] as DocumentItem[], documents:[] as DocumentItem[], loading:true, error:'', dialog:false, editing:null as Deal|null, form:blank(), saving:false }),
  async mounted() { await this.load(); },
  methods: {
    money, percent,
    async load() {
      this.loading=true;
      try {
        const [s,d,r,f,u]=await Promise.all([api.get('/admin/statistics'),api.get('/admin/deals?limit=100'),api.get('/admin/ai-runs?limit=20'),api.get('/admin/failed-extractions?limit=20'),api.get('/admin/documents?limit=20')]);
        this.stats=s.data.data; this.deals=d.data.data; this.aiRuns=r.data.data; this.failed=f.data.data; this.documents=u.data.data;
      } catch(e) { this.error=messageOf(e); } finally { this.loading=false; }
    },
    open(deal?:Deal) { this.editing=deal??null; this.form=deal?{category:deal.category,providerName:deal.providerName,planName:deal.planName,currency:deal.currency,recurringPrice:deal.recurringPriceAgorot/100,billingFrequency:deal.billingFrequency,newCustomersOnly:deal.newCustomersOnly,dataAllowanceGb:deal.dataAllowanceGb??100,verificationStatus:deal.verificationStatus,active:deal.active}:blank(); this.dialog=true; },
    payload() { return {...this.form,recurringPriceAgorot:Math.round(Number(this.form.recurringPrice)*100),activationFeeAgorot:0,installationFeeAgorot:0,equipmentFeeMonthlyAgorot:0,eligibilityRules:[],includedFeatures:[],exclusions:[]}; },
    async save() { this.saving=true; try { if(this.editing) await api.patch(`/admin/deals/${this.editing._id}`,this.payload()); else await api.post('/admin/deals',this.payload()); this.dialog=false; await this.load(); } catch(e) { this.error=messageOf(e); } finally { this.saving=false; } },
    async verify(deal:Deal) { await api.post(`/admin/deals/${deal._id}/verify`); await this.load(); },
    async archive(deal:Deal) { if(confirm('Archive this deal?')) { await api.delete(`/admin/deals/${deal._id}`); await this.load(); } }
  }
});
</script>

<template>
  <div class="page"><v-container>
    <div class="d-flex align-end justify-space-between ga-4 flex-wrap mb-10"><div><div class="eyebrow">Admin · Operations</div><h1 class="section-title mt-3">{{ $t('admin.title') }}</h1><p class="muted mt-3">{{ $t('admin.subtitle') }}</p></div><v-btn color="primary" prepend-icon="mdi-plus" @click="open()">{{ $t('admin.newDeal') }}</v-btn></div>
    <v-alert v-if="error" type="error" variant="tonal" class="mb-5">{{ error }}</v-alert>
    <v-row v-if="stats" class="mb-10">
      <v-col cols="6" md="3"><div class="metric"><div class="muted">{{ $t('admin.avgCost') }}</div><div class="metric-value">${{ stats.averageAiCostUsd.toFixed(4) }}</div></div></v-col>
      <v-col cols="6" md="3"><div class="metric"><div class="muted">{{ $t('admin.success') }}</div><div class="metric-value">{{ percent(stats.extractionSuccessRate) }}</div></div></v-col>
      <v-col cols="6" md="3"><div class="metric"><div class="muted">{{ $t('admin.review') }}</div><div class="metric-value">{{ percent(stats.manualReviewRate) }}</div></div></v-col>
      <v-col cols="6" md="3"><div class="metric"><div class="muted">{{ $t('admin.value') }}</div><div class="metric-value">{{ stats.valueToProcessingCostRatio?.toFixed(1)??'—' }}×</div><small class="muted">{{ $t('admin.metricNote') }}</small></div></v-col>
    </v-row>
    <v-card class="mb-8"><div class="d-flex justify-space-between align-center pa-5"><h2 class="text-h5">{{ $t('admin.deals') }}</h2><v-chip variant="tonal">{{ deals.length }}</v-chip></div><v-divider/><v-skeleton-loader v-if="loading" type="table"/><v-table v-else><thead><tr><th>{{ $t('admin.provider') }}</th><th>{{ $t('admin.plan') }}</th><th>{{ $t('admin.price') }}</th><th>{{ $t('admin.status') }}</th><th>{{ $t('admin.actions') }}</th></tr></thead><tbody><tr v-for="deal in deals" :key="deal._id"><td>{{ deal.providerName }}</td><td><strong>{{ deal.planName }}</strong><div v-if="deal.validUntil" class="muted text-caption">Until {{ new Date(deal.validUntil).toLocaleDateString() }}</div></td><td>{{ money(deal.recurringPriceAgorot,deal.currency) }}</td><td><v-chip :color="deal.verificationStatus==='verified'?'success':'warning'" size="small" variant="tonal">{{ deal.verificationStatus }}</v-chip></td><td><v-btn icon="mdi-pencil-outline" variant="text" :aria-label="$t('common.edit')" @click="open(deal)"/><v-btn v-if="deal.verificationStatus!=='verified'" icon="mdi-check-decagram-outline" color="success" variant="text" :aria-label="$t('admin.verify')" @click="verify(deal)"/><v-btn icon="mdi-archive-outline" color="error" variant="text" :aria-label="$t('admin.archive')" @click="archive(deal)"/></td></tr></tbody></v-table></v-card>
    <v-row><v-col cols="12" md="7"><v-card><div class="pa-5"><h2 class="text-h5">AI processing</h2></div><v-list lines="two"><v-list-item v-for="run in aiRuns" :key="run._id" :title="`${run.purpose} · ${run.model}`" :subtitle="`${run.status} · ${run.latencyMs??0} ms · $${(run.estimatedCostUsd??0).toFixed(5)}`"><template #append><v-chip :color="run.status==='completed'?'success':'error'" variant="tonal" size="small">{{ run.confidence===undefined?'—':percent(run.confidence) }}</v-chip></template></v-list-item><v-list-item v-if="!aiRuns.length" title="No AI runs yet"/></v-list></v-card></v-col><v-col cols="12" md="5"><v-card><div class="pa-5"><h2 class="text-h5">Uploads & failures</h2><p class="muted">{{ documents.length }} recent · {{ failed.length }} failed</p></div><v-list><v-list-item v-for="doc in failed" :key="doc._id" :title="doc.originalFilename" :subtitle="doc.processingError?.message"><template #prepend><v-icon color="error">mdi-alert-circle-outline</v-icon></template></v-list-item><v-list-item v-if="!failed.length" title="No failed extractions" prepend-icon="mdi-check-circle-outline"/></v-list></v-card></v-col></v-row>
    <v-dialog v-model="dialog" max-width="680"><v-card class="pa-6"><h2 class="text-h5 mb-5">{{ editing?$t('common.edit'):$t('admin.newDeal') }}</h2><v-row><v-col cols="12" md="6"><v-text-field v-model="form.providerName" :label="$t('admin.provider')"/></v-col><v-col cols="12" md="6"><v-text-field v-model="form.planName" :label="$t('admin.plan')"/></v-col><v-col cols="12" md="6"><v-text-field v-model.number="form.recurringPrice" type="number" step=".01" prefix="₪" :label="$t('admin.price')"/></v-col><v-col cols="12" md="6"><v-text-field v-model.number="form.dataAllowanceGb" type="number" label="Data allowance (GB)"/></v-col><v-col cols="12" md="6"><v-select v-model="form.billingFrequency" :items="['monthly','annual']" label="Billing frequency"/></v-col><v-col cols="12" md="6"><v-switch v-model="form.newCustomersOnly" color="primary" label="New customers only"/></v-col><v-col cols="12" md="6"><v-switch v-model="form.active" color="primary" label="Active"/></v-col></v-row><div class="d-flex justify-end ga-3 mt-3"><v-btn variant="text" @click="dialog=false">{{ $t('common.cancel') }}</v-btn><v-btn color="primary" :loading="saving" @click="save">{{ $t('common.save') }}</v-btn></div></v-card></v-dialog>
  </v-container></div>
</template>
