(function() {
  var style = getComputedStyle(document.documentElement);
  var accent = style.getPropertyValue('--accent').trim();
  var accent2 = style.getPropertyValue('--accent2').trim();
  var ink = style.getPropertyValue('--ink').trim();
  var muted = style.getPropertyValue('--muted').trim();
  var rule = style.getPropertyValue('--rule').trim();
  var bg2 = style.getPropertyValue('--bg2').trim();
  var green = style.getPropertyValue('--green').trim();
  var amber = style.getPropertyValue('--amber').trim();
  var red = style.getPropertyValue('--red').trim();

  // Chart 1: Domain table count
  var chart1 = echarts.init(document.getElementById('chart-domain'), null, { renderer: 'svg' });
  chart1.setOption({
    animation: false,
    tooltip: { trigger: 'axis', appendToBody: true, axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      data: ['身份与班级', '词汇与内容', '篇章背诵', '学习与复习', '训练与题库', '个人中心与报告', '审计与运维'],
      axisLabel: { color: muted, fontSize: 11, rotate: 15 },
      axisLine: { lineStyle: { color: rule } }
    },
    yAxis: {
      type: 'value',
      name: '表数量',
      nameTextStyle: { color: muted },
      axisLabel: { color: muted },
      splitLine: { lineStyle: { color: rule } }
    },
    series: [{
      type: 'bar',
      barWidth: '50%',
      data: [
        { value: 4, itemStyle: { color: accent } },
        { value: 4, itemStyle: { color: accent2 } },
        { value: 5, itemStyle: { color: green } },
        { value: 4, itemStyle: { color: amber } },
        { value: 7, itemStyle: { color: accent } },
        { value: 4, itemStyle: { color: accent2 } },
        { value: 3, itemStyle: { color: red } }
      ],
      label: { show: true, position: 'top', color: ink, fontWeight: 600 }
    }]
  });
  window.addEventListener('resize', function() { chart1.resize(); });

  // Chart 2: Seed data distribution
  var chart2 = echarts.init(document.getElementById('chart-seed'), null, { renderer: 'svg' });
  chart2.setOption({
    animation: false,
    tooltip: { trigger: 'item', appendToBody: true },
    legend: { bottom: 5, textStyle: { color: muted, fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '45%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: bg2, borderWidth: 2 },
      label: { show: true, color: ink, fontSize: 11, formatter: '{b}\n{c} ({d}%)' },
      data: [
        { value: 238, name: '词条 (words)', itemStyle: { color: accent } },
        { value: 865, name: '义项 (meanings)', itemStyle: { color: accent2 } },
        { value: 1676, name: '题目 (questions)', itemStyle: { color: green } },
        { value: 13, name: '知识点', itemStyle: { color: amber } },
        { value: 6, name: '题库', itemStyle: { color: '#6366f1' } },
        { value: 5, name: '学习单元', itemStyle: { color: '#ec4899' } },
        { value: 3, name: '测试用户', itemStyle: { color: red } }
      ]
    }]
  });
  window.addEventListener('resize', function() { chart2.resize(); });

  // Initialize Mermaid
  if (typeof mermaid !== 'undefined') {
    mermaid.initialize({ startOnLoad: true, theme: 'neutral', securityLevel: 'loose' });
  }
})();
