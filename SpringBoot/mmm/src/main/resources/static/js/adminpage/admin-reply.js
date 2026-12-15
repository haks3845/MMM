let currentReplyPage = 1;

// 1. COM_STATUS = 'N' 댓글 목록 조회
function loadReplyList(page = 1) {
    currentReplyPage = page;
    const size = 10;

    const checkAll = document.getElementById('reply-check-all');
    if (checkAll) checkAll.checked = false;

    fetch(`/api/admin/replies?page=${page}&size=${size}`)
        .then(response => response.json())
        .then(data => {
            const tbody = document.getElementById('reply-tbody');
            tbody.innerHTML = '';

            if (!data.list || data.list.length === 0) {
                tbody.innerHTML = `<tr><td colspan="7" style="text-align:center; padding: 30px;">처리 대기 중인(N) 댓글이 없습니다.</td></tr>`;
                renderCommonPagination('reply-pagination', 1, 0, loadReplyList);
                return;
            }

            data.list.forEach(r => {
                // 원문 게시글이 존재하면 클릭 시 팝업 오픈, 영구 삭제된 글이면 안내 표시
                const originBoardHtml = r.boardTitle
                    ? `<a href="javascript:void(0)" onclick="openBoardPopup(${r.boardNo})" 
                          style="color: var(--text-gray); font-size: 13px; text-decoration: none;"
                          onmouseover="this.style.textDecoration='underline'" 
                          onmouseout="this.style.textDecoration='none'">${r.boardTitle}</a>`
                    : `<span style="color: #9ca3af; font-size: 13px;">(삭제된 원문 게시글)</span>`;

                const tr = `
                    <tr>
                        <td><input type="checkbox" class="reply-checkbox" value="${r.comNo}"></td>
                        <td>${r.comNo}</td>
                        <td>${r.comCon}</td>
                        <td>${originBoardHtml}</td>
                        <td>${r.nickname || '탈퇴회원'}</td>
                        <td>${r.comDate}</td>
                        <td>
                            <button class="btn btn-outline btn-sm" onclick="restoreReply(${r.comNo})">복구</button>
                            <button class="btn btn-danger btn-sm" onclick="deleteSingleReply(${r.comNo})">삭제</button>
                        </td>
                    </tr>
                `;
                tbody.insertAdjacentHTML('beforeend', tr);
            });

            // 공용 페이징 함수 호출
            renderCommonPagination('reply-pagination', data.currentPage, data.totalPages, loadReplyList);
        })
        .catch(error => console.error('댓글 목록 조회 실패:', error));
}

// 2. 댓글 복구 (COM_STATUS: 'N' -> 'Y')
function restoreReply(comNo) {
    if (!confirm(`${comNo}번 댓글을 정상 상태(Y)로 복구하시겠습니까?`)) return;

    fetch(`/api/admin/replies/${comNo}/restore`, {
        method: 'POST'
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('댓글이 복구되었습니다.');
                loadReplyList(currentReplyPage);
            } else {
                alert('댓글 복구에 실패했습니다.');
            }
        })
        .catch(error => console.error('댓글 복구 오류:', error));
}

// 3. 댓글 단건 영구 삭제
function deleteSingleReply(comNo) {
    if (!confirm(`${comNo}번 댓글을 영구 삭제하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch('/api/admin/replies', {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify([comNo])
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('댓글이 영구 삭제되었습니다.');
                loadReplyList(currentReplyPage);
            } else {
                alert('삭제에 실패했습니다.');
            }
        })
        .catch(error => console.error('댓글 삭제 오류:', error));
}

// 4. 체크박스 선택 일괄 삭제
function deleteSelectedReplies() {
    const checkedBoxes = document.querySelectorAll('.reply-checkbox:checked');
    if (checkedBoxes.length === 0) {
        alert('삭제할 댓글을 선택해 주세요.');
        return;
    }

    const comNos = Array.from(checkedBoxes).map(cb => Number(cb.value));

    if (!confirm(`선택한 ${comNos.length}개의 댓글을 영구 삭제하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch('/api/admin/replies', {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(comNos)
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('선택한 댓글이 영구 삭제되었습니다.');
                loadReplyList(currentReplyPage);
            } else {
                alert('삭제에 실패했습니다.');
            }
        })
        .catch(error => console.error('일괄 삭제 오류:', error));
}

// 5. 전체 선택 체크박스 토글
function toggleAllReplies(source) {
    const checkboxes = document.querySelectorAll('.reply-checkbox');
    checkboxes.forEach(cb => cb.checked = source.checked);
}