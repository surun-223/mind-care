<template>
  <div class="home">
    <header class="nav">
      <div class="brand" @click="$router.push('/')">
        <span class="logo">🌿</span><span>心灵驿站</span>
      </div>
      <div class="nav-right">
        <el-button text @click="$router.push('/login')">登录</el-button>
        <el-button type="primary" round @click="$router.push('/register')">免费注册</el-button>
      </div>
    </header>

    <section class="hero">
      <div class="hero-inner">
        <div class="hero-copy">
          <div class="badge">面向高校的心理健康服务平台</div>
          <h1>让每一份心事<br /><span>都被温柔以待</span></h1>
          <p class="lead">集心理测评、在线预约、匿名倾诉与数据统计于一体，连接学生、心理咨询师与管理者，构建有温度的心理支持体系。</p>
          <div class="cta">
            <el-button type="primary" size="large" round @click="$router.push('/login')">立即进入</el-button>
            <el-button size="large" round @click="$router.push('/register')">注册账号</el-button>
          </div>
          <div class="hero-meta">
            <span>✓ 保护隐私的匿名倾诉</span><span>✓ 标准化心理量表</span><span>✓ 危机预警干预</span>
          </div>
        </div>
        <div class="hero-art">
          <div class="orb orb-1"></div><div class="orb orb-2"></div>
          <div class="phone">
            <div class="phone-bar">心灵驿站</div>
            <div class="phone-body">
              <div class="m-card teal"><b>今日心情</b><span>平静 · 良好</span></div>
              <div class="m-card blue"><b>下次咨询</b><span>周四 14:00 · 李老师</span></div>
              <div class="m-card amber"><b>匿名倾诉</b><span>已收到老师的回复</span></div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="roles">
      <h2>三种角色，一套完整服务</h2>
      <p class="section-sub">不同身份进入各自工作台，各司其职又彼此协同</p>
      <el-row :gutter="20">
        <el-col :span="8" v-for="r in roles" :key="r.title">
          <el-card shadow="hover" class="role-card">
            <div class="role-icon" :style="{ background: r.soft, color: r.color }">{{ r.icon }}</div>
            <h3>{{ r.title }}</h3>
            <p>{{ r.desc }}</p>
            <ul><li v-for="f in r.features" :key="f">{{ f }}</li></ul>
          </el-card>
        </el-col>
      </el-row>
    </section>

    <section class="features">
      <h2>核心功能</h2>
      <p class="section-sub">从自我觉察到专业支持，一站式覆盖</p>
      <el-row :gutter="20">
        <el-col :span="6" v-for="f in features" :key="f.title">
          <div class="feature">
            <div class="feature-icon">{{ f.icon }}</div>
            <h4>{{ f.title }}</h4>
            <p>{{ f.desc }}</p>
          </div>
        </el-col>
      </el-row>
    </section>

    <section class="bottom-cta">
      <h2>从今天开始，好好照顾自己</h2>
      <p>已有账号？直接登录进入你的工作台。</p>
      <el-button type="primary" size="large" round @click="$router.push('/login')">立即登录</el-button>
    </section>

    <footer class="footer">© 2027 心灵驿站 · 心理健康管理系统　|　本平台结果仅供筛查参考，不构成医学诊断</footer>
  </div>
</template>

<script setup>
const roles = [
  { title: '学生', icon: '🎓', color: '#0f766e', soft: '#e8f5f0', desc: '关注自我心理状态，便捷获取专业支持', features: ['标准化心理量表测评', '咨询师与时段在线预约', '匿名倾诉与老师回复', '测评报告一键下载'] },
  { title: '心理咨询师', icon: '🩺', color: '#2563eb', soft: '#e8f0fe', desc: '高效管理咨询业务，及时响应学生需求', features: ['审核预约与排班管理', '回复匿名倾诉', '查看需关注的测评报告', '数据统计与可视化'] },
  { title: '管理员', icon: '⚙️', color: '#7c3aed', soft: '#f1eafe', desc: '统筹平台运营与用户、内容管理', features: ['用户与角色权限管理', '咨询师认证审核', '心理资讯发布维护', '全局数据统计分析'] }
]
const features = [
  { icon: '📊', title: '心理测评', desc: '内置 SCL-90、SAS、SDS 等量表，自动计分生成报告' },
  { icon: '📅', title: '预约咨询', desc: '查看空闲时段在线预约，状态全程可追踪' },
  { icon: '🤫', title: '匿名倾诉', desc: '身份隔离保护隐私，危机内容自动预警' },
  { icon: '📚', title: '资讯中心', desc: '心理科普文章分类检索，随时获取知识' }
]
</script>

<style scoped>
.home { min-height: 100%; background: #f8fafc; color: #1f2937; }
.nav { height: 68px; display: flex; align-items: center; justify-content: space-between; padding: 0 6%; background: rgba(255,255,255,.92); backdrop-filter: blur(8px); position: sticky; top: 0; z-index: 10; box-shadow: 0 1px 6px rgba(0,0,0,.04); }
.brand { display: flex; align-items: center; gap: 8px; font-size: 20px; font-weight: 700; color: #0f766e; cursor: pointer; }
.logo { font-size: 24px; }
.nav-right { display: flex; gap: 6px; }
.hero { background: linear-gradient(135deg, #e8f5f0 0%, #f0f7ff 55%, #f8fafc 100%); padding: 72px 6% 84px; }
.hero-inner { max-width: 1200px; margin: 0 auto; display: flex; align-items: center; justify-content: space-between; gap: 40px; }
.hero-copy { flex: 1; max-width: 620px; }
.badge { display: inline-block; padding: 6px 14px; border-radius: 20px; background: rgba(15,118,110,.1); color: #0f766e; font-size: 13px; font-weight: 600; margin-bottom: 20px; }
.hero h1 { font-size: 48px; line-height: 1.25; margin: 0 0 20px; font-weight: 800; }
.hero h1 span { color: #0f766e; }
.lead { font-size: 16px; line-height: 1.9; color: #4b5563; margin-bottom: 28px; }
.cta { display: flex; gap: 12px; }
.hero-meta { margin-top: 24px; display: flex; flex-wrap: wrap; gap: 16px; color: #6b7280; font-size: 13px; }
.hero-art { position: relative; width: 340px; height: 340px; flex-shrink: 0; display: flex; align-items: center; justify-content: center; }
.orb { position: absolute; border-radius: 50%; filter: blur(2px); }
.orb-1 { width: 300px; height: 300px; background: rgba(15,118,110,.1); top: 10px; left: 10px; }
.orb-2 { width: 220px; height: 220px; background: rgba(37,99,235,.09); bottom: 10px; right: 0; }
.phone { position: relative; width: 230px; height: 330px; background: #fff; border: 8px solid #1f2937; border-radius: 32px; box-shadow: 0 20px 50px rgba(0,0,0,.18); overflow: hidden; }
.phone-bar { height: 44px; background: #0f766e; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; }
.phone-body { padding: 14px; display: flex; flex-direction: column; gap: 12px; background: #f8fafc; height: calc(100% - 44px); }
.m-card { padding: 14px; border-radius: 12px; display: flex; flex-direction: column; gap: 4px; font-size: 12px; }
.m-card b { font-size: 14px; }
.m-card.teal { background: #e8f5f0; color: #0f766e; }
.m-card.blue { background: #e8f0fe; color: #2563eb; }
.m-card.amber { background: #fef3c7; color: #b45309; }
.roles, .features { max-width: 1200px; margin: 0 auto; padding: 72px 24px; }
h2 { text-align: center; font-size: 30px; margin: 0 0 10px; }
.section-sub { text-align: center; color: #6b7280; margin: 0 0 36px; }
.role-card { text-align: left; border: none; border-radius: 16px; padding: 8px; height: 100%; }
.role-icon { width: 54px; height: 54px; border-radius: 14px; display: flex; align-items: center; justify-content: center; font-size: 26px; margin-bottom: 16px; }
.role-card h3 { margin: 0 0 8px; font-size: 20px; }
.role-card p { color: #6b7280; font-size: 13px; line-height: 1.7; margin: 0 0 12px; }
.role-card ul { margin: 0; padding-left: 18px; color: #4b5563; font-size: 13px; line-height: 2; }
.features { padding-top: 20px; }
.feature { background: #fff; border-radius: 16px; padding: 28px 20px; text-align: center; height: 100%; box-shadow: 0 4px 20px rgba(0,0,0,.04); }
.feature-icon { font-size: 34px; margin-bottom: 12px; }
.feature h4 { margin: 0 0 8px; font-size: 17px; }
.feature p { color: #6b7280; font-size: 13px; line-height: 1.7; margin: 0; }
.bottom-cta { text-align: center; background: linear-gradient(135deg, #0f766e, #115e59); color: #fff; padding: 64px 24px; }
.bottom-cta h2 { color: #fff; }
.bottom-cta p { opacity: .85; margin: 10px 0 24px; }
.footer { text-align: center; padding: 24px; color: #9ca3af; font-size: 12px; background: #fff; }
@media (max-width: 900px) {
  .hero-inner { flex-direction: column; }
  .hero h1 { font-size: 34px; }
  .hero-art { display: none; }
}
</style>
