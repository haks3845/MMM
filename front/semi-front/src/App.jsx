// state, effect 사용을 위해 임포트
import { useState, useEffect } from 'react';
import { SPRING_BASE_URL } from './config/apiConfig';
import './App.css';

// 분할되어있는 컴포넌트 사용을 위해 임포트
import Header from './components/Header';
import LoginModal from './components/LoginModal';
import EnergyNewsBriefing from './components/EnergyNewsBriefing';

// 분할되어있는 html 페이지 사용을 위해 임포트
import DrGuidePage from './pages/DrGuidePage';
import MapPage from './pages/MapPage';

// assets 폴더에 담아둔 이미지도 임포트
import mainImg1 from './assets/image/mainpageimg1.jpg';
import mainImg2 from './assets/image/mainpageimg2.jpg';
import mainImg3 from './assets/image/mainpageimg3.jpg';
import mainImg4 from './assets/image/mainpageimg4.png';

// 이미지 순서출력을 위한 배열화
const HERO_IMAGES = [mainImg1, mainImg2, mainImg3, mainImg4];
// 뉴스 검색 키워드
const CATEGORY_LABEL = { DR: '수요반응', SAVING: '전기절약' };

// 날짜가 오늘이면 날짜대신 오늘이라고 바꿔주는 포맷
const formatPubDate = (pubDate) => {
  const d = new Date(pubDate);
  if (isNaN(d.getTime())) return '';
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  if (d.toDateString() === new Date().toDateString()) return `오늘 ${hh}:${mm}`;
  return `${d.getMonth() + 1}/${d.getDate()} ${hh}:${mm}`;
};

function App() {
  // 현재 리액트가 지원하는 페이지는 지도와 홈만 있음 새로고침시 위치 유지를 위한 state
  const [currentTab, setCurrentTab] = useState(
    window.location.pathname === '/map' ? 'map' : 'home'
  );
  // 각종 상태값 state
  const [loginUser, setLoginUser] = useState(null);
  const [isLoginModalOpen, setIsLoginModalOpen] = useState(false);
  const [authChecked, setAuthChecked] = useState(false);
  const [newsList, setNewsList] = useState([]);
  const [discussionDraft, setDiscussionDraft] = useState(null);
  const [heroIdx, setHeroIdx] = useState(0);
  const [newsLoading, setNewsLoading] = useState(true);

  // 탭 변경 + 브라우저 주소창 URL 동기화 함수
  const handleTabChange = (tab) => {
    setCurrentTab(tab);

    // 탭에 맞춰 브라우저 주소창 경로도 변경 (새로고침 안 됨)
    const nextPath = tab === 'map' ? '/map' : '/';
    if (window.location.pathname !== nextPath) {
      window.history.pushState(null, '', nextPath);
    }
  };

  useEffect(() => {
    const restoreLogin = async () => {
      try {
        // 부트에 가서 로그인한 정보 달라고함(부트나 리액트나 로그인 한 정보를 공유하려고)
        const res = await fetch('/mmm/api/member/me', { credentials: 'include' });
        if (res.ok) setLoginUser(await res.json());
      } catch (e) {
        console.error('로그인 상태 확인 실패:', e);
      } finally {
        setAuthChecked(true);
      }
    };

    // 일일 뉴스 달라고 fetch날림
    const fetchNews = async () => {
      try {
        const res = await fetch('/mmm/api/news/main');
        if (res.ok) {
          const data = await res.json();
          const mapped = (Array.isArray(data) ? data : []).map((n, idx) => ({
            id: idx,
            category: CATEGORY_LABEL[n.category] ?? n.category,
            title: n.title,
            source: '네이버 뉴스',
            publishedAt: formatPubDate(n.pubDate),
            summary: n.description,
            url: n.link,
          }));
          setNewsList(mapped);
        }
      } catch (e) {
        console.error('전력 뉴스 조회 실패:', e);
      } finally {
        setNewsLoading(false);
      }
    };

    restoreLogin();
    fetchNews();
  }, []);

  // 4초마다 이미지 페이드 인아웃
  useEffect(() => {
    if (HERO_IMAGES.length <= 1) return;
    const timer = setInterval(() => {
      setHeroIdx((prev) => (prev + 1) % HERO_IMAGES.length);
    }, 4000);

    return () => clearInterval(timer);
  }, []);

  // 부트로 로그아웃 요청 전달
  const handleLogout = async () => {
    try {
      await fetch('/mmm/api/member/logout', {
        method: 'POST',
        credentials: 'include',
      });
    } catch (e) {
      console.error('로그아웃 요청 실패:', e);
    }
    setLoginUser(null);
    //alert('로그아웃 되었습니다.');
  };

  // 보류된 기능 - 뉴스 퍼다가 게시글 쓰기
  const handleDiscussNews = (newsItem) => {
    setDiscussionDraft({
      title: `[토론] ${newsItem.title}`,
      content: `관련 기사: ${newsItem.title} (${newsItem.source}, ${newsItem.publishedAt})\n원문 링크: ${newsItem.url}\n\n내 의견:\n`,
      sourceNews: newsItem,
    });
    handleTabChange('free');
  };

  if (!authChecked) return null;

  return (
    <div className="App">
      <Header
        currentTab={currentTab}
        handleTabChange={handleTabChange}
        loginUser={loginUser}
        onOpenLogin={() => setIsLoginModalOpen(true)}
        onLogout={handleLogout}
      />

      <main className="content-body">
        {currentTab === 'home' && (
          <>
            <section className="home-hero">
              {/* 배경 이미지 슬라이더 레이어 */}
              <div className="hero-bg-slider" aria-hidden="true">
                {HERO_IMAGES.map((imgUrl, index) => (
                  <div
                    key={index}
                    className={`hero-bg-slide ${index === heroIdx ? 'active' : ''}`}
                    style={{ backgroundImage: `url(${imgUrl})` }}
                  />
                ))}
                <div className="hero-bg-overlay" />
              </div>

              <div className="hero-content">
                <span className="hero-badge">RECHARGETECH · 스마트 에너지 리워드 커뮤니티</span>
                <h1 className="hero-slogan">
                  More Save, <span className="hero-highlight">More Money</span>
                </h1>
                <p className="hero-desc">
                  아낄수록 커지는 혜택, 국민DR부터 플러스DR까지<br />전기절약 노하우와 최신 전력 소식을 함께 나눕니다.
                </p>
                <div className="hero-actions">
                  <button
                    type="button"
                    className="hero-btn-primary"
                    onClick={() => handleTabChange('guide')}
                  >
                    국민DR 참여 가이드 보기
                  </button>
                  <button
                    type="button"
                    className="hero-btn-secondary"
                    onClick={() => {
                      window.location.href = `${SPRING_BASE_URL}/notice/list`;
                    }}
                  >
                    공지 및 DR알람 보기
                  </button>
                </div>
              </div>
            </section>

            <EnergyNewsBriefing
              newsList={newsList}
              loading={newsLoading}
              maxItems={4}
            // onDiscussNews={handleDiscussNews}
            />
          </>
        )}

        {currentTab === 'guide' && (
          <DrGuidePage
            onGoNotice={() => handleTabChange('notice')}
            onOpenDrApply={() => {
              if (!loginUser) {
                setIsLoginModalOpen(true);
              } else {
                handleTabChange('notice');
              }
            }}
          />
        )}

        {currentTab === 'map' && <MapPage loginUser={loginUser} />}
      </main>

      <LoginModal
        isOpen={isLoginModalOpen}
        onClose={() => setIsLoginModalOpen(false)}
        onLoginSuccess={(user) => setLoginUser(user)}
      />
    </div>
  );
}

export default App;
