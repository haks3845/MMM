let currentNoticePage = 1;

// 1. 공지사항 목록 조회 (boardType = 1, 정상 상태 'Y')
function loadNoticeList(page = 1) {
    currentNoticePage = page;
    const size = 10;

    const checkAll = document.getElementById('notice-check-all');
    if (checkAll) checkAll.checked = false;

    fetch(`/api/admin/notices?page=${page}&size=${size}`)
        .then(response => response.json())
        .then(data => {
            const tbody = document.getElementById('notice-tbody');
            tbody.innerHTML = '';

            if (!data.list || data.list.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" style="text-align:center; padding: 30px;">등록된 공지사항이 없습니다.</td></tr>';
                renderCommonPagination('notice-pagination', 1, 0, loadNoticeList);
                return;
            }

            data.list.forEach(n => {
                // boardType이 2면 DR알림, 1이면 공지로 구분
                const badgeHtml = n.boardType === 2 ? '<span class="badge" style="background:#dcfce7; color:#166534;">DR알림</span>' : '<span class="badge badge-blue">공지</span>';
                const tr = `
                    <tr>
                        <td><input type="checkbox" class="notice-checkbox" value="${n.boardNo}"></td>
                        <td>${n.boardNo}</td>
						<td>${badgeHtml}</td>
                        <td>
                            <a href="javascript:void(0)" onclick="openBoardPopup(${n.boardNo})" style="color: #111827; text-decoration: none;">
                                <strong style="cursor: pointer;" onmouseover="this.style.textDecoration='underline'" onmouseout="this.style.textDecoration='none'">
                                    ${n.boardTitle}
                                </strong>
                            </a>
                        </td>
                        <td>${n.nickname || '관리자'}</td>
                        <td>${n.boardDate}</td>
                        <td>
                            <button class="btn btn-danger btn-sm" onclick="deleteSingleNotice(${n.boardNo})">삭제</button>
                        </td>
                    </tr>
                `;
                tbody.insertAdjacentHTML('beforeend', tr);
            });

            renderCommonPagination('notice-pagination', data.currentPage, data.totalPages, loadNoticeList);
        })
        .catch(error => console.error('공지 목록 조회 실패:', error));

}

// 2. 관리자 공지게시판
function openNoticeModal() {
    location.href = '/board/admin/write';
}

function closeNoticeModal() {
    document.getElementById('notice-modal').style.display = 'none';
}

// 3. 공지사항 등록 요청
function submitNotice() {
    const title = document.getElementById('notice-title').value.trim();
    const content = document.getElementById('notice-content').value.trim();

    if (!title) {
        alert('공지 제목을 입력해 주세요.');
        return;
    }
    if (!content) {
        alert('공지 내용을 입력해 주세요.');
        return;
    }

    fetch('/api/admin/notices', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            boardTitle: title,
            boardCon: content
        })
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('공지사항이 등록되었습니다.');
                closeNoticeModal();
                loadNoticeList(1);
            } else {
                alert(result.message || '공지 등록에 실패했습니다.');
            }
        })
        .catch(error => console.error('공지 등록 오류:', error));
}

// 4. 공지 단건 삭제 (기존 /api/admin/boards DELETE 재활용)
function deleteSingleNotice(boardNo) {
    if (!confirm(`${boardNo}번 공지사항을 삭제하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch('/api/admin/boards', {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify([boardNo])
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('삭제되었습니다.');
                loadNoticeList(currentNoticePage);
            } else {
                alert('삭제에 실패했습니다.');
            }
        })
        .catch(error => console.error('공지 삭제 오류:', error));
}

// 5. 체크박스 선택 일괄 삭제
function deleteSelectedNotices() {
    const checkedBoxes = document.querySelectorAll('.notice-checkbox:checked');
    if (checkedBoxes.length === 0) {
        alert('삭제할 공지사항을 선택해 주세요.');
        return;
    }

    const boardNos = Array.from(checkedBoxes).map(cb => Number(cb.value));

    if (!confirm(`선택한 ${boardNos.length}개의 공지사항을 삭제하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch('/api/admin/boards', {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(boardNos)
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('선택한 공지사항이 삭제되었습니다.');
                loadNoticeList(currentNoticePage);
            } else {
                alert('삭제에 실패했습니다.');
            }
        })
        .catch(error => console.error('일괄 삭제 오류:', error));
}

// 6. 전체 선택 체크박스 토글
function toggleAllNotices(source) {
    const checkboxes = document.querySelectorAll('.notice-checkbox');
    checkboxes.forEach(cb => cb.checked = source.checked);
}

// 체크박스 선택 공지 수정 페이지로 이동
function editSelectedNotice() {
    const checkedBoxes = document.querySelectorAll('.notice-checkbox:checked');

    if (checkedBoxes.length === 0) {
        alert('수정할 공지사항을 선택해 주세요.');
        return;
    }
    if (checkedBoxes.length > 1) {
        alert('수정은 한 번에 한 개의 공지사항만 가능합니다.');
        return;
    }

    const boardNo = checkedBoxes[0].value;
    location.href = `/board/admin/edit?boardNo=${boardNo}`;
}