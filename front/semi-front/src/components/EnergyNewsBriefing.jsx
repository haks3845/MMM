// 네이버 뉴스 검색 api를 이용한 div 카드 구현
export default function EnergyNewsBriefing({
  newsList = [],
  loading = false,
  maxItems = 4,
  onDiscussNews,
}) {
  const visibleNews = newsList.slice(0, maxItems);

  const getBadgeClass = (category) => {
    if (category === '수요반응') return 'news-badge badge-kukmin';
    if (category === '국민DR') return 'news-badge badge-kukmin';
    if (category === '플러스DR') return 'news-badge badge-plus';
    return 'news-badge badge-policy';
  };

  return (
    <section className="page-container news-briefing-section" aria-label="오늘의 전력·DR 뉴스">
      <div className="news-header">
        <div>
          <h2>오늘의 전력·DR 뉴스 브리핑</h2>
          <p>주요 기사 요약과 원문을 확인하고, 커뮤니티에서 바로 의견을 나눠보세요.</p>
        </div>
      </div>

      <div className="news-grid">
        {loading ? (
          Array.from({ length: maxItems }).map((_, i) => (
            <div key={i} className="news-card news-skeleton" aria-hidden="true">
              <div className="skeleton-line skeleton-badge" />
              <div className="skeleton-line skeleton-title" />
              <div className="skeleton-line" />
              <div className="skeleton-line skeleton-last" />
            </div>
          ))
        ) : visibleNews.length === 0 ? (
          <div className="news-empty">등록된 전력·DR 뉴스가 아직 없습니다.</div>
        ) : (
          visibleNews.map((item) => (
            <article key={item.id} className="news-card">
              <div className="news-card-top">
                <span className={getBadgeClass(item.category)}>{item.category}</span>
                <span className="news-meta">
                  {item.source} · {item.publishedAt}
                </span>
              </div>

              <h3 className="news-title">
                <a href={item.url} target="_blank" rel="noopener noreferrer">
                  {item.title}
                </a>
              </h3>

              <p className="news-summary">{item.summary}</p>

              <div className="news-card-actions">
                <a
                  href={item.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="news-link-btn"
                >
                  원문 보기 ↗
                </a>

                {/* 보류된 기능 */}
                {/* {onDiscussNews && (
                  <button
                    type="button"
                    className="news-discuss-btn"
                    onClick={() => onDiscussNews(item)}
                  >
                    이 뉴스로 토론하기
                  </button>
                )} */}

              </div>
            </article>
          ))
        )}
      </div>
    </section>
  );
}