let realtimeChart = null;
let drRequested = false; // 서버에 저장된 감축 요청 상태

function initRealtimeChart() {
    const canvas = document.getElementById('realtimePowerChart');
    if (!canvas || typeof Chart === 'undefined') return;

    const ctx = canvas.getContext('2d');
    const gradient = ctx.createLinearGradient(0, 0, 0, 220);
    gradient.addColorStop(0, 'rgba(26, 115, 232, 0.28)');
    gradient.addColorStop(1, 'rgba(26, 115, 232, 0.01)');

    realtimeChart = new Chart(ctx, {
        type: 'line',
        data: {
            labels: [],
            datasets: [{
                label: '소비 전력 (W)',
                data: [],
                borderColor: '#1A73E8',
                backgroundColor: gradient,
                borderWidth: 2.5,
                tension: 0.35,
                fill: true,
                pointRadius: 3.5,
                pointHoverRadius: 6,
                pointBackgroundColor: '#FFFFFF',
                pointBorderColor: '#1A73E8',
                pointBorderWidth: 2
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            animation: {
                duration: 350
            },
            interaction: {
                mode: 'index',
                intersect: false
            },
            plugins: {
                legend: {
                    display: true,
                    position: 'top',
                    align: 'end',
                    labels: {
                        usePointStyle: true,
                        boxWidth: 8,
                        color: '#475569',
                        font: {
                            size: 12,
                            weight: '600'
                        }
                    }
                },
                tooltip: {
                    backgroundColor: '#0F172A',
                    titleColor: '#F8FAFC',
                    bodyColor: '#E2E8F0',
                    padding: 10,
                    cornerRadius: 8,
                    displayColors: false,
                    callbacks: {
                        label: function (context) {
                            const val = context.parsed.y;
                            return val != null ? `사용 전력: ${Number(val).toFixed(1)} W` : '';
                        }
                    }
                }
            },
            scales: {
                x: {
                    grid: {
                        display: false
                    },
                    ticks: {
                        color: '#64748B',
                        maxTicksLimit: 7,
                        font: {
                            size: 11
                        }
                    }
                },
                y: {
                    beginAtZero: true,
                    suggestedMax: 2500,
                    border: {
                        display: false,
                        dash: [4, 4]
                    },
                    grid: {
                        color: 'rgba(148, 163, 184, 0.18)'
                    },
                    ticks: {
                        color: '#64748B',
                        font: {
                            size: 11
                        },
                        callback: function (value) {
                            return value + ' W';
                        }
                    }
                }
            }
        }
    });
}

// 파이가 실제로 보낸 drActive 값 기준으로 토글 버튼 모양/차트 색 갱신
function updateDrBadge(isDrActive) {
    const badge = document.getElementById('drStatusBadge');
    const text = document.getElementById('drStatusText');
    if (!badge || !text) return;

    if (isDrActive) {
        badge.className = 'eco-pill on';
        //badge.className = 'dr-badge-on';
        text.textContent = '감축 모드 ON';
        if (realtimeChart) {
            const ctx = realtimeChart.ctx;
            const drGrad = ctx.createLinearGradient(0, 0, 0, 220);
            drGrad.addColorStop(0, 'rgba(21, 128, 61, 0.24)');
            drGrad.addColorStop(1, 'rgba(21, 128, 61, 0.01)');
            realtimeChart.data.datasets[0].borderColor = '#16A34A';
            realtimeChart.data.datasets[0].backgroundColor = drGrad;
            realtimeChart.data.datasets[0].pointBorderColor = '#16A34A';
            realtimeChart.update();
        }
    } else {
        badge.className = 'eco-pill';
        //badge.className = 'dr-badge-off';
        text.textContent = '감축 모드 OFF';
        if (realtimeChart) {
            const ctx = realtimeChart.ctx;
            const normalGrad = ctx.createLinearGradient(0, 0, 0, 220);
            normalGrad.addColorStop(0, 'rgba(26, 115, 232, 0.28)');
            normalGrad.addColorStop(1, 'rgba(26, 115, 232, 0.01)');
            realtimeChart.data.datasets[0].borderColor = '#1A73E8';
            realtimeChart.data.datasets[0].backgroundColor = normalGrad;
            realtimeChart.data.datasets[0].pointBorderColor = '#1A73E8';
            realtimeChart.update();
        }
    }
}

// ===== 감축 토글 버튼 =====
function loadReductionState() {
    fetch('/api/raspberry/reduction', { credentials: 'same-origin' })
        .then(res => {
            if (!res.ok) throw new Error('감축 상태 조회 실패');
            return res.json();
        })
        .then(data => {
            drRequested = Boolean(data.reduction);
            updateDrBadge(drRequested);
        })
        .catch(err => console.error('감축 상태 조회 오류:', err));
}

function toggleReduction() {
    const badge = document.getElementById('drStatusBadge');
    badge.disabled = true;

    fetch('/api/raspberry/reduction', {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ reduction: !drRequested })
    })
        .then(res => {
            if (!res.ok) throw new Error('감축 설정 실패');
            return res.json();
        })
        .then(data => {
            drRequested = Boolean(data.reduction);
            updateDrBadge(drRequested);
        })
        .catch(err => {
            console.error('감축 설정 오류:', err);
            alert('감축 설정에 실패했습니다.');
        })
        .finally(() => { badge.disabled = false; });
}

function loadRealtimePower() {
    if (!realtimeChart) return;

    const memberIdAttr = document.getElementById('summaryId')?.textContent?.trim();
    const userId = (memberIdAttr && memberIdAttr !== '-') ? memberIdAttr : 'default';

    fetch(`/api/raspberry/realtime?userId=${encodeURIComponent(userId)}`, {
        credentials: 'same-origin'
    })
        .then(res => {
            if (!res.ok) throw new Error('실시간 전력 조회 실패');
            return res.json();
        })
        .then(list => {
            const rows = Array.isArray(list) ? list : [];
            if (rows.length === 0) return;

            const latest = rows[rows.length - 1];
            const watt = Number(latest.currentWatt ?? 0);
            const amp = Number(latest.currentAmp ?? 0);
            const energy = Number(latest.cumulativeEnergy ?? 0);

            if (document.getElementById('currentPowerVal')) {
                document.getElementById('currentPowerVal').textContent = `${watt.toFixed(1)} W`;
            }
            if (document.getElementById('currentAmpVal')) {
                document.getElementById('currentAmpVal').textContent = `${amp.toFixed(2)} A`;
            }
            if (document.getElementById('totalEnergyVal')) {
                document.getElementById('totalEnergyVal').textContent = `${energy.toFixed(2)} Wh`;
            }
            if (document.getElementById('deviceNameVal')) {
                document.getElementById('deviceNameVal').textContent = latest.deviceId || '-';
            }
            if (document.getElementById('lastReceivedVal')) {
                document.getElementById('lastReceivedVal').textContent = latest.timestamp || '-';
            }

            const lastUpdateEl = document.getElementById('lastUpdateText');
            if (lastUpdateEl) {
                lastUpdateEl.textContent = `최근 수신: ${latest.timestamp || '-'}`;
            }

            realtimeChart.data.labels = rows.map(item => item.timestamp || '');
            realtimeChart.data.datasets[0].data = rows.map(item => Number(item.currentWatt ?? 0));
            realtimeChart.update();
        })
        .catch(err => console.error('실시간 전력 오류:', err));
}