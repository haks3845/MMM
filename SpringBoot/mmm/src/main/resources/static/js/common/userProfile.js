document.addEventListener('click', function(e) {
    const target = e.target.closest('.js-user-profile');
    if (!target) return;

    e.stopPropagation();

    const memberNo = target.dataset.memberNo;
    if (!memberNo) {
        console.warn('memberNo가 지정되지 않았습니다.');
        return;
    }

    openUserProfile(memberNo);
});

async function openUserProfile(memberNo) {
    const modal = document.getElementById('globalProfileModal');
	
    if (!modal) return;

    try {
        // memberNo로 조회하도록 수정
        const res = await fetch(`/api/member/profile?memberNo=${encodeURIComponent(memberNo)}`);
        if (!res.ok) throw new Error('프로필 조회 실패');
		
        const data = await res.json();
		const actionBtn = document.getElementById('btnProfileSendMsg');
		const loginMemberNo = modal.dataset.loginMemberNo;

		actionBtn.innerHTML = `<i class="fa-regular fa-envelope"></i> 쪽지 보내기`;
		actionBtn.style.backgroundColor = '#228be6';
		actionBtn.onclick = function() {
		    if (!loginMemberNo) {
		        alert('로그인이 필요한 서비스입니다.');
		        location.href = '/member/login';
		        return;
		    }
			
		    if (data.existingChatNo && data.existingChatNo > 0) {
		        // 1) 채팅한 적이 있는 경우 -> 기존 채팅방으로 이동
		        location.href = `/msg/list?targetMemberNo=${data.memberNo}`;
		    } else {
		        // 2) 채팅한 적이 없는 경우 -> 새 쪽지 페이지로 이동 (검색창에 닉네임 전달)
		        location.href = `/msg/write?targetMemberNo=${data.memberNo}&keyword=${encodeURIComponent(data.nickname)}`;
		    }
		};
		
        document.getElementById('modalUserNickname').textContent = data.nickname;
        document.getElementById('modalUserIntro').textContent = data.profile || '등록된 소개글이 없습니다.';
        document.getElementById('modalUserRegDate').textContent = data.enrollDate || '-';
        document.getElementById('modalUserPostCount').textContent = data.postCount;
        document.getElementById('modalUserReplyCount').textContent = data.replyCount;	

		const avatarBox = document.querySelector('.profile-avatar-circle');
		const defaultSrc = '/images/profile_default.png';
		const imgSrc = (data.profileImg && data.profileImg.trim() !== '') ? data.profileImg : defaultSrc;

		avatarBox.innerHTML = `<img src="${imgSrc}" alt="프로필 이미지" style="width:100%; height:100%; object-fit:cover;">`;

		// 이미지 파일이 깨졌을 경우(404) 디폴트 프사로 안전하게 대체 (무한 루프 방지 포함)
		avatarBox.querySelector('img').onerror = function() {
		    this.onerror = null;
		    this.src = defaultSrc;
		};
		
        const adminBadge = document.getElementById('modalUserAdminBadge');
        adminBadge.style.display = (data.isAdmin === 'Y') ? 'inline-block' : 'none';

        modal.style.display = 'flex';
    } catch (err) {
        console.error(err);
        alert('회원 정보를 불러올 수 없습니다.');
    }
}

function closeUserProfile() {
    const modal = document.getElementById('globalProfileModal');
    if (modal) modal.style.display = 'none';
}
