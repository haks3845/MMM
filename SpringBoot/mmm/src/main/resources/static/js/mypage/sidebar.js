// 회원 탈퇴 모달 열기
const openWithdrawModal = () => {
    const modal = document.getElementById('withdrawModal');
    const input = document.getElementById('withdrawPasswordInput');
    const errorMsg = document.getElementById('withdrawErrorMsg');

    if (input) input.value = '';
    if (errorMsg) errorMsg.textContent = '';
    if (modal) {
        modal.style.display = 'flex';
        setTimeout(() => input && input.focus(), 50);
    }
};

// 회원 탈퇴 모달 닫기
const closeWithdrawModal = () => {
    const modal = document.getElementById('withdrawModal');
    if (modal) modal.style.display = 'none';
};

// 비밀번호 검증 및 탈퇴 API 호출
const submitWithdraw = () => {
    const input = document.getElementById('withdrawPasswordInput');
    const errorMsg = document.getElementById('withdrawErrorMsg');
    const password = input ? input.value : '';

    if (!password.trim()) {
        errorMsg.textContent = '비밀번호를 입력해 주세요.';
        input.focus();
        return;
    }

    const params = new URLSearchParams();
    params.append('password', password);

    fetch('/api/member/withdraw', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
        },
        body: params
    })
        .then(async res => {
            const data = await res.json();
            if (!res.ok || !data.success) {
                throw new Error(data.message || '회원 탈퇴 처리에 실패했습니다.');
            }
            closeWithdrawModal();
            alert(data.message || '회원 탈퇴가 완료되었습니다.');
            window.location.href = '/';
        })
        .catch(err => {
            errorMsg.textContent = err.message || '오류가 발생했습니다.';
            input.value = '';
            input.focus();
        });
};
