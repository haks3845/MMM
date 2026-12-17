document.addEventListener('DOMContentLoaded', () => {
    // 1. FAQ 아코디언 동작
    document.querySelectorAll('.faq-question').forEach(btn => {
        btn.addEventListener('click', () => {
            const currentItem = btn.parentElement;
            const isOpen = currentItem.classList.contains('is-open');
            document.querySelectorAll('.faq-item').forEach(item => item.classList.remove('is-open'));
            if (!isOpen) currentItem.classList.add('is-open');
        });
    });

    const liveChatSection = document.getElementById('liveChatSection');
    if (!liveChatSection) return;

    const isLoggedIn = liveChatSection.dataset.loggedIn === 'true';
    const isAdmin = liveChatSection.dataset.isAdmin === 'Y';
    let selectedCategory = 'DR·절전 참여';
    let ws = null;
    let typingTimer = null;

    // ★ 관리자로 접속한 경우 페이지 로드 즉시 WebSocket 연결 (버튼 클릭 불필요)
    if (isLoggedIn && isAdmin) {
        connectWebSocket();
    }

    // 일반 회원: [실시간 상담사 연결] 버튼 클릭 시 상담창 오픈
    const openBtn = document.getElementById('btnOpenLiveChat');
    openBtn?.addEventListener('click', () => {
        if (!isLoggedIn) {
            alert('로그인 후 실시간 상담을 이용하실 수 있습니다.');
            location.href = '/member/login';
            return;
        }

        document.getElementById('supportContactBanner').style.display = 'none';
        liveChatSection.style.display = 'block';
        document.getElementById('clientSetupView').style.display = 'block';

        connectWebSocket();
    });

    // 3. 고객 카테고리 칩 선택
    document.querySelectorAll('.cat-chip').forEach(chip => {
        chip.addEventListener('click', () => {
            document.querySelectorAll('.cat-chip').forEach(c => c.classList.remove('active'));
            chip.classList.add('active');
            selectedCategory = chip.dataset.cat;
        });
    });

    // 4. 고객 상담 요청 버튼
    document.getElementById('btnRequestChat')?.addEventListener('click', () => {
        if (!ws || ws.readyState !== WebSocket.OPEN) return;
        ws.send(JSON.stringify({ type: 'REQUEST_CHAT', category: selectedCategory }));
        document.getElementById('btnRequestChat').style.display = 'none';
        document.getElementById('clientWaitingBox').style.display = 'flex';
    });

    // 5. WebSocket 연결 및 수신 이벤트 처리
    function connectWebSocket() {
        const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
        ws = new WebSocket(`${protocol}//${location.host}/ws/support`);

        ws.onmessage = (event) => {
            const data = JSON.parse(event.data);

            switch (data.type) {
                case 'QUEUE_UPDATE':
                    document.getElementById('waitingOrderText').textContent =
                        `상담사 연결 대기 중... (현재 대기 ${data.order}번)`;
                    break;

                case 'WAITING_LIST':
                    renderAdminQueue(data.list);
                    break;

                case 'CHAT_CONNECTED':
                    document.getElementById('clientSetupView').style.display = 'none';
                    document.getElementById('adminQueueView').style.display = 'none';
                    document.getElementById('chatRatingBox').style.display = 'none';
                    document.getElementById('chatRoomBox').style.display = 'block';

                    document.getElementById('chatPartnerName').textContent = data.partnerName;
                    document.getElementById('chatPartnerAvatar').textContent = data.partnerName.charAt(0);
                    document.getElementById('chatPartnerSub').textContent =
                        data.category ? `문의 유형: ${data.category}` : '1:1 실시간 상담 연결됨';

                    const msgArea = document.getElementById('chatMessagesArea');
                    msgArea.innerHTML = `<div class="chat-system-msg">${data.partnerName}님과 연결되었습니다. (${data.time})</div>`;
                    break;

                case 'MESSAGE':
                    appendMessage(data.text, data.time, false);
                    document.getElementById('chatTypingBar').style.visibility = 'hidden';
                    break;

                case 'TYPING':
                    const typingBar = document.getElementById('chatTypingBar');
                    document.getElementById('chatTypingText').textContent = `${data.senderName}님이 입력 중입니다...`;
                    typingBar.style.visibility = data.isTyping ? 'visible' : 'hidden';
                    break;

                case 'CHAT_ENDED':
                    appendSystemMessage(`${data.endedBy}님에 의해 상담이 종료되었습니다. (${data.time})`);
                    document.getElementById('chatMessageInput').disabled = true;
                    document.getElementById('btnSendChat').disabled = true;
                    document.getElementById('btnEndChat').style.display = 'none';

                    if (!isAdmin) {
                        document.getElementById('chatRatingBox').style.display = 'block';
                    }
                    break;

                case 'RATING_RECEIVED':
                    alert(`[상담 만족도 알림] ${data.clientName}님이 별점 ${data.score}점을 남겼습니다!`);
                    break;
            }
        };
    }

    // 관리자 대기열 렌더링
    function renderAdminQueue(list) {
        const container = document.getElementById('adminQueueList');
        document.getElementById('queueCountBadge').textContent = list.length;

        if (list.length === 0) {
            container.innerHTML = `<div class="queue-empty">현재 상담 대기 중인 회원이 없습니다.</div>`;
            return;
        }

        container.innerHTML = list.map(item => `
            <div class="queue-item">
                <div>
                    <span class="queue-item-cat">${item.category}</span>
                    <strong>${item.nickname}</strong>
                    <small style="color:#868e96; margin-left:6px;">대기 ${item.order}번</small>
                </div>
                <button type="button" class="btn-accept-chat" onclick="acceptSupportChat('${item.clientId}')">상담 수락</button>
            </div>
        `).join('');
    }

    window.acceptSupportChat = function(clientId) {
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send(JSON.stringify({ type: 'ACCEPT_CHAT', clientId }));
        }
    };

    // 메시지 전송 (Enter = 전송, Shift+Enter = 줄바꿈)
    const inputEl = document.getElementById('chatMessageInput');
    const sendBtn = document.getElementById('btnSendChat');

    function sendCurrentMessage() {
        const text = inputEl.value.trim();
        if (!text || !ws || ws.readyState !== WebSocket.OPEN) return;

        ws.send(JSON.stringify({ type: 'MESSAGE', text }));
        ws.send(JSON.stringify({ type: 'TYPING', isTyping: false }));

        const now = new Date().toTimeString().slice(0, 5);
        appendMessage(text, now, true);
        inputEl.value = '';
        inputEl.focus();
    }

    sendBtn?.addEventListener('click', sendCurrentMessage);
    inputEl?.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            sendCurrentMessage();
        }
    });

    // 타이핑 감지
    inputEl?.addEventListener('input', () => {
        if (!ws || ws.readyState !== WebSocket.OPEN) return;
        ws.send(JSON.stringify({ type: 'TYPING', isTyping: true }));
        clearTimeout(typingTimer);
        typingTimer = setTimeout(() => {
            ws.send(JSON.stringify({ type: 'TYPING', isTyping: false }));
        }, 1200);
    });

    // 상담 종료 버튼
    document.getElementById('btnEndChat')?.addEventListener('click', () => {
        if (!confirm('상담을 종료하시겠습니까?')) return;
        ws?.send(JSON.stringify({ type: 'END_CHAT' }));
        appendSystemMessage('상담을 종료했습니다.');
        inputEl.disabled = true;
        sendBtn.disabled = true;
        document.getElementById('btnEndChat').style.display = 'none';
    });

    // 별점 평가 클릭
    document.querySelectorAll('#starButtons button').forEach(btn => {
        btn.addEventListener('click', () => {
            const score = parseInt(btn.dataset.score, 10);
            document.querySelectorAll('#starButtons button').forEach((b, idx) => {
                b.classList.toggle('selected', idx < score);
            });
            ws?.send(JSON.stringify({ type: 'RATING', score }));
            document.getElementById('chatRatingBox').innerHTML =
                `<h4>소중한 평가(${score}점) 감사합니다!</h4><p>더 나은 RECHARGETECH가 되겠습니다.</p>`;
        });
    });

    function appendMessage(text, time, isMine) {
        const area = document.getElementById('chatMessagesArea');
        const row = document.createElement('div');
        row.className = `msg-bubble-row ${isMine ? 'mine' : 'other'}`;
        row.innerHTML = `
            <div class="msg-bubble"></div>
            <span class="msg-time">${time}</span>
        `;
        row.querySelector('.msg-bubble').textContent = text;
        area.appendChild(row);
        area.scrollTop = area.scrollHeight;
    }

    function appendSystemMessage(text) {
        const area = document.getElementById('chatMessagesArea');
        const div = document.createElement('div');
        div.className = 'chat-system-msg';
        div.textContent = text;
        area.appendChild(div);
        area.scrollTop = area.scrollHeight;
    }
});
