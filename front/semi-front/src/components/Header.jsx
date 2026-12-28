import { useState, useEffect, useRef } from 'react';
import { SPRING_BASE_URL } from '../config/apiConfig';
import logoImg from '../assets/image/logo.png';
import menuImg from '../assets/image/menu.png';

// 헤더 구현 각 버튼의 탭이동정보밖에 안함 대부분 디자인 코드
function Header({
  currentTab,
  handleTabChange,
  loginUser,
  onOpenLogin,
  onLogout,
}) {
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    const handleClickOutside = (e) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target)) {
        setIsMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const handleMenuClick = (action) => {
    setIsMenuOpen(false);
    if (action === 'myInfo') {
      window.location.href = `${SPRING_BASE_URL}/member/mypage`;
      return;
    }
    if (action === 'faq') {
      window.location.href = `${SPRING_BASE_URL}/support/main`;
      return;
    }
    if (action === 'logout' && onLogout) onLogout();
  };

  return (
    <header className="top-bar">
      <div className="top-bar-container">
        <div className="logo" onClick={() => handleTabChange('home')}>
          <span className="logo-inner">
            <img src={logoImg} alt="RECHARGETECH 로고" className="logo-img" />
            <span className="logo-text-group">
              <span className="logo-title">RECHARGETECH</span>
              <span className="logo-subtitle">재충전 + 재테크의 스마트한 결합</span>
            </span>
          </span>
        </div>

        <nav className="nav-menu">
          <button
            type="button"
            className={`nav-item ${currentTab === 'home' ? 'active' : ''}`}
            onClick={() => handleTabChange('home')}
          >
            홈
          </button>
          <button
            type="button"
            className={`nav-item ${currentTab === 'notice' ? 'active' : ''}`}
            onClick={() => {
              window.location.href = `${SPRING_BASE_URL}/notice/list`;
            }}
          >
            공지 및 DR알람
          </button>
          <button
            type="button"
            className={`nav-item ${currentTab === 'free' ? 'active' : ''}`}
            onClick={() => {
              window.location.href = `${SPRING_BASE_URL}/board/list`;
            }}
          >
            게시판
          </button>
          <button
            type="button"
            className={`nav-item ${currentTab === 'map' ? 'active' : ''}`}
            onClick={() => handleTabChange('map')}
          >
            지도
          </button>
        </nav>

        <div className="user-menu" style={{ alignItems: 'center' }}>
          {loginUser ? (
            <div ref={dropdownRef} style={{ position: 'relative', display: 'flex', alignItems: 'center', gap: '12px' }}>
              <span style={{ color: '#0284c7', fontSize: '14px', fontWeight: '700' }}>
                {loginUser.nickName}님
              </span>

              <button
                type="button"
                onClick={() => setIsMenuOpen(!isMenuOpen)}
                style={{
                  background: isMenuOpen ? '#e0f2fe' : '#f8fbff',
                  border: '1px solid #bae6fd',
                  borderRadius: '8px',
                  padding: '6px',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  transition: 'background-color 0.2s',
                }}
              >
                <img src={menuImg} alt="메뉴" style={{ width: '24px', height: '24px', objectFit: 'contain' }} />
              </button>

              {isMenuOpen && (
                <div
                  style={{
                    position: 'absolute',
                    top: '46px',
                    right: 0,
                    width: '150px',
                    backgroundColor: '#ffffff',
                    border: '1px solid #bae6fd',
                    borderRadius: '10px',
                    boxShadow: '0 8px 20px rgba(2, 132, 199, 0.14)',
                    padding: '6px',
                    zIndex: 200,
                    display: 'flex',
                    flexDirection: 'column',
                    gap: '4px',
                  }}
                >
                  <button
                    type="button"
                    onClick={() => handleMenuClick('myInfo')}
                    style={dropdownItemStyle}
                    onMouseEnter={(e) => {
                      e.target.style.backgroundColor = '#f0f9ff';
                    }}
                    onMouseLeave={(e) => {
                      e.target.style.backgroundColor = 'transparent';
                    }}
                  >
                    내 정보
                  </button>
                  <button
                    type="button"
                    onClick={() => handleMenuClick('faq')}
                    style={dropdownItemStyle}
                    onMouseEnter={(e) => {
                      e.target.style.backgroundColor = '#f0f9ff';
                    }}
                    onMouseLeave={(e) => {
                      e.target.style.backgroundColor = 'transparent';
                    }}
                  >
                    고객센터
                  </button>
                  <div style={{ height: '1px', backgroundColor: '#e0f2fe', margin: '2px 0' }} />
                  <button
                    type="button"
                    onClick={() => handleMenuClick('logout')}
                    style={{ ...dropdownItemStyle, color: '#dc2626' }}
                    onMouseEnter={(e) => {
                      e.target.style.backgroundColor = '#fef2f2';
                    }}
                    onMouseLeave={(e) => {
                      e.target.style.backgroundColor = 'transparent';
                    }}
                  >
                    로그아웃
                  </button>
                </div>
              )}
            </div>
          ) : (
            <>
              <button
                type="button"
                className="btn-login"
                onClick={() => {
                  window.location.href = `${SPRING_BASE_URL}/member/login`;
                }}
              >
                로그인
              </button>
              <button
                type="button"
                className="btn-signup"
                onClick={() => {
                  window.location.href = `${SPRING_BASE_URL}/member/signup`;
                }}
              >
                회원가입
              </button>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

const dropdownItemStyle = {
  width: '100%',
  padding: '10px 12px',
  background: 'transparent',
  border: 'none',
  borderRadius: '6px',
  color: '#0f172a',
  fontSize: '14px',
  fontWeight: '600',
  textAlign: 'left',
  cursor: 'pointer',
  transition: 'background-color 0.15s',
};

export default Header;