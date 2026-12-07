let weeklyChartInstance = null;

function loadVisitorStats(days = 7) {
    fetch(`/api/admin/stats/visitors?days=${days}`)
        .then(response => {
            if (!response.ok) throw new Error('방문자 통계 데이터 조회 실패');
            return response.json();
        })
        .then(data => {
            document.getElementById('kpi-today-visitors').textContent = data.todayVisitors.toLocaleString();

            const diffEl = document.getElementById('kpi-visitor-diff');
            if (data.diffRate >= 0) {
                diffEl.textContent = `▲ 전일 대비 +${data.diffRate}%`;
                diffEl.style.color = '#1a66ff';
            } else {
                diffEl.textContent = `▼ 전일 대비 ${data.diffRate}%`;
                diffEl.style.color = '#ef4444';
            }

            const weeklyCanvas = document.getElementById('weeklyChart');
            if (!weeklyCanvas) return;
            const weeklyCtx = weeklyCanvas.getContext('2d');
            if (weeklyChartInstance) {
                weeklyChartInstance.destroy();
            }

            weeklyChartInstance = new Chart(weeklyCtx, {
                type: 'line',
                data: {
                    labels: data.labels,
                    datasets: [
                        {
                            label: '일일 접속(로그인) 수',
                            data: data.counts,
                            borderColor: '#1a66ff',
                            backgroundColor: 'rgba(26, 102, 255, 0.1)',
                            tension: 0.35,
                            fill: true,
                            pointRadius: days === 30 ? 3 : 4
                        }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { position: 'top' }
                    },
                    scales: {
                        y: { beginAtZero: true }
                    }
                }
            });
        })
        .catch(error => console.error('방문자 통계 로드 오류:', error));
}

function loadSummaryStats() {
    fetch('/api/admin/stats/summary')
        .then(response => {
            if (!response.ok) throw new Error('요약 통계 데이터 조회 실패');
            return response.json();
        })
        .then(data => {
            // 1. 전체 가입 회원 & 오늘 신규
            document.getElementById('kpi-total-users').textContent = data.totalUsers.toLocaleString();
            document.getElementById('kpi-users-diff').textContent = `▲ 오늘 신규 +${data.todayNewUsers}명`;

            const userTabTotalEl = document.getElementById('user-tab-total-count');
            if (userTabTotalEl) {
                userTabTotalEl.textContent = data.totalUsers.toLocaleString();
            }

            // 2. 오늘 작성된 게시글 & 전일 대비
            document.getElementById('kpi-today-posts').textContent = data.todayPosts.toLocaleString();
            const postDiffEl = document.getElementById('kpi-posts-diff');
            if (data.postDiff >= 0) {
                postDiffEl.textContent = `▲ 전일 대비 +${data.postDiff}건`;
                postDiffEl.style.color = '#1a66ff';
            } else {
                postDiffEl.textContent = `▼ 전일 대비 ${data.postDiff}건`;
                postDiffEl.style.color = '#ef4444';
            }

            // 3. 오늘 작성된 댓글 & 전일 대비
            document.getElementById('kpi-today-comments').textContent = data.todayComments.toLocaleString();
            const commentDiffEl = document.getElementById('kpi-comments-diff');
            if (data.commentDiff >= 0) {
                commentDiffEl.textContent = `▲ 전일 대비 +${data.commentDiff}건`;
                commentDiffEl.style.color = '#1a66ff';
            } else {
                commentDiffEl.textContent = `▼ 전일 대비 ${data.commentDiff}건`;
                commentDiffEl.style.color = '#ef4444';
            }
        })
        .catch(error => console.error('요약 통계 로드 오류:', error));
}

document.addEventListener('DOMContentLoaded', () => {
    const daysSelect = document.getElementById('visitorDaysSelect');
    if (daysSelect) {
        daysSelect.addEventListener('change', (e) => {
            loadVisitorStats(Number(e.target.value));
        });
    }
    loadVisitorStats(7);
    loadSummaryStats();
});
