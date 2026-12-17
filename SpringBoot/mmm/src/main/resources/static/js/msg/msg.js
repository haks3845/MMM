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

    // 회원 프로필 이미지 출력 및 로딩 실패 처리
    function setAvatar(avatar, profileImg) {
        const defaultSrc = '/images/profile_default.png';
        const src = profileImg || defaultSrc;
        let img = avatar.querySelector('img');
        if (!img) {
            img = el('img', 'msg-profile-img');
            img.alt = '';
            avatar.replaceChildren(img);
        }
        // 동일한 이미지 경로는 다시 요청하지 않음
        if (img.dataset.profileSrc === src) return;
        // 이미지 로딩 실패 시 기본 프로필 출력
        img.onerror = () => {
            img.onerror = null;
            img.src = defaultSrc;
        };
        img.dataset.profileSrc = src;
        img.src = src;
    }

    // 공통 HTML 요소 및 상태 변수
    const form = $('msg-recipient-form');
    const keyword = $('msg-keyword');
    const results = $('msg-search-results');
    const status = $('msg-search-status');
    const selectedBox = $('msg-selected');
    const selectedNo = $('msg-recipient-no');
    const sendBtn = $('msg-send-btn');
    const content = $('msg-content');
    const list = $('msg-thread-list');
    const messages = $('msg-messages');
    const menu = $('msg-chat-menu');
    const options = $('msg-chat-options');
    const exitBtn = $('msg-chat-exit');
    const blockBtn = $('msg-chat-block');
    const blockNotice = $('msg-block-notice');
    const blockList = $('msg-block-list');
    const reply = $('msg-reply');
    const replyBtn = $('msg-reply-btn');
	// 첨부파일 관련 HTML 요소
	const writeFile = $('msg-write-file');
	const writeFileBtn = $('msg-write-file-btn');
	const replyFile = $('msg-reply-file');
	const replyFileBtn = $('msg-reply-file-btn');
	const allowedExtensions = ['jpg', 'jpeg', 'png', 'gif', 'webp', 'mp4', 'webm', 'mp3', 'wav', 'pdf', 'hwp', 'hwpx', 'docx', 'xlsx', 'pptx', 'txt'];
	const maxFileSize = 10 * 1024 * 1024;
    const empty = $('msg-thread-empty');
    const threadSearch = $('msg-thread-search');
    let pending = null;
    let pendingChat = null;
    let activeChat = null;
    let sending = false;
    let sendingReply = false;
    let deletingMsg = false;
    let exitingChat = false;
    let blockingChat = false;
    let polling = null;
    let lastChatData = '';
	
	// 첨부파일 용량 표시
	function formatAttachmentSize(size) {
	    if (size >= 1024 * 1024) {
	        return (size / (1024 * 1024)).toFixed(2) + ' MB';
	    }
	    if (size >= 1024) {
	        return (size / 1024).toFixed(1) + ' KB';
	    }
	    return size + ' B';
	}
	
	// 첨부파일 출력 유형 구분
	function getAttachmentType(fileName) {
	    const extension = fileName.split('.').pop().toLowerCase();
	    if (['jpg', 'jpeg', 'png', 'gif', 'webp'].includes(extension)) {
	        return 'image';
	    }
	    if (['mp4', 'webm'].includes(extension)) {
	        return 'video';
	    }
	    if (['mp3', 'wav'].includes(extension)) {
	        return 'audio';
	    }
	    return 'file';
	}
	
	// 쪽지 첨부파일 미리보기 및 다운로드 출력
	function renderAttachment(msg) {
	    const attachment = el('div', 'msg-bubble-attachment');
	    const type = getAttachmentType(msg.originalName);
	    // 첨부파일 미리보기 및 다운로드 주소 설정
	    const detailUrl = new URL(messages.dataset.detailUrl, window.location.href);
	    const previewUrl = new URL('../attachment/msg/preview', detailUrl);
	    const downloadUrl = new URL('../attachment/msg/download', detailUrl);
	    previewUrl.searchParams.set('fileNo', msg.fileNo);
	    downloadUrl.searchParams.set('fileNo', msg.fileNo);
	    // 이미지 및 GIF 미리보기
	    if (type === 'image') {
	        const image = el('img', 'msg-attachment-media');
	        image.src = previewUrl.href;
	        image.alt = msg.originalName;
	        attachment.append(image);
	    }
	    // 동영상 미리보기
	    if (type === 'video') {
	        const video = el('video', 'msg-attachment-media');
	        video.src = previewUrl.href;
	        video.controls = true;
	        video.preload = 'metadata';
	        video.playsInline = true;
	        attachment.append(video);
	    }
	    // 음성 재생
	    if (type === 'audio') {
	        const audio = el('audio', 'msg-attachment-audio');
	        audio.src = previewUrl.href;
	        audio.controls = true;
	        audio.preload = 'metadata';
	        attachment.append(audio);
	    }
	    // 첨부파일 다운로드 카드
	    const card = el('div', 'msg-attachment-card');
		// 첨부파일 유형별 아이콘 설정
		const icon = el('span', 'msg-attachment-icon');
		icon.classList.add('is-' + type);
		let iconPath;
		switch (type) {
		    case 'image':
		        iconPath = '<rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/>';
		        break;
		    case 'video':
		        iconPath = '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m10 9 5 3-5 3z"/>';
		        break;
		    case 'audio':
		        iconPath = '<path d="M9 18V5l12-2v13"/><ellipse cx="6" cy="18" rx="3" ry="2"/><ellipse cx="18" cy="16" rx="3" ry="2"/>';
		        break;
		    default:
		        iconPath = '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h8"/>';
		        if (msg.originalName.toLowerCase().endsWith('.pdf')) {
		            icon.classList.add('is-pdf');
		        }
		        break;
		}
		icon.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + iconPath + '</svg>';
	    const info = el('div', 'msg-attachment-info');
	    const name = el('span', 'msg-attachment-name', msg.originalName);
		name.title = msg.originalName;
	    const size = el('span', 'msg-attachment-size', formatAttachmentSize(Number(msg.fileSize)));
	    // 다운로드 버튼 생성
		const download = el('a', 'msg-attachment-download');
		download.title = '다운로드';
		download.setAttribute('aria-label', '첨부파일 다운로드');
		download.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v12M7 10l5 5 5-5M4 16v5h16v-5"/></svg>';
	    download.href = downloadUrl.href;
	    // 첨부파일 정보 및 다운로드 버튼 출력
	    info.append(name, size);
	    card.append(icon, info, download);
	    attachment.append(card);
	    return attachment;
	}

	// 채팅방 목록의 마지막 쪽지 표시
	function getLastMessageText(msg) {
	    if (!msg.fileNo || msg.content !== '[첨부파일]') {
	        return msg.content;
	    }
	    const type = getAttachmentType(msg.originalName);
	    switch (type) {
	        case 'image':
	            return '[이미지]';
	        case 'video':
	            return '[동영상]';
	        case 'audio':
	            return '[음성]';
	        default:
	            return '[첨부파일] ' + msg.originalName;
	    }
	}
	
	// 채팅방 목록 첨부파일 유형별 아이콘 출력
	function renderThreadIcon(thread) {
	    const preview = thread.querySelector('.msg-thread-copy > span');
	    if (!preview) return;
	    const oldIcon = preview.querySelector('.msg-thread-file-icon');
	    if (oldIcon) return;
	    const text = preview.textContent;
	    let type;
	    let path;
	    if (text === '[이미지]') {
	        type = 'image';
	        path = '<rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="8" cy="8" r="1.5"/><path d="m21 15-5-5L5 21"/>';
	    } else if (text === '[동영상]') {
	        type = 'video';
	        path = '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m10 9 5 3-5 3z"/>';
	    } else if (text === '[음성]') {
	        type = 'audio';
	        path = '<path d="M9 18V5l12-2v13"/><ellipse cx="6" cy="18" rx="3" ry="2"/><ellipse cx="18" cy="16" rx="3" ry="2"/>';
	    } else if (text.startsWith('[첨부파일]')) {
	        type = 'file';
	        path = '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h8"/>';
	    } else {
	        return;
	    }
	    const icon = el('span', 'msg-thread-file-icon is-' + type);
	    icon.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + path + '</svg>';
	    preview.prepend(icon);
	}
	
	// 첨부파일 선택 초기화
	function clearAttachment(prefix) {
	    const input = $(prefix + '-file');
	    if (!input) return;

	    input.value = '';
	    $(prefix + '-file-name').textContent = '';
	    $(prefix + '-file-size').textContent = '';
	    $(prefix + '-file-selected').hidden = true;
	}

	// 첨부파일 선택 및 검증 
	function initAttachment(prefix) {
	    const input = $(prefix + '-file');
	    const button = $(prefix + '-file-btn');
	    if (!input || !button) return;
	    // 첨부파일 선택창 열기
	    button.addEventListener('click', () => {
	        input.click();
	    });
	    // 첨부파일 선택
	    input.addEventListener('change', () => {
	        const file = input.files[0];
	        if (!file || button.disabled) {
	            clearAttachment(prefix);
	            return;
	        }
	        const extension = file.name.split('.').pop().toLowerCase();
	        // 허용 확장자 검사
	        if (!file.name.includes('.') || !allowedExtensions.includes(extension)) {
	            alert('허용하지 않는 파일 형식입니다.');
	            clearAttachment(prefix);
	            return;
	        }
	        // 빈 파일 검사
	        if (file.size === 0) {
	            alert('내용이 없는 파일입니다.');
	            clearAttachment(prefix);
	            return;
	        }
	        // 파일 용량 검사
	        if (file.size > maxFileSize) {
	            alert('파일당 최대 용량은 10MB입니다.');
	            clearAttachment(prefix);
	            return;
	        }
	        // 선택한 파일 정보 출력
	        $(prefix + '-file-name').textContent = file.name;
	        $(prefix + '-file-size').textContent = formatAttachmentSize(file.size);
	        $(prefix + '-file-selected').hidden = false;
	    });
	    // 첨부파일 선택 취소
	    $(prefix + '-file-remove').addEventListener('click', () => {
	        clearAttachment(prefix);
	    });
	}
	// 새 쪽지 및 채팅방 첨부파일 이벤트 등록
	initAttachment('msg-write');
	initAttachment('msg-reply');

    // 현재 화면에 존재하는 채팅방 목록 조회
    const getThreads = () => list ? Array.from(list.querySelectorAll('.msg-thread')) : [];

	// 차단 상태에 따른 쪽지 입력 및 발송 제어
	function updateBlockUI() {
	    if (!list) return;
	    const blocked = activeChat?.dataset.blockedYn === 'Y';
	    const myBlocked = activeChat?.dataset.myBlockYn === 'Y';
	    const disabled = !activeChat || blocked || sendingReply || deletingMsg || exitingChat || blockingChat || pendingChat;
	    reply.disabled = disabled;
	    replyBtn.disabled = disabled;
	    replyFileBtn.disabled = disabled;
	    $('msg-reply-file-remove').disabled = disabled;
	    if (blocked) {
	        clearAttachment('msg-reply');
	    }
	    blockNotice.hidden = !blocked;
	    blockBtn.disabled = !activeChat || myBlocked || blockingChat;
	    blockBtn.textContent = myBlocked ? '차단한 회원' : '회원 차단';
	}

	// 공통 POST 요청 및 오류 처리
	async function postMsg(url, params, errorMessage, forbiddenMessage) {
	    const headers = { Accept: 'application/json' };
	    let body;
	    // 첨부파일 전송 여부에 따른 요청 형식 구분
	    if (params instanceof FormData) {
	        body = params;
	    } else {
	        headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
	        body = new URLSearchParams(params);
	    }
	    const response = await fetch(url, {
	        method: 'POST',
	        headers: headers,
	        body: body,
	        credentials: 'same-origin'
	    });
	    if (response.status === 401 || response.redirected) {
	        throw new Error('로그인 상태를 확인해 주세요.');
	    }
	    if (response.status === 403 && forbiddenMessage) {
	        throw new Error(forbiddenMessage);
	    }
	    if (response.status === 413) {
	        throw new Error('첨부파일의 허용 용량을 초과했습니다.');
	    }
	    const data = await response.json().catch(() => null);
	    if (!response.ok) throw new Error(data?.message || errorMessage);
	    return data;
	}

	// 쪽지 작성 및 입력 내용 검증 / REQ-MSG-005
	function validateMessage(input, file) {
	    const message = input.value;
	    // 쪽지 내용 및 첨부파일 존재 여부 확인
	    if (!message.trim() && !file) {
	        alert('쪽지 내용을 입력하거나 파일을 첨부해주세요.');
	        input.focus();
	        return false;
	    }
	    // 쪽지 내용 길이 확인
	    if (Array.from(message).length > 2000) {
	        alert('쪽지는 2000자 이하로 입력해주세요.');
	        input.focus();
	        return false;
	    }
	    return true;
	}

	// 공통 쪽지 및 첨부파일 발송 요청 / REQ-MSG-006, REQ-MSG-007
	async function sendMessage(url, memberNo, message, file) {
	    const formData = new FormData();
	    // 쪽지 정보 설정
	    formData.append('receiveMemberNo', memberNo);
	    formData.append('content', message);
	    // 첨부파일이 존재하는 경우 추가
	    if (file) {
	        formData.append('file', file);
	    }
	    const data = await postMsg(url, formData, '쪽지 보내기에 실패했습니다.', '쪽지 발송 요청이 거부되었습니다.');
	    // 쪽지 발송 제한 여부 확인
	    if (data?.success === false) {
	        throw new Error(data.message);
	    }
	    if (!data || data.message !== '쪽지를 보냈습니다.') {
	        throw new Error('쪽지 발송 결과를 확인할 수 없습니다.');
	    }
	    return data;
	}

    // 받는 사람 검색 / REQ-MSG-001
    if (form) {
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
                    headers: { Accept: 'application/json' },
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
                const members = data.filter(m => m && m.memberNo != null && typeof m.nickname === 'string' && typeof m.memberId === 'string');
                // 검색 결과 개수 출력
                status.textContent = members.length ? `검색 결과 ${members.length}명` : '검색 결과가 없습니다.';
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
                    copy.append(el('strong', '', member.nickname), el('small', '', member.memberId));
                    button.append(avatar, copy, el('span', 'msg-result-action', '선택'));
                    button.addEventListener('click', () => selectRecipient(member, button));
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

    // 받는 사람 지정 / REQ-MSG-002
    // 받는 사람 지정 초기화
    function clearRecipient() {
		if (sending) return;
		// 받는 사람 선택 완료 후 첨부파일 선택 허용
		writeFileBtn.disabled = false;
        selectedNo.value = '';
		// 받는 사람 선택 해제 시 첨부파일 초기화
		clearAttachment('msg-write');
		writeFileBtn.disabled = true;
        selectedBox.hidden = true;
        $('msg-selected-name').textContent = '';
        $('msg-selected-id').textContent = '';
        // 검색 결과의 회원 선택 상태 초기화
        results.querySelectorAll('.msg-result').forEach(button => {
            button.classList.remove('is-selected');
            button.setAttribute('aria-pressed', 'false');
        });
    }

    function selectRecipient(member, button) {
		if (sending) return;
        // 기존에 지정된 회원 초기화
        clearRecipient();
        // 선택한 회원 번호를 hidden input에 저장
        selectedNo.value = String(member.memberNo);
		// 첨부파일 선택 버튼 활성화
		writeFileBtn.disabled = false;
        // 지정된 회원 정보 출력
        $('msg-selected-name').textContent = member.nickname;
        $('msg-selected-id').textContent = member.memberId;
        selectedBox.hidden = false;
        // 선택한 회원 강조 및 선택 상태 적용
        button.classList.add('is-selected');
        button.setAttribute('aria-pressed', 'true');
		
		// 대상자 선택 이후 검색목록 닫기
		$('msg-search-results').hidden = true;
    }

    if (form) {
        $('msg-clear-recipient').addEventListener('click', clearRecipient);
    }

    // 채팅방 목록 조회 / REQ-MSG-003
    if (list) {
        // 초기 대화 화면 설정
        $('msg-chat-name').textContent = '대화방을 선택해 주세요.';
        $('msg-chat-avatar').textContent = '?';
        messages.replaceChildren(el('p', 'msg-empty', getThreads().length ? '대화방을 선택해 주세요.' : '아직 대화방이 없습니다.'));
        // 채팅방 선택 전 입력 및 옵션 비활성화
        reply.value = '';
        reply.disabled = true;
        replyBtn.disabled = true;
        menu.disabled = true;
        menu.setAttribute('aria-expanded', 'false');
        options.hidden = true;
        // 채팅방 선택 및 상대방 정보 출력
        list.addEventListener('click', e => {
            const selected = e.target.closest('.msg-thread');
            if (!selected || sendingReply || deletingMsg || exitingChat || blockingChat) return;
			
			const avatar = selected.querySelector('.msg-avatar');
			const chatAvatar = $('msg-chat-avatar');
			const chatName = $('msg-chat-name');
			
            reply.value = '';
			// 채팅방 이동 시 선택한 첨부파일 초기화
			clearAttachment('msg-reply');
            getThreads().forEach(thread => {
                const active = thread === selected;
                thread.classList.toggle('is-selected', active);
                thread.setAttribute('aria-pressed', String(active));
            });
            $('msg-chat-name').textContent = selected.querySelector('strong').textContent;
            $('msg-chat-avatar').className = avatar.className;
            setAvatar($('msg-chat-avatar'), avatar.querySelector('img')?.getAttribute('src'));
            // 선택한 채팅방의 실제 대화 조회
			
			// 여기부터 추가 : memberNo 연결 및 프로필 모달 활성화
			const targetMemberNo = selected.dataset.memberNo;

			if (targetMemberNo) {
			    chatAvatar.dataset.memberNo = targetMemberNo;
			    chatName.dataset.memberNo = targetMemberNo;

			    chatAvatar.classList.add('js-user-profile');
			    chatName.classList.add('js-user-profile');
			    chatAvatar.style.cursor = 'pointer';
			    chatName.style.cursor = 'pointer';
			}
			
            loadChatDetail(selected);
        });
        // 채팅방 목록 검색
        threadSearch.addEventListener('input', e => {
            const keyword = e.target.value.trim().toLocaleLowerCase();
            let count = 0;
            getThreads().forEach(thread => {
                thread.hidden = !thread.textContent.toLocaleLowerCase().includes(keyword);
                if (!thread.hidden) count++;
            });
            empty.hidden = count !== 0;
            empty.textContent = getThreads().length === 0 ? '아직 대화방이 없습니다.' : '검색 결과가 없습니다.';
        });
    }

    // 채팅방 대화 조회 / REQ-MSG-004
    async function loadChatDetail(selected, automatic = false) {
        const chatNo = selected.dataset.thread;
        const avatar = selected.querySelector('.msg-avatar');
        const controller = automatic ? polling : new AbortController();
        // 일반 대화 조회 시에만 화면 초기화
        if (!automatic) {
            if (polling) polling.abort();
            if (pendingChat) pendingChat.abort();
            pendingChat = controller;
            activeChat = null;
            updateBlockUI();
            menu.disabled = true;
            menu.setAttribute('aria-expanded', 'false');
            options.hidden = true;
            messages.replaceChildren(el('p', 'msg-empty', '대화 내용을 불러오는 중입니다.'));
        }
        try {
            // 채팅방 대화 조회 요청
            const url = new URL(messages.dataset.detailUrl, window.location.origin);
            url.searchParams.set('chatNo', chatNo);
            const response = await fetch(url, {
                method: 'GET',
                headers: { 'Accept': 'application/json' },
                signal: controller.signal,
                cache: 'no-store'
            });
            // 로그인 및 접근 권한 확인
            if (response.status === 401 || response.redirected) {
                throw new Error('로그인이 필요합니다.');
            }
            if (response.status === 403) {
                throw new Error('접근할 수 없는 채팅방입니다.');
            }
            if (!response.ok) {
                throw new Error('대화 조회에 실패했습니다.');
            }
            const data = await response.json();
            // 이전 채팅방 및 취소된 요청의 응답 제외
            if (controller.signal.aborted || (automatic ? activeChat !== selected : pendingChat !== controller)) return;
            if (!Array.isArray(data)) {
                throw new Error('대화 데이터를 확인해 주세요.');
            }
            // 기존 대화와 동일하면 화면 갱신하지 않음
            const signature = JSON.stringify(data);
            if (automatic && lastChatData === signature) {
                await readMsg(selected, data, controller.signal);
                return data;
            }
            // 기존 대화 내용 초기화
            messages.replaceChildren();
            if (!data.length) {
                messages.append(el('p', 'msg-empty', '대화 내용이 없습니다.'));
            }
            let lastDate = '';
            data.forEach(msg => {
                // 날짜별 구분선 생성
                if (lastDate !== msg.sendDate) {
                    const date = el('div', 'msg-date');
                    date.append(el('span', '', msg.sendDate));
                    messages.append(date);
                    lastDate = msg.sendDate;
                }
				// 보낸 쪽지와 받은 쪽지 구분
				const mine = Number(msg.mine) === 1;
				const row = el('div', mine ? 'msg-bubble-row is-mine' : 'msg-bubble-row');
				const bubble = el('div', 'msg-bubble');
				// 쪽지 내용 출력
				if (msg.content && !(msg.fileNo && msg.content === '[첨부파일]')) {
				    bubble.append(el('div', '', msg.content));
				}
				// 첨부파일 출력
				if (msg.fileNo) {
				    bubble.append(renderAttachment(msg));
				}
				const time = el('time', '', msg.sendTime);
                if (mine) {
                    const meta = el('span', 'msg-bubble-meta');
                    if (msg.readYn === 'N') meta.append(el('span', 'msg-read-indicator', '1'));
                    meta.append(time);
                    row.append(bubble, meta);
                } else {
                    const mini = el('span', avatar.className + ' msg-mini');
                    setAvatar(mini, avatar.querySelector('img')?.getAttribute('src'));
                    row.append(mini, bubble, time);
                }
                addDeleteButton(row, msg, mine);
                messages.append(row);
            });
            // 현재 대화 데이터 및 선택한 채팅방 저장
            lastChatData = signature;
            activeChat = selected;
            // 대화 영역 최하단으로 이동
            messages.scrollTop = messages.scrollHeight;
            // 대화 조회 완료 후 받은 쪽지 읽음 처리
            await readMsg(selected, data, controller.signal);
            return data;
        } catch (err) {
            if (!automatic && err.name !== 'AbortError' && pendingChat === controller) {
                messages.replaceChildren(el('p', 'msg-empty', err.message || '대화 조회 중 오류가 발생했습니다.'));
            }
        } finally {
            if (!automatic && pendingChat === controller) {
                pendingChat = null;
                // 대화 조회 성공 시 차단 상태에 따른 입력 및 발송 제어
                updateBlockUI();
                menu.disabled = !activeChat;
            }
        }
    }

    // 쪽지 보내기 / REQ-MSG-006
    // 채팅방 내부에서 쪽지 보내기
    if (list && replyBtn) {
        replyBtn.addEventListener('click', async () => {
            // 채팅방 선택 여부 및 중복 발송 확인
            if (!activeChat || sendingReply || deletingMsg || exitingChat || blockingChat || activeChat.dataset.blockedYn === 'Y') return;
            const selected = activeChat;
            const memberNo = selected.dataset.memberNo;
			const message = reply.value;
			const file = replyFile.files[0];
			if (!validateMessage(reply, file)) return;
            // 발송 요청 중 입력 및 버튼 비활성화
            if (polling) polling.abort();
            sendingReply = true;
            updateBlockUI();
            try {
                await sendMessage(replyBtn.dataset.sendUrl, memberNo, message, file);
                // 발송 성공 후 입력창 초기화
                reply.value = '';
				clearAttachment('msg-reply');
                // 실제 대화 내용 다시 조회
                const msgList = await loadChatDetail(selected);
                if (msgList && msgList.length) {
                    const lastMsg = msgList[msgList.length - 1];
                    // 채팅방 목록의 마지막 쪽지 및 발송 시간 갱신
                    selected.querySelector('.msg-thread-copy > span').textContent = getLastMessageText(lastMsg);
					renderThreadIcon(selected);
                    selected.querySelector('time').textContent = lastMsg.sendDate.substring(5).replace('-', '.') + ' ' + lastMsg.sendTime;
                    // 발송한 채팅방을 목록 최상단으로 이동
                    list.prepend(selected);
                    // 현재 검색 조건 다시 적용
                    threadSearch.dispatchEvent(new Event('input'));
                } else {
                    alert('쪽지는 발송됐지만 대화 갱신에 실패했습니다. 대화방을 다시 선택해주세요.');
                }
            } catch (err) {
                alert(err.message || '쪽지 발송 중 오류가 발생했습니다.');
            } finally {
                // 발송 요청 완료 후 입력 및 버튼 상태 갱신
                sendingReply = false;
                updateBlockUI();
                if (activeChat && !reply.disabled) reply.focus();
            }
        });

        // Enter로 쪽지 보내기, Shift + Enter로 줄바꿈
        reply.addEventListener('keydown', e => {
            if (e.isComposing || e.keyCode === 229) return;
            if (e.key === 'Enter' && !e.shiftKey) {
                e.preventDefault();
                if (!replyBtn.disabled) {
                    replyBtn.click();
                }
            }
        });
    }

    // 새 쪽지 화면에서 쪽지 보내기
    if (sendBtn) {
        // 쪽지 보내기 버튼 클릭
        sendBtn.addEventListener('click', async () => {
            // 중복 발송 요청 방지
            if (sending) return;
            // 받는 회원 번호 및 쪽지 내용 가져오기
            const memberNo = selectedNo.value;
            const message = content.value;
			const file = writeFile.files[0];
            // 받는 사람 지정 여부 확인
            if (!memberNo) {
                alert('받는 사람을 지정해주세요.');
                $('msg-keyword').focus();
                return;
            }
			if (!validateMessage(content, file)) return;
            // 발송 요청 중 버튼 및 내용 입력 비활성화
            sending = true;
            sendBtn.disabled = true;
            content.readOnly = true;
			writeFileBtn.disabled = true;
			$('msg-write-file-remove').disabled = true;
            try {
                const data = await sendMessage(sendBtn.dataset.sendUrl, memberNo, message, file);
				
                // 쪽지 발송 성공 안내 및 내용 초기화
                //alert(data.message);
                //content.value = '';
				//clearAttachment('msg-write');
				
				location.href = `/msg/list?targetMemberNo=${encodeURIComponent(memberNo)}`;
            } catch (err) {
                // 쪽지 발송 오류 처리
                alert(err.message || '쪽지 발송 중 오류가 발생했습니다.');
            } finally {
                // 발송 요청 완료 후 입력 및 버튼 활성화
                sending = false;
                sendBtn.disabled = false;
                content.readOnly = false;
				writeFileBtn.disabled = !selectedNo.value;
				$('msg-write-file-remove').disabled = false;
            }
        });
        // 발송 이벤트 등록 완료 후 버튼 활성화
        sendBtn.disabled = false;
    }

    // 쪽지 삭제 / REQ-MSG-008
    function addDeleteButton(row, msg, mine) {
        const deleteBtn = el('button', 'msg-delete-btn', '삭제');
        deleteBtn.type = 'button';
        deleteBtn.addEventListener('click', () => deleteMsg(msg.msgNo));
        if (mine) {
            row.prepend(deleteBtn);
        } else {
            row.append(deleteBtn);
        }
    }

    async function deleteMsg(msgNo) {
        // 채팅방 선택 여부 및 중복 요청 확인
        if (!activeChat || sendingReply || deletingMsg || exitingChat || blockingChat) return;
        if (!confirm('해당 쪽지를 삭제하시겠습니까?\n삭제는 본인의 화면에만 적용됩니다.')) return;
        const selected = activeChat;
        if (polling) polling.abort();
        deletingMsg = true;
        reply.disabled = true;
        replyBtn.disabled = true;
        messages.querySelectorAll('.msg-delete-btn').forEach(button => button.disabled = true);
        try {
            const data = await postMsg(messages.dataset.deleteUrl, { msgNo }, '쪽지 삭제에 실패했습니다.');
            if (!data || data.message !== '쪽지를 삭제했습니다.') {
                throw new Error('쪽지 삭제 결과를 확인할 수 없습니다.');
            }
            // 삭제 후 실제 대화 및 채팅방 목록 갱신
            const msgList = await loadChatDetail(selected);
            if (!msgList) {
                alert('쪽지는 삭제됐지만 대화 갱신에 실패했습니다. 대화방을 다시 선택해주세요.');
                return;
            }
            // 최신 채팅방 목록 조회
            const listResponse = await fetch(window.location.href, { cache: 'no-store' });
            if (!listResponse.ok || listResponse.redirected) {
                throw new Error('쪽지는 삭제됐지만 목록 갱신에 실패했습니다.');
            }
            const doc = new DOMParser().parseFromString(await listResponse.text(), 'text/html');
            const newList = doc.getElementById('msg-thread-list');
            if (!newList) {
                throw new Error('채팅방 목록을 확인할 수 없습니다.');
            }
            // 채팅방 목록 교체 및 선택 상태 유지
            getThreads().forEach(thread => thread.remove());
            list.append(...newList.querySelectorAll('.msg-thread'));
			getThreads().forEach(renderThreadIcon);
            activeChat = getThreads().find(thread => thread.dataset.thread === selected.dataset.thread) || null;
            if (activeChat) {
                activeChat.classList.add('is-selected');
                activeChat.setAttribute('aria-pressed', 'true');
            }
            threadSearch.dispatchEvent(new Event('input'));
        } catch (err) {
            alert(err.message || '쪽지 삭제 중 오류가 발생했습니다.');
        } finally {
            // 삭제 요청 완료 후 입력 및 버튼 상태 갱신
            deletingMsg = false;
            updateBlockUI();
            messages.querySelectorAll('.msg-delete-btn').forEach(button => button.disabled = false);
        }
    }

    // 채팅방 나가기 / REQ-MSG-009
    if (list && exitBtn) {
        // 채팅방 옵션 메뉴 열기 및 닫기
        menu.addEventListener('click', () => {
            if (!activeChat || sendingReply || deletingMsg || exitingChat || blockingChat) return;
            options.hidden = !options.hidden;
            menu.setAttribute('aria-expanded', String(!options.hidden));
        });
        // 메뉴 외부 클릭 시 닫기
        document.addEventListener('click', e => {
            if (!menu.contains(e.target) && !options.contains(e.target)) {
                options.hidden = true;
                menu.setAttribute('aria-expanded', 'false');
            }
        });
        // 채팅방 나가기
        exitBtn.addEventListener('click', async () => {
            if (!activeChat || sendingReply || deletingMsg || exitingChat || blockingChat) return;
            if (!confirm('채팅방에서 나가시겠습니까?\n다시 입장해도 이전 대화는 복구되지 않습니다.')) return;
            // 나가기 요청 중 입력 및 버튼 비활성화
            if (polling) polling.abort();
            exitingChat = true;
            menu.disabled = true;
            reply.disabled = true;
            replyBtn.disabled = true;
            options.hidden = true;
            menu.setAttribute('aria-expanded', 'false');
            try {
                const data = await postMsg(exitBtn.dataset.exitUrl, { chatNo: activeChat.dataset.thread }, '채팅방 나가기에 실패했습니다.');
                if (!data || data.message !== '채팅방에서 나갔습니다.') {
                    throw new Error('채팅방 나가기 결과를 확인할 수 없습니다.');
                }
                // 나가기 성공 후 채팅방 목록 갱신
                alert(data.message);
                window.location.reload();
            } catch (err) {
                alert(err.message || '채팅방 나가기 중 오류가 발생했습니다.');
                exitingChat = false;
                menu.disabled = !activeChat;
                updateBlockUI();
            }
        });
    }

    // 쪽지 읽음 처리 / REQ-MSG-010
    async function readMsg(selected, data, signal) {
        if (document.hidden || activeChat !== selected || signal.aborted) return;
        // 읽지 않은 받은 쪽지 중 가장 큰 쪽지 번호 확인
        const lastMsgNo = data.reduce((max, msg) => {
            return Number(msg.mine) === 0 && msg.readYn === 'N' ? Math.max(max, Number(msg.msgNo)) : max;
        }, 0);
        if (lastMsgNo === 0) return;
        try {
            const params = new URLSearchParams();
            params.set('chatNo', selected.dataset.thread);
            params.set('lastMsgNo', lastMsgNo);
            const response = await fetch(messages.dataset.readUrl, {
                method: 'POST',
                headers: { Accept: 'application/json' },
                body: params,
                signal: signal
            });
            if (!response.ok) throw new Error('쪽지 읽음 처리에 실패했습니다.');
        } catch (err) {
            if (err.name !== 'AbortError') console.error(err);
        }
    }

    // 쪽지 차단 / REQ-MSG-013
    if (list && blockBtn) {
        blockBtn.addEventListener('click', async () => {
            // 채팅방 선택 여부 및 중복 요청 확인
            if (!activeChat || sendingReply || deletingMsg || exitingChat || blockingChat || pendingChat) return;
            if (activeChat.dataset.myBlockYn === 'Y') return;
            // 차단 여부 확인
            if (!confirm('상대방을 차단하시겠습니까?\n차단한 회원과는 서로 쪽지를 주고받을 수 없습니다.')) return;
            const selected = activeChat;
            // 차단 요청 중 자동 갱신 및 입력 제한
            if (polling) polling.abort();
            blockingChat = true;
            updateBlockUI();
            menu.disabled = true;
            options.hidden = true;
            menu.setAttribute('aria-expanded', 'false');
            try {
                const data = await postMsg(blockBtn.dataset.blockUrl, { chatNo: selected.dataset.thread }, '회원 차단에 실패했습니다.');
                // 차단 성공 후 채팅방 상태 변경
                selected.dataset.myBlockYn = 'Y';
                selected.dataset.blockedYn = 'Y';
                alert(data.message);
            } catch (err) {
                alert(err.message || '회원 차단 중 오류가 발생했습니다.');
            } finally {
                blockingChat = false;
                menu.disabled = !activeChat;
                updateBlockUI();
            }
        });
    }

    // 쪽지 차단 해제 / REQ-MSG-014
    if (blockList) {
        blockList.addEventListener('click', async e => {
            // 차단 해제 버튼 및 중복 요청 확인
            const button = e.target.closest('.msg-unblock-btn');
            if (!button || button.disabled) return;
            // 차단 해제 여부 확인
            if (!confirm('해당 회원의 차단을 해제하시겠습니까?')) return;
            // 차단 해제 요청 중 버튼 비활성화
            button.disabled = true;
            try {
                const data = await postMsg(blockList.dataset.unblockUrl, { chatNo: button.dataset.chatNo }, '차단 해제에 실패했습니다.');
                // 차단 해제 성공 후 차단 회원 목록 재조회 / REQ-MSG-015
                // 목록 조회 및 출력은 Controller와 Thymeleaf에서 처리
                alert(data?.message || '차단을 해제했습니다.');
                window.location.reload();
            } catch (err) {
                alert(err.message || '차단 해제 중 오류가 발생했습니다.');
                button.disabled = false;
            }
        });
    }

    // 채팅방 목록 및 대화 자동 갱신
    if (list && list.dataset.listUrl) {
        const pollTimer = setInterval(async () => {
            if (document.hidden || polling || pendingChat || sendingReply || deletingMsg || exitingChat || blockingChat) return;
            const controller = new AbortController();
            polling = controller;
            try {
                // 채팅방 목록 조회
                const response = await fetch(list.dataset.listUrl, {
                    headers: { Accept: 'application/json' },
                    signal: controller.signal,
                    cache: 'no-store'
                });
                if (response.status === 401 || response.redirected) {
                    clearInterval(pollTimer);
                    return;
                }
                if (!response.ok) return;
                const data = await response.json();
                if (controller.signal.aborted || !Array.isArray(data)) return;
                // 채팅방 목록 구성 및 변경 사항 확인
                const oldThreads = getThreads();
                const oldMap = new Map(oldThreads.map(thread => [thread.dataset.thread, thread]));
                let changed = false;
                const threads = data.map(chat => {
                    const chatNo = String(chat.chatNo);
                    let thread = oldMap.get(chatNo);
                    if (!thread) {
                        thread = el('button', 'msg-thread');
                        thread.type = 'button';
                        thread.dataset.thread = chatNo;
                        thread.dataset.memberNo = String(chat.memberNo);
                        thread.setAttribute('aria-pressed', 'false');
                        thread.innerHTML = '<span class="msg-avatar avatar-blue"></span><span class="msg-thread-copy"><strong></strong><span></span></span><span class="msg-thread-meta"><time></time></span>';
                    }
                    // 채팅방 차단 상태 갱신
                    thread.dataset.myBlockYn = chat.myBlockYn;
                    thread.dataset.blockedYn = chat.blockedYn;
                    const nickname = chat.nickname || '?';
                    const date = new Date(chat.lastSendDate);
                    const time = chat.lastSendDate == null || Number.isNaN(date.getTime()) ? '' : String(date.getMonth() + 1).padStart(2, '0') + '.' + String(date.getDate()).padStart(2, '0') + ' ' + String(date.getHours()).padStart(2, '0') + ':' + String(date.getMinutes()).padStart(2, '0');
                    const fields = {
                        'strong': nickname,
                        '.msg-thread-copy > span': chat.lastContent ?? '대화 내용이 없습니다.',
                        'time': time
                    };
                    for (const [selector, value] of Object.entries(fields)) {
                        const node = thread.querySelector(selector);
                        if (node.textContent !== value) {
                            node.textContent = value;
                            changed = true;
                        }
                    }
					renderThreadIcon(thread);
                    // 채팅방 목록 프로필 이미지 갱신
                    setAvatar(thread.querySelector('.msg-avatar'), chat.profileImg);
                    // 현재 대화 중인 상대방 프로필 이미지 갱신
                    if (thread === activeChat) {
                        setAvatar($('msg-chat-avatar'), chat.profileImg);
                        messages.querySelectorAll('.msg-mini').forEach(mini => setAvatar(mini, chat.profileImg));
                    }
                    // 읽지 않은 쪽지 개수 및 새 쪽지 알람 / REQ-MSG-011, REQ-MSG-012
                    let unread = thread.querySelector('.msg-unread');
                    if (!unread) {
                        unread = el('span', 'msg-unread');
                        thread.querySelector('.msg-thread-meta').append(unread);
                    }
                    const unreadCount = Number(chat.unreadCount) || 0;
                    unread.textContent = unreadCount;
                    unread.hidden = unreadCount === 0;
                    return thread;
                });
                // 채팅방 추가, 삭제 및 정렬
                if (oldThreads.length !== threads.length || threads.some((thread, index) => thread !== oldThreads[index])) {
                    const scrollTop = list.scrollTop;
                    list.replaceChildren(...threads);
                    list.scrollTop = scrollTop;
                    changed = true;
                }
                // 선택한 채팅방이 사라진 경우 초기화
                if (activeChat && !threads.includes(activeChat)) {
                    activeChat = null;
                    lastChatData = '';
					clearAttachment('msg-reply'); // 실수로 파일을 보내는 상황을 방지
                    $('msg-chat-name').textContent = '대화방을 선택해 주세요.';
                    $('msg-chat-avatar').className = 'msg-avatar avatar-blue';
                    $('msg-chat-avatar').textContent = '?';
                    reply.value = '';
                    reply.disabled = true;
                    replyBtn.disabled = true;
                    menu.disabled = true;
                    menu.setAttribute('aria-expanded', 'false');
                    options.hidden = true;
                }
                // 채팅방 개수 및 검색 결과 갱신
                if (changed) {
                    const count = document.querySelector('.msg-inbox-head .msg-count');
                    if (count) count.textContent = threads.length;
                    threadSearch.dispatchEvent(new Event('input'));
                    if (!activeChat && !threads.some(thread => thread.classList.contains('is-selected'))) {
                        messages.replaceChildren(el('p', 'msg-empty', threads.length ? '대화방을 선택해 주세요.' : '아직 대화방이 없습니다.'));
                    }
                }
                // 현재 채팅방 차단 상태 갱신
                updateBlockUI();
                // 현재 선택한 채팅방 대화 갱신
                if (activeChat && !controller.signal.aborted) {
                    await loadChatDetail(activeChat, true);
                }
            } catch (err) {
                if (err.name !== 'AbortError') console.error('채팅방 자동 갱신 오류:', err);
            } finally {
                polling = null;
            }
        }, 2000);
    }

	// 최초 채팅방 목록 첨부파일 아이콘 출력
	getThreads().forEach(renderThreadIcon);
    // 마이페이지에서 이동한 채팅방 자동 선택
    const targetChatNo = new URLSearchParams(window.location.search).get('chatNo');
    if (targetChatNo) {
        document.querySelectorAll('#msg-thread-list .msg-thread').forEach(thread => {
            if (thread.dataset.thread === targetChatNo) thread.click();
        });
    }
})();

// 쪽지함 JS 파일 하단에 추가: URL 파라미터(targetMemberNo)로 넘어온 경우 자동 선택
window.addEventListener('DOMContentLoaded', () => {
    const params = new URLSearchParams(window.location.search);
    const targetMemberNo = params.get('targetMemberNo');
    
    if (targetMemberNo) {
        // 왼쪽 채팅방 목록에서 해당 회원 번호를 가진 버튼 찾기
        const targetThread = document.querySelector(`.msg-thread[data-member-no="${targetMemberNo}"]`);
        
        if (targetThread) {
            // 기존에 만들어진 클릭 이벤트(상단 이름/프사 변경 + loadChatDetail)를 그대로 실행!
            targetThread.click();
        }
    }
});