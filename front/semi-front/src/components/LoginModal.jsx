import { useState } from 'react';

// 리액트에서 로그인을 페이지 변경이 아닌 모달로 구현
function LoginModal({ isOpen, onClose, onLoginSuccess }) {
  const [memberId, setMemberId] = useState('');
  const [memberPw, setMemberPw] = useState('');
  const [errorMsg, setErrorMsg] = useState('');

  if (!isOpen) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');

    try {
      const response = await fetch('/mmm/api/member/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ memberId, memberPw }),
      });

      if (response.ok) {
        const userData = await response.json();
        onLoginSuccess(userData);
        setMemberId('');
        setMemberPw('');
        onClose();
      } else {
        const msg = await response.text();
        setErrorMsg(msg || '로그인에 실패했습니다.');
      }
    } catch (error) {
      console.error('로그인 요청 에러:', error);
      setErrorMsg('서버와 통신 중 오류가 발생했습니다.');
    }
  };

  return (
    <div style={{
      position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
      backgroundColor: 'rgba(0, 0, 0, 0.7)', display: 'flex',
      alignItems: 'center', justifyContent: 'center', zIndex: 1000
    }}>
      <div style={{
        backgroundColor: '#131c31', border: '1px solid #334155',
        borderRadius: '16px', padding: '32px', width: '380px',
        boxShadow: '0 10px 25px rgba(0, 0, 0, 0.5)', color: '#fff'
      }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '24px' }}>
          <h3 style={{ fontSize: '20px', fontWeight: '700', color: '#facc15' }}>RECHARGETECH 로그인</h3>
          <button onClick={onClose} style={{ background: 'none', border: 'none', color: '#94a3b8', fontSize: '20px', cursor: 'pointer' }}>✕</button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
          <div>
            <label style={{ display: 'block', fontSize: '13px', color: '#cbd5e1', marginBottom: '6px' }}>아이디</label>
            <input
              type="text"
              value={memberId}
              onChange={(e) => setMemberId(e.target.value)}
              placeholder="아이디를 입력하세요"
              required
              style={{
                width: '100%', padding: '12px', borderRadius: '8px',
                border: '1px solid #334155', backgroundColor: '#0f172a', color: '#fff'
              }}
            />
          </div>

          <div>
            <label style={{ display: 'block', fontSize: '13px', color: '#cbd5e1', marginBottom: '6px' }}>비밀번호</label>
            <input
              type="password"
              value={memberPw}
              onChange={(e) => setMemberPw(e.target.value)}
              placeholder="비밀번호를 입력하세요"
              required
              style={{
                width: '100%', padding: '12px', borderRadius: '8px',
                border: '1px solid #334155', backgroundColor: '#0f172a', color: '#fff'
              }}
            />
          </div>

          {errorMsg && <p style={{ color: '#f87171', fontSize: '13px' }}>{errorMsg}</p>}

          <button type="submit" style={{
            marginTop: '8px', padding: '12px', borderRadius: '8px', border: 'none',
            backgroundColor: '#facc15', color: '#0f172a', fontSize: '15px', fontWeight: '700', cursor: 'pointer'
          }}>
            로그인
          </button>
        </form>
      </div>
    </div>
  );
}

export default LoginModal;