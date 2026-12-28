import { useState, useEffect, useRef } from 'react';
import mapBannerVideo from '../assets/video/banner-map.mp4'; // 1. 영상 파일 import
import './MapPage.css'; // 2. 배너 스타일 CSS 연결
import SunnyOverlay from '../components/weather/SunnyOverlay.jsx';
import CloudOverlay from '../components/weather/CloudOverlay.jsx';
import RainOverlay from '../components/weather/RainOverlay.jsx';
import SnowOverlay from '../components/weather/SnowOverlay.jsx';

// HTML 삽입 시 충전소명에 특수문자가 있어도 깨지지 않게 이스케이프
const escapeHtml = (s) =>
  String(s ?? '').replace(/[&<>"']/g, (c) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  }[c]));

// 집계 핀 -> 개수에 따라 크기를 조금씩 키움
const clusterHtml = (count, name) => {
  const size = count >= 1000 ? 56 : count >= 100 ? 48 : 40;
  const label = count >= 1000 ? `${(count / 1000).toFixed(1)}k` : count;
  return `
    <div style="width:${size}px;height:${size}px;border-radius:50%;
      background:rgba(37,99,235,.9);color:#fff;border:2px solid #fff;
      box-shadow:0 2px 6px rgba(0,0,0,.35);display:flex;flex-direction:column;
      align-items:center;justify-content:center;font-weight:700;line-height:1.1;">
      <span style="font-size:14px">${label}</span>
      ${name ? `<span style="font-size:10px;font-weight:500">${escapeHtml(name)}</span>` : ''}
    </div>`;
};

// 충전소 핀 -> 충전기 수 배지 포함, 선택되면 강조
const stationHtml = (count, active = false) => {
  const size = active ? 42 : 34;
  const bg = active ? '#f59e0b' : '#16a34a';
  const border = active ? '3px solid #fff' : '2px solid #fff';
  const shadow = active
    ? '0 0 0 4px rgba(245,158,11,.45), 0 3px 10px rgba(0,0,0,.5)'
    : '0 2px 6px rgba(0,0,0,.35)';
  return `
    <div style="position:relative;width:${size}px;height:${size}px;border-radius:50% 50% 50% 0;
      transform:rotate(-45deg);background:${bg};border:${border};
      box-shadow:${shadow};">
      <span style="position:absolute;inset:0;transform:rotate(45deg);display:flex;
        align-items:center;justify-content:center;color:#fff;
        font-size:${active ? 15 : 13}px;font-weight:700;">
        ${count}
      </span>
    </div>`;
};

// 충전기 상태 코드별 배지 색상
const statColor = (stat) => {
  switch (stat) {
    case '2': return '#16a34a'; // 충전대기(사용 가능)
    case '3': return '#f59e0b'; // 충전중
    case '1':
    case '4':
    case '5': return '#ef4444'; // 통신이상/운영중지/점검중
    default: return '#94a3b8';
  }
};

function MapPage({ loginUser }) {
  const isAdmin = loginUser?.isAdmin === 'Y';

  const [isSyncing, setIsSyncing] = useState(false);
  const [selected, setSelected] = useState(null); // 클릭한 충전소 {id, name}
  const [chargers, setChargers] = useState([]);
  const [loadingChargers, setLoadingChargers] = useState(false);

  // 플러스DR 충전요금 할인 충전소 보기 토글 상태
  const [plusDrOnly, setPlusDrOnly] = useState(false);
  const plusDrOnlyRef = useRef(false);
  const loadPinsRef = useRef(null);

  // state는 화면이 전부 리렌더링 처리 되기때문에 useRef로 값만 변경
  const mapRef = useRef(null);
  const mapInstanceRef = useRef(null);
  const markersRef = useRef([]);
  const selectedIdRef = useRef(null);

  const [weather, setWeather] = useState('clear');

  // 지도 생성 + 핀 조회
  useEffect(() => {
    if (!mapRef.current || mapInstanceRef.current) return;

    const naver = window.naver;
    const map = new naver.maps.Map(mapRef.current, {
      center: new naver.maps.LatLng(37.5665, 126.9780),
      zoom: 13,
    });
    mapInstanceRef.current = map;

    let timer = null;
    let controller = null;

    const clearMarkers = () => {
      markersRef.current.forEach((m) => m.setMap(null));
      markersRef.current = [];
    };

    const renderPins = (pins) => {
      clearMarkers();
      markersRef.current = pins.map((p) => {
        const isCluster = p.type === 'CLUSTER';
        const marker = new naver.maps.Marker({
          position: new naver.maps.LatLng(p.lat, p.lng),
          map,
          icon: {
            content: isCluster
              ? clusterHtml(p.count, p.name)
              : stationHtml(p.count, p.id === selectedIdRef.current),
            anchor: isCluster ? new naver.maps.Point(20, 20) : new naver.maps.Point(17, 38),
          },
          zIndex: !isCluster && p.id === selectedIdRef.current ? 1000 : 0,
        });
        marker.pinData = p;

        naver.maps.Event.addListener(marker, 'click', () => {
          if (isCluster) {
            map.morph(marker.getPosition(), Math.min(map.getZoom() + 2, 21), { duration: 300 });
          } else {
            setSelected({
              id: p.id,
              name: p.name,
              plusDrYn: p.plusDrYn,
              bnm: p.bnm,
            });
          }
        });
        return marker;
      });
    };

    const loadPins = async () => {
      if (controller) controller.abort();
      controller = new AbortController();

      const b = map.getBounds();
      const sw = b.getSW();
      const ne = b.getNE();
      const params = new URLSearchParams({
        minLat: sw.lat(),
        minLng: sw.lng(),
        maxLat: ne.lat(),
        maxLng: ne.lng(),
        zoom: map.getZoom(),
        plusDrOnly: plusDrOnlyRef.current ? 'Y' : 'N', // [추가] 토글 상태 전달
      });

      try {
        const res = await fetch(`/mmm/api/map/bounds?${params}`, { signal: controller.signal });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);

        const data = await res.json(); // { pins: [...], weather: 'sunny' } 형태로 수신

        renderPins(data.pins || []); // 기존 핀 렌더링 함수에 배열 전달
        if (data.weather) {
          console.log(data.weather);
          setWeather(data.weather); // 날씨 오버레이 상태 업데이트
        }
      } catch (e) {
        if (e.name !== 'AbortError') console.error('핀 조회 실패:', e);
      }
    };

    // 외부(토글 useEffect)에서도 loadPins를 호출할 수 있도록 ref에 연결
    loadPinsRef.current = loadPins;

    const listener = naver.maps.Event.addListener(map, 'idle', () => {
      clearTimeout(timer);
      timer = setTimeout(loadPins, 300);
    });

    loadPins();

    return () => {
      clearTimeout(timer);
      if (controller) controller.abort();
      naver.maps.Event.removeListener(listener);
      clearMarkers();
      map.destroy();
      mapInstanceRef.current = null;
      loadPinsRef.current = null;
    };
  }, []);

  // 충전소 선택 시 충전기 목록 조회
  useEffect(() => {
    if (!selected) return;

    const controller = new AbortController();
    setLoadingChargers(true);
    setChargers([]);

    fetch(`/mmm/api/map/stations/chargers?statId=${encodeURIComponent(selected.id)}`, {
      signal: controller.signal,
    })
      .then((res) => (res.ok ? res.json() : []))
      .then(setChargers)
      .catch((e) => {
        if (e.name !== 'AbortError') console.error('충전기 조회 실패:', e);
      })
      .finally(() => setLoadingChargers(false));

    return () => controller.abort();
  }, [selected]);

  // [추가] 토글 버튼 ON/OFF 시 ref 동기화 후 즉시 현재 지도 영역 재조회
  useEffect(() => {
    plusDrOnlyRef.current = plusDrOnly;
    if (loadPinsRef.current) {
      loadPinsRef.current();
    }
  }, [plusDrOnly]);

  // 관리자 충전소 정보갱신 토글버튼
  const handleToggleSync = async () => {
    if (isSyncing) {
      // 동기화 중 → 중단 요청
      try {
        const response = await fetch('/mmm/api/map/sync/stop', { method: 'POST' });
        alert(await response.text());
        if (response.ok) {
          setIsSyncing(false);
        }
      } catch (error) {
        console.error('중단 요청 실패:', error);
        alert('서버와 통신 중 오류가 발생했습니다.');
      }
      return;
    }

    // 대기 중 → 동기화 시작
    setIsSyncing(true);
    try {
      const response = await fetch('/mmm/api/map/sync', { method: 'POST' });
      const message = await response.text();
      alert(message);

      // 정상 시작(200)이거나 이미 진행 중(409)이면 '동기화 중단' 버튼 상태 유지!
      if (response.ok || response.status === 409) {
        setIsSyncing(true);
      } else {
        // 권한 없음(403)이나 서버 에러(500)일 때만 버튼 복구
        setIsSyncing(false);
      }
    } catch (error) {
      console.error('동기화 요청 실패:', error);
      alert('서버와 통신 중 오류가 발생했습니다.');
      setIsSyncing(false);
    }
  };

  // 선택된 충전소가 바뀌면 이미 그려진 핀의 모양만 갱신
  useEffect(() => {
    selectedIdRef.current = selected?.id ?? null;

    markersRef.current.forEach((m) => {
      const p = m.pinData;
      if (!p || p.type === 'CLUSTER') return;
      const active = p.id === selectedIdRef.current;
      m.setIcon({
        content: stationHtml(p.count, active),
        anchor: active ? new window.naver.maps.Point(21, 46) : new window.naver.maps.Point(17, 38),
      });
      m.setZIndex(active ? 1000 : 0);
    });
  }, [selected]);

  // 날씨효과 전역으로 빼서 맘대로 컨트롤 해볼수 있게
  useEffect(() => {
    window.setMapWeather = (type) => {
      const validTypes = ['sunny', 'cloudy', 'rain', 'snow', 'clear'];
      if (validTypes.includes(type)) {
        setWeather(type);
        console.log(`날씨 변경 : '${type}'`);
      } else {
        console.warn("사용 가능한 값: ", validTypes);
      }
    };

    return () => {
      delete window.setMapWeather;
    };
  }, []);

  return (
    <>
      {/* 1. 상단 전체 너비 영상 배너 (스프링부트 board-banner와 100% 동일한 규격) */}
      <section className="page-top-banner">
        {/* 오른쪽 배경 루프 영상 */}
        <video
          className="banner-bg-video"
          src={mapBannerVideo}
          autoPlay
          loop
          muted
          playsInline
        />
        {/* 배너 배경 그라데이션 (스프링부트 board-banner-overlay 동일 수치) */}
        <div className="board-banner-overlay" />

        {/* 배너 제목 및 소개 문구 */}
        <div className="board-banner-content">
          <div className="board-banner-icon">
            <svg
              width="30"
              height="30"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z" />
              <circle cx="12" cy="10" r="3" />
            </svg>
          </div>
          <div className="board-banner-text">
            <h2>지도</h2>
            <p>전국의 충전소 위치를 확인할 수 있는 지도입니다.</p>
          </div>
        </div>
      </section>

      {/* 2. 지도 및 하단 상세 정보 영역 */}
      <div className="page-container">
        <div className="map-workspace">
          {/* 지도 영역: 가로/세로 크기 절대 불변 */}
          <div className="map-box-wrapper">
            <div ref={mapRef} className="map-canvas-box" />

            <div className="dr-filter-bar" onClick={(e) => e.stopPropagation()}>
              <label htmlFor="plusDrToggle" className="dr-filter-label">
                ⚡ 플러스DR 충전요금 할인 충전소 보기
              </label>
              <label className="dr-switch">
                <input
                  id="plusDrToggle"
                  type="checkbox"
                  checked={plusDrOnly}
                  onChange={(e) => setPlusDrOnly(e.target.checked)}
                />
                <span className="dr-slider" />
              </label>
            </div>

            <SunnyOverlay isSunny={weather === 'sunny'} />
            <CloudOverlay isCloudy={weather === 'cloudy'} count={5} />
            <RainOverlay isRaining={weather === 'rain'} intensity={150} />
            <SnowOverlay isSnowing={weather === 'snow'} intensity={100} />
          </div>

          {/* 우측 충전소 상세 패널 (항상 DOM에 두고 width/opacity로 부드럽게 슬라이드) */}
          <aside className={`station-side-panel ${selected ? 'is-open' : ''}`}>
            <div className="panel-inner">
              <div className="panel-header">
                <div className="panel-title-group">
                  <h3>{chargers[0]?.stationNm || selected?.name || ''}</h3>
                  <span className="charger-count-badge">
                    {loadingChargers ? '조회 중...' : `충전기 ${chargers.length}대`}
                  </span>
                  {/* [추가] 플러스DR 참여 충전소일 경우 뱃지 표시 */}
                  {selected?.plusDrYn === 'Y' && (
                    <span className="plus-dr-badge">⚡ 플러스DR 할인 대상</span>
                  )}
                </div>
                <button
                  type="button"
                  className="panel-close-btn"
                  onClick={() => setSelected(null)}
                  aria-label="상세 정보 닫기"
                >
                  ✕
                </button>
              </div>

              <div className="panel-scroll-body">
                {/* 1. 충전소 기본 정보 */}
                <div className="panel-section">
                  <h4>충전소 기본 정보</h4>
                  <dl className="station-info-list">
                    <div className="info-row">
                      <dt>주소</dt>
                      <dd>{loadingChargers ? '불러오는 중...' : chargers[0]?.addr || '주소 정보 없음'}</dd>
                    </div>
                    <div className="info-row">
                      <dt>상세주소</dt>
                      <dd>{loadingChargers ? '-' : chargers[0]?.addrDetail || '-'}</dd>
                    </div>
                    <div className="info-row">
                      <dt>전화번호</dt>
                      <dd>{loadingChargers ? '-' : chargers[0]?.busiCall || '-'}</dd>
                    </div>
                    <div className="info-row">
                      <dt>이용시간</dt>
                      <dd>{loadingChargers ? '-' : chargers[0]?.useTime || '-'}</dd>
                    </div>
                  </dl>
                </div>

                {/* 2. 등록된 충전기 현황 */}
                <div className="panel-section">
                  <h4>충전기 사용 현황</h4>
                  {loadingChargers ? (
                    <p className="panel-empty-msg">충전기 정보를 불러오는 중입니다...</p>
                  ) : chargers.length === 0 ? (
                    <p className="panel-empty-msg">등록된 충전기 정보가 없습니다.</p>
                  ) : (
                    <div className="charger-list">
                      {chargers.map((c) => {
                        const statusLabel =
                          c.stat === '2'
                            ? '사용가능'
                            : c.stat === '3'
                              ? '사용중'
                              : c.statNm || '상태미상';

                        return (
                          <div key={c.chgerId} className="charger-item">
                            <div className="charger-item-left">
                              <span className="charger-type">{c.chgerTypeNm || '타입 미상'}</span>
                              {c.output && <span className="charger-output">{c.output}kW</span>}
                            </div>
                            <span
                              className="charger-stat-badge"
                              style={{ backgroundColor: statColor(c.stat) }}
                            >
                              {statusLabel}
                            </span>
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              </div>
            </div>
          </aside>
        </div>

        {isAdmin && (
          <div style={{ marginTop: '16px', display: 'flex', justifyContent: 'flex-end' }}>
            <button
              onClick={handleToggleSync}
              style={{
                padding: '10px 20px',
                backgroundColor: isSyncing ? '#ef4444' : '#2563eb',
                color: '#ffffff',
                border: 'none',
                borderRadius: '8px',
                fontSize: '14px',
                fontWeight: '600',
                cursor: 'pointer',
                boxShadow: isSyncing
                  ? '0 2px 6px rgba(239, 68, 68, 0.2)'
                  : '0 2px 6px rgba(37, 99, 235, 0.2)',
              }}
            >
              {isSyncing ? '⏹️ 동기화 중단' : '🔄 충전소 데이터 최신화'}
            </button>
          </div>
        )}
      </div>
    </>
  );
}

export default MapPage;