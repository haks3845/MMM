/* 쪽지 화면 전용 JS. 실제 회원 검색만 서버와 연결하고 예시 대화는 브라우저에서만 처리합니다. */
(() => {
    'use strict';
    const $ = (id) => document.getElementById(id);
    const el = (tag, className, value) => {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (value !== undefined) node.textContent = value;
        return node;
    };
    const list = $('msg-thread-list');
    if (list) {
        const messages = $('msg-messages');
        const initial = messages.innerHTML; // 개발자가 작성한 고정 예시 마크업만 보관
        const threads = Array.from(list.querySelectorAll('.msg-thread'));
        const menu = $('msg-chat-menu'), options = $('msg-chat-options');
        function closeMenu() { options.hidden = true; menu.setAttribute('aria-expanded','false'); }
        menu.addEventListener('click', () => {
            options.hidden = !options.hidden;
            menu.setAttribute('aria-expanded', String(!options.hidden));
        });
        document.addEventListener('click', e => { if (!options.contains(e.target) && !menu.contains(e.target)) closeMenu(); });
        document.addEventListener('keydown', e => { if(e.key === 'Escape') closeMenu(); });
        list.addEventListener('click', e => {
            const selected = e.target.closest('.msg-thread');
            if (!selected) return;
            threads.forEach(thread => { const active = thread === selected; thread.classList.toggle('is-selected',active); thread.setAttribute('aria-pressed',String(active)); });
            const avatar = selected.querySelector('.msg-avatar');
            const name = selected.querySelector('strong').textContent;
            $('msg-chat-name').textContent = name;
            $('msg-chat-avatar').className = avatar.className;
            $('msg-chat-avatar').textContent = avatar.textContent;
            if (selected.dataset.thread === '0') { messages.innerHTML = initial; }
            else {
                const date = el('div','msg-date'); date.append(el('span','', '예시 대화'));
                const row = el('div','msg-bubble-row');
                row.append(el('span',avatar.className+' msg-mini',avatar.textContent),el('div','msg-bubble',selected.querySelector('.msg-thread-copy > span').textContent),el('time','',selected.querySelector('time').textContent));
                messages.replaceChildren(date,row);
            }
            $('msg-reply').value = ''; closeMenu(); messages.scrollTop = messages.scrollHeight;
        });
        $('msg-thread-search').addEventListener('input', e => {
            const keyword = e.target.value.trim().toLocaleLowerCase();
            let count = 0;
            threads.forEach(thread => { thread.hidden = !thread.textContent.toLocaleLowerCase().includes(keyword); if (!thread.hidden) count++; });
            $('msg-thread-empty').hidden = count !== 0;
        });
        messages.scrollTop = messages.scrollHeight;
    }
    const form = $('msg-recipient-form');
    if (!form) return;
    const keyword = $('msg-keyword'), results = $('msg-search-results'), status = $('msg-search-status');
    const selectedBox = $('msg-selected'), selectedNo = $('msg-recipient-no');
    let pending = null;
    function clearRecipient() {
        selectedNo.value = ''; selectedBox.hidden = true;
        $('msg-selected-name').textContent = ''; $('msg-selected-id').textContent = '';
        results.querySelectorAll('.msg-result').forEach(button => { button.classList.remove('is-selected'); button.setAttribute('aria-pressed','false'); });
    }
    $('msg-clear-recipient').addEventListener('click', clearRecipient);
    keyword.addEventListener('input', () => {
        if (pending) { pending.abort(); pending = null; }
        results.replaceChildren(); results.hidden = true;
        status.textContent = '닉네임 또는 아이디로 회원을 검색할 수 있습니다.';
    });
    form.addEventListener('submit', async e => {
        e.preventDefault();
        if (pending) pending.abort();
        results.replaceChildren(); results.hidden = true;
        const value = keyword.value.trim();
        if (!value) { pending = null; status.textContent = '검색어를 입력해 주세요.'; keyword.focus(); return; }
        const controller = new AbortController(); pending = controller;
        status.textContent = '회원 검색 중…';
        try {
            const url = new URL(form.dataset.searchUrl, location.href);
            url.searchParams.set('keyword', value);
            const response = await fetch(url, {headers:{Accept:'application/json'},signal:controller.signal,credentials:'same-origin'});
            if (response.status === 401 || response.status === 403 || response.redirected) throw new Error('로그인 상태를 확인해 주세요.');
            if (!response.ok) throw new Error('회원 검색에 실패했습니다. 다시 시도해 주세요.');
            const data = await response.json();
            if (pending !== controller) return;
            if (!Array.isArray(data)) throw new Error('회원 검색 응답을 확인해 주세요.');
            const members = data.filter(m => m && m.memberNo != null && typeof m.nickname === 'string' && typeof m.memberId === 'string');
            status.textContent = members.length ? `검색 결과 ${members.length}명` : '검색 결과가 없습니다.';
            members.forEach(member => {
                const button = el('button','msg-result'); button.type = 'button';
                const active = String(member.memberNo) === selectedNo.value;
                button.classList.toggle('is-selected',active); button.setAttribute('aria-pressed',String(active));
                const avatar = el('span','msg-avatar avatar-blue',Array.from(member.nickname)[0] || '?');
                const copy = el('span','msg-result-copy'); copy.append(el('strong','',member.nickname),el('small','',member.memberId));
                button.append(avatar,copy,el('span','msg-result-action','선택'));
                button.addEventListener('click', () => {
                    clearRecipient(); selectedNo.value = String(member.memberNo);
                    $('msg-selected-name').textContent = member.nickname;
                    $('msg-selected-id').textContent = member.memberId;
                    selectedBox.hidden = false;
                    button.classList.add('is-selected'); button.setAttribute('aria-pressed','true');
                });
                results.append(button);
            });
            results.hidden = !members.length;
        } catch (err) {
            if (err.name !== 'AbortError' && pending === controller) status.textContent = err.message || '검색 중 오류가 발생했습니다.';
        } finally { if (pending === controller) pending = null; }
    });
})();
