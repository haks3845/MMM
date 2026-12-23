let currentBoardPage = 1;

// 1. STATUS = 'N' 게시글 목록 조회
function loadBoardList(page = 1) {
    currentBoardPage = page;
    const size = 10;
    const filterEl = document.getElementById('board-category-filter');
    const boardCategory = filterEl ? filterEl.value : 0;
    const checkAll = document.getElementById('board-check-all');
    if (checkAll) checkAll.checked = false;
    fetch(`/api/admin/boards?page=${page}&size=${size}&boardCategory=${boardCategory}`)
        .then(response => response.json())
        .then(data => {
            const tbody = document.getElementById('board-tbody');
            tbody.innerHTML = '';
            if (!data.list || data.list.length === 0) {
                tbody.innerHTML = `<tr><td colspan="8" style="text-align:center; padding: 30px;">처리 대기 중인(N) 게시글이 없습니다.</td></tr>`;
                renderCommonPagination('board-pagination', 1, 0, loadBoardList);
                return;
            }

			data.list.forEach(b => {
			    let categoryBadge = '';
			    if (b.boardType === 1) {
			        categoryBadge = `<span class="badge badge-blue">공지</span>`;
			    } else if (b.boardType === 2) {
			        categoryBadge = `<span class="badge badge-green">DR알림</span>`;
			    } else {
			        categoryBadge = `<span class="badge badge-gray">자유</span>`;
			    }
			    const replySpan = b.replyCount > 0 ? `<span style="color: var(--primary-blue); font-size: 12px;">[${b.replyCount}]</span>` : '';
			    const tr = `
			        <tr>
			            <td><input type="checkbox" class="board-checkbox" value="${b.boardNo}"></td>
			            <td>${b.boardNo}</td>
			            <td>${categoryBadge}</td>
			            <td>
			                <span class="admin-cell-text" title="${escapeAdminText(b.boardTitle)}">
			                    <a href="javascript:void(0)" onclick="openBoardPopup(${b.boardNo})" style="color: #111827; text-decoration: none;">
			                        <strong>${escapeAdminText(b.boardTitle)}</strong>
			                    </a>
			                    ${replySpan}
			                </span>
			            </td>
			            <td title="${escapeAdminText(b.boardCon)}">${escapeAdminText(b.boardCon || '-')}</td>
			            <td title="${escapeAdminText(b.nickname)}">${escapeAdminText(b.nickname || '탈퇴회원')}</td>
			            <td>${escapeAdminText(b.boardDate)}</td>
			            <td>
			                <button class="btn btn-outline btn-sm" onclick="restoreBoard(${b.boardNo})">복구</button>
			                <button class="btn btn-danger btn-sm" onclick="deleteSingleBoard(${b.boardNo})">삭제</button>
			            </td>
			        </tr>
			    `;
			    tbody.insertAdjacentHTML('beforeend', tr);
			});

            // 공용 페이징 함수 호출
            renderCommonPagination('board-pagination', data.currentPage, data.totalPages, loadBoardList);
        })
        .catch(error => console.error('게시글 목록 조회 실패:', error));
}

// 2. 게시글 복구 (STATUS: 'N' -> 'Y')
function restoreBoard(boardNo) {
    if (!confirm(`${boardNo}번 게시글을 정상 상태(Y)로 복구하시겠습니까?`)) return;

    fetch(`/api/admin/boards/${boardNo}/restore`, {
        method: 'POST'
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('게시글이 복구되었습니다.');
                loadBoardList(currentBoardPage);
            } else {
                alert('복구에 실패했습니다.');
            }
        })
        .catch(error => console.error('게시글 복구 오류:', error));
}

// 3. 게시글 단건 영구 삭제
function deleteSingleBoard(boardNo) {
    if (!confirm(`${boardNo}번 게시글을 영구 삭제하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch('/api/admin/boards', {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify([boardNo])
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('영구 삭제되었습니다.');
                loadBoardList(currentBoardPage);
            } else {
                alert('삭제에 실패했습니다.');
            }
        })
        .catch(error => console.error('게시글 삭제 오류:', error));
}

// 4. 체크박스 선택 일괄 삭제
function deleteSelectedBoards() {
    const checkedBoxes = document.querySelectorAll('.board-checkbox:checked');
    if (checkedBoxes.length === 0) {
        alert('삭제할 게시글을 선택해 주세요.');
        return;
    }

    const boardNos = Array.from(checkedBoxes).map(cb => Number(cb.value));

    if (!confirm(`선택한 ${boardNos.length}개의 게시글을 영구 삭제하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch('/api/admin/boards', {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(boardNos)
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('선택한 게시글이 영구 삭제되었습니다.');
                loadBoardList(currentBoardPage);
            } else {
                alert('삭제에 실패했습니다.');
            }
        })
        .catch(error => console.error('일괄 삭제 오류:', error));
}

// 5. 전체 선택 체크박스 토글
function toggleAllBoards(source) {
    const checkboxes = document.querySelectorAll('.board-checkbox');
    checkboxes.forEach(cb => cb.checked = source.checked);
}

// 6. 삭제글 열람
function openBoardPopup(boardNo) {
    const url = `/board/detail?boardNo=${boardNo}&isPopup=true`;
    window.open(url, 'boardDetailPopup', 'width=900,height=750,scrollbars=yes,resizable=yes');
}