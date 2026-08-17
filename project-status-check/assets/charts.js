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

  var chart1 = echarts.init(document.getElementById('chart-radar'), null, { renderer: 'svg' });
  chart1.setOption({
    animation: false,
    tooltip: {
      trigger: 'item',
      appendToBody: true
    },
    legend: {
      data: ['未完成清单 (8/14)', '实际核查 (8/16)'],
      bottom: 10,
      textStyle: { color: muted, fontSize: 12 }
    },
    radar: {
      indicator: [
        { name: '后端模块', max: 100 },
        { name: '后端基础设施', max: 100 },
        { name: '前端页面UI', max: 100 },
        { name: '前端API接入', max: 100 },
        { name: 'Android端', max: 100 },
        { name: '算法层', max: 100 },
        { name: '交付物', max: 100 },
        { name: '种子数据', max: 100 }
      ],
      center: ['50%', '52%'],
      radius: '65%',
      axisName: {
        color: ink,
        fontSize: 12,
        fontWeight: 600
      },
      splitLine: { lineStyle: { color: rule } },
      splitArea: { areaStyle: { color: [bg2, 'transparent'] } },
      axisLine: { lineStyle: { color: rule } }
    },
    series: [{
      type: 'radar',
      data: [
        {
          value: [40, 10, 35, 20, 0, 15, 15, 0],
          name: '未完成清单 (8/14)',
          itemStyle: { color: red },
          lineStyle: { color: red, width: 2 },
          areaStyle: { color: red, opacity: 0.08 }
        },
        {
          value: [50, 35, 90, 20, 0, 25, 30, 80],
          name: '实际核查 (8/16)',
          itemStyle: { color: accent },
          lineStyle: { color: accent, width: 2 },
          areaStyle: { color: accent, opacity: 0.12 }
        }
      ]
    }]
  });
  window.addEventListener('resize', function() { chart1.resize(); });
})();
