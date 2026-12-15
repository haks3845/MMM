let currentMemberPage = 1;

// 1. 회원 목록 조회
function loadMemberList(page = 1) {
    currentMemberPage = page;
    const size = 10;

    const filterEl = document.getElementById('member-filter');
    const filter = filterEl ? filterEl.value : 'all';

    fetch(`/api/admin/allmembers?page=${page}&size=${size}&filter=${filter}`)
        .then(response => response.json())
        .then(data => {
            const totalEl = document.getElementById('total-member-count');
            if (totalEl) totalEl.textContent = data.totalCount;

            const tbody = document.getElementById('member-tbody');
            tbody.innerHTML = '';

            data.list.forEach(m => {
                const isAdmin = (m.isAdmin === 'Y' || m.isAdmin === 'ADMIN');
                const accountId = m.memberId ? m.memberId : m.email;

                let statusBadge = '';
                let manageButtons = '';

                if (isAdmin) {
                    statusBadge = `<span class="badge badge-blue">관리자</span>`;
                    manageButtons = `<button class="btn btn-outline btn-sm" disabled>변경불가</button>`;
                } else if (m.status === 'N') {
                    statusBadge = `<span class="badge badge-red">정지</span>`;
                    manageButtons = `
                        <button class="btn btn-outline btn-sm" onclick="changeMemberStatus(${m.memberNo}, 'Y', '정지 해제')">해제</button>
                        <button class="btn btn-danger btn-sm" onclick="kickMember(${m.memberNo}, '${m.nickname}')">강퇴</button>
                    `;
                } else {
                    statusBadge = `<span class="badge badge-green">정상</span>`;
                    manageButtons = `
                        <button class="btn btn-outline btn-sm" onclick="changeMemberStatus(${m.memberNo}, 'N', '정지')">정지</button>
                        <button class="btn btn-danger btn-sm" onclick="kickMember(${m.memberNo}, '${m.nickname}')">강퇴</button>
                    `;
                }

                const tr = `
                    <tr>
                        <td>${m.memberNo}</td>
                        <td>${accountId}</td>
                        <td><strong>${m.nickname}</strong></td>
                        <td>
                            <select style="padding: 4px 8px; font-size: 12px;" onchange="changeMemberRole(${m.memberNo}, this)">
                                <option value="N" ${!isAdmin ? 'selected' : ''}>일반회원</option>
                                <option value="Y" ${isAdmin ? 'selected' : ''}>관리자</option>
                            </select>
                        </td>
                        <td>${m.enrollDate}</td>
                        <td>${m.boardCount} / ${m.replyCount}</td>
                        <td>${statusBadge}</td>
                        <td>${manageButtons}</td>
                    </tr>
                `;
                tbody.insertAdjacentHTML('beforeend', tr);
            });

            // 공용 페이징 함수 호출
            renderCommonPagination('member-pagination', data.currentPage, data.totalPages, loadMemberList);
        })
        .catch(error => console.error('회원 목록 조회 실패:', error));
}

// 2. 회원 정지 / 해제 요청 (UPDATE: 'Y' <-> 'N')
function changeMemberStatus(memberNo, newStatus, actionName) {
    if (!confirm(`정말 이 회원을 '${actionName}' 처리하시겠습니까?`)) return;

    fetch(`/api/admin/members/${memberNo}/status`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: newStatus })
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert(`${actionName} 처리가 완료되었습니다.`);
                loadMemberList(currentMemberPage);
            } else {
                alert(`${actionName} 처리에 실패했습니다.`);
            }
        })
        .catch(error => console.error('상태 변경 오류:', error));
}

// 3. 회원 강퇴 요청 (DELETE: DB 완전 삭제)
function kickMember(memberNo, nickname) {
    if (!confirm(`정말 '${nickname}' 회원을 강퇴(영구 삭제) 처리하시겠습니까?\n삭제 후에는 복구할 수 없습니다.`)) return;

    fetch(`/api/admin/members/${memberNo}`, {
        method: 'DELETE'
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('강퇴(삭제) 처리가 완료되었습니다.');
                loadMemberList(currentMemberPage);
            } else {
                alert('강퇴 처리에 실패했습니다.');
            }
        })
        .catch(error => console.error('강퇴 처리 오류:', error));
}

// 4. 권한(등급) 변경 요청
function changeMemberRole(memberNo, selectEl) {
    const newRole = selectEl.value;
    const roleName = newRole === 'Y' ? '관리자' : '일반회원';

    if (!confirm(`해당 회원의 권한을 '${roleName}'(으)로 변경하시겠습니까?`)) {
        loadMemberList(currentMemberPage);
        return;
    }

    fetch(`/api/admin/members/${memberNo}/role`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ isAdmin: newRole })
    })
        .then(response => response.json())
        .then(result => {
            if (result.success) {
                alert('권한이 변경되었습니다.');
                loadMemberList(currentMemberPage);
            } else {
                alert('권한 변경에 실패했습니다.');
            }
        })
        .catch(error => console.error('권한 변경 오류:', error));
}
