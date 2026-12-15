// 탭별 상단 제목 및 설명 데이터
const tabMeta = {
    'tab-stats': {
        title: '통계 및 현황',
        desc: '사이트 방문자, 회원 증가 추이 및 커뮤니티 활동 현황을 한눈에 확인하세요.'
    },
    'tab-users': {
        title: '회원 관리',
        desc: '전체 회원의 등급 변경, 활동 정지 및 계정 상태를 관리합니다.'
    },
    'tab-posts': {
        title: '게시글 관리',
        desc: '비활성(N) 처리된 게시글을 조회하여 복구하거나 영구 삭제할 수 있습니다.'
    },
    'tab-comments': {
        title: '댓글 관리',
        desc: '사용자들이 작성한 최신 댓글을 모니터링하고 부적절한 댓글을 삭제합니다.'
    },
    'tab-notice': {
        title: '공지게시글 관리',
        desc: '공지 및 DR알람 게시판에 노출될 공지사항을 작성하고 관리합니다.'
    }

};

// 공용 페이징 버튼 렌더링 (회원, 게시글, 댓글 공용)
function renderCommonPagination(elementId, currentPage, totalPages, onPageClick) {
    const paginationEl = document.getElementById(elementId);
    if (!paginationEl) return;
    paginationEl.innerHTML = '';

    if (totalPages <= 1) return;

    const blockSize = 10;
    const startPage = Math.floor((currentPage - 1) / blockSize) * blockSize + 1;
    const endPage = Math.min(startPage + blockSize - 1, totalPages);

    // 이전(<) 버튼
    const prevBtn = document.createElement('button');
    prevBtn.className = 'page-btn';
    prevBtn.innerHTML = '&lt;';
    prevBtn.disabled = (currentPage === 1);
    prevBtn.onclick = () => onPageClick(currentPage - 1);
    paginationEl.appendChild(prevBtn);

    // 페이지 번호 버튼
    for (let i = startPage; i <= endPage; i++) {
        const pageBtn = document.createElement('button');
        pageBtn.className = 'page-btn' + (i === currentPage ? ' active' : '');
        pageBtn.textContent = i;
        pageBtn.onclick = () => onPageClick(i);
        paginationEl.appendChild(pageBtn);
    }

    // 다음(>) 버튼
    const nextBtn = document.createElement('button');
    nextBtn.className = 'page-btn';
    nextBtn.innerHTML = '&gt;';
    nextBtn.disabled = (currentPage === totalPages);
    nextBtn.onclick = () => onPageClick(currentPage + 1);
    paginationEl.appendChild(nextBtn);
}

// 사이드바 탭 클릭 이벤트
document.addEventListener('DOMContentLoaded', () => {
    const menuItems = document.querySelectorAll('.menu-item');
    const sections = document.querySelectorAll('.tab-section');
    const mainTitle = document.getElementById('main-title');
    const mainDesc = document.getElementById('main-desc');

    menuItems.forEach(item => {
        item.addEventListener('click', () => {
            menuItems.forEach(m => m.classList.remove('active'));
            item.classList.add('active');

            const targetId = item.getAttribute('data-target');
            sections.forEach(sec => sec.classList.remove('active'));
            document.getElementById(targetId).classList.add('active');

            mainTitle.textContent = tabMeta[targetId].title;
            mainDesc.textContent = tabMeta[targetId].desc;

            // 탭 전환 시 해당 탭 데이터 로드
            if (targetId === 'tab-users' && typeof loadMemberList === 'function') loadMemberList(1);
            if (targetId === 'tab-posts' && typeof loadBoardList === 'function') loadBoardList(1);
            if (targetId === 'tab-comments' && typeof loadReplyList === 'function') loadReplyList(1);
            if (targetId === 'tab-notice' && typeof loadNoticeList === 'function') loadNoticeList(1);
        });
    });
});
