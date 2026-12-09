/* 쪽지 화면 전용 JavaScript */
(() => {
    'use strict';
    // 공통 HTML 요소 조회 및 생성 함수
    const $ = (id) => document.getElementById(id);
    const el = (tag, className, value) => {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (value !== undefined) node.textContent = value;
        return node;
    };
    // 채팅방 목록 및 대화 화면 (임시 View)
    const list = $('msg-thread-list');
    if (list) {
        // 채팅방 목록 및 초기 예시 대화 정보 가져오기
        const messages = $('msg-messages');
        const initial = messages.innerHTML;
        const threads = Array.from(list.querySelectorAll('.msg-thread'));
        // 채팅방 옵션 메뉴
        const menu = $('msg-chat-menu');
        const options = $('msg-chat-options');
        // 채팅방 메뉴 닫기
        function closeMenu() {
            options.hidden = true;
            menu.setAttribute('aria-expanded', 'false');
        }
        // 채팅방 메뉴 열기 및 닫기
        menu.addEventListener('click', () => {
            options.hidden = !options.hidden;
            menu.setAttribute('aria-expanded', String(!options.hidden));
        });
        // 메뉴 외부 클릭 및 ESC 입력 시 메뉴 닫기
        document.addEventListener('click', e => {
            if (!options.contains(e.target) && !menu.contains(e.target)) {
                closeMenu();
            }
        });
        document.addEventListener('keydown', e => {
            if (e.key === 'Escape') closeMenu();
        });
        // 채팅방 선택 및 대화 조회 (임시 View)
        list.addEventListener('click', e => {
            const selected = e.target.closest('.msg-thread');
            if (!selected) return;
            // 선택한 채팅방 강조 및 기존 선택 해제
            threads.forEach(thread => {
                const active = thread === selected;
                thread.classList.toggle('is-selected', active);
                thread.setAttribute('aria-pressed', String(active));
            });
            // 선택한 채팅방의 상대방 정보 출력
            const avatar = selected.querySelector('.msg-avatar');
            const name = selected.querySelector('strong').textContent;
            $('msg-chat-name').textContent = name;
            $('msg-chat-avatar').className = avatar.className;
            $('msg-chat-avatar').textContent = avatar.textContent;
            // 선택한 채팅방에 해당하는 예시 대화 출력
            if (selected.dataset.thread === '0') {
                messages.innerHTML = initial;
            } else {
                const date = el('div', 'msg-date');
                date.append(el('span', '', '예시 대화'));
                const row = el('div', 'msg-bubble-row');
                row.append(
                    el('span', avatar.className + ' msg-mini', avatar.textContent),
                    el('div', 'msg-bubble', selected.querySelector('.msg-thread-copy > span').textContent),
                    el('time', '', selected.querySelector('time').textContent)
                );
                messages.replaceChildren(date, row);
            }
            // 채팅방 이동 시 입력창 및 메뉴 초기화
            $('msg-reply').value = '';
            closeMenu();
            // 대화 영역 최하단으로 스크롤 이동
            messages.scrollTop = messages.scrollHeight;
        });
        // 채팅방 목록 검색 (임시 View)
        $('msg-thread-search').addEventListener('input', e => {
            const keyword = e.target.value.trim().toLocaleLowerCase();
            let count = 0;
            // 검색어와 일치하는 채팅방만 표시
            threads.forEach(thread => {
                thread.hidden = !thread.textContent.toLocaleLowerCase().includes(keyword);
                if (!thread.hidden) count++;
            });
            // 검색 결과가 없는 경우 안내 문구 표시
            $('msg-thread-empty').hidden = count !== 0;
        });
        messages.scrollTop = messages.scrollHeight;
    }


    // 받는 사람 검색 및 지정 / REQ-MSG-001, REQ-MSG-002
    const form = $('msg-recipient-form');
    // 쪽지 작성 화면에서만 실행
    if (form) {
        // 회원 검색 및 받는 사람 지정 관련 HTML 요소 가져오기
        const keyword = $('msg-keyword');
        const results = $('msg-search-results');
        const status = $('msg-search-status');
        const selectedBox = $('msg-selected');
        const selectedNo = $('msg-recipient-no');
        // 진행 중인 비동기 검색 요청 관리
        let pending = null;
        // 받는 사람 지정 초기화
        function clearRecipient() {
            selectedNo.value = '';
            selectedBox.hidden = true;
            $('msg-selected-name').textContent = '';
            $('msg-selected-id').textContent = '';
            // 검색 결과의 회원 선택 상태 초기화
            results.querySelectorAll('.msg-result').forEach(button => {
                button.classList.remove('is-selected');
                button.setAttribute('aria-pressed', 'false');
            });
        }
        // 받는 사람 선택 취소
        $('msg-clear-recipient').addEventListener('click', clearRecipient);
        // 검색어 변경 시 이전 검색 요청 및 검색 결과 초기화
        keyword.addEventListener('input', () => {
            if (pending) {
                pending.abort();
                pending = null;
            }
            results.replaceChildren();
            results.hidden = true;
            status.textContent = '닉네임 또는 아이디로 회원을 검색할 수 있습니다.';
        });
		
        // 받는 사람 검색 / REQ-MSG-001
        form.addEventListener('submit', async e => {
            // 기본 form 제출 및 페이지 새로고침 방지
            e.preventDefault();
            // 이전 검색 요청 및 검색 결과 초기화
            if (pending) pending.abort();
            results.replaceChildren();
            results.hidden = true;
            // 검색어 입력 여부 확인
            const value = keyword.value.trim();
            if (!value) {
                pending = null;
                status.textContent = '검색어를 입력해 주세요.';
                keyword.focus();
                return;
            }
            // 비동기 검색 요청 생성 및 등록
            const controller = new AbortController();
            pending = controller;
            status.textContent = '회원 검색 중…';
            try {
                // 회원 검색 요청 주소 및 검색어 설정
                const url = new URL(form.dataset.searchUrl, location.href);
                url.searchParams.set('keyword', value);
                // fetch를 이용한 비동기 회원 검색 요청
                const response = await fetch(url, {
                    headers: {
                        Accept: 'application/json'
                    },
                    signal: controller.signal,
                    credentials: 'same-origin'
                });
                // 로그인 여부 및 검색 요청 성공 여부 확인
                if (response.status === 401 || response.status === 403 || response.redirected) {
                    throw new Error('로그인 상태를 확인해 주세요.');
                }
                if (!response.ok) {
                    throw new Error('회원 검색에 실패했습니다. 다시 시도해 주세요.');
                }
                // 서버에서 반환한 회원 검색 결과 가져오기
                const data = await response.json();
                // 이전 검색 요청에 대한 응답은 처리하지 않음
                if (pending !== controller) return;
                // 검색 결과 데이터 형식 확인
                if (!Array.isArray(data)) {
                    throw new Error('회원 검색 응답을 확인해 주세요.');
                }
                // 회원 번호, 닉네임, 아이디가 정상적인 검색 결과만 추출
                const members = data.filter(m =>
                    m &&
                    m.memberNo != null &&
                    typeof m.nickname === 'string' &&
                    typeof m.memberId === 'string'
                );
                // 검색 결과 개수 출력
                status.textContent = members.length
                    ? `검색 결과 ${members.length}명`
                    : '검색 결과가 없습니다.';
                // 회원 검색 결과 동적 생성
                members.forEach(member => {
                    const button = el('button', 'msg-result');
                    button.type = 'button';
                    // 기존에 지정된 회원의 선택 상태 유지
                    const active = String(member.memberNo) === selectedNo.value;
                    button.classList.toggle('is-selected', active);
                    button.setAttribute('aria-pressed', String(active));
                    // 검색된 회원의 프로필, 닉네임 및 아이디 출력
                    const avatar = el('span', 'msg-avatar avatar-blue', Array.from(member.nickname)[0] || '?');
                    const copy = el('span', 'msg-result-copy');
                    copy.append(
                        el('strong', '', member.nickname),
                        el('small', '', member.memberId)
                    );
                    button.append(
                        avatar,
                        copy,
                        el('span', 'msg-result-action', '선택')
                    );
					
                    // 받는 사람 지정 / REQ-MSG-002
                    button.addEventListener('click', () => {
                        // 기존에 지정된 회원 초기화
                        clearRecipient();
                        // 선택한 회원 번호를 hidden input에 저장
                        selectedNo.value = String(member.memberNo);
                        // 지정된 회원 정보 출력
                        $('msg-selected-name').textContent = member.nickname;
                        $('msg-selected-id').textContent = member.memberId;
                        selectedBox.hidden = false;
                        // 선택한 회원 강조 및 선택 상태 적용
                        button.classList.add('is-selected');
                        button.setAttribute('aria-pressed', 'true');
                    });
                    results.append(button);
                });
                // 검색 결과가 존재하는 경우 결과 영역 표시
                results.hidden = !members.length;
            } catch (err) {
                // 취소된 요청을 제외한 회원 검색 오류 처리
                if (err.name !== 'AbortError' && pending === controller) {
                    status.textContent = err.message || '검색 중 오류가 발생했습니다.';
                }
            } finally {
                // 검색 요청 완료 후 요청 관리 변수 초기화
                if (pending === controller) pending = null;
            }
        });
    }


    // 채팅방 목록 조회 / REQ-MSG-003 (구현 예정)


    // 채팅방 대화 조회 / REQ-MSG-004 (구현 예정)


    // 쪽지 작성 / REQ-MSG-005 (write.html에서 처리)


    // 쪽지 보내기 / REQ-MSG-006
    const sendBtn = $('msg-send-btn');
    // 쪽지 작성 화면에서만 실행
    if (sendBtn) {
        // 쪽지 발송 관련 HTML 요소 가져오기
        const receiveMemberNo = $('msg-recipient-no');
        const content = $('msg-content');
        // 진행 중인 쪽지 발송 요청 관리
        let sending = false;
        // 쪽지 보내기 버튼 클릭
        sendBtn.addEventListener('click', async () => {
            // 중복 발송 요청 방지
            if (sending) return;
            // 받는 회원 번호 및 쪽지 내용 가져오기
            const memberNo = receiveMemberNo.value;
            const message = content.value;
            // 받는 사람 지정 여부 확인
            if (!memberNo) {
                alert('받는 사람을 지정해주세요.');
                $('msg-keyword').focus();
                return;
            }
            // 쪽지 내용 입력 및 길이 확인
            if (!message.trim()) {
                alert('쪽지 내용을 입력해주세요.');
                content.focus();
                return;
            }
            if (Array.from(message).length > 2000) {
                alert('쪽지는 2000자 이하로 입력해주세요.');
                content.focus();
                return;
            }
            // 발송 요청 중 버튼 및 내용 입력 비활성화
            sending = true;
            sendBtn.disabled = true;
            content.readOnly = true;
            try {
                // 쪽지 발송 요청 데이터 생성
                const params = new URLSearchParams();
                params.set('receiveMemberNo', memberNo);
                params.set('content', message);
                // fetch를 이용한 비동기 쪽지 발송 요청
                const response = await fetch(sendBtn.dataset.sendUrl, {
                    method: 'POST',
                    headers: {
                        Accept: 'application/json',
                        'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
                    },
                    body: params,
                    credentials: 'same-origin'
                });
                // 로그인 상태 및 접근 권한 확인
                if (response.status === 401 || response.redirected) {
                    throw new Error('로그인 상태를 확인해 주세요.');
                }
                if (response.status === 403) {
                    throw new Error('쪽지 발송 요청이 거부되었습니다.');
                }
                // 서버에서 반환한 발송 결과 가져오기
                const data = await response.json().catch(() => null);
                // 쪽지 발송 성공 여부 확인
                if (!response.ok) {
                    throw new Error(
                        data?.message || '쪽지 보내기에 실패했습니다.'
                    );
                }
                if (!data || data.message !== '쪽지를 보냈습니다.') {
                    throw new Error('쪽지 발송 결과를 확인할 수 없습니다.');
                }
                // 쪽지 발송 성공 안내 및 내용 초기화
                alert(data.message);
                content.value = '';
            } catch (err) {
                // 쪽지 발송 오류 처리
                alert(err.message || '쪽지 발송 중 오류가 발생했습니다.');
            } finally {
                // 발송 요청 완료 후 입력 및 버튼 활성화
                sending = false;
                sendBtn.disabled = false;
                content.readOnly = false;
            }
        });
        // 발송 이벤트 등록 완료 후 버튼 활성화
        sendBtn.disabled = false;
    }


    // 채팅방 생성 / REQ-MSG-007 (쪽지 발송 시 서버에서 처리)


    // 쪽지 삭제 / REQ-MSG-008 (구현 예정)


    // 채팅방 나가기 / REQ-MSG-009 (구현 예정)


    // 쪽지 읽음 처리 / REQ-MSG-010 (구현 예정)


    // 읽지 않은 쪽지 확인 / REQ-MSG-011 (구현 예정)


    // 새 쪽지 알람 / REQ-MSG-012 (구현 예정)


    // 쪽지 차단 / REQ-MSG-013 (구현 예정)


    // 쪽지 차단 해제 / REQ-MSG-014 (구현 예정)


    // 차단 회원 목록 조회 / REQ-MSG-015 (구현 예정)


})();